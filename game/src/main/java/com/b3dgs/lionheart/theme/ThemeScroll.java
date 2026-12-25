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
package com.b3dgs.lionheart.theme;

import java.util.Arrays;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;

/**
 * The horizontal place of a layer: a sum of parts of the camera, modulo a width, plus an origin
 * (docs/reference/formats/copper.md, "Layers, from top to bottom").
 * 
 * <pre>
 * "scroll": {"terms": [{"num": 1, "den": 4}], "wrap": 160, "origin": 8}
 * </pre>
 * 
 * @param numerators The numerator of each part of the camera.
 * @param denominators The denominator of each part, positive.
 * @param wrap The width the sum is taken modulo, 0 for none.
 * @param origin The pixels added after the modulo.
 */
public record ThemeScroll(int[] numerators, int[] denominators, int wrap, int origin)
{
    /**
     * Read the scroll of a layer.
     * 
     * @param scroll The member of the layer.
     * @return The scroll.
     * @throws com.b3dgs.lionengine.DefinitionException If the member is refused.
     */
    public static ThemeScroll read(JsonValue scroll)
    {
        final JsonObject object = ThemeJson.object(scroll);
        final JsonArray terms = ThemeJson.array(object, "terms");
        final int[] numerators = new int[terms.size()];
        final int[] denominators = new int[terms.size()];
        for (int i = 0; i < numerators.length; i++)
        {
            final JsonObject term = ThemeJson.object(terms.get(i));
            numerators[i] = ThemeJson.integer(term, "num");
            denominators[i] = ThemeJson.integer(term, "den");
            if (denominators[i] < 1)
            {
                throw ThemeJson.refuse(term, "The denominator must be positive");
            }
        }
        final int wrap = ThemeJson.integer(object, "wrap");
        if (wrap < 0)
        {
            throw ThemeJson.refuse(object, "The wrap must not be negative");
        }
        return new ThemeScroll(numerators, denominators, wrap, ThemeJson.integer(object, "origin"));
    }

    /**
     * Get the place for a camera: the sum of the parts of the camera, each rounded down, modulo the wrap, without the
     * origin.
     * 
     * @param camera The horizontal camera, in pixels.
     * @return The place, in pixels of the picture.
     */
    public int position(int camera)
    {
        int sum = 0;
        for (int i = 0; i < numerators.length; i++)
        {
            sum += Math.floorDiv(camera * numerators[i], denominators[i]);
        }
        return wrap > 0 ? Math.floorMod(sum, wrap) : sum;
    }

    /**
     * Get the part of the camera that the scroll follows.
     * 
     * @return The sum of its parts, 1 with the tiles.
     */
    double speed()
    {
        double sum = 0.0;
        for (int i = 0; i < numerators.length; i++)
        {
            sum += numerators[i] / (double) denominators[i];
        }
        return sum;
    }

    @Override
    public boolean equals(Object object)
    {
        return object instanceof ThemeScroll other && Arrays.deepEquals(components(), other.components());
    }

    @Override
    public int hashCode()
    {
        return Arrays.deepHashCode(components());
    }

    @Override
    public String toString()
    {
        return "ThemeScroll[numerators=" + Arrays.toString(numerators) + ", denominators="
               + Arrays.toString(denominators) + ", wrap=" + wrap + ", origin=" + origin + "]";
    }

    /**
     * Get the components, compared and hashed with the content of their arrays.
     * 
     * @return The components.
     */
    private Object[] components()
    {
        return new Object[]
        {
            numerators,
            denominators,
            Integer.valueOf(wrap),
            Integer.valueOf(origin)
        };
    }
}
