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

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;

/**
 * A band of clouds: lines of a picture moved by their own counter (docs/reference/formats/copper.md, "Layers, from top
 * to bottom", "Clouds"). The counter, in 1/65536 pixel, grows by the speed at each step and loses the wrap when it
 * reaches it; the column of the picture shown at the column {@code c} of the view is
 * {@code (counter + origin + c) mod wrap}.
 * 
 * <pre>
 * {"lines": 13, "row": 115, "speed": 21845, "counter": 30, "wrap": 160, "origin": 8}
 * </pre>
 * 
 * @param lines The height of the band, in lines.
 * @param row The first row of the band in the picture.
 * @param speed The speed of the counter, in 1/65536 pixel per step.
 * @param counter The first value of the counter, in pixels.
 * @param wrap The width the counter is taken modulo, in pixels, positive.
 * @param origin The pixels added to the counter.
 */
public record ThemeBand(int lines, int row, int speed, int counter, int wrap, int origin)
{
    /**
     * Read a band.
     * 
     * @param band The band.
     * @return The band.
     * @throws com.b3dgs.lionengine.DefinitionException If the band is refused.
     */
    public static ThemeBand read(JsonValue band)
    {
        final JsonObject object = ThemeJson.object(band);
        final ThemeBand read = new ThemeBand(ThemeJson.integer(object, "lines"),
                                             ThemeJson.integer(object, "row"),
                                             ThemeJson.integer(object, "speed"),
                                             ThemeJson.integer(object, "counter"),
                                             ThemeJson.integer(object, "wrap"),
                                             ThemeJson.integer(object, "origin", 0));
        if (read.lines() < 1 || read.wrap() < 1 || read.row() < 0)
        {
            throw ThemeJson.refuse(band, "The lines and the wrap must be positive, the row not negative");
        }
        return read;
    }
}
