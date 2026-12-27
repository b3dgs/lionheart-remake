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
 * A strength that comes and goes by itself, as the breath of a wind or a shower: from a random value to another one,
 * smoothly, in a random time. It never repeats and never jumps.
 */
final class Swell
{
    /** The source of the values. */
    private final RandomSource random;
    /** The shortest time between two values, seconds. */
    private final double shortest;
    /** The longest time between two values, seconds. */
    private final double longest;
    /** The value left. */
    private double from;
    /** The value approached. */
    private double to;
    /** The steps since the value left. */
    private int step;
    /** The steps between the two values. */
    private int steps;

    /**
     * Create the strength.
     * 
     * @param random The source of the values.
     * @param shortest The shortest time between two values, seconds.
     * @param longest The longest time between two values, seconds.
     */
    Swell(RandomSource random, double shortest, double longest)
    {
        super();

        this.random = random;
        this.shortest = shortest;
        this.longest = longest;
        to = random.nextDouble();
        next();
    }

    /**
     * Go on from the value reached to another one.
     */
    private void next()
    {
        from = to;
        to = random.nextDouble();
        step = 0;
        steps = Math.max(1, (int) Scale.toSteps(random.nextDouble(shortest, longest)));
    }

    /**
     * Go one step further.
     */
    void step()
    {
        step++;
        if (step >= steps)
        {
            next();
        }
    }

    /**
     * Get the strength.
     * 
     * @return The strength, from 0 to 1.
     */
    double get()
    {
        return Values.lerp(from, to, Easing.SMOOTHSTEP.apply((double) step / steps));
    }
}
