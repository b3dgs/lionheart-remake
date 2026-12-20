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
package com.b3dgs.lionheart.cinematic;

import java.util.ArrayList;
import java.util.List;

/**
 * The explosions over the fortress of the extro (specs/cinematics.md 9.3, {@code addExplosion 005B8},
 * {@code drawExplosions 0053E}): at most {@value #SLOTS}, each a smoke or an explosion that falls at half the speed of
 * the fortress, its y in 1/32 pixel.
 */
final class Explosions
{
    /** Slots of the table. */
    static final int SLOTS = 96;

    /** Pictures of a smoke, in its sheet. */
    private static final int[] SMOKE =
    {
        1, 2, 3, 4, 5, 6, 7, 8, 9
    };
    /** Pictures of an explosion, in its sheet ({@code 0062E}, {@code 00642}). */
    private static final int[] EXPLOSION =
    {
        2, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11
    };
    /** Rows of the first random number. */
    private static final int ROWS = 88;
    /** Rows of 1/32 pixel per row. */
    private static final int ROW = 32;
    /** Left of the explosions, pixels. */
    private static final int LEFT = 76;
    /** Columns of the second random number. */
    private static final int COLUMNS = 48;
    /** Bit of the second random number that chooses an explosion. */
    private static final int LARGE = 1 << 13;
    /** Shift from 1/32 pixel to pixels. */
    private static final int PIXELS = 5;

    /** The used slots, in order. */
    private final List<Slot> slots = new ArrayList<>();
    /** The random numbers. */
    private final ProgramRandom random;
    /** Explosions added. */
    private int added;

    /**
     * Create the table, empty.
     * 
     * @param random The random numbers of the program.
     */
    Explosions(ProgramRandom random)
    {
        super();

        this.random = random;
    }

    /**
     * Add an explosion in the first free slot: two random numbers, the row then the column and the kind.
     * 
     * @param fortressY The row of the fortress, in 1/16 pixel.
     */
    void add(int fortressY)
    {
        final int first = random.next();
        final int second = random.next();
        if (slots.size() < SLOTS)
        {
            final boolean large = (second & LARGE) != 0;
            slots.add(new Slot(LEFT + second % COLUMNS,
                               first % ROWS * ROW + 2 * fortressY,
                               large ? EXPLOSION : SMOKE,
                               large));
            added++;
        }
    }

    /**
     * Move and draw the explosions of a pass: each falls by the speed of the fortress, a finished one frees its slot,
     * the others are drawn, then take their next picture: the first lasts 1 pass, the others the period in force when
     * they start.
     * 
     * @param speed The speed of the fortress, in 1/16 pixel per pass.
     * @param period The passes of a picture.
     * @param smoke The picture of the smokes.
     * @param explosion The picture of the explosions.
     * @param drawn The pictures drawn, added.
     */
    void draw(int speed,
              int period,
              PictureTable.Picture smoke,
              PictureTable.Picture explosion,
              List<Draw> drawn)
    {
        final List<Slot> left = new ArrayList<>();
        for (final Slot slot : slots)
        {
            slot.y += speed;
            if (slot.index < slot.pictures.length)
            {
                drawn.add(Draw.of(slot.large ? explosion : smoke, slot.pictures[slot.index], slot.x, slot.y >> PIXELS));
                slot.passes--;
                if (slot.passes == 0)
                {
                    slot.index++;
                    slot.passes = period;
                }
                left.add(slot);
            }
        }
        slots.clear();
        slots.addAll(left);
    }

    /**
     * Get the explosions shown.
     * 
     * @return The used slots.
     */
    int getCount()
    {
        return slots.size();
    }

    /**
     * Get the explosions added since the start.
     * 
     * @return The explosions added.
     */
    int getAdded()
    {
        return added;
    }

    /**
     * A used slot.
     */
    private static final class Slot
    {
        /** The column, pixels. */
        private final int x;
        /** The pictures, in their sheet. */
        private final int[] pictures;
        /** {@code true} for an explosion, {@code false} for a smoke. */
        private final boolean large;
        /** The row, 1/32 pixel. */
        private int y;
        /** The picture shown, in {@link #pictures}. */
        private int index;
        /** The passes left of the picture. */
        private int passes = 1;

        /**
         * Create the slot.
         * 
         * @param x The column, pixels.
         * @param y The row, 1/32 pixel.
         * @param pictures The pictures, in their sheet.
         * @param large {@code true} for an explosion, {@code false} for a smoke.
         */
        Slot(int x, int y, int[] pictures, boolean large)
        {
            super();

            this.x = x;
            this.y = y;
            this.pictures = pictures;
            this.large = large;
        }
    }
}
