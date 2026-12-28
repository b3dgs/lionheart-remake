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
package com.b3dgs.lionheart.debug;

import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.view.Copper;
import com.b3dgs.lionheart.view.PlayerView;

/**
 * The debug view over each view of a play (requirement G8, docs/remake/debug-view.md): the
 * families of {@link DebugFamily} that are switched on, but the statistics ({@link DebugStatistics}). Developer text in
 * English, not localized. It reads the play between two steps and changes nothing of it. Call {@link #close()} when the
 * stage is left.
 */
public final class DebugView implements AutoCloseable
{
    /** Layer of the debug view, above the panel and the touch controls. */
    public static final int LAYER = 70;
    /** Line of the first text, under the panel. */
    private static final int TOP = 24;
    /** Margin of the text. */
    private static final int LEFT = 4;

    /** The families shown. */
    private final DebugSwitches switches;
    /** The shapes. */
    private final Shapes shapes;
    /** The state of the heroes. */
    private final StateDrawing state;
    /** The hit points. */
    private final HitPointsDrawing hitPoints;
    /** The layers. */
    private final LayersDrawing layers;
    /** The families placed on the map. */
    private final MapDrawing map;

    /**
     * Create the view.
     * 
     * @param resources The resources of the game.
     * @param group The sheets that hold the font.
     * @param textures The texture store of the renderer.
     * @param play The play.
     * @param switches The families shown.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the font cannot be read.
     */
    public DebugView(Resources resources,
                     SheetGroup group,
                     TextureStore textures,
                     DebugPlay play,
                     DebugSwitches switches)
    {
        super();

        this.switches = switches;
        final BitmapFont font = DebugFont.load(resources, group);
        shapes = new Shapes(textures);
        shapes.layer(LAYER);
        final DebugText text = new DebugText(font);
        state = new StateDrawing(play, text);
        hitPoints = new HitPointsDrawing(play, text);
        layers = new LayersDrawing(text, shapes);
        map = new MapDrawing(play, text, shapes, font);
    }

    /**
     * Set the level played, which may change in the same play (a boss part, a passage).
     * 
     * @param level The level.
     * @param ground The map of its ground.
     * @param theme Its theme.
     */
    public void setLevel(Level level, TileMap ground, ThemeParts theme)
    {
        map.setLevel(level, ground, theme);
    }

    /**
     * Draw the debug view over the view of a player, once its picture is drawn.
     * 
     * @param frame The frame.
     * @param view The view.
     * @param copper The lines of the picture of the view, as drawn.
     * @param alpha The part of a step elapsed since the last step, the one the picture was drawn at.
     */
    public void render(CommandBuffer frame, PlayerView view, Copper copper, double alpha)
    {
        frame.setViewport(view.getView().getViewport());
        map.render(frame, view, copper, layers, switches, alpha);
        frame.resetViewport();
        if (switches.isShown(DebugFamily.HIT_POINTS))
        {
            hitPoints.render(frame, view, alpha);
        }
        final Viewport viewport = view.getFront();
        view.openFront(frame);
        final int x = viewport.x() + LEFT;
        final int width = viewport.width() - LEFT * 2;
        int y = viewport.y() + TOP;
        if (switches.isShown(DebugFamily.STATE))
        {
            y = state.render(frame, x, y, width);
        }
        if (switches.isShown(DebugFamily.LAYERS))
        {
            layers.renderCounts(frame, view, x, y, width);
        }
        frame.resetViewport();
    }

    @Override
    public void close()
    {
        shapes.close();
    }
}
