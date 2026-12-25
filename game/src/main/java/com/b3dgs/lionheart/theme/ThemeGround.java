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
 * <p>
 * The member {@code speeds} may take the place of {@code periods}: the list is then computed from three numbers
 * ({@link ThemeSpeeds}).
 * </p>
 * 
 * @param image The name of the picture in the theme folder.
 * @param colors The colours of the indexes 1 and up of the picture, {@code 0xRRGGBB}, {@code null} if not given.
 * @param written The lines before the first line where the ground writes its colours in the registers, -1 if it does
 *            not ({@link ThemeLayer}).
 * @param place The vertical place: the first line and the number of lines of the original.
 * @param scroll The scroll {@code d} of the camera; its origin is added to each line.
 * @param divisor The divisor of the product of a period and the scroll.
 * @param periods The period of each line, from the farthest.
 * @param keys The colours of the indexes 1 and up in the picture file, {@code 0xRRGGBB}, {@code null} for
 *            {@code colors}: given when the picture has other colours than the ground, as {@link ThemeLayer#keys()}.
 */
public record ThemeGround(String image,
                          int[] colors,
                          int written,
                          ThemePlace place,
                          ThemeScroll scroll,
                          int divisor,
                          int[] periods,
                          int[] keys)
{
    /** Name of the member of the colours. */
    private static final String MEMBER_COLORS = "colors";
    /** Name of the member of the colours of the indexes in the picture file. */
    private static final String MEMBER_KEYS = "keys";
    /** Name of the member of the periods. */
    private static final String MEMBER_PERIODS = "periods";
    /** Name of the member of the three numbers that give the periods. */
    private static final String MEMBER_SPEEDS = "speeds";

    /** Member of the divisor. */
    private static final String MEMBER_DIVISOR = "divisor";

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
        final int divisor = ThemeJson.integer(object, MEMBER_DIVISOR);
        if (divisor < 1)
        {
            throw ThemeJson.refuse(object.get(MEMBER_DIVISOR), "The divisor must be positive");
        }
        if (object.has(MEMBER_KEYS) && !object.has(MEMBER_COLORS))
        {
            throw ThemeJson.refuse(object.get(MEMBER_KEYS), "The keys need the colours");
        }
        final ThemePlace place = ThemePlace.read(ThemeJson.member(object, "place"));
        final ThemeScroll scroll = ThemeScroll.read(ThemeJson.member(object, "scroll"));
        return new ThemeGround(ThemeJson.text(object, "image"),
                               object.has(MEMBER_COLORS) ? ThemeJson.colors(object, MEMBER_COLORS) : null,
                               ThemeJson.integer(object, "written", -1),
                               place,
                               scroll,
                               divisor,
                               readPeriods(object, place.lines(), divisor / scroll.speed()),
                               object.has(MEMBER_KEYS) ? ThemeJson.colors(object, MEMBER_KEYS) : null);
    }

    /**
     * Read the period of each line, listed or computed from the speeds.
     * 
     * @param ground The part of the theme file.
     * @param lines The lines of the ground.
     * @param unit The period of a line that follows the whole camera.
     * @return The periods.
     */
    private static int[] readPeriods(JsonObject ground, int lines, double unit)
    {
        if (ground.has(MEMBER_SPEEDS))
        {
            final JsonValue speeds = ground.get(MEMBER_SPEEDS);
            if (ground.has(MEMBER_PERIODS))
            {
                throw ThemeJson.refuse(speeds, "The periods are listed or computed from the speeds, not both");
            }
            if (lines < 2 || !Double.isFinite(unit) || unit <= 0.0)
            {
                throw ThemeJson.refuse(speeds, "The speeds need a scroll to the right and a place of two lines");
            }
            return ThemeSpeeds.read(speeds).periods(lines, unit);
        }
        final JsonArray array = ThemeJson.array(ground, MEMBER_PERIODS);
        if (array.size() < 2)
        {
            throw ThemeJson.refuse(array, "At least two periods are expected");
        }
        final int[] periods = new int[array.size()];
        for (int i = 0; i < periods.length; i++)
        {
            periods[i] = array.get(i).asInt();
        }
        return periods;
    }

    /**
     * Get the colours by which a pixel of the picture finds its index: {@code keys}, else {@code colors}.
     * 
     * @return The colours of the indexes 1 and up in the picture file, {@code null} if the ground has no colours.
     */
    @Override
    public int[] keys()
    {
        return keys == null ? colors : keys;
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

    /**
     * Tell if the ground has the place and the movement of another one: with the same picture, only their colours
     * differ.
     * 
     * @param other The other ground.
     * @return {@code true} if they are drawn at the same place at every step.
     */
    public boolean isPlacedAs(ThemeGround other)
    {
        return divisor == other.divisor
               && place.equals(other.place)
               && scroll.equals(other.scroll)
               && Arrays.equals(periods, other.periods);
    }

    @Override
    public boolean equals(Object object)
    {
        return object instanceof ThemeGround other && Arrays.deepEquals(components(), other.components());
    }

    @Override
    public int hashCode()
    {
        return Arrays.deepHashCode(components());
    }

    @Override
    public String toString()
    {
        return "ThemeGround[image=" + image + ", colors=" + Arrays.toString(colors) + ", written=" + written
               + ", place=" + place + ", scroll=" + scroll + ", divisor=" + divisor + ", periods="
               + Arrays.toString(periods) + ", keys=" + Arrays.toString(keys) + "]";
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
            colors,
            Integer.valueOf(written),
            place,
            scroll,
            Integer.valueOf(divisor),
            periods,
            keys
        };
    }
}
