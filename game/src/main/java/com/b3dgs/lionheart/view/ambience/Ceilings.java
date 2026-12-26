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

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionengine.physics.TileSides;
import com.b3dgs.lionengine.tilemap.TileCollision;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionengine.tilemap.Tileset;
import com.b3dgs.lionheart.core.Scale;

/**
 * The places of a level where a drop of water can hang, read once from its tiles when it is loaded
 * (docs/remake/themes.md, "Drops"). A place is under a solid tile, over a free way down to a ground or to the bottom of
 * the level. The stones are often drawn lower than their solid edge: a place is then at the lowest light pixels
 * drawn under it, the tips of the stones. Where nothing solid is over a ground, the tips are those of what hangs from
 * the top of the level.
 */
public final class Ceilings
{
    /** No place at all: an ambience without drops. */
    public static final Ceilings NONE = new Ceilings(new int[1], new int[0], new boolean[0], 0);
    /** Most lines from a solid edge to the tip of its stones. */
    private static final int DEPTH = 24;
    /** Dark lines under a tip. */
    private static final int DARK = 12;
    /** Dark lines under a tip of what hangs from the top of the level: more, it is full of shades. */
    private static final int DARK_TOP = 24;
    /** The least light of a pixel of a stone, from 0 to 255: over the one of the walls behind. */
    private static final double LIGHT = 102.0;
    /** The least light of a pixel of what hangs from the top of the level: there is no wall behind. */
    private static final double LIGHT_TOP = 60.0;
    /** The part of the way from the top of the level to the ground where something hangs. */
    private static final double HANGING = 0.6;
    /** Fewest lines from a place to the ground. */
    private static final int SHORTEST = 48;
    /** Columns on each side in which only the lowest pixel is a tip. */
    private static final int TIP = 2;
    /** Columns on each side of a tip in which a drop does not hang from the solid edge. */
    private static final int ASIDE = 16;
    /** Parts of the components in the light of a colour, from the red. */
    private static final double[] PARTS = {0.299, 0.587, 0.114};
    /** Tries to find a place at a height. */
    private static final int TRIES = 6;

    /** The index of the first place of each column, and the number of places. */
    private final int[] first;
    /** The height of each place, pixels from the bottom of the level: the first pixel of the drop is under it. */
    private final int[] heights;
    /** The column of each place. */
    private final int[] columns;

    /**
     * Create the places.
     * 
     * @param starts The index of the first place found in each column, and the number of places found.
     * @param lines The line of each place found, from the top of the level.
     * @param tips {@code true} for a tip, {@code false} for a solid edge.
     * @param bottom The height of the level, pixels.
     */
    private Ceilings(int[] starts, int[] lines, boolean[] tips, int bottom)
    {
        super();

        first = new int[starts.length];
        final int[] keptHeights = new int[lines.length];
        final int[] keptColumns = new int[lines.length];
        int count = 0;
        for (int x = 0; x < starts.length - 1; x++)
        {
            first[x] = count;
            for (int i = starts[x]; i < starts[x + 1]; i++)
            {
                if (tips[i] ? isLowest(starts, lines, tips, x, i) : !isAside(starts, lines, tips, x, i))
                {
                    keptHeights[count] = bottom - lines[i];
                    keptColumns[count] = x;
                    count++;
                }
            }
        }
        first[starts.length - 1] = count;
        heights = Arrays.copyOf(keptHeights, count);
        columns = Arrays.copyOf(keptColumns, count);
    }

    /**
     * Tell if a tip is the lowest one around it.
     * 
     * @param starts The index of the first place of each column.
     * @param lines The lines.
     * @param tips The tips.
     * @param x The column of the tip.
     * @param index The index of the tip.
     * @return {@code true} if it is.
     */
    private static boolean isLowest(int[] starts, int[] lines, boolean[] tips, int x, int index)
    {
        boolean lowest = true;
        for (int i = starts[Math.max(0, x - TIP)]; i < starts[Math.min(starts.length - 1, x + TIP + 1)]; i++)
        {
            final int under = lines[i] - lines[index];
            final boolean lower = under == 0 ? i < index : under > 0 && under < DARK;
            lowest = lowest && !(tips[i] && lower);
        }
        return lowest;
    }

    /**
     * Tell if a solid edge has a tip beside it.
     * 
     * @param starts The index of the first place of each column.
     * @param lines The lines.
     * @param tips The tips.
     * @param x The column of the edge.
     * @param index The index of the edge.
     * @return {@code true} if it has.
     */
    private static boolean isAside(int[] starts, int[] lines, boolean[] tips, int x, int index)
    {
        boolean aside = false;
        for (int i = starts[Math.max(0, x - ASIDE)]; i < starts[Math.min(starts.length - 1, x + ASIDE + 1)]; i++)
        {
            aside = aside || tips[i] && Math.abs(lines[i] - lines[index]) <= DEPTH + TIP;
        }
        return aside;
    }

    /**
     * Find the places of a level.
     * 
     * @param map Its tiles.
     * @return The places.
     */
    public static Ceilings of(TileMap map)
    {
        final Finder finder = new Finder(map);
        final int width = map.getWidth() * Scale.TILE_PIXELS;
        final int[] starts = new int[width + 1];
        for (int x = 0; x < width; x++)
        {
            starts[x] = finder.count;
            finder.find(x);
        }
        starts[width] = finder.count;
        return new Ceilings(starts,
                            Arrays.copyOf(finder.lines, finder.count),
                            Arrays.copyOf(finder.tips, finder.count),
                            map.getHeight() * Scale.TILE_PIXELS);
    }

    /**
     * Choose a place in a part of the level, any of them as often.
     * 
     * @param random The source of the choice.
     * @param left The first column.
     * @param right The column after the last one.
     * @param low The least height, pixels from the bottom of the level.
     * @param high The largest height.
     * @return The index of the place, -1 if none was found.
     */
    int choose(RandomSource random, int left, int right, int low, int high)
    {
        final int last = first.length - 1;
        final int from = first[Math.clamp(left, 0, last)];
        final int count = first[Math.clamp(right, 0, last)] - from;
        for (int i = 0; i < TRIES && count > 0; i++)
        {
            final int index = from + random.nextInt(count);
            if (heights[index] >= low && heights[index] <= high)
            {
                return index;
            }
        }
        return -1;
    }

    /**
     * Tell if a drop can hang at a place.
     * 
     * @param column The column in the level.
     * @param height The height, pixels from the bottom of the level.
     * @return {@code true} if it can.
     */
    boolean isPlace(int column, int height)
    {
        final int last = first.length - 1;
        boolean place = false;
        for (int i = first[Math.clamp(column, 0, last)]; i < first[Math.clamp(column + 1L, 0, last)]; i++)
        {
            place = place || heights[i] == height;
        }
        return place;
    }

    /**
     * Get the number of places.
     * 
     * @return The number.
     */
    int getCount()
    {
        return heights.length;
    }

    /**
     * Get the column of a place.
     * 
     * @param index The index of the place.
     * @return The column in the level.
     */
    int getColumn(int index)
    {
        return columns[index];
    }

    /**
     * Get the height of a place.
     * 
     * @param index The index of the place.
     * @return The height, pixels from the bottom of the level.
     */
    int getHeight(int index)
    {
        return heights[index];
    }

    /**
     * What finds the places, column by column.
     */
    private static final class Finder
    {
        /** Number of places before the arrays grow. */
        private static final int FIRST_SIZE = 1024;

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
        Finder(TileMap map)
        {
            super();

            this.map = map;
            sheet = map.getTileset().getSheet();
            picture = sheet.getImage().copyToBuffer();
            bottom = map.getHeight() * Scale.TILE_PIXELS;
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
                        final double height = Scale.interpolate(tileset.getSlopeLeft(tile),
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
            if (top)
            {
                final int last = (int) (ground * HANGING);
                for (int tip = getTip(x, edge, last, true); tip >= 0; tip = getTip(x, tip, last, true))
                {
                    add(tip, true);
                }
            }
            else
            {
                final int tip = getTip(x, edge, edge + DEPTH, false);
                if (tip >= 0 && ground - tip >= SHORTEST)
                {
                    add(tip, true);
                }
                else if (tip < 0 && !isLight(x, edge, edge + DEPTH, LIGHT))
                {
                    add(edge, false);
                }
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
            final int dark = top ? DARK_TOP : DARK;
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
}
