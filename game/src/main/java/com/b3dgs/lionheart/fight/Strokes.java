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
package com.b3dgs.lionheart.fight;

import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionheart.core.Scale;

/**
 * The tables of the strokes (docs/reference/specs/hero-fight.md, "Constants and tables"; their numbers, "Strokes"):
 * from the strokes file, the picture, the trail and the hitting indices of each index; here, the hit zones and the
 * strength by sword level.
 */
public final class Strokes
{
    /** Stroke up. */
    public static final int UP = 1;
    /** Spin: it turns him round at its end. */
    public static final int SPIN = 2;
    /** Forward stroke. */
    public static final int FORWARD = 3;
    /** Leg sweep, kneeling: neither the sword nor the difficulty counts. */
    public static final int SWEEP = 4;
    /** Jump stroke. */
    public static final int JUMP = 5;
    /** Downward stroke, falling: it bounces on an enemy. */
    public static final int DOWNWARD = 6;
    /** Stroke on a 60 degree slope. */
    public static final int SLIDE = 7;
    /** Stroke hanging on a climbing element or wobbling. */
    public static final int EDGE = 8;
    /** Stroke hanging on a rope. */
    public static final int ROPE = 9;
    /** Stroke on the mount. */
    public static final int MOUNT = 10;
    /** Stroke on the dragon. */
    public static final int DRAGON = 11;
    /** Lowest sword level (hero-fight.md, "Sword levels": 1). */
    public static final int SWORD_MIN = 1;
    /** Highest sword level (hero-fight.md, "Sword levels": 4). */
    public static final int SWORD_MAX = 4;
    /** No picture for an index out of the stroke. */
    public static final int NO_PICTURE = -1;

    /**
     * Hit zones, pixels from {@code heroX} and {@code heroY}, y downwards (hero-fight.md, "Hit zones"), by stroke
     * number - 1: x1, x2 looking left, x1, x2 looking right, y1, y2. The mount and the dragon look right only.
     */
    private static final int[][] ZONES =
    {
        {
            -11, 16, 16, 46, -72, -45
        },
        {
            -4, 46, -17, 36, -60, -35
        },
        {
            -14, 16, 16, 49, -38, -27
        },
        {
            -11, 16, 16, 46, -16, 0
        },
        {
            -11, 26, 6, 46, -70, -20
        },
        {
            11, 21, 11, 21, -10, 17
        },
        {
            -24, 16, 16, 56, -70, -20
        },
        {
            -11, 16, 16, 46, -13, 22
        },
        {
            -11, 26, 6, 46, -18, 32
        },
        {
            16, 46, 16, 46, -65, -35
        },
        {
            16, 46, 16, 46, -65, -35
        }
    };
    /** The hero looks to the left: the first two columns of the zone of a stroke. */
    public static final int FACING_LEFT = 0;
    /** The hero looks to the right: the last two columns of the zone of a stroke. */
    public static final int FACING_RIGHT = 2;
    /** Index of y1 in a zone. */
    private static final int TOP = 4;
    /** Distance from {@code heroX} to the middle of the hero, pixels (hero-fight.md, "Hit zones"). */
    private static final double MIDDLE = 16.0;

    /** The strokes, by number - 1. */
    private final StrokesFile.Stroke[] entries;
    /** The picture of each index, by number - 1 then index. */
    private final int[][] pictures;
    /** The trail of each index, by number - 1 then index. */
    private final boolean[][] trails;

    /**
     * Create the tables.
     * 
     * @param file The strokes file.
     */
    public Strokes(StrokesFile file)
    {
        super();

        final List<StrokesFile.Stroke> list = file.strokes();
        entries = list.toArray(new StrokesFile.Stroke[0]);
        pictures = new int[entries.length][];
        trails = new boolean[entries.length][];
        for (int i = 0; i < entries.length; i++)
        {
            final StrokesFile.Stroke stroke = entries[i];
            pictures[i] = new int[stroke.length()];
            trails[i] = new boolean[stroke.length()];
            int index = 1;
            for (final StrokesFile.Run run : stroke.runs())
            {
                final int end = index + run.steps();
                Arrays.fill(pictures[i], index, end, run.picture());
                Arrays.fill(trails[i], index, end, run.trail());
                index = end;
            }
        }
    }

    /**
     * Get a stroke.
     * 
     * @param number The number, 1 to {@link StrokesFile#COUNT}.
     * @return The stroke.
     */
    public StrokesFile.Stroke get(int number)
    {
        return entries[number - 1];
    }

    /**
     * Get the picture of an index.
     * 
     * @param number The number of the stroke.
     * @param index The index, from 1.
     * @return The picture, {@link #NO_PICTURE} out of the stroke.
     */
    public int getPicture(int number, int index)
    {
        final int[] table = pictures[number - 1];
        return index >= 1 && index < table.length ? table[index] : NO_PICTURE;
    }

    /**
     * Tell whether the trail of an index is drawn.
     * 
     * @param number The number of the stroke.
     * @param index The index, from 1.
     * @return {@code true} if drawn.
     */
    public boolean hasTrail(int number, int index)
    {
        final boolean[] table = trails[number - 1];
        return index >= 1 && index < table.length && table[index];
    }

    /**
     * Tell whether an index hits.
     * 
     * @param number The number of the stroke.
     * @param index The index, from 1.
     * @return {@code true} from the first to the last hitting index.
     */
    public boolean hits(int number, int index)
    {
        final StrokesFile.Stroke stroke = get(number);
        return index >= stroke.hitFrom() && index <= stroke.hitTo();
    }

    /**
     * Get the strength of a stroke (hero-fight.md, "Strength"): its strength times the sword, times the factor of the
     * difficulty, rounded down; the leg sweep keeps its strength.
     * 
     * @param number The number of the stroke.
     * @param sword The level of the sword, 1 to 4.
     * @param factor The factor of the difficulty: 1, 0.5 in Lionhard.
     * @return The hit points taken.
     */
    public int getStrength(int number, int sword, double factor)
    {
        final int strength = get(number).strength();
        if (number == SWEEP)
        {
            return strength;
        }
        return (int) Math.floor(strength * sword * factor);
    }

    /**
     * Get the left side of the hit zone of a stroke, from the middle of the hero, m.
     * 
     * @param number The number of the stroke.
     * @param facing {@link #FACING_LEFT} or {@link #FACING_RIGHT}.
     * @return The distance from the middle of the hero, m, positive to the right.
     */
    public static double getZoneLeft(int number, int facing)
    {
        return getZoneX(number, facing);
    }

    /**
     * Get the right side of the hit zone of a stroke, from the middle of the hero, m.
     * 
     * @param number The number of the stroke.
     * @param facing {@link #FACING_LEFT} or {@link #FACING_RIGHT}.
     * @return The distance from the middle of the hero, m, positive to the right.
     */
    public static double getZoneRight(int number, int facing)
    {
        return getZoneX(number, facing + 1);
    }

    /**
     * Get the top of the hit zone of a stroke, from {@code heroY}, m.
     * 
     * @param number The number of the stroke.
     * @return The height over {@code heroY}, m, y upwards.
     */
    public static double getZoneTop(int number)
    {
        return Scale.toMeters(-ZONES[number - 1][TOP]);
    }

    /**
     * Get the bottom of the hit zone of a stroke, from {@code heroY}, m.
     * 
     * @param number The number of the stroke.
     * @return The height over {@code heroY}, m, y upwards.
     */
    public static double getZoneBottom(int number)
    {
        return Scale.toMeters(-ZONES[number - 1][TOP + 1]);
    }

    /**
     * Get a side of the hit zone of a stroke, from the middle of the hero, m.
     * 
     * @param number The number of the stroke.
     * @param column The column of the zone.
     * @return The distance from the middle of the hero, m, positive to the right.
     */
    private static double getZoneX(int number, int column)
    {
        return Scale.toMeters(ZONES[number - 1][column] - MIDDLE);
    }
}
