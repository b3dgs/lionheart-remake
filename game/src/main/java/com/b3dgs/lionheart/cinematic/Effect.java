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

import java.util.List;

import com.b3dgs.lionheart.cinematic.effect.EffectFilter;

/**
 * A dynamic effect of the remake, applied by a scene to what the shot draws before it: the pictures and the texts
 * after it are drawn over the result, unchanged. The place is on the screen of the part, in pixels from its top left,
 * y downwards, as the pictures.
 * 
 * @param filter The effect.
 * @param x The horizontal place of the effect.
 * @param y The vertical place of the effect.
 * @param strength The strength, from 0 (nothing) to 1.
 * @param values The values of the parameters of the effect ({@link EffectFilter#getExtras()}), in their order.
 */
public record Effect(EffectFilter filter, double x, double y, double strength, List<Double> values) implements Item
{
    /**
     * Check the effect.
     * 
     * @param filter The effect.
     * @param x The horizontal place of the effect.
     * @param y The vertical place of the effect.
     * @param strength The strength, from 0 (nothing) to 1.
     * @param values The values of the parameters of the effect, in their order.
     * @throws IllegalArgumentException If the values are not those of the parameters of the effect.
     */
    public Effect
    {
        if (values.size() != filter.getExtras().size())
        {
            throw new IllegalArgumentException(filter + ": " + values.size() + " values");
        }
        values = List.copyOf(values);
    }

    /**
     * Get the value of a parameter of the effect.
     * 
     * @param name The name of the parameter.
     * @return The value.
     * @throws IllegalArgumentException If the effect has no such parameter.
     */
    public double value(String name)
    {
        for (int i = 0; i < values.size(); i++)
        {
            if (filter.getExtras().get(i).name().equals(name))
            {
                return values.get(i).doubleValue();
            }
        }
        throw new IllegalArgumentException(filter + ": no parameter " + name);
    }
}
