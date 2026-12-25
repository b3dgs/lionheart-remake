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

import java.util.function.IntFunction;
import java.util.function.Supplier;

import com.b3dgs.lionengine.camera.CameraView;
import com.b3dgs.lionengine.debug.drawing.TileCollisionDrawing;
import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.physics.Box;
import com.b3dgs.lionengine.physics.SidedBox;
import com.b3dgs.lionengine.physics.Slope;
import com.b3dgs.lionengine.physics.TileShapes;
import com.b3dgs.lionengine.physics.TileSides;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionengine.traits.CollisionSystem;

/**
 * What the collision sees of the tiles of the ground: the solid sides, the floors with a slope, the platforms of one
 * way, and the marks of the cells ({@link com.b3dgs.lionheart.core.Marks}).
 * 
 * <p>
 * The marks are drawn by {@link TileCollisionDrawing}. The shapes are not: it reads a {@link TileMap} only, while the
 * collision of a stage sees its map through the floors and the walls kept from the original and without the cells whose
 * ground was removed, a {@link TileShapes} (docs/remake/debug-view.md, "To be defined": the change asked of the
 * engine). They are drawn here the same way, with its colours, from what the collision is given.
 * </p>
 */
final class TilesDrawing
{
    /** Names of the marks of {@link com.b3dgs.lionheart.core.Marks}, by bit, two characters for a cell of 16 pixels. */
    private static final String[] NAMES =
    {
        "RO", "CL", "DA", "DE", "BR", "FL", "S1", "S2", "SL", "HA", "WL", "WR"
    };
    /** Cells of a view of 426 x 240 with its margin, and more: the first size of the buffers. */
    private static final int CELLS = 512;

    /** The collision of the play. */
    private final CollisionSystem collision;
    /** The shapes. */
    private final Shapes shapes;
    /** The font. */
    private final BitmapFont font;
    /** The area read. */
    private final Box area = new Box();
    /** The solid cells and the platforms found. */
    private Box[] boxes = grow(CELLS, Box::new, Box[]::new);
    /** The slopes found. */
    private Slope[] slopes = grow(CELLS, Slope::new, Slope[]::new);
    /** The cells with some solid sides found. */
    private SidedBox[] sides = grow(CELLS, SidedBox::new, SidedBox[]::new);
    /** The map of the marks, {@code null} until drawn. */
    private TileMap map;
    /** The drawing of the marks of the map. */
    private TileCollisionDrawing marks;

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
     * Create a buffer.
     * 
     * @param <T> The type of its values.
     * @param size The size.
     * @param value Creates a value.
     * @param array Creates the array.
     * @return The buffer.
     */
    private static <T> T[] grow(int size, Supplier<T> value, IntFunction<T[]> array)
    {
        final T[] buffer = array.apply(size);
        for (int i = 0; i < size; i++)
        {
            buffer[i] = value.get();
        }
        return buffer;
    }

    /**
     * Draw the marks then the shapes in a view.
     * 
     * @param frame The frame, with the viewport of the view.
     * @param ground The map of the ground played.
     * @param view What the view shows.
     * @param width The width of the view, pixels.
     * @param height The height of the view, pixels.
     */
    void render(CommandBuffer frame, TileMap ground, CameraView view, int width, int height)
    {
        if (map != ground)
        {
            map = ground;
            marks = new TileCollisionDrawing(map, collision.getMarkQuery(), shapes, font);
            marks.setFamilies(TileCollisionDrawing.MARKS | TileCollisionDrawing.NAMES);
            marks.setMarkNames(NAMES);
        }
        marks.draw(frame, view, width, height, 1.0);
        if (collision.getTiles() instanceof final TileShapes tiles)
        {
            final double margin = map.getTileSize();
            area.setBounds(view.toWorldX(0.0) - margin,
                           view.toWorldY(height) - margin,
                           view.toWorldX(width) + margin,
                           view.toWorldY(0.0) + margin);
            renderSides(frame, tiles, view);
            renderFloors(frame, tiles, view);
            renderPlatforms(frame, tiles, view);
        }
    }

    /**
     * Draw the sides of the solid cells and those of the cells with some solid sides.
     * 
     * @param frame The frame.
     * @param tiles The tiles of the collision.
     * @param view What the view shows.
     */
    private void renderSides(CommandBuffer frame, TileShapes tiles, CameraView view)
    {
        shapes.color(TileCollisionDrawing.DEFAULT_SIDES);
        int count = tiles.query(area, boxes);
        if (count > boxes.length)
        {
            boxes = grow(count, Box::new, Box[]::new);
            count = tiles.query(area, boxes);
        }
        for (int i = 0; i < count; i++)
        {
            renderSides(frame, view, boxes[i], TileSides.ALL);
        }
        count = tiles.querySides(area, sides);
        if (count > sides.length)
        {
            sides = grow(count, SidedBox::new, SidedBox[]::new);
            count = tiles.querySides(area, sides);
        }
        for (int i = 0; i < count; i++)
        {
            sides[i].toBox(boxes[0]);
            renderSides(frame, view, boxes[0], sides[i].getSides());
        }
    }

    /**
     * Draw some sides of a cell.
     * 
     * @param frame The frame.
     * @param view What the view shows.
     * @param cell The cell.
     * @param mask The sides, {@link TileSides}.
     */
    private void renderSides(CommandBuffer frame, CameraView view, Box cell, int mask)
    {
        final float left = (float) view.toScreenX(cell.getMinX());
        final float right = (float) view.toScreenX(cell.getMaxX());
        final float top = (float) view.toScreenY(cell.getMaxY());
        final float bottom = (float) view.toScreenY(cell.getMinY());
        if ((mask & TileSides.LEFT) != 0)
        {
            shapes.line(frame, left, top, left, bottom);
        }
        if ((mask & TileSides.RIGHT) != 0)
        {
            shapes.line(frame, right, top, right, bottom);
        }
        if ((mask & TileSides.TOP) != 0)
        {
            shapes.line(frame, left, top, right, top);
        }
        if ((mask & TileSides.BOTTOM) != 0)
        {
            shapes.line(frame, left, bottom, right, bottom);
        }
    }

    /**
     * Draw the floors of the cells with a slope.
     * 
     * @param frame The frame.
     * @param tiles The tiles of the collision.
     * @param view What the view shows.
     */
    private void renderFloors(CommandBuffer frame, TileShapes tiles, CameraView view)
    {
        shapes.color(TileCollisionDrawing.DEFAULT_FLOORS);
        int count = tiles.querySlopes(area, slopes);
        if (count > slopes.length)
        {
            slopes = grow(count, Slope::new, Slope[]::new);
            count = tiles.querySlopes(area, slopes);
        }
        for (int i = 0; i < count; i++)
        {
            renderFloor(frame, view, slopes[i]);
        }
    }

    /**
     * Draw the floor of a cell with a slope, the part of it inside the cell.
     * 
     * @param frame The frame.
     * @param view What the view shows.
     * @param slope The slope.
     */
    private void renderFloor(CommandBuffer frame, CameraView view, Slope slope)
    {
        final double from = getCut(slope, slope.getLeft(), slope.getRight(), false);
        final double to = getCut(slope, slope.getLeft(), slope.getRight(), true);
        if (to > from)
        {
            shapes.line(frame,
                        (float) view.toScreenX(from),
                        (float) view.toScreenY(slope.getSurfaceY(from)),
                        (float) view.toScreenX(to),
                        (float) view.toScreenY(slope.getSurfaceY(to)));
        }
    }

    /**
     * Get the place where the floor of a slope enters its cell, or leaves it: a side of the cell, or where the floor
     * crosses its bottom or its top.
     * 
     * @param slope The slope.
     * @param left The height of the floor on the left side, in cells from the bottom.
     * @param right The height of the floor on the right side.
     * @param end {@code true} for the place where it leaves.
     * @return The place, meters.
     */
    private static double getCut(Slope slope, double left, double right, boolean end)
    {
        final double rise = right - left;
        double part = end ? 1.0 : 0.0;
        if (Math.abs(rise) > 0.0)
        {
            final double bottom = -left / rise;
            final double top = (1.0 - left) / rise;
            part = Math.clamp(end ? Math.max(bottom, top) : Math.min(bottom, top), 0.0, 1.0);
        }
        return slope.getMinX() + part * slope.getWidth();
    }

    /**
     * Draw the platforms of one way: their top.
     * 
     * @param frame The frame.
     * @param tiles The tiles of the collision.
     * @param view What the view shows.
     */
    private void renderPlatforms(CommandBuffer frame, TileShapes tiles, CameraView view)
    {
        shapes.color(TileCollisionDrawing.DEFAULT_PLATFORMS);
        int count = tiles.queryPlatforms(area, boxes);
        if (count > boxes.length)
        {
            boxes = grow(count, Box::new, Box[]::new);
            count = tiles.queryPlatforms(area, boxes);
        }
        for (int i = 0; i < count; i++)
        {
            renderSides(frame, view, boxes[i], TileSides.TOP);
        }
    }
}
