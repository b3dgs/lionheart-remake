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
package com.b3dgs.lionheart.actor.boss.brood;

import java.util.Arrays;

import com.b3dgs.lionheart.actor.Actors;

/**
 * The colours 0 to 7 of the boss, from its hit points (docs/reference/specs/bosses.md, "Colours of boss 1"): the index
 * is 2 - hit points / 20, rounded towards 0; the flash palette, index 3, while an earthquake of a hit runs on its odd
 * steps. Below -39 hit points the original reads past its four palettes into the four records of the objects the boss
 * creates: they are kept here, 0 at the start, filled with the places of the last trunk segment, egg, flutterer and
 * explosion ("Portable rule": the pointer words are 0). Shared by the boss and its explosions in the play.
 * 
 * <p>
 * With the flag of the original (requirement P12, {@code wrongFlashColours} of the type file, on) the index follows
 * the hit points to the records; off, the colours stay those of the last palette above 0 hit points and the flash
 * palette shows only in the flash.
 */
public final class BroodColours
{
    /** Index of the flash palette. */
    public static final int FLASH = 3;
    /** Last index read: below it, the code of the original ("Not established"). */
    public static final int LAST = 10;
    /** The registers it writes: 0 to 7. */
    private static final int REGISTERS = 8;
    /** Hit points of one index. */
    private static final int STEP = 20;
    /** Index of 0 hit points. */
    private static final int BASE = 2;
    /** The low 12 bits of a word are a colour. */
    private static final int COLOUR = 0xFFF;
    /** The palettes and the records, by index, as the original reads them; the places are filled in. */
    private static final int[][] TABLE =
    {
        {
            0x000, 0xDCC, 0xC98, 0x976, 0x756, 0x535, 0x414, 0x000
        },
        {
            0x000, 0xEB9, 0xF85, 0xB64, 0x954, 0x733, 0x512, 0x000
        },
        {
            0x000, 0xFC0, 0xF80, 0xF50, 0xC32, 0x922, 0x613, 0x300
        },
        {
            0x000, 0xFFF, 0xEFC, 0xCEA, 0xCCA, 0xBBA, 0xAAA, 0x888
        },
        new int[REGISTERS],
        new int[REGISTERS],
        new int[REGISTERS],
        new int[REGISTERS],
        new int[REGISTERS],
        new int[REGISTERS],
        {
            0, 0, 0, 0, 0x43C, 0x002, 0xEB9, 0
        }
    };

    /**
     * Get the colours of a play.
     * 
     * @param actors The actors of the play.
     * @return The colours, their records 0 at the first call.
     */
    public static BroodColours get(Actors actors)
    {
        return actors.getShared(BroodColours.class, BroodColours::new);
    }

    /**
     * Get the index of the colours of hit points, the right colours: those of 0 hit points at most.
     * 
     * @param hitPoints The hit points.
     * @return The index, 0 to 2.
     */
    public static int getIndex(int hitPoints)
    {
        return Math.clamp((long) BASE - hitPoints / STEP, 0, BASE);
    }

    /**
     * Get the index of the colours of hit points, the colours of the original: the index follows the hit points.
     * 
     * @param hitPoints The hit points.
     * @return The index, 0 to {@link #LAST}.
     */
    public static int getWrongIndex(int hitPoints)
    {
        return Math.clamp((long) BASE - hitPoints / STEP, 0, LAST);
    }

    /** Index of the record of the trunk. */
    static final int TRUNK = 4;
    /** Index of the record of the egg. */
    static final int EGG = 6;
    /** Index of the record of the flutterer. */
    static final int FLUTTERER = 7;
    /** Index of the record of the explosion. */
    static final int EXPLOSION = 9;
    /** First colour of the place of each index, -1 for none: x, then y in the next colour. */
    private static final int[] SLOTS =
    {
        -1, -1, -1, -1, 4, -1, 1, 6, -1, 3, -1
    };

    /** The place written in each record, by index: x then y, pixels. */
    private final int[][] places = new int[LAST + 1][2];

    /**
     * Create the colours, records at 0.
     */
    BroodColours()
    {
        super();
    }

    /**
     * Keep the place of the last object of a record: the last trunk segment, egg, flutterer or explosion.
     * 
     * @param index The index of the record: {@link #TRUNK}, {@link #EGG}, {@link #FLUTTERER}, {@link #EXPLOSION}.
     * @param x The place, pixels.
     * @param y The place, pixels, y down.
     */
    void setPlace(int index, int x, int y)
    {
        places[index][0] = x;
        places[index][1] = y;
    }

    /**
     * Get the colours of the boss, the right ones: those of 0 hit points at most.
     * 
     * @param hitPoints The hit points.
     * @param colours The colours 0 to 15, written as 12-bit words: 0 to 7, the rest 0.
     */
    public void get(int hitPoints, int[] colours)
    {
        fill(getIndex(hitPoints), colours);
    }

    /**
     * Get the colours of the boss, those of the original: the index follows the hit points.
     * 
     * @param hitPoints The hit points.
     * @param colours The colours 0 to 15, written as 12-bit words: 0 to 7, the rest 0.
     */
    public void getWrong(int hitPoints, int[] colours)
    {
        fill(getWrongIndex(hitPoints), colours);
    }

    /**
     * Get the colours of the boss in an odd step of the earthquake of a hit.
     * 
     * @param colours The colours 0 to 15, written as 12-bit words: 0 to 7, the rest 0.
     */
    public void getFlash(int[] colours)
    {
        fill(FLASH, colours);
    }

    /**
     * Write the colours of an index.
     * 
     * @param index The index of the colours.
     * @param colours The colours 0 to 15, written as 12-bit words: 0 to 7, the rest 0.
     */
    private void fill(int index, int[] colours)
    {
        System.arraycopy(TABLE[index], 0, colours, 0, REGISTERS);
        Arrays.fill(colours, REGISTERS, colours.length, 0);
        final int slot = SLOTS[index];
        if (slot >= 0)
        {
            colours[slot] = places[index][0] & COLOUR;
            colours[slot + 1] = places[index][1] & COLOUR;
        }
    }
}
