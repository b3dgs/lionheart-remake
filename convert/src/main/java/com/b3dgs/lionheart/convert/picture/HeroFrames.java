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
package com.b3dgs.lionheart.convert.picture;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The table of the pictures of the hero ({@code original/hero/frames.tsv}, the {@code spriteTable} and the
 * {@code schweifTable} of the original) and the cut of a picture of its file into a body and a trail. The box of a
 * picture in a cell of 160 pixels of the files of the original: left = 48 + its offset looking right, bottom = its
 * vertical offset + 32, 16 pixels by column; the box of a trail: left = left of the box of the picture + its offset,
 * top = top of the box of the picture + its offset, 16 pixels wide.
 */
final class HeroFrames
{
    /** Size of a cell of the files of the original, in pixels. */
    static final int CELL = 160;
    /** Column of the cell where the box of a picture starts when its offset is 0. */
    static final int ORIGIN_X = 48;
    /** Column of the axis of the mirror in a cell of the original. */
    static final int AXIS_X = 64;
    /** Row of the line of {@code heroY} in a cell of the original, when the offset of the picture is 0. */
    static final int BASE_Y = 80;
    /** Value of the vertical offset of a picture that has none. */
    static final int NO_OFFSET = 48;
    /** Width of a column of a picture and of a trail, in pixels. */
    static final int COLUMN = 16;
    /** Added to the vertical offset of a picture to get the row of its bottom in a cell of the original. */
    private static final int BOTTOM = 32;
    /** Number of colours of the sword trail. */
    private static final int TRAIL_COLORS = 3;
    /** Index of the field of the file in a row of the table. */
    private static final int FILE = 1;
    /** Index of the field of the number of columns. */
    private static final int COLUMNS = 3;
    /** Index of the field of the height. */
    private static final int HEIGHT = 4;
    /** Index of the field of the offset looking left. */
    private static final int LEFT = 5;
    /** Index of the field of the offset looking right. */
    private static final int RIGHT = 6;
    /** Index of the field of the vertical offset. */
    private static final int Y = 7;
    /** Index of the field of the first trail. */
    private static final int TRAILS = 9;

    /**
     * Read the table of the pictures.
     * 
     * @param original The folder {@code original}.
     * @return The pictures that exist, by number.
     * @throws IOException If the table cannot be read.
     */
    static Map<Integer, Frame> read(Path original) throws IOException
    {
        final Map<Integer, Frame> frames = new LinkedHashMap<>();
        final Map<String, Integer> counts = new HashMap<>();
        final List<String> lines = Files.readAllLines(original.resolve("hero/frames.tsv"), StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++)
        {
            final String[] row = lines.get(i).split("\t", -1);
            if (row.length > FILE + 1 && !row[FILE].isEmpty())
            {
                final int stage = Integer.parseInt(row[0]);
                final int index = counts.merge(row[FILE], 1, Integer::sum) - 1;
                frames.put(stage,
                           new Frame(stage,
                                     row[FILE],
                                     index,
                                     Integer.parseInt(row[COLUMNS]),
                                     Integer.parseInt(row[HEIGHT]),
                                     Integer.parseInt(row[LEFT]),
                                     Integer.parseInt(row[RIGHT]),
                                     Integer.parseInt(row[Y]),
                                     trails(row)));
            }
        }
        return frames;
    }

    /**
     * Read the trails of a row: up to two groups of four values, left, right, y and height.
     * 
     * @param row The fields of the row.
     * @return The trails, those with a height.
     */
    private static List<Trail> trails(String[] row)
    {
        final List<Trail> trails = new ArrayList<>();
        for (int t = TRAILS; t + Trail.FIELDS <= row.length; t += Trail.FIELDS)
        {
            final Trail trail = new Trail(Integer.parseInt(row[t]),
                                          Integer.parseInt(row[t + 1]),
                                          Integer.parseInt(row[t + 2]),
                                          Integer.parseInt(row[t + Trail.FIELDS - 1]));
            if (trail.height() > 0)
            {
                trails.add(trail);
            }
        }
        return trails;
    }

    /**
     * Split the picture of the table from its file: the body and the trail, each in a cell of the original size.
     * 
     * @param frame The picture.
     * @param source The file of the original.
     * @return The body, then the trail.
     * @throws IllegalStateException If a pixel is in neither the box of the picture nor a box of a trail.
     */
    static IndexedPicture[] split(Frame frame, IndexedPicture source)
    {
        final int perRow = source.getWidth() / CELL;
        final int cx = frame.index() % perRow * CELL;
        final int cy = frame.index() / perRow * CELL;
        final IndexedPicture body = new IndexedPicture(CELL, CELL, source.getPalette(), source.getTransparent());
        final IndexedPicture trail = new IndexedPicture(CELL, CELL, source.getPalette(), source.getTransparent());
        for (int y = 0; y < CELL; y++)
        {
            splitRow(frame, source, cx, cy, y, body, trail);
        }
        return new IndexedPicture[]
        {
            body, trail
        };
    }

    /**
     * Split a row of pixels of a frame between its body and its trail.
     * 
     * @param frame The frame.
     * @param source The file of the original.
     * @param cx The left of the frame in the source.
     * @param cy The top of the frame in the source.
     * @param y The row in the frame.
     * @param body Receives the pixels of the body.
     * @param trail Receives the pixels of the trail.
     * @throws IllegalStateException If a pixel is in neither the box of the picture nor a box of a trail.
     */
    private static void splitRow(Frame frame, IndexedPicture source, int cx, int cy, int y, IndexedPicture body,
                                 IndexedPicture trail)
    {
        for (int x = 0; x < CELL; x++)
        {
            if (!source.isTransparent(cx + x, cy + y))
            {
                final int color = source.get(cx + x, cy + y);
                if (frame.inTrail(x, y, color))
                {
                    trail.set(x, y, color);
                }
                else if (frame.inBox(x, y))
                {
                    body.set(x, y, color);
                }
                else
                {
                    throw new IllegalStateException("Picture " + frame.stage() + ": a pixel outside its boxes");
                }
            }
        }
    }

    /**
     * Create the helper, never used.
     */
    private HeroFrames()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * A trail: the offsets of its box from the box of the picture.
     * 
     * @param left The offset looking left.
     * @param right The offset looking right.
     * @param y The vertical offset.
     * @param height The height.
     */
    record Trail(int left, int right, int y, int height)
    {
        /** Number of fields of a trail in the table. */
        static final int FIELDS = 4;
    }

    /**
     * A picture of the table.
     * 
     * @param stage The number of the picture.
     * @param file The name of the file of the original, without its extension.
     * @param index The place of the picture in the file.
     * @param columns The number of columns of 16 pixels.
     * @param height The height.
     * @param left The offset looking left.
     * @param right The offset looking right.
     * @param y The vertical offset, 48 for none.
     * @param trails The trails.
     */
    record Frame(int stage, String file, int index, int columns, int height, int left, int right, int y,
                 List<Trail> trails)
    {
        /**
         * Get the left column of the box of the picture in a cell of the original.
         * 
         * @return The column.
         */
        int boxLeft()
        {
            return ORIGIN_X + right;
        }

        /**
         * Get the top row of the box of the picture in a cell of the original.
         * 
         * @return The row.
         */
        int boxTop()
        {
            return y + BOTTOM - height;
        }

        /**
         * Get the width of the box of the picture.
         * 
         * @return The width in pixels.
         */
        int boxWidth()
        {
            return columns * COLUMN;
        }

        /**
         * Check if a pixel is in the box of the picture.
         * 
         * @param px The column in the cell.
         * @param py The row in the cell.
         * @return {@code true} if it is.
         */
        boolean inBox(int px, int py)
        {
            return px >= boxLeft() && px < boxLeft() + boxWidth() && py >= boxTop() && py < boxTop() + height;
        }

        /**
         * Check if a pixel belongs to a trail: one of the first colours, in a box of a trail.
         * 
         * @param px The column in the cell.
         * @param py The row in the cell.
         * @param color The index of the pixel.
         * @return {@code true} if it does.
         */
        boolean inTrail(int px, int py, int color)
        {
            boolean found = false;
            if (color >= 1 && color <= TRAIL_COLORS)
            {
                for (final Trail trail : trails)
                {
                    final int tx = boxLeft() + trail.right();
                    final int ty = boxTop() + trail.y();
                    found |= px >= tx && px < tx + COLUMN && py >= ty && py < ty + trail.height();
                }
            }
            return found;
        }
    }
}
