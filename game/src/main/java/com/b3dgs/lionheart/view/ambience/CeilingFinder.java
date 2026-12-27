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
package com.b3dgs.lionheart.view.ambience;

import java.util.Arrays;

import com.b3dgs.lionengine.Values;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionengine.physics.TileSides;
import com.b3dgs.lionengine.tilemap.TileCollision;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionengine.tilemap.Tileset;
import com.b3dgs.lionheart.core.Scale;

/**
 * What finds the places where a drop may hang for {@link Ceilings}, column by column.
 */
final class CeilingFinder
{
    /** Number of places before the arrays grow. */
    private static final int FIRST_SIZE = 1024;

    /** Fewest lines from a place to the ground. */
    private static final int SHORTEST = 48;
    /** The least light of a pixel of a stone, from 0 to 255: over the one of the walls behind. */
    private static final double LIGHT = 102.0;
    /** The least light of a pixel of what hangs from the top of the level: there is no wall behind. */
    private static final double LIGHT_TOP = 60.0;
    /** The part of the way from the top of the level to the ground where something hangs. */
    private static final double HANGING = 0.6;
    /** Tiles from the top of the level in which something that hangs from there starts: lower, it is a wall. */
    private static final int HANGING_TILES = 3;
    /** Dark lines under a tip of what hangs from the top of the level: more, it is full of shades. */
    private static final int DARK_TOP = 24;
    /** Columns on each side of a tip of a stone in which a wall behind it would have light pixels. */
    private static final int WALL_WIDTH = 8;
    /** Lines under a tip in which a wall behind it would have light pixels. */
    private static final int WALL_HEIGHT = 32;
    /** Light pixels there from which it is a wall of light stones, whose joints and shades are no tips. */
    private static final int WALL = 20;
    /** Parts of the components in the light of a colour, from the red. */
    private static final double[] PARTS = {0.299, 0.587, 0.114};

    /** The tiles. */
    private final TileMap map;
    /** The picture of the tiles. */
    private final PixelBuffer picture;
    /** The places of the tiles in their picture. */
    private final SpriteSheet sheet;
    /** The height of the level, pixels. */
    private final int bottom;
    /** The lines of the places found. */
    private int[] lines = new int[FIRST_SIZE];
    /** {@code true} for the tips. */
    private boolean[] tips = new boolean[lines.length];
    /** The number of places found. */
    private int count;

    /**
     * Create a finder.
     * 
     * @param map The tiles.
     */
    CeilingFinder(TileMap map)
    {
        super();

        this.map = map;
        sheet = map.getTileset().getSheet();
        picture = sheet.getImage().copyToBuffer();
        bottom = map.getHeight() * Scale.TILE_PIXELS;
    }

    /**
     * Get the number of places found.
     * 
     * @return The number.
     */
    int getCount()
    {
        return count;
    }

    /**
     * Get the lines of the places found.
     * 
     * @return A copy of the lines, from the top of the level.
     */
    int[] getLines()
    {
        return Arrays.copyOf(lines, count);
    }

    /**
     * Get the kind of the places found.
     * 
     * @return A copy: {@code true} for a tip, {@code false} for a solid edge.
     */
    boolean[] getTips()
    {
        return Arrays.copyOf(tips, count);
    }

    /**
     * Find the places of a column, from the top of the level to its bottom.
     * 
     * @param x The column.
     */
    void find(int x)
    {
        final Tileset tileset = map.getTileset();
        final int tx = x / Scale.TILE_PIXELS;
        final double part = (x % Scale.TILE_PIXELS + 0.5) / Scale.TILE_PIXELS;
        boolean top = true;
        int edge = 0;
        for (int ty = map.getHeight() - 1; ty >= 0; ty--)
        {
            final int under = bottom - ty * Scale.TILE_PIXELS;
            if (!map.isEmpty(tx, ty))
            {
                final int tile = map.get(tx, ty);
                final int sides = tileset.getSides(tile);
                if (tileset.getCollision(tile) == TileCollision.SLOPE)
                {
                    final double height = Values.lerp(tileset.getSlopeLeft(tile),
                                                      tileset.getSlopeRight(tile),
                                                      part);
                    find(x, top, edge, under - (int) (height * Scale.TILE_PIXELS));
                    top = false;
                    // There is stone under a slope
                    edge = bottom;
                }
                else if (sides != 0)
                {
                    find(x, top, edge, (sides & TileSides.TOP) == 0 ? edge : under - Scale.TILE_PIXELS);
                    top = false;
                    // There is stone under a wall, air under a ceiling and a thin ground
                    edge = (sides & (TileSides.BOTTOM | TileSides.TOP)) == 0 ? bottom : under;
                }
            }
        }
        find(x, top, edge, bottom);
    }

    /**
     * Find the places of a column between a ceiling and what is under it.
     * 
     * @param x The column.
     * @param top {@code true} under the top of the level, {@code false} under a solid tile.
     * @param edge The line of the ceiling.
     * @param ground The line of the ground.
     */
    private void find(int x, boolean top, int edge, int ground)
    {
        if (ground - edge < SHORTEST)
        {
            return;
        }
        if (!top)
        {
            findUnder(x, edge, ground);
        }
        else if (isHanging(x))
        {
            final int last = (int) (ground * HANGING);
            for (int tip = getTip(x, edge, last, true); tip >= 0; tip = getTip(x, tip, last, true))
            {
                add(tip, true);
            }
        }
    }

    /**
     * Find the place of a column under a solid tile: the tip of its stone, or its edge.
     * 
     * @param x The column.
     * @param edge The line of the edge.
     * @param ground The line of the ground.
     */
    private void findUnder(int x, int edge, int ground)
    {
        final int tip = getTip(x, edge, edge + Ceilings.DEPTH, false);
        if (tip >= 0 && ground - tip >= SHORTEST && !isWall(x, tip))
        {
            add(tip, true);
        }
        else if (tip < 0 && !isLight(x, edge, edge + Ceilings.DEPTH, LIGHT))
        {
            add(edge, false);
        }
    }

    /**
     * Get the first tip of a column: a light pixel with only dark ones under it and beside them.
     * 
     * @param x The column.
     * @param from The first line.
     * @param to The line after the last one.
     * @param top {@code true} for what hangs from the top of the level.
     * @return The line under the tip, -1 for none.
     */
    private int getTip(int x, int from, int to, boolean top)
    {
        final double least = top ? LIGHT_TOP : LIGHT;
        final int dark = top ? DARK_TOP : Ceilings.DARK;
        for (int line = from; line < to; line++)
        {
            if (isLight(x, line, line + 1, least)
                && !isLight(x - 1, line + 1, line + 1 + dark, least)
                && !isLight(x, line + 1, line + 1 + dark, least)
                && !isLight(x + 1, line + 1, line + 1 + dark, least))
            {
                return line + 1;
            }
        }
        return -1;
    }

    /**
     * Tell if a wall of light stones is behind the air under a tip, as the bricks of a tower.
     * 
     * @param x The column of the tip.
     * @param tip The line under it.
     * @return {@code true} if there are too many light pixels for the dark behind a stone that hangs.
     */
    private boolean isWall(int x, int tip)
    {
        int light = 0;
        for (int column = x - WALL_WIDTH; column <= x + WALL_WIDTH; column++)
        {
            for (int line = tip; line < tip + WALL_HEIGHT; line++)
            {
                light += getLight(column, line) >= LIGHT ? 1 : 0;
            }
        }
        return light >= WALL;
    }

    /**
     * Tell if a column has a light pixel.
     * 
     * @param x The column.
     * @param from The first line.
     * @param to The line after the last one.
     * @param least The least light, from 0 to 255.
     * @return {@code true} if one of the lines is as light.
     */
    private boolean isLight(int x, int from, int to, double least)
    {
        boolean light = false;
        for (int line = from; line < to && !light; line++)
        {
            light = getLight(x, line) >= least;
        }
        return light;
    }

    /**
     * Tell if something is drawn at the top of a column of the level.
     * 
     * @param x The column.
     * @return {@code false} under an open sky.
     */
    private boolean isHanging(int x)
    {
        boolean drawn = false;
        for (int i = 1; i <= HANGING_TILES; i++)
        {
            // The tile 0 has no pixel, none is less
            drawn = drawn || map.get(x / Scale.TILE_PIXELS, map.getHeight() - i) > 0;
        }
        return drawn;
    }

    /**
     * Get the light of a pixel of the level.
     * 
     * @param x The column.
     * @param line The line, from the top of the level.
     * @return The light, from 0 to 255, 0 where there is nothing.
     */
    private double getLight(int x, int line)
    {
        final int tx = Math.floorDiv(x, Scale.TILE_PIXELS);
        final int ty = Math.floorDiv(bottom - 1 - line, Scale.TILE_PIXELS);
        if (Math.clamp(tx, 0, map.getWidth() - 1) != tx || ty < 0 || map.isEmpty(tx, ty))
        {
            return 0.0;
        }
        final int tile = map.get(tx, ty);
        final int pixel = picture.getPixel(sheet.getCellX(tile) + Math.floorMod(x, Scale.TILE_PIXELS),
                                           sheet.getCellY(tile) + line % Scale.TILE_PIXELS);
        double light = 0.0;
        for (int i = 0; i < PARTS.length && pixel >>> Integer.SIZE - Byte.SIZE != 0; i++)
        {
            light += PARTS[i] * (pixel >> (PARTS.length - 1 - i) * Byte.SIZE & 0xFF);
        }
        return light;
    }

    /**
     * Add a place.
     * 
     * @param line Its line.
     * @param tip {@code true} for a tip, {@code false} for a solid edge.
     */
    private void add(int line, boolean tip)
    {
        if (count == lines.length)
        {
            lines = Arrays.copyOf(lines, 2 * count);
            tips = Arrays.copyOf(tips, 2 * count);
        }
        lines[count] = line;
        tips[count] = tip;
        count++;
    }
}
