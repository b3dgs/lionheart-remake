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

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;

/**
 * The 2.5D ground: marsh or lava, each line moved by its own part of the camera (docs/reference/formats/copper.md,
 * "Marsh and lava"). With {@code d} the scroll of the camera, the line {@code n} shows the picture from the column
 * {@code periods[n] x d / divisor + origin}.
 * 
 * <pre>
 * "ground": {"image": "1-1-marsh.png", "colors": ["98c", "76d", "55d"], "written": 0,
 *            "place": {"anchor": "horizon", "offset": 64, "lines": 96},
 *            "scroll": {"terms": [{"num": 1, "den": 2}], "wrap": 128, "origin": 7},
 *            "divisor": 256, "periods": [161, 165, 169]}
 * </pre>
 * 
 * @param image The name of the picture in the theme folder.
 * @param colors The colours of the indexes 1 and up of the picture, {@code 0xRRGGBB}, {@code null} if not given.
 * @param written The lines before the first line where the ground writes its colours in the registers, -1 if it does
 *            not ({@link ThemeLayer}).
 * @param place The vertical place: the first line and the number of lines of the original.
 * @param scroll The scroll {@code d} of the camera; its origin is added to each line.
 * @param divisor The divisor of the product of a period and the scroll.
 * @param periods The period of each line, from the farthest.
 */
public record ThemeGround(String image,
                          int[] colors,
                          int written,
                          ThemePlace place,
                          ThemeScroll scroll,
                          int divisor,
                          int[] periods)
{
    /** Member of the divisor. */
    private static final String DIVISOR = "divisor";

    /**
     * Read the ground.
     * 
     * @param ground The part of the theme file.
     * @return The ground.
     * @throws com.b3dgs.lionengine.DefinitionException If the part is refused.
     */
    public static ThemeGround read(JsonValue ground)
    {
        final JsonObject object = ThemeJson.object(ground);
        final JsonArray array = ThemeJson.array(object, "periods");
        if (array.size() < 2)
        {
            throw ThemeJson.refuse(array, "At least two periods are expected");
        }
        final int[] periods = new int[array.size()];
        for (int i = 0; i < periods.length; i++)
        {
            periods[i] = array.get(i).asInt();
        }
        final int divisor = ThemeJson.integer(object, DIVISOR);
        if (divisor < 1)
        {
            throw ThemeJson.refuse(object.get(DIVISOR), "The divisor must be positive");
        }
        return new ThemeGround(ThemeJson.text(object, "image"),
                               ThemeJson.colors(object, "colors"),
                               ThemeJson.integer(object, "written", -1),
                               ThemePlace.read(ThemeJson.member(object, "place")),
                               ThemeScroll.read(ThemeJson.member(object, "scroll")),
                               divisor,
                               periods);
    }

    /**
     * Get the period of a line, continued below the last line with the progression of the last two (requirement V1,
     * "What 240 lines ask for").
     * 
     * @param line The line from the farthest, from 0.
     * @return The period.
     */
    public int period(int line)
    {
        final int last = periods.length - 1;
        if (line <= last)
        {
            return periods[Math.max(0, line)];
        }
        return periods[last] + (line - last) * (periods[last] - periods[last - 1]);
    }
}
