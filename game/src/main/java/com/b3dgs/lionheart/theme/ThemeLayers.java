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
import java.util.Comparator;
import java.util.List;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;

/**
 * The layers of the background of a theme (docs/reference/formats/copper.md, "Parallax of world 1 and 4" and
 * "Parallax of the ride"): the horizon, the camera the layers follow, and the layers by order of drawing.
 * 
 * <pre>
 * "layers": {"horizon": {"kind": "map", "divisor": 4, "offset": -14, "max": 128}, "list": [...]}
 * "layers": {"camera": {"counter": 3}, "list": [...]}
 * </pre>
 * 
 * @param horizon The horizon, {@code null} for none: the sky then follows the camera.
 * @param counter The pixels by step of the counter that replaces the horizontal camera of the layers (the ride), 0 for
 *            the camera.
 * @param list The layers, from the farthest.
 */
public record ThemeLayers(ThemeHorizon horizon, int counter, List<ThemeLayer> list)
{
    /** Member of the horizon. */
    private static final String MEMBER_HORIZON = "horizon";
    /** Member of the camera. */
    private static final String CAMERA = "camera";

    /**
     * Read the layers.
     * 
     * @param layers The part of the theme file.
     * @return The layers.
     * @throws com.b3dgs.lionengine.DefinitionException If the part is refused.
     */
    public static ThemeLayers read(JsonValue layers)
    {
        final JsonObject object = ThemeJson.object(layers);
        final ThemeHorizon horizon = object.has(MEMBER_HORIZON) ? ThemeHorizon.read(object.get(MEMBER_HORIZON)) : null;
        final int counter;
        if (object.has(CAMERA))
        {
            counter = ThemeJson.integer(ThemeJson.object(object.get(CAMERA)), "counter");
        }
        else
        {
            counter = 0;
        }
        final JsonArray array = ThemeJson.array(object, "list");
        final ThemeLayer[] list = new ThemeLayer[array.size()];
        for (int i = 0; i < list.length; i++)
        {
            list[i] = ThemeLayer.read(array.get(i));
        }
        Arrays.sort(list, Comparator.comparingInt(ThemeLayer::order));
        return new ThemeLayers(horizon, counter, List.of(list));
    }
}
