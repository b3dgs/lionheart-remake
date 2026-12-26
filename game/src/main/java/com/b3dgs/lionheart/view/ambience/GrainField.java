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

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionheart.core.Scale;

/**
 * The grains of a depth, snow, embers or dust: each one goes straight, carried by the wind.
 */
final class GrainField extends DriftField
{
    /** The depth. */
    private final Depth look;
    /** The source of the grains. */
    private final RandomSource random;
    /** {@code true} for a grain shown. */
    private final boolean[] shown;

    /**
     * Create the grains of a depth.
     * 
     * @param setup What the ambience is drawn from.
     * @param density The grains by square meter.
     * @param look The depth.
     * @param random The source of the grains.
     */
    GrainField(AmbienceSetup setup, double density, Depth look, RandomSource random)
    {
        super(setup, density, 1.0, random);

        this.look = look;
        this.random = random;
        shown = new boolean[getCount()];
    }

    @Override
    protected void enter(Air air, int index)
    {
        shown[index] = random.nextDouble() < air.getStrength();
    }

    @Override
    protected void move(Air air, int index)
    {
        move(index, air.getWind() * look.wind(), -Scale.toPixels(look.speed()) * Scale.STEP_SECONDS);
    }

    /**
     * Tell if a grain is seen.
     * 
     * @param air The air.
     * @param index The index of the grain.
     * @return {@code false} for one that waits, or that the water stopped.
     */
    boolean isShown(Air air, int index)
    {
        return shown[index] && !(look.stopped() && getY(index) > air.getSurface());
    }

    /**
     * Get the depth.
     * 
     * @return How its grains look.
     */
    Depth getLook()
    {
        return look;
    }

    /**
     * How the grains of a depth look.
     * 
     * @param pixels The side of a grain, pixels.
     * @param speed The speed on y, meters per second, y upwards.
     * @param wind The part of the wind that carries it.
     * @param opacity Its opacity.
     * @param stopped {@code true} for a grain that ends on the surface of the water.
     */
    record Depth(int pixels, double speed, double wind, double opacity, boolean stopped)
    {
        // Values only
    }
}
