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
 * The light source: the moon of the original, a picture behind the playfields whose colours are those of the sky
 * shifted down (docs/reference/formats/copper.md, "Moon"). The colour of the index {@code k} of the picture on the
 * line {@code line + j} is the first colour of the sky entry {@code 160 - bergePos + offset[k] + j}.
 * 
 * <pre>
 * "light": {"image": "panel/moon.png", "x": 200, "line": 18,
 *           "colors": [{"source": "888", "offset": 39}, {"source": "bbb", "offset": 32},
 *                      {"source": "eee", "offset": 22}]}
 * </pre>
 * 
 * @param image The key of the picture in the resources.
 * @param x The column of its left side in the picture of the original.
 * @param line The line of its top in the picture of the original (18).
 * @param sources The colours of the picture, {@code 0xRRGGBB}, replaced by those of the sky.
 * @param offsets The entry of the sky of each colour, from {@code 160 - bergePos}, at the top of the picture.
 */
public record ThemeLight(String image, int x, int line, int[] sources, int[] offsets)
{
    /**
     * Read the light.
     * 
     * @param light The part of the theme file.
     * @return The light.
     * @throws com.b3dgs.lionengine.DefinitionException If the part is refused.
     */
    public static ThemeLight read(JsonValue light)
    {
        final JsonObject object = ThemeJson.object(light);
        final JsonArray colors = ThemeJson.array(object, "colors");
        final int[] sources = new int[colors.size()];
        final int[] offsets = new int[colors.size()];
        for (int i = 0; i < sources.length; i++)
        {
            final JsonObject color = ThemeJson.object(colors.get(i));
            sources[i] = ThemeJson.color(color, "source");
            offsets[i] = ThemeJson.integer(color, "offset");
        }
        return new ThemeLight(ThemeJson.text(object, "image"),
                              ThemeJson.integer(object, "x"),
                              ThemeJson.integer(object, "line"),
                              sources,
                              offsets);
    }

    @Override
    public boolean equals(Object object)
    {
        return object instanceof ThemeLight other && Arrays.deepEquals(components(), other.components());
    }

    @Override
    public int hashCode()
    {
        return Arrays.deepHashCode(components());
    }

    @Override
    public String toString()
    {
        return "ThemeLight[image=" + image + ", x=" + x + ", line=" + line + ", sources=" + Arrays.toString(sources)
               + ", offsets=" + Arrays.toString(offsets) + "]";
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
            image,
            Integer.valueOf(x),
            Integer.valueOf(line),
            sources,
            offsets
        };
    }
}
