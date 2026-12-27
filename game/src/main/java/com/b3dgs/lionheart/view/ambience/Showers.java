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

import com.b3dgs.lionengine.Easing;
import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.Values;
import com.b3dgs.lionheart.core.Scale;

/**
 * The weather of a rain: dry times and showers, each of a random length. A shower comes and goes progressively, and in
 * it the rain is stronger and weaker, from a drizzle to a downpour. Some showers are storms, with lightnings.
 */
final class Showers
{
    /** Strength of the weakest rain of a shower that has come. */
    static final double DRIZZLE = 0.12;
    /** Shortest dry time, seconds. */
    static final double SHORTEST_DRY = 12.0;
    /** Longest dry time, seconds. */
    static final double LONGEST_DRY = 40.0;
    /** Shortest shower, seconds. */
    static final double SHORTEST_SHOWER = 30.0;
    /** Longest shower, seconds. */
    static final double LONGEST_SHOWER = 80.0;
    /** Shortest time before the first shower, seconds. */
    private static final double SHORTEST_START = 1.0;
    /** Longest time before the first shower, seconds. */
    private static final double LONGEST_START = 12.0;
    /** Shortest time in which a shower comes or goes, seconds. */
    private static final double SHORTEST_FADE = 5.0;
    /** Longest time in which a shower comes or goes, seconds. */
    private static final double LONGEST_FADE = 10.0;
    /** Shortest time between two strengths of a shower, seconds. */
    private static final double SHORTEST_CHANGE = 5.0;
    /** Longest time between two strengths of a shower, seconds. */
    private static final double LONGEST_CHANGE = 14.0;
    /** Part of the showers that are storms. */
    private static final double STORMS = 0.4;

    /** The source of the weather. */
    private final RandomSource random;
    /** The strength inside a shower. */
    private final Swell swell;
    /** {@code true} in a shower. */
    private boolean raining;
    /** {@code true} if the shower is a storm. */
    private boolean storm;
    /** The steps since the shower or the dry time started. */
    private long age;
    /** The steps of the shower or of the dry time. */
    private long length;
    /** The steps in which the shower comes. */
    private double coming;
    /** The steps in which the shower goes. */
    private double going;

    /**
     * Create the weather, dry.
     * 
     * @param random The source of the weather, only for it: the same weather whatever is drawn.
     */
    Showers(RandomSource random)
    {
        super();

        this.random = random;
        swell = new Swell(random, SHORTEST_CHANGE, LONGEST_CHANGE);
        length = next(SHORTEST_START, LONGEST_START);
    }

    /**
     * Choose a time.
     * 
     * @param shortest The shortest one, seconds.
     * @param longest The longest one, seconds.
     * @return The time, steps.
     */
    private long next(double shortest, double longest)
    {
        return Scale.toSteps(random.nextDouble(shortest, longest));
    }

    /**
     * Go one step further.
     */
    void step()
    {
        swell.step();
        age++;
        if (age >= length)
        {
            age = 0L;
            raining = !raining;
            if (raining)
            {
                length = next(SHORTEST_SHOWER, LONGEST_SHOWER);
                coming = (double) next(SHORTEST_FADE, LONGEST_FADE);
                going = (double) next(SHORTEST_FADE, LONGEST_FADE);
                storm = random.nextDouble() < STORMS;
            }
            else
            {
                length = next(SHORTEST_DRY, LONGEST_DRY);
                storm = false;
            }
        }
    }

    /**
     * Get the strength of the rain.
     * 
     * @return The strength, 0 in a dry time, 1 for the strongest downpour.
     */
    double getStrength()
    {
        if (!raining)
        {
            return 0.0;
        }
        final double here = Math.clamp(Math.min(age / coming, (length - age) / going), 0.0, 1.0);
        return Easing.SMOOTHSTEP.apply(here) * Values.lerp(DRIZZLE, 1.0, swell.get());
    }

    /**
     * Tell if the shower is a storm.
     * 
     * @return {@code true} if lightnings may fall.
     */
    boolean isStorm()
    {
        return storm;
    }
}
