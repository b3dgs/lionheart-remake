/*
 * Copyright (C) 2013-2026 Byron 3D Games Studio (www.b3dgs.com) Pierre-Alexandre (contact@b3dgs.com)
 * 
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * 
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.b3dgs.lionheart.editor.ground;

import java.awt.event.KeyEvent;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.SwingWorker;

import com.b3dgs.lionengine.edit.level.LevelEdits;
import com.b3dgs.lionengine.editor.LevelPen;
import com.b3dgs.lionengine.editor.LevelShown;
import com.b3dgs.lionengine.editor.swing.EditorIcon;
import com.b3dgs.lionengine.editor.swing.GameTool;
import com.b3dgs.lionengine.editor.swing.GameToolContext;
import com.b3dgs.lionengine.editor.swing.GameToolPress;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.editor.StartView;

/**
 * The brush of the grounds in the level tab: a drag draws a ground of the style chosen, flat or with a slope, shown
 * under the pointer as it will be; it joins the grounds beside it, and the control key, or the eraser, takes a ground
 * away. The tiles come from the maps of the tileset ({@link GroundLibrary}).
 */
public final class GroundTool implements GameTool
{
    /** The log. */
    private static final Logger LOG = Logger.getLogger(GroundTool.class.getName());
    /** Colour of the line drawn. */
    private static final int LINE = 0xFF40FF60;
    /** Colour of the line erased. */
    private static final int ERASED = 0xFFFF6050;
    /** Colour over the cells taken away. */
    private static final int GONE = 0x90202838;
    /** Radius of the ends of the line, tiles. */
    private static final double RADIUS = 0.2;
    /** How many seeds are tried for another look. */
    private static final int LOOKS = 20;
    /** What is told when the drag follows no slope of the style. */
    private static final String IMPOSSIBLE = "This ground does not go that way. It has: ";
    /** What is told when the style has no tiles for a line at its place. */
    private static final String UNKNOWN = "The maps of the game never join this line to what is beside it";
    /** How near a ground a line starts from it, half tiles. */
    private static final int NEAR_START = 2;

    /** The tab. */
    private final GameToolContext context;
    /** The grounds of each tileset. */
    private final GroundLibrary library;
    /** The palette. */
    private final GroundPalette palette;
    /** The index of the layer of the ground, -1 without one. */
    private int layer = -1;
    /** The key of its tileset, {@code null} without one. */
    private ResourceKey tileset;
    /** The grounds, {@code null} until they are learnt. */
    private GroundSet set;
    /** The map, {@code null} without the grounds. */
    private GroundMap map;
    /** The brush over the map. */
    private GroundBrush brush;
    /** The tileset being learnt, {@code null} for none. */
    private ResourceKey learning;
    /** The pointer, {@code null} outside. */
    private GameToolPress pointer;
    /** Where the drag in progress started, {@code null} for none. */
    private Side start;
    /** The last stroke seen, {@code null} for none. */
    private Drawn drawn;
    /** The map before the last stroke applied, {@code null} for none. */
    private GroundMap undone;
    /** The last stroke applied. */
    private GroundStroke last;
    /** The seed of the next stroke. */
    private long seed = 1;
    /** {@code true} while the tool changes the level. */
    private boolean applying;

    /**
     * Create the tool.
     * 
     * @param context The tab.
     * @param library The grounds of each tileset.
     */
    public GroundTool(GameToolContext context, GroundLibrary library)
    {
        super();
        this.context = context;
        this.library = library;
        palette = new GroundPalette(this);
    }

    @Override
    public String getName()
    {
        return "Ground brush";
    }

    @Override
    public Icon getIcon()
    {
        return EditorIcon.FLOORS;
    }

    @Override
    public String getUse()
    {
        return "draw floors and slopes that join by themselves";
    }

    @Override
    public int getKey()
    {
        return KeyEvent.VK_D;
    }

    @Override
    public JComponent getPalette()
    {
        return palette.getComponent();
    }

    /**
     * Get the palette.
     * 
     * @return The palette.
     */
    GroundPalette getControls()
    {
        return palette;
    }

    @Override
    public void update()
    {
        final TileLayer ground = findGround();
        tileset = ground == null ? null : ground.tileset();
        set = tileset == null ? null : library.get(tileset);
        map = set == null ? null : new GroundMap(ground, set.pairs().getTiles().getNone());
        brush = set == null ? null : new GroundBrush(set.pairs(), set.walls(), map);
        drawn = null;
        if (!applying)
        {
            last = null;
        }
        if (set == null && tileset != null)
        {
            learn();
        }
        palette.show(set, tileset, last != null);
        StartView.show(context);
    }

    /**
     * Find the layer of the ground: the first one of tiles.
     * 
     * @return The layer, {@code null} if the level has none.
     */
    private TileLayer findGround()
    {
        layer = -1;
        TileLayer ground = null;
        final List<LevelLayer> layers = context.getLevel() == null ? List.of() : context.getLevel().layers();
        for (int i = layers.size() - 1; i >= 0; i--)
        {
            if (layers.get(i) instanceof final TileLayer tiles)
            {
                layer = i;
                ground = tiles;
            }
        }
        return ground;
    }

    /**
     * Learn the grounds of the tileset, away from the window.
     */
    private void learn()
    {
        if (!tileset.equals(learning))
        {
            learning = tileset;
            new Learning(library, GroundLibrary.getSources(context.getWorkspace()), tileset).execute();
        }
    }

    /**
     * Get the place of a press.
     * 
     * @param press The press.
     * @return The nearest side of a column, at the height of a ground near it if there is one.
     */
    private Side getSide(GameToolPress press)
    {
        final int x = Math.clamp((int) Math.rint(press.x()), 0, map.getWidth());
        final int y = Math.clamp((int) Math.rint(press.y() * 2.0), 0, map.getHeight() * 2);
        return new Side(x, brush.findHeight(x, y, NEAR_START));
    }

    @Override
    public void press(GameToolPress press)
    {
        pointer = press;
        start = null;
        if (map == null)
        {
            context.tell("The grounds of this tileset are being learnt");
        }
        else if (palette.getStyle() != null)
        {
            start = getSide(press);
        }
        context.repaint();
    }

    @Override
    public void drag(GameToolPress press)
    {
        move(press);
    }

    @Override
    public void move(GameToolPress press)
    {
        pointer = press;
        context.repaint();
    }

    @Override
    public void release(GameToolPress press)
    {
        pointer = press;
        if (start != null)
        {
            final Drawn done = getDrawn();
            start = null;
            if (done == null)
            {
                context.tell(IMPOSSIBLE + GroundTrail.describe(palette.getStyle().style()));
            }
            else if (done.stroke.width() == 0)
            {
                context.tell("Drag to draw a ground: its length and its slope follow the pointer");
            }
            else if (done.change.isEmpty())
            {
                context.tell(done.erasing ? "No ground to erase here" : UNKNOWN);
            }
            else
            {
                apply(map, done);
            }
        }
        context.repaint();
    }

    /**
     * Apply a stroke.
     * 
     * @param before The map before it.
     * @param done The stroke.
     */
    private void apply(GroundMap before, Drawn done)
    {
        final GroundChange change = GroundChange.of(set.pairs(), map, done.after);
        applying = true;
        undone = before;
        last = done.erasing ? null : done.stroke;
        seed++;
        final boolean applied = context.apply(edits -> change.apply(edits, layer));
        applying = false;
        if (applied && done.change.unseen() > 0)
        {
            context.tell("Drawn. Joins the original maps never show: " + done.change.unseen()
                         + " (another look may have fewer)");
        }
    }

    /**
     * Draw the last stroke again with other tiles.
     */
    void redraw()
    {
        if (last != null && palette.getStyle() != null)
        {
            final GroundBrush again = new GroundBrush(set.pairs(), set.walls(), undone);
            boolean same = true;
            for (int i = 0; same && i < LOOKS; i++)
            {
                seed++;
                final Drawn other = draw(again, undone, last, false);
                same = GroundChange.of(set.pairs(), map, other.after).isEmpty() || other.change.isEmpty();
                if (!same)
                {
                    apply(undone, other);
                }
            }
            if (same)
            {
                context.tell("This ground has no other look here");
            }
        }
    }

    /**
     * Get the stroke of the drag in progress.
     * 
     * @return The stroke and what it changes, {@code null} if the style has no slope that way.
     */
    private Drawn getDrawn()
    {
        final boolean erasing = palette.isErasing() || pointer.free();
        final GroundStroke stroke = getStroke(erasing);
        final GroundOptions options = palette.getOptions(seed);
        if (stroke == null)
        {
            drawn = null;
        }
        else if (drawn == null
                 || !drawn.stroke.equals(stroke)
                 || drawn.erasing != erasing
                 || !drawn.options.equals(options))
        {
            drawn = draw(brush, map, stroke, erasing);
        }
        return drawn;
    }

    /**
     * Get the line of the drag in progress.
     * 
     * @param erasing {@code true} to erase: the line then goes anywhere.
     * @return The line, {@code null} if the style has no slope that way.
     */
    private GroundStroke getStroke(boolean erasing)
    {
        final GroundStroke stroke;
        if (erasing)
        {
            final Side end = getSide(pointer);
            stroke = new GroundStroke(start.x, start.y, end.x, end.y);
        }
        else
        {
            final GroundTrail trail = brush.getTrail(palette.getStyle().style());
            stroke = trail.find(start.x, start.y, pointer.x(), pointer.y());
        }
        return stroke;
    }

    /**
     * Draw a stroke.
     * 
     * @param with The brush.
     * @param before The map before.
     * @param stroke The stroke.
     * @param erasing {@code true} to erase.
     * @return The stroke and what it changes.
     */
    private Drawn draw(GroundBrush with, GroundMap before, GroundStroke stroke, boolean erasing)
    {
        final GroundStyle style = palette.getStyle().style();
        final GroundOptions options = palette.getOptions(seed);
        final GroundMap after;
        if (erasing)
        {
            after = with.erase(style, stroke, seed);
        }
        else
        {
            after = with.draw(style, stroke, options);
        }
        return new Drawn(stroke, erasing, options, after, GroundChange.of(set.pairs(), before, after));
    }

    @Override
    public void cancel()
    {
        start = null;
        palette.setErasing(false);
        context.repaint();
    }

    @Override
    public void draw(LevelShown shown, LevelPen pen)
    {
        if (map != null && start != null)
        {
            drawDrag(pen, getDrawn());
        }
        else if (map != null && pointer != null && palette.getStyle() != null)
        {
            final Side side = getSide(pointer);
            pen.setColor(palette.isErasing() || pointer.free() ? ERASED : LINE);
            pen.circle(side.x, side.y / 2.0, RADIUS);
        }
    }

    /**
     * Draw the drag in progress: the ground it gives, or a line to the pointer when it gives none.
     * 
     * @param pen The pen.
     * @param done The stroke, {@code null} if the style has no slope that way.
     */
    private void drawDrag(LevelPen pen, Drawn done)
    {
        pen.setColor(ERASED);
        double x = pointer.x();
        double y = pointer.y();
        if (done != null)
        {
            drawChange(pen, done.change);
            pen.setColor(done.erasing ? ERASED : LINE);
            x = done.stroke.toX();
            y = done.stroke.toY() / 2.0;
            pen.circle(x, y, RADIUS);
        }
        pen.circle(start.x, start.y / 2.0, RADIUS);
        pen.line(start.x, start.y / 2.0, x, y);
    }

    /**
     * Draw the cells a stroke changes.
     * 
     * @param pen The pen.
     * @param change The change.
     */
    private void drawChange(LevelPen pen, GroundChange change)
    {
        pen.setColor(GONE);
        for (final LevelEdits.Cell cell : change.cells())
        {
            pen.fillRectangle(cell.tx(), cell.ty(), 1.0, 1.0);
            if (cell.tile() >= 0 && cell.tile() != set.pairs().getOutside())
            {
                pen.tile(tileset, cell.tile(), cell.tx(), cell.ty());
            }
        }
    }

    /**
     * Show the grounds learnt.
     * 
     * @param learnt Their tileset.
     * @param failure What went wrong, {@code null} for nothing.
     */
    void show(ResourceKey learnt, String failure)
    {
        learning = null;
        if (failure != null)
        {
            palette.fail(failure);
        }
        else if (learnt.equals(tileset))
        {
            update();
            context.repaint();
        }
    }

    /**
     * The side of a column.
     * 
     * @param x Its place, cells from the left of the map.
     * @param y The height, half tiles from the bottom.
     */
    private record Side(int x, int y)
    {
        // Data only.
    }

    /**
     * A stroke drawn.
     * 
     * @param stroke The stroke.
     * @param erasing {@code true} if it erases.
     * @param options How it is drawn.
     * @param after The map after it.
     * @param change What it changes.
     */
    private record Drawn(GroundStroke stroke, boolean erasing, GroundOptions options, GroundMap after,
            GroundChange change)
    {
        // Data only.
    }

    /**
     * Learns the grounds of a tileset away from the window.
     */
    private final class Learning extends SwingWorker<GroundSet, Void>
    {
        /** The grounds of each tileset. */
        private final GroundLibrary grounds;
        /** The maps. */
        private final List<GroundLibrary.Source> sources;
        /** The tileset. */
        private final ResourceKey key;

        /**
         * Create the work.
         * 
         * @param grounds The grounds of each tileset.
         * @param sources The maps.
         * @param key The tileset.
         */
        Learning(GroundLibrary grounds, List<GroundLibrary.Source> sources, ResourceKey key)
        {
            super();
            this.grounds = grounds;
            this.sources = sources;
            this.key = key;
        }

        @Override
        protected GroundSet doInBackground() throws Exception
        {
            return grounds.learn(sources, key);
        }

        @Override
        protected void done()
        {
            String failure = null;
            try
            {
                get();
            }
            catch (final InterruptedException exception)
            {
                Thread.currentThread().interrupt();
                failure = "stopped";
            }
            catch (final ExecutionException exception)
            {
                failure = String.valueOf(exception.getCause().getMessage());
                LOG.log(Level.FINE, exception, () -> "Grounds not learnt: " + key);
            }
            show(key, failure);
        }
    }
}
