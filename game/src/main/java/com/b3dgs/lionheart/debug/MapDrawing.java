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

import com.b3dgs.lionengine.camera.CameraView;
import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.view.Copper;
import com.b3dgs.lionheart.view.PlayerView;

/**
 * The families of the debug view placed in the picture of a view, in its viewport: the tiles, the boxes, the markers,
 * the lines of the layers, then the window of the logic in its corner.
 */
final class MapDrawing
{
    /** The camera of the drawings. */
    private final DebugCamera camera = new DebugCamera();
    /** The tiles. */
    private final TilesDrawing tiles;
    /** The boxes. */
    private final BoxesDrawing boxes;
    /** The markers. */
    private final MarkersDrawing markers;
    /** The window of the logic. */
    private final WindowDrawing window;
    /** The level played. */
    private Level level;
    /** The map of the ground played. */
    private TileMap ground;
    /** The theme of the level played. */
    private ThemeParts theme;

    /**
     * Create the drawing.
     * 
     * @param play The play.
     * @param text The texts.
     * @param shapes The shapes.
     * @param font The font.
     */
    MapDrawing(DebugPlay play, DebugText text, Shapes shapes, BitmapFont font)
    {
        super();

        tiles = new TilesDrawing(play, shapes, font);
        boxes = new BoxesDrawing(play, shapes);
        markers = new MarkersDrawing(text, shapes, font);
        window = new WindowDrawing(play, shapes);
    }

    /**
     * Set the level played, which may change in the same play.
     * 
     * @param level The level.
     * @param ground The map of its ground.
     * @param theme Its theme.
     */
    void setLevel(Level level, TileMap ground, ThemeParts theme)
    {
        this.level = level;
        this.ground = ground;
        this.theme = theme;
    }

    /**
     * Draw the families shown.
     * 
     * @param frame The frame, with the viewport of the view.
     * @param view The view.
     * @param copper The lines of the picture of the view.
     * @param layers The drawing of the layers.
     * @param switches The families shown.
     * @param alpha The part of a step elapsed since the last step.
     */
    void render(CommandBuffer frame,
                PlayerView view,
                Copper copper,
                LayersDrawing layers,
                DebugSwitches switches,
                double alpha)
    {
        final int width = view.getWidth();
        final int height = view.getHeight();
        final CameraView shown = camera.sample(view, alpha);
        if (switches.isShown(DebugFamily.TILES))
        {
            tiles.render(frame, ground, shown, width, height);
        }
        if (switches.isShown(DebugFamily.BOXES))
        {
            boxes.render(frame, shown, width, height, alpha);
        }
        if (switches.isShown(DebugFamily.MARKERS))
        {
            markers.render(frame, level, shown, width, height);
        }
        final boolean inset = switches.isShown(DebugFamily.WINDOW);
        if (switches.isShown(DebugFamily.LAYERS))
        {
            layers.renderLines(frame, view, copper, theme, inset ? width - WindowDrawing.WIDTH : width);
        }
        if (inset)
        {
            window.render(frame, view.getPlayer(), width, height);
        }
    }
}
