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
 * The CPU versions of the effects of the moving air, for {@link CpuEffects}: the wind of the wings, the dust it raises
 * and the breaths of wind of a flight.
 */
final class AirEffects
{
    /**
     * Create the CPU version of an effect of the air, each parameter at its default value.
     * 
     * @param name The name of the effect.
     * @return The CPU version, a new one at each call.
     * @throws IllegalArgumentException If there is no such effect of the air.
     */
    static CpuFilter create(String name)
    {
        return switch (name)
        {
            case CpuEffects.WIND -> new WindCpu();
            case CpuEffects.BLOWN -> new BlownCpu();
            case CpuEffects.BREEZE -> new BreezeCpu();
            default -> throw new IllegalArgumentException("No effect of the air " + name);
        };
    }

    /**
     * No instance.
     */
    private AirEffects()
    {
        throw new UnsupportedOperationException();
    }
}
