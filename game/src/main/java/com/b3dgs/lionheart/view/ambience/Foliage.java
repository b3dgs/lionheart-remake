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
import java.util.stream.IntStream;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.core.Scale;

/**
 * What finds the places of a level where a leaf leaves a tree, once in the picture of its tiles when it is loaded
 * (docs/remake/themes.md, "Leaves"). The trees and the ground of the swamp have the same colours, so they are told by
 * their shape: foliage has the sky over it, a ground far under it, and is wide. So the crowns of the palms, the bushes
 * and the heads of the climbing plants are found, not the ground, what hangs under it, a trunk, a stem, a rope, a stump
 * nor a spike.
 */
final class Foliage
{
    /** Lines from the top of the foliage to the place of a leaf: the leaf is over it, not in the sky. */
    static final int INSIDE = 4;
    /** Fewest lines from the top of the foliage to the ground under it. */
    static final int HIGH = 32;
    /** Fewest lines of sky over the foliage. */
    static final int SKY = 16;
    /** Fewest lines drawn from the top of the foliage. */
    static final int THICK = 6;
    /** Columns on each side of a top where others are looked for. */
    private static final int ASIDE = 24;
    /** Lines above and under a top where others are looked for. */
    private static final int STEEP = 24;
    /** Fewest columns with a top in those looked at: more than the width of a stump. */
    private static final int WIDE = 30;
    /** Number of tops before the array grows. */
    private static final int FIRST_SIZE = 1024;

    /** The tiles. */
    private final TileMap map;
    /** The picture of the tiles. */
    private final PixelBuffer picture;
    /** The places of the tiles in their picture. */
    private final SpriteSheet sheet;
    /** {@code true} for each tile without any pixel: most of a level is its sky. */
    private final boolean[] clear;
    /** The lines of the tops found, from the top of the level. */
    private int[] tops = new int[FIRST_SIZE];
    /** The number of tops found. */
    private int count;
    /** The lines of sky just over the line looked at, or over what is drawn just over it. */
    private int skyOver;
    /** The lines drawn just over the line looked at. */
    private int drawn;

    /**
     * Create a finder.
     * 
     * @param map The tiles.
     */
    private Foliage(TileMap map)
    {
        super();

        this.map = map;
        sheet = map.getTileset().getSheet();
        picture = sheet.getImage().copyToBuffer();
        clear = new boolean[sheet.getCellCount()];
        for (int i = 0; i < clear.length; i++)
        {
            final int tile = i;
            clear[i] = IntStream.range(0, Scale.TILE_PIXELS * Scale.TILE_PIXELS)
                                .noneMatch(pixel -> isDrawn(tile, pixel));
        }
    }

    /**
     * Tell if a pixel of a tile is drawn.
     * 
     * @param tile The tile.
     * @param pixel The index of the pixel, line by line.
     * @return {@code false} if it is transparent.
     */
    private boolean isDrawn(int tile, int pixel)
    {
        final int argb = picture.getPixel(sheet.getCellX(tile) + pixel % Scale.TILE_PIXELS,
                                          sheet.getCellY(tile) + pixel / Scale.TILE_PIXELS);
        return argb >>> Integer.SIZE - Byte.SIZE != 0;
    }

    /**
     * Find the places of a level.
     * 
     * @param map Its tiles.
     * @return The places, none in a level without any tree.
     */
    static Places of(TileMap map)
    {
        final Foliage finder = new Foliage(map);
        final int width = map.getWidth() * Scale.TILE_PIXELS;
        final int[] starts = new int[width + 1];
        for (int x = 0; x < width; x++)
        {
            starts[x] = finder.count;
            finder.find(x);
        }
        starts[width] = finder.count;
        return finder.getPlaces(starts);
    }

    /**
     * Find the tops of a column, from the top of the level to its bottom: those that have a ground under them.
     * 
     * @param x The column.
     */
    private void find(int x)
    {
        final int tx = x / Scale.TILE_PIXELS;
        int grounded = count;
        skyOver = 0;
        drawn = 0;
        for (int ty = map.getHeight() - 1; ty >= 0; ty--)
        {
            final int line = (map.getHeight() - 1 - ty) * Scale.TILE_PIXELS;
            if (AirGround.isGround(map, tx, ty))
            {
                while (count > grounded && line - tops[count - 1] < HIGH)
                {
                    count--;
                }
                grounded = count;
                skyOver = 0;
                drawn = 0;
            }
            else if (map.isEmpty(tx, ty) || clear[map.get(tx, ty)])
            {
                skyOver = (drawn > 0 ? 0 : skyOver) + Scale.TILE_PIXELS;
                drawn = 0;
            }
            else
            {
                look(map.get(tx, ty), x % Scale.TILE_PIXELS, line);
            }
        }
        count = grounded;
    }

    /**
     * Look for tops in a column of a tile that is not of the ground.
     * 
     * @param tile The tile.
     * @param column The column in the tile.
     * @param top The line of its top in the level.
     */
    private void look(int tile, int column, int top)
    {
        for (int i = 0; i < Scale.TILE_PIXELS; i++)
        {
            if (isDrawn(tile, i * Scale.TILE_PIXELS + column))
            {
                drawn++;
                if (drawn == THICK && skyOver >= SKY)
                {
                    add(top + i + 1 - THICK);
                }
            }
            else
            {
                skyOver = drawn > 0 ? 1 : skyOver + 1;
                drawn = 0;
            }
        }
    }

    /**
     * Add a top.
     * 
     * @param line Its line.
     */
    private void add(int line)
    {
        if (count == tops.length)
        {
            tops = Arrays.copyOf(tops, 2 * count);
        }
        tops[count] = line;
        count++;
    }

    /**
     * Get the places under the tops of what is wide.
     * 
     * @param starts The index of the first top of each column, and the number of tops.
     * @return The places.
     */
    private Places getPlaces(int[] starts)
    {
        final int bottom = map.getHeight() * Scale.TILE_PIXELS;
        final int[] first = new int[starts.length];
        final int[] heights = new int[count];
        final int[] columns = new int[count];
        int kept = 0;
        for (int x = 0; x < starts.length - 1; x++)
        {
            first[x] = kept;
            for (int i = starts[x]; i < starts[x + 1]; i++)
            {
                if (isWide(starts, x, tops[i]))
                {
                    heights[kept] = bottom - tops[i] - INSIDE;
                    columns[kept] = x;
                    kept++;
                }
            }
        }
        first[starts.length - 1] = kept;
        return new Places(first, Arrays.copyOf(heights, kept), Arrays.copyOf(columns, kept));
    }

    /**
     * Tell if a top is one of something wide.
     * 
     * @param starts The index of the first top of each column.
     * @param x The column of the top.
     * @param line Its line.
     * @return {@code true} if enough columns around have a top at about the same line.
     */
    private boolean isWide(int[] starts, int x, int line)
    {
        int wide = 0;
        for (int column = Math.max(0, x - ASIDE); column < Math.min(starts.length - 1, x + ASIDE + 1); column++)
        {
            boolean near = false;
            for (int i = starts[column]; i < starts[column + 1]; i++)
            {
                near = near || Math.abs(tops[i] - line) <= STEEP;
            }
            wide += near ? 1 : 0;
        }
        return wide >= WIDE;
    }
}
