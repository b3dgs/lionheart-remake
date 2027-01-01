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
package com.b3dgs.lionheart.editor.object;

import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.swing.Icon;
import javax.swing.JComponent;

import com.b3dgs.lionengine.edit.OperationGroup;
import com.b3dgs.lionengine.editor.LevelPen;
import com.b3dgs.lionengine.editor.LevelShown;
import com.b3dgs.lionengine.editor.swing.EditorIcon;
import com.b3dgs.lionengine.editor.swing.GameTool;
import com.b3dgs.lionengine.editor.swing.GameToolContext;
import com.b3dgs.lionengine.editor.swing.GameToolPress;
import com.b3dgs.lionengine.editor.swing.checkpoint.StartView;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.editor.ActorFrame;

/**
 * The tool of the objects of a stage in the level tab: the palette gives an object, a click places it on the cell of
 * the pointer, a click on an object selects it, a drag moves it, or a copy of it with the menu shortcut key, and the
 * points its parameters draw move the same way. The properties change the selected object ({@link ObjectForm}).
 */
public final class ObjectTool implements GameTool
{
    /** Colour around the selected object: white. */
    private static final int CHOSEN_COLOR = 0xFFFFFFFF;
    /** Colour around the object under the pointer and the one to place: amber. */
    private static final int POINTED = 0xFFFFC040;
    /** Colour of the link to the object brought along: cyan. */
    private static final int LINK = 0xFF40E0FF;
    /** Half a tile. */
    private static final double HALF = 0.5;
    /** The pixels of a tile. */
    private static final double PIXELS = 16.0;

    /** The tab. */
    private final GameToolContext context;
    /** The objects placed. */
    private final StagePlacement placement;
    /** The palette. */
    private final ObjectPalette palette;
    /** The properties. */
    private final ObjectForm form;
    /** The number of the selected record, {@link Placed#NO_RECORD} for none. */
    private int selected;
    /** The object to place, {@code null} for none. */
    private StageObject placing;
    /** The pointer, {@code null} outside. */
    private GameToolPress pointer;
    /** The press of the drag in progress, {@code null} for none. */
    private GameToolPress start;
    /** The handle dragged, -1 for the object itself. */
    private int handle = -1;
    /** {@code true} while the next click on an object is the one brought along. */
    private boolean linking;

    /**
     * Create the tool.
     * 
     * @param context The tab.
     */
    public ObjectTool(GameToolContext context)
    {
        super();
        this.context = context;
        placement = new StagePlacement(context, ObjectKinds.load());
        palette = new ObjectPalette(this::choose);
        form = new ObjectForm(this, placement);
    }

    @Override
    public String getName()
    {
        return "Objects";
    }

    @Override
    public Icon getIcon()
    {
        return EditorIcon.OBJECT;
    }

    @Override
    public String getUse()
    {
        return "place, move and change the enemies, the platforms and the bonuses";
    }

    @Override
    public int getKey()
    {
        return KeyEvent.VK_J;
    }

    @Override
    public JComponent getPalette()
    {
        return palette.getComponent();
    }

    @Override
    public JComponent getProperties()
    {
        return form.getComponent();
    }

    /**
     * Get the selected record.
     * 
     * @return The record, {@code null} for none.
     */
    public Placed getSelected()
    {
        return selected == Placed.NO_RECORD ? null : placement.find(selected);
    }

    /**
     * Get the objects of the palette.
     * 
     * @return The palette.
     */
    ObjectPalette getChoices()
    {
        return palette;
    }

    /**
     * Get the form of the selected object.
     * 
     * @return The form.
     */
    ObjectForm getForm()
    {
        return form;
    }

    /**
     * Choose the object to place.
     * 
     * @param object The object, {@code null} for none.
     */
    private void choose(StageObject object)
    {
        placing = object;
        linking = false;
        context.repaint();
    }

    /**
     * Select a record.
     * 
     * @param placed The record, {@code null} for none.
     */
    void select(Placed placed)
    {
        selected = placed == null ? Placed.NO_RECORD : placed.getRecord();
        form.show(placed);
        context.showProperties(placed != null);
        context.repaint();
    }

    /**
     * Select a record and show it in the middle of the view.
     * 
     * @param placed The record.
     */
    void go(Placed placed)
    {
        select(placed);
        context.center(placed.getX(), placed.getY());
    }

    /**
     * Take the next object clicked as the one the selected object brings along.
     */
    void startLink()
    {
        palette.choose(null);
        linking = true;
        context.tell("Click the object it brings along, Escape to keep the former one");
    }

    /**
     * Change the placement.
     * 
     * @param group The change.
     */
    void apply(OperationGroup group)
    {
        placement.apply(group);
    }

    @Override
    public void press(GameToolPress press)
    {
        pointer = press;
        start = null;
        handle = -1;
        final Placed current = getSelected();
        final Placed found = placement.find(press.x(), press.y(), 0.0);
        if (current != null && !linking)
        {
            handle = getHandles(current).find(press.x(), press.y(), press.tolerance());
        }
        if (linking && current != null)
        {
            link(current, found);
        }
        else if (handle >= 0)
        {
            start = press;
        }
        else if (found != null)
        {
            start = press;
            select(found);
        }
        else if (placing != null)
        {
            place(press);
        }
        else
        {
            select(null);
        }
    }

    /**
     * Link the selected object.
     * 
     * @param current The selected object.
     * @param found The object clicked, {@code null} for none.
     */
    private void link(Placed current, Placed found)
    {
        linking = false;
        context.tell(null);
        if (found != null && found.getRecord() != current.getRecord())
        {
            apply(placement.getEdits().setAttached(current, found.getRecord()));
        }
    }

    /**
     * Place the object of the palette.
     * 
     * @param press The place.
     */
    private void place(GameToolPress press)
    {
        if (placement.create())
        {
            final int number = placement.getEdits().getNextNumber();
            final double left = getLeft(press, placing.width());
            final double bottom = getBottom(press, placing.height());
            apply(placement.getEdits().add(placing, left, bottom));
            placement.read();
            selected = number;
            form.show(getSelected());
            context.repaint();
        }
    }

    @Override
    public void drag(GameToolPress press)
    {
        pointer = press;
        context.repaint();
    }

    @Override
    public void release(GameToolPress press)
    {
        pointer = press;
        final Placed current = start == null ? null : getSelected();
        if (current != null && handle >= 0)
        {
            dropHandle(current, press);
        }
        else if (current != null)
        {
            drop(current, press);
        }
        start = null;
        handle = -1;
        context.repaint();
    }

    /**
     * Drop the handle dragged.
     * 
     * @param current The object.
     * @param press The place.
     */
    private void dropHandle(Placed current, GameToolPress press)
    {
        final List<Integer> values = getHandles(current).move(handle, press.x(), press.y(), press.free());
        if (!values.equals(PlacementEdits.getParameters(current)))
        {
            apply(placement.getEdits().setParameters(current, values));
        }
    }

    /**
     * Drop the object dragged: moved, or a copy of it.
     * 
     * @param current The object.
     * @param press The place.
     */
    private void drop(Placed current, GameToolPress press)
    {
        final double[] offset = getOffset(press);
        if (Math.abs(offset[0]) + Math.abs(offset[1]) > 0.0)
        {
            final double left = current.getX() + offset[0];
            final double bottom = current.getY() + offset[1];
            final PlacementEdits edits = placement.getEdits();
            if (press.free())
            {
                selected = edits.getNextNumber();
                apply(edits.copy(current, left, bottom));
            }
            else
            {
                apply(edits.setArea(current, left, bottom, current.getWidth(), current.getHeight()));
            }
        }
    }

    /**
     * Get the offset of the drag in progress, whole tiles.
     * 
     * @param press The pointer.
     * @return The horizontal and the vertical offsets, tiles.
     */
    private double[] getOffset(GameToolPress press)
    {
        return new double[]
        {
            Math.rint(press.x() - start.x()), Math.rint(press.y() - start.y())
        };
    }

    @Override
    public void move(GameToolPress press)
    {
        drag(press);
    }

    @Override
    public void cancel()
    {
        start = null;
        handle = -1;
        if (linking)
        {
            linking = false;
            context.tell(null);
        }
        else if (placing != null)
        {
            palette.choose(null);
        }
        context.repaint();
    }

    @Override
    public void remove()
    {
        final Placed current = getSelected();
        if (current != null)
        {
            selected = Placed.NO_RECORD;
            apply(placement.getEdits().remove(current));
        }
    }

    /**
     * Move the selected object by pixels.
     * 
     * @param placed The object.
     * @param left Its left, pixels.
     * @param bottom Its bottom, pixels.
     */
    void moveTo(Placed placed, double left, double bottom)
    {
        apply(placement.getEdits()
                       .setArea(placed, left / PIXELS, bottom / PIXELS, placed.getWidth(), placed.getHeight()));
    }

    @Override
    public void update()
    {
        placement.read();
        palette.show(placement.getStage() != null, placement.getObjects(), countUses());
        final Placed current = getSelected();
        if (current == null)
        {
            selected = Placed.NO_RECORD;
        }
        form.show(current);
        StartView.show(context);
    }

    /**
     * Count the records of each object.
     * 
     * @return The number of records, by index in the stage.
     */
    private Map<Integer, Integer> countUses()
    {
        final Map<Integer, Integer> uses = new TreeMap<>();
        for (final Placed placed : placement.getRecords())
        {
            if (placed.hasObject())
            {
                uses.merge(Integer.valueOf(placed.getEnemy()), Integer.valueOf(1), Integer::sum);
            }
        }
        return uses;
    }

    @Override
    public void draw(LevelShown shown, LevelPen pen)
    {
        final Placed current = getSelected();
        if (current != null)
        {
            drawSelected(pen, current);
        }
        if (pointer != null && start == null)
        {
            final Placed found = placement.find(pointer.x(), pointer.y(), 0.0);
            pen.setColor(POINTED);
            if (found != null)
            {
                pen.rectangle(found.getX(), found.getY(), found.getWidth(), found.getHeight());
                pen.text(placement.getName(found), found.getX(), found.getY() - 1.0);
            }
            else if (placing != null)
            {
                drawGhost(pen,
                          placing,
                          getLeft(pointer, placing.width()),
                          getBottom(pointer, placing.height()),
                          placing.width(),
                          placing.height());
            }
        }
    }

    /**
     * Draw the selected object: its frame, what it brings along, what it does, and the drag in progress.
     * 
     * @param pen The pen.
     * @param current The object.
     */
    private void drawSelected(LevelPen pen, Placed current)
    {
        pen.setColor(CHOSEN_COLOR);
        pen.rectangle(current.getX(), current.getY(), current.getWidth(), current.getHeight());
        final Placed attached = placement.find(current.getAttached());
        if (attached != null)
        {
            pen.setColor(LINK);
            pen.line(current.getX() + current.getWidth() * HALF,
                     current.getY() + current.getHeight() * HALF,
                     attached.getX() + attached.getWidth() * HALF,
                     attached.getY() + attached.getHeight() * HALF);
            pen.rectangle(attached.getX(), attached.getY(), attached.getWidth(), attached.getHeight());
        }
        if (start != null && handle >= 0)
        {
            new ObjectHandles(with(current), placement.getKind(current), getLevelHeight()).draw(pen);
        }
        else
        {
            getHandles(current).draw(pen);
        }
        if (start != null && handle < 0)
        {
            final double[] offset = getOffset(pointer);
            pen.setColor(POINTED);
            drawGhost(pen,
                      placement.getObject(current),
                      current.getX() + offset[0],
                      current.getY() + offset[1],
                      current.getWidth(),
                      current.getHeight());
        }
    }

    /**
     * Get the record with the handle where the pointer is.
     * 
     * @param current The record.
     * @return The record, not in the file yet.
     */
    private Placed with(Placed current)
    {
        final int[] values = getHandles(current).move(handle, pointer.x(), pointer.y(), pointer.free())
                                                .stream()
                                                .mapToInt(Integer::intValue)
                                                .toArray();
        return new Placed(current.getRecord(),
                          current.getEnemy(),
                          current.getType(),
                          new PlacedArea(current.getX(),
                                                                   current.getY(),
                                                                   current.getWidth(),
                                                                   current.getHeight()),
                          current.getAttached(),
                          current.getDelay(),
                          current.getFlags(),
                          values);
    }

    /**
     * Draw an object where it would be.
     * 
     * @param pen The pen.
     * @param object The object, {@code null} without one.
     * @param area The left, the bottom, the width and the height, tiles.
     */
    private static void drawGhost(LevelPen pen, StageObject object, double... area)
    {
        final int height = 3;
        if (object != null && object.frame() != null)
        {
            final ActorFrame frame = object.frame();
            pen.sprite(frame.sprite(), frame.frame(), area[0], area[1] + area[height], ActorFrame.MIRROR);
        }
        pen.rectangle(area[0], area[1], area[2], area[height]);
    }

    /**
     * Get the handles of a record.
     * 
     * @param placed The record.
     * @return The handles.
     */
    private ObjectHandles getHandles(Placed placed)
    {
        return new ObjectHandles(placed, placement.getKind(placed), getLevelHeight());
    }

    /**
     * Get the height of the level.
     * 
     * @return The height, tiles, 0 while its file is not valid.
     */
    private int getLevelHeight()
    {
        final Level level = context.getLevel();
        return level == null ? 0 : level.height();
    }

    /**
     * Get the left of an object placed at the pointer: its middle there, on a column, or any pixel.
     * 
     * @param press The pointer.
     * @param width The width of the object, tiles.
     * @return The left, tiles.
     */
    private static double getLeft(GameToolPress press, double width)
    {
        final double left = press.x() - width * HALF;
        return press.free() ? Math.rint(left * PIXELS) / PIXELS : Math.rint(left);
    }

    /**
     * Get the bottom of an object placed at the pointer: it stands on the row of the pointer, or its middle is there.
     * 
     * @param press The pointer.
     * @param height The height of the object, tiles.
     * @return The bottom, tiles.
     */
    private static double getBottom(GameToolPress press, double height)
    {
        return press.free() ? Math.rint((press.y() - height * HALF) * PIXELS) / PIXELS : Math.floor(press.y());
    }
}
