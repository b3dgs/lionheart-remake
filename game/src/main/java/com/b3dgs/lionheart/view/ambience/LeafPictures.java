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

/**
 * The pictures of a leaf that swings, one below the other, by its tilt: from one lifted at the left to one lifted at
 * the right, thin and flat between them. A pointed shape with a stem, light on a side of its rib, darker on the other,
 * its lower edge in the shadow: it is read on a bright sky and on a dark tile.
 */
final class LeafPictures
{
    /** Number of pictures. */
    static final int COUNT = 9;
    /** Tone of the shadow. */
    static final int SHADOW = 1;
    /** Tone of the body. */
    static final int BODY = 2;
    /** Tone of the light. */
    static final int LIGHT = 3;
    /** Tilt of the first and of the last picture, radians. */
    private static final double TILT = Math.toRadians(62.0);
    /** Part of the width of a leaf seen when it is flat. */
    private static final double FLAT = 0.45;
    /** Part of the leaf where its stem starts, from its middle. */
    private static final double STEM = 0.7;
    /** Half the width of the stem, pixels. */
    private static final double STEM_WIDTH = 0.5;
    /** Part of the half width of the leaf where the shadow starts. */
    private static final double EDGE = 0.55;

    /** The side of a picture, pixels, odd. */
    private final int size;
    /** The tone of each pixel, 0 for a transparent one. */
    private final byte[] slots;

    /**
     * Create the pictures of a leaf from their pixels.
     * 
     * @param size The side of a picture, pixels, odd.
     * @param slots The tone of each pixel, 0 for a transparent one.
     */
    private LeafPictures(int size, byte[] slots)
    {
        super();

        this.size = size;
        this.slots = slots;
    }

    /**
     * Create the pictures of a leaf.
     * 
     * @param length Half its length, pixels.
     * @param width Half its width, pixels.
     * @return The pictures.
     */
    static LeafPictures create(double length, double width)
    {
        final int half = (int) Math.ceil(length);
        final int size = 2 * half + 1;
        final byte[] slots = new byte[size * size * COUNT];
        for (int picture = 0; picture < COUNT; picture++)
        {
            final double turn = 2.0 * picture / (COUNT - 1) - 1.0;
            final double seen = width * (FLAT + (1.0 - FLAT) * Math.abs(turn));
            final double cos = Math.cos(turn * TILT);
            final double sin = Math.sin(turn * TILT);
            for (int i = 0; i < size * size; i++)
            {
                final int column = i % size - half;
                final int line = i / size - half;
                final double along = (column * cos - line * sin) / length;
                final double across = column * sin + line * cos;
                slots[picture * size * size + i] = (byte) getTone(along, across, seen);
            }
        }
        return new LeafPictures(size, slots);
    }

    /**
     * Get the tone of a place of a leaf.
     * 
     * @param along The place along its rib, from -1, the end of its stem, to 1, its point.
     * @param across The pixels from its rib, positive downwards.
     * @param width Half its width at its middle, pixels.
     * @return The tone, 0 out of the leaf.
     */
    private static int getTone(double along, double across, double width)
    {
        final double border = Math.max(STEM_WIDTH, width * (1.0 - along * along));
        final int tone;
        if (Math.abs(along) > 1.0 || Math.abs(across) > border)
        {
            tone = 0;
        }
        else if (along < -STEM || across > border * EDGE)
        {
            tone = SHADOW;
        }
        else if (across > 0.0)
        {
            tone = BODY;
        }
        else
        {
            tone = LIGHT;
        }
        return tone;
    }

    /**
     * Get the side of a picture.
     * 
     * @return The side, pixels, odd.
     */
    int getSize()
    {
        return size;
    }

    /**
     * Get the tone of each pixel.
     * 
     * @return A copy of the tones, line by line, 0 for a transparent pixel.
     */
    byte[] getSlots()
    {
        return slots.clone();
    }
}
