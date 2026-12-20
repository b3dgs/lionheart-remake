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

/**
 * Frames of the passes of a scene.
 */
final class Durations
{
    /**
     * No instance.
     */
    private Durations()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Get the index of the duration that holds a frame, the last one held after the end.
     * 
     * @param durations The frames of each, in order.
     * @param frame The frame, from 0 at the first.
     * @return The index, from 0.
     */
    static int indexOf(int[] durations, int frame)
    {
        int start = 0;
        for (int i = 0; i < durations.length; i++)
        {
            start += durations[i];
            if (frame < start)
            {
                return i;
            }
        }
        return durations.length - 1;
    }

    /**
     * Expand durations by runs: for each run, the number of passes then the frames of each.
     * 
     * @param runs The runs, by two.
     * @return The frames of each pass, in order.
     */
    static int[] expand(int[] runs)
    {
        int count = 0;
        for (int i = 0; i < runs.length; i += 2)
        {
            count += runs[i];
        }
        final int[] durations = new int[count];
        int index = 0;
        for (int i = 0; i < runs.length; i += 2)
        {
            for (int j = 0; j < runs[i]; j++)
            {
                durations[index] = runs[i + 1];
                index++;
            }
        }
        return durations;
    }

    /**
     * Get the sum of durations.
     * 
     * @param durations The frames of each pass.
     * @return The frames of all.
     */
    static int sum(int[] durations)
    {
        int sum = 0;
        for (final int duration : durations)
        {
            sum += duration;
        }
        return sum;
    }
}
