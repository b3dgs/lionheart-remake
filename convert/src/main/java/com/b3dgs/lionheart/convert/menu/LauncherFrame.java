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
package com.b3dgs.lionheart.convert.menu;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionheart.convert.picture.IndexedPicture;

/**
 * The frame of the launcher menu, built from the one of a picture of the ending of the original,
 * {@code programs/x_3_ext/hall.png}: gold leaves and red gems all around the picture, whose inside is left out.
 * 
 * <p>
 * The frame of the original is the same in its four quarters but for the light of its gems, always at their top left:
 * a quarter is built from the same quarter of the original, so that each gem keeps its light. It is described below
 * as the quarter of the top and of the right, from the axes of the picture: the leaf of the top (a tail, its curls, a
 * gem, its feather) is drawn {@value #LEAVES} times from the crown to the corner, the leaf of the side twice from the
 * ornament of the side to the corner, the feather of each flowing into the tail of the next, as the one of the
 * original flows into its corner. Nothing is drawn by hand nor stretched.
 * </p>
 * 
 * <p>
 * The man of the picture hides the crown of the bottom: it is the one of the top upside down, its gem put back with
 * its light at the top.
 * </p>
 */
final class LauncherFrame
{
    /** Width of the frame, pixels. */
    static final int WIDTH = 620;
    /** Height of the frame, pixels. */
    static final int HEIGHT = 420;
    /** Lines of the frame at the top and at the bottom; the picture is inside. */
    static final int BAND = 30;
    /** Columns of the frame at each side; the picture is inside. */
    static final int SIDE = 32;

    /** Number of quarters: left and right of the top, then of the bottom. */
    private static final int QUARTERS = 4;
    /** Number of leaves from the crown to the corner. */
    private static final int LEAVES = 3;
    /** First column of the right half of the picture. */
    private static final int HALF_X = 161;
    /** A column and the one it mirrors make this sum. */
    private static final int MIRROR_X = 321;
    /** A line and the one it mirrors make this sum. */
    private static final int MIRROR_Y = 247;
    /** Lines of a half of the picture. */
    private static final int HALF_Y = 124;
    /** Right of the picture, after its last column. */
    private static final int END_X = 320;
    /** Right of the crown, after its last column. */
    private static final int CROWN_END = 180;
    /** Columns from a leaf of the top to the next. */
    private static final int LEAF_X = 83;
    /** Columns the leaves of the top are nearer to the crown than in the picture. */
    private static final int NEARER = END_X - HALF_X + (LEAVES - 1) * LEAF_X - WIDTH / 2;
    /** First column of the tail of the leaf beside the crown, its thin end behind the crown. */
    private static final int FIRST_TAIL = 186;
    /** First column of the tail of the next leaves, where the feather before flows into it. */
    private static final int NEXT_TAIL = 195;
    /** From this line on the tail starts a column further for each line: the round of the leaf before. */
    private static final int ROUND_Y = 25;
    /** End of a feather that flows into the next leaf, after its last column: the start of the corner. */
    private static final int FEATHER_END = 281;
    /** Lines from a leaf of the side to the next. */
    private static final int LEAF_Y = HEIGHT / 2 - HALF_Y;
    /** First line of a leaf of the side that follows another: under the corner. */
    private static final int NEXT_LEAF_Y = 28;
    /** Down to this line, the curls of the corner are beside the start of the leaf of the side. */
    private static final int CURLS_Y = 37;
    /** First column of these curls. */
    private static final int CURLS_X = 298;
    /** End of a leaf of the side that another follows, after its last line: the ornament of the side. */
    private static final int ORNAMENT_Y = 117;
    /** Colours of the gems: three reds, and the white of their light. */
    private static final List<Integer> GEM = List.of(Integer.valueOf(20),
                                                     Integer.valueOf(21),
                                                     Integer.valueOf(22),
                                                     Integer.valueOf(1));
    /** Light of the gem of the crown in the picture. */
    private static final Part LIGHT = new Part(159, 8, 3, 5);
    /** Shine of the gem of the crown in the picture. */
    private static final Part SHINE = new Part(162, 14, 2, 4);
    /** Line of the light in the crown upside down, from its top. */
    private static final int LIGHT_Y = 14;
    /** Line of the shine in the crown upside down, from its top. */
    private static final int SHINE_Y = 19;

    /** The picture of the original. */
    private final IndexedPicture source;
    /** The frame, in the colours of the picture. */
    private final int[][] frame = new int[HEIGHT][WIDTH];

    /**
     * Build the frame.
     * 
     * @param source The picture of the original.
     */
    private LauncherFrame(IndexedPicture source)
    {
        super();

        this.source = source;
    }

    /**
     * Build the frame from the picture of the original.
     * 
     * @param hall The picture {@code hall.png}.
     * @return The frame, {@value #WIDTH} x {@value #HEIGHT} pixels, the colour 0 transparent and the others in the
     *         order of the picture.
     */
    static IndexedPicture create(IndexedPicture hall)
    {
        final LauncherFrame builder = new LauncherFrame(hall);
        for (int quarter = 0; quarter < QUARTERS; quarter++)
        {
            final boolean right = quarter % 2 == 1;
            final boolean bottom = quarter >= 2;
            builder.drawTop(right, bottom);
            builder.drawSide(right, bottom);
        }
        builder.turnGem();
        return builder.toPicture();
    }

    /**
     * Draw the leaves of a quarter along the top or the bottom, the last one first, each feather over the tail of the
     * next; then its half of the crown, over the tail of the first one.
     * 
     * @param right {@code true} for the right half.
     * @param bottom {@code true} for the bottom half.
     */
    private void drawTop(boolean right, boolean bottom)
    {
        for (int leaf = LEAVES - 1; leaf >= 0; leaf--)
        {
            drawLeaf(right, bottom, leaf);
        }
        for (int y = 0; y < BAND; y++)
        {
            for (int x = HALF_X; x < CROWN_END; x++)
            {
                draw(right, bottom, x - HALF_X, y, get(right, false, x, y));
            }
        }
    }

    /**
     * Draw a leaf of the top or of the bottom, the last one with the corner.
     * 
     * @param right {@code true} for the right half.
     * @param bottom {@code true} for the bottom half.
     * @param leaf The number of the leaf, from the crown.
     */
    private void drawLeaf(boolean right, boolean bottom, int leaf)
    {
        final int end = leaf == LEAVES - 1 ? END_X : FEATHER_END;
        for (int y = 0; y < BAND; y++)
        {
            final int start = leaf == 0 ? FIRST_TAIL : NEXT_TAIL + Math.max(0, y - ROUND_Y);
            for (int x = start; x < end; x++)
            {
                draw(right, bottom, x - HALF_X - NEARER + leaf * LEAF_X, y, get(right, bottom, x, y));
            }
        }
    }

    /**
     * Draw the leaves of a quarter along its side: the one of the middle with the ornament of the side, then the one
     * of the corner, over it.
     * 
     * @param right {@code true} for the right half.
     * @param bottom {@code true} for the bottom half.
     */
    private void drawSide(boolean right, boolean bottom)
    {
        final int left = WIDTH / 2 - END_X;
        for (int y = NEXT_LEAF_Y; y < HALF_Y; y++)
        {
            for (int x = END_X - SIDE; x < (y < CURLS_Y ? CURLS_X : END_X); x++)
            {
                draw(right, bottom, left + x, y + LEAF_Y, get(right, bottom, x, y));
            }
        }
        for (int y = BAND; y < ORNAMENT_Y; y++)
        {
            for (int x = END_X - SIDE; x < END_X; x++)
            {
                draw(right, bottom, left + x, y, get(right, bottom, x, y));
            }
        }
    }

    /**
     * Put the light of the gem of the crown of the bottom at its top, and its shine at its bottom, as every gem has
     * them: the crown is the one of the top upside down.
     */
    private void turnGem()
    {
        final List<Pixel> light = getGem(LIGHT);
        final List<Pixel> shine = getGem(SHINE);
        final int left = WIDTH / 2 - HALF_X;
        light.forEach(pixel -> frame[HEIGHT - 1 - pixel.y()][left + pixel.x()] = 0);
        shine.forEach(pixel -> frame[HEIGHT - 1 - pixel.y()][left + pixel.x()] = 0);
        final int top = HEIGHT - BAND - 1;
        light.forEach(pixel -> frame[top + LIGHT_Y + pixel.y() - LIGHT.y()][left + pixel.x()] = pixel.color());
        shine.forEach(pixel -> frame[top + SHINE_Y + pixel.y() - SHINE.y()][left + pixel.x()] = pixel.color());
    }

    /**
     * Get the pixels of the gem of the crown in a part of the picture.
     * 
     * @param part The part.
     * @return The pixels.
     */
    private List<Pixel> getGem(Part part)
    {
        final List<Pixel> pixels = new ArrayList<>();
        for (int y = part.y(); y < part.y() + part.height(); y++)
        {
            for (int x = part.x(); x < part.x() + part.width(); x++)
            {
                if (GEM.contains(Integer.valueOf(source.get(x, y))))
                {
                    pixels.add(new Pixel(x, y, source.get(x, y)));
                }
            }
        }
        return pixels;
    }

    /**
     * Get a pixel of the picture.
     * 
     * @param right {@code true} for the right half.
     * @param bottom {@code true} for the bottom half.
     * @param x The column in the right half of the picture.
     * @param y The line in the top half of the picture.
     * @return The colour of the pixel at this place in the quarter given.
     */
    private int get(boolean right, boolean bottom, int x, int y)
    {
        return source.get(right ? x : MIRROR_X - x, bottom ? MIRROR_Y - y : y);
    }

    /**
     * Draw a pixel of the frame.
     * 
     * @param right {@code true} for the right half.
     * @param bottom {@code true} for the bottom half.
     * @param x The columns from the vertical axis of the frame.
     * @param y The lines from the top or the bottom of the frame.
     * @param color The colour, nothing is drawn for 0.
     */
    private void draw(boolean right, boolean bottom, int x, int y, int color)
    {
        if (color != 0)
        {
            frame[bottom ? HEIGHT - 1 - y : y][right ? WIDTH / 2 + x : WIDTH / 2 - 1 - x] = color;
        }
    }

    /**
     * Get the frame as a picture of 16 colours.
     * 
     * @return The picture, with the colours of the frame alone, in the order of the picture of the original.
     */
    private IndexedPicture toPicture()
    {
        final int[] places = new int[source.getPalette().length];
        for (final int[] line : frame)
        {
            for (final int color : line)
            {
                places[color] = 1;
            }
        }
        final int[] palette = new int[MenuPictures.COLORS];
        places[0] = 0;
        int count = 1;
        for (int color = 1; color < places.length; color++)
        {
            if (places[color] != 0)
            {
                palette[count] = source.getPalette()[color];
                places[color] = count;
                count++;
            }
        }
        final IndexedPicture picture = new IndexedPicture(WIDTH, HEIGHT, palette, 0);
        for (int y = 0; y < HEIGHT; y++)
        {
            for (int x = 0; x < WIDTH; x++)
            {
                picture.set(x, y, places[frame[y][x]]);
            }
        }
        return picture;
    }

    /**
     * A part of the picture.
     * 
     * @param x The left of its pixels.
     * @param y The top of its pixels.
     * @param width The width of its pixels.
     * @param height The height of its pixels.
     */
    private record Part(int x, int y, int width, int height)
    {
        // Record
    }

    /**
     * A pixel of the picture.
     * 
     * @param x The column.
     * @param y The line.
     * @param color The colour.
     */
    private record Pixel(int x, int y, int color)
    {
        // Record
    }
}
