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
package com.b3dgs.lionheart.cinematic.effect;

import com.b3dgs.lionengine.render.CpuFilter;

/**
 * The CPU versions of the effects, by the name of the effect.
 */
final class CpuEffects
{
    /** Name of the rays. */
    static final String RAYS = "rays";
    /** Name of the rim. */
    static final String RIM = "rim";
    /** Name of the candle. */
    static final String CANDLE = "candle";
    /** Name of the fall. */
    static final String FALL = "fall";
    /** Name of the haze. */
    static final String HAZE = "haze";
    /** Name of the dust. */
    static final String DUST = "dust";
    /** Name of the wind. */
    static final String WIND = "wind";
    /** Name of the dust blown from the ground. */
    static final String BLOWN = "blown";
    /** Name of the breaths of wind. */
    static final String BREEZE = "breeze";

    /**
     * Create the CPU version of an effect, each parameter at its default value.
     * 
     * @param name The name of the effect.
     * @return The CPU version, a new one at each call: it keeps the values of the renderer it is made for.
     * @throws IllegalArgumentException If there is no such effect.
     */
    static CpuFilter create(String name)
    {
        return switch (name)
        {
            case RAYS -> new RaysCpu();
            case RIM -> new RimCpu();
            case CANDLE -> new CandleCpu();
            case FALL -> new FallCpu();
            case HAZE -> new HazeCpu();
            case DUST -> new DustCpu();
            case WIND, BLOWN, BREEZE -> AirEffects.create(name);
            default -> throw new IllegalArgumentException("No effect " + name);
        };
    }

    /**
     * No instance.
     */
    private CpuEffects()
    {
        throw new UnsupportedOperationException();
    }
}
