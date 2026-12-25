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
package com.b3dgs.lionheart.editor.theme;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;

/**
 * The entries of the sky of a base theme: from its top to its horizon, then the colours seen through the ground. In the
 * swamp the sky falls at once from the pink of the horizon to the blue of the water: this fall is where the ground
 * begins. A base without ground, or without such a fall, is a sky down to its last stop.
 * 
 * @param horizon The entry of the horizon.
 * @param ground The stops behind the ground, empty if none.
 */
record ThemeSkyLines(int horizon, List<Stop> ground)
{
    /** Member of the colour shown in turn with the first. */
    static final String SECOND = "second";

    /** Least change of colour between two stops, its three components added, that is the edge of the ground. */
    private static final int FALL = 100;

    /**
     * Read the sky of a base theme.
     * 
     * @param root The root of the base.
     * @return The entries of its sky.
     */
    static ThemeSkyLines read(JsonObject root)
    {
        final JsonArray stops = root.get(ThemeMaker.SKY).asObject().get(ThemeMaker.STOPS).asArray();
        final List<Stop> read = new ArrayList<>();
        int edge = 0;
        int most = FALL;
        for (int i = 0; i < stops.size(); i++)
        {
            final JsonObject stop = stops.get(i).asObject();
            final int first = ThemeColors.parse(stop.get("first").asString());
            final int second = stop.has(SECOND) ? ThemeColors.parse(stop.get(SECOND).asString()) : first;
            read.add(new Stop(stop.get(ThemeMaker.LINE).asInt(), first, second));
            if (i > 0 && root.has(ThemeMaker.GROUND) && distance(read.get(i - 1).first(), first) >= most)
            {
                edge = i;
                most = distance(read.get(i - 1).first(), first);
            }
        }
        if (edge == 0)
        {
            return new ThemeSkyLines(read.get(read.size() - 1).line(), List.of());
        }
        return new ThemeSkyLines(read.get(edge - 1).line(), List.copyOf(read.subList(edge, read.size())));
    }

    /**
     * Get the distance between two colours.
     * 
     * @param first The first colour, {@code 0xRRGGBB}.
     * @param second The second colour, {@code 0xRRGGBB}.
     * @return The changes of the three components, added.
     */
    private static int distance(int first, int second)
    {
        int distance = 0;
        for (int i = 0; i < ThemeColors.COMPONENTS; i++)
        {
            distance += Math.abs(ThemeColors.getComponent(first, i) - ThemeColors.getComponent(second, i));
        }
        return distance;
    }

    /**
     * Get the colours behind the ground.
     * 
     * @return The colours, {@code 0xRRGGBB}, each once.
     */
    List<Integer> getGroundColors()
    {
        final List<Integer> colors = new ArrayList<>();
        for (final Stop stop : ground)
        {
            for (final Integer color : List.of(Integer.valueOf(stop.first()), Integer.valueOf(stop.second())))
            {
                if (!colors.contains(color))
                {
                    colors.add(color);
                }
            }
        }
        return colors;
    }

    /**
     * A stop of the sky.
     * 
     * @param line The entry.
     * @param first The first colour, {@code 0xRRGGBB}.
     * @param second The colour shown in turn with the first.
     */
    record Stop(int line, int first, int second)
    {
    }
}
