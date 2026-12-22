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
package com.b3dgs.lionheart.menu;

import java.util.List;
import java.util.Locale;

import com.b3dgs.lionheart.core.Scale;

/**
 * The arithmetic of the values of the launcher menu: the choices as rings, the volumes as levels, the time of a stage
 * as the player reads it.
 */
public final class LauncherValues
{
    /** Levels of a volume, from 0 to this number. */
    public static final int VOLUME_LEVELS = 10;
    /** Seconds in a minute. */
    private static final long MINUTE = 60L;
    /** Hundredths of a second in a second. */
    private static final long HUNDREDTHS = 100L;

    /**
     * Create the helper, never used.
     */
    private LauncherValues()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Get the value after or before a value in a list, as a ring: the first follows the last.
     * 
     * @param <T> The type of the values.
     * @param values The values.
     * @param current The value now; a value that is not in the list counts as the first.
     * @param direction -1 or +1.
     * @return The value.
     */
    public static <T> T next(List<T> values, T current, int direction)
    {
        final int index = Math.max(0, values.indexOf(current));
        return values.get(Math.floorMod(index + direction, values.size()));
    }

    /**
     * Get the level of a volume.
     * 
     * @param volume The volume, from 0 to 1.
     * @return The level, from 0 to {@link #VOLUME_LEVELS}.
     */
    public static int getLevel(double volume)
    {
        return (int) Math.round(volume * VOLUME_LEVELS);
    }

    /**
     * Get a volume one level up or down.
     * 
     * @param volume The volume, from 0 to 1.
     * @param direction -1 or +1.
     * @return The volume of the level after or before, kept from 0 to 1.
     */
    public static double step(double volume, int direction)
    {
        final int level = Math.clamp((long) getLevel(volume) + direction, 0, VOLUME_LEVELS);
        return level / (double) VOLUME_LEVELS;
    }

    /**
     * Get a time as the player reads it.
     * 
     * @param steps The time, steps of the logic.
     * @return The minutes, the seconds on two digits and the hundredths of a second on two digits.
     */
    public static String formatTime(long steps)
    {
        final long hundredths = steps * HUNDREDTHS / Scale.RATE;
        final long seconds = hundredths / HUNDREDTHS;
        return String.format(Locale.ROOT,
                             "%d:%02d.%02d",
                             Long.valueOf(seconds / MINUTE),
                             Long.valueOf(seconds % MINUTE),
                             Long.valueOf(hundredths % HUNDREDTHS));
    }
}
