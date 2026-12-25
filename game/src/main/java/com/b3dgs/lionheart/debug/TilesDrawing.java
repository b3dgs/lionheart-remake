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
import com.b3dgs.lionengine.debug.drawing.TileCollisionDrawing;
import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.physics.TileShapes;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionengine.traits.CollisionSystem;

/**
 * What the collision sees of the tiles of the ground: the solid sides, the floors with a slope, the platforms of one
 * way, and the marks of the cells ({@link com.b3dgs.lionheart.core.Marks}).
 * 
 * <p>
 * Drawn by {@link TileCollisionDrawing} over the {@link TileShapes} given to the collision, not over the map: a stage
 * is seen through the floors and the walls kept from the original, and without the cells whose ground was removed.
 * </p>
 */
final class TilesDrawing
{
    /** Names of the marks of {@link com.b3dgs.lionheart.core.Marks}, by bit, two characters for a cell of 16 pixels. */
    private static final String[] NAMES =
    {
        "RO", "CL", "DA", "DE", "BR", "FL", "S1", "S2", "SL", "HA", "WL", "WR"
    };

    /** The collision of the play. */
    private final CollisionSystem collision;
    /** The shapes. */
    private final Shapes shapes;
    /** The font. */
    private final BitmapFont font;
    /** The tiles drawn, {@code null} until drawn. */
    private TileShapes tiles;
    /** The drawing of the tiles. */
    private TileCollisionDrawing drawing;

    /**
     * Create the drawing.
     * 
     * @param play The play.
     * @param shapes The shapes.
     * @param font The font.
     */
    TilesDrawing(DebugPlay play, Shapes shapes, BitmapFont font)
    {
        super();

        collision = play.simulation().getCollision();
        this.shapes = shapes;
        this.font = font;
    }

    /**
     * Draw the marks and the shapes in a view, nothing without tiles.
     * 
     * @param frame The frame, with the viewport of the view.
     * @param ground The map of the ground played.
     * @param view What the view shows.
     * @param width The width of the view, pixels.
     * @param height The height of the view, pixels.
     */
    void render(CommandBuffer frame, TileMap ground, CameraView view, int width, int height)
    {
        if (collision.getTiles() instanceof final TileShapes current)
        {
            if (tiles != current)
            {
                tiles = current;
                drawing = new TileCollisionDrawing(tiles, ground.getTileSize(), collision.getMarkQuery(), shapes, font);
                drawing.setMarkNames(NAMES);
            }
            drawing.draw(frame, view, width, height, 1.0);
        }
    }
}
