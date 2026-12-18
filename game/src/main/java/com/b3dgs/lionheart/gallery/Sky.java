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
package com.b3dgs.lionheart.gallery;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;

/**
 * The sky of a theme, as bands of colour: {@code {"lines": 208, "stops": [{"line": 0, "mean": "003300"}, ...]}}, each
 * stop colouring the lines up to the next. The colour of a band is the mean colour of the stop, which the converter
 * wrote from the two colours of the original.
 */
final class Sky
{
    /** Number of lines of the original sky when the file does not say. */
    private static final int DEFAULT_LINES = 208;
    /** Member of the number of lines. */
    private static final String MEMBER_LINES = "lines";
    /** Member of the stops. */
    private static final String STOPS = "stops";
    /** Member of the mean colour of a stop. */
    private static final String MEAN = "mean";
    /** Number of digits of the short colours. */
    private static final int SHORT = 3;
    /** Radix of the digits. */
    private static final int HEX = 16;
    /** Opaque. */
    private static final int OPAQUE = 0xFF000000;

    /** The first line of each band. */
    private final int[] lines;
    /** The colour of each band. */
    private final int[] colors;
    /** The number of lines of the whole sky. */
    private final int total;

    /**
     * Read the sky of a theme.
     * 
     * @param sky The {@code sky} member of the theme, may be {@code null}.
     */
    Sky(JsonValue sky)
    {
        super();

        int count = 0;
        int[] first = new int[0];
        int[] colour = new int[0];
        int height = DEFAULT_LINES;
        if (sky != null && sky.getKind() == JsonValue.Kind.OBJECT)
        {
            final JsonObject object = sky.asObject();
            if (object.has(MEMBER_LINES))
            {
                height = Math.max(1, object.get(MEMBER_LINES).asInt());
            }
            if (object.has(STOPS))
            {
                final JsonArray stops = object.get(STOPS).asArray();
                first = new int[stops.size()];
                colour = new int[stops.size()];
                for (int i = 0; i < stops.size(); i++)
                {
                    final JsonObject stop = stops.get(i).asObject();
                    first[count] = stop.get("line").asInt();
                    colour[count] = color(stop.has(MEAN) ? stop.get(MEAN).asString() : "000000");
                    count++;
                }
            }
        }
        lines = first;
        colors = colour;
        total = height;
    }

    /**
     * Read a colour of hexadecimal digits.
     * 
     * @param hex Three or six digits.
     * @return The opaque colour.
     */
    private static int color(String hex)
    {
        String full = hex;
        if (hex.length() == SHORT)
        {
            final StringBuilder doubled = new StringBuilder();
            for (final char digit : hex.toCharArray())
            {
                doubled.append(digit).append(digit);
            }
            full = doubled.toString();
        }
        final int rgb = Integer.parseInt(full, HEX);
        return OPAQUE | rgb;
    }

    /**
     * Get the number of bands.
     * 
     * @return The count, 0 for a theme without sky.
     */
    int getBands()
    {
        return lines.length;
    }

    /**
     * Get the colour of a band.
     * 
     * @param band The index of the band.
     * @return The opaque colour.
     */
    int getColor(int band)
    {
        return colors[band];
    }

    /**
     * Draw the sky over a frame.
     * 
     * @param canvas The canvas.
     */
    void render(Canvas canvas)
    {
        final int width = canvas.size().width();
        final int height = canvas.size().height();
        for (int i = 0; i < lines.length; i++)
        {
            final int end = i + 1 < lines.length ? lines[i + 1] : total;
            final double top = (double) lines[i] * height / total;
            final double bottom = i + 1 < lines.length ? (double) end * height / total : height;
            canvas.fill(0, Math.floor(top), width, Math.ceil(bottom) - Math.floor(top), colors[i], Canvas.LAYER_SKY);
        }
    }
}
