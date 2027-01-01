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
package com.b3dgs.lionheart.editor.scenery;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;

/**
 * The parts a theme can be given, as the original ones are: each works at once, then is changed. Their values are in
 * {@code parts.json}.
 */
final class SceneParts
{
    /** The horizon: it follows a quarter of the height of the camera. */
    static final String HORIZON = "horizon";
    /** The moon. */
    static final String LIGHT = "light";
    /** The water. */
    static final String WATER = "water";
    /** The lava. */
    static final String LAVA = "lava";
    /** Some leaves. */
    static final String AMBIENCE = "ambience";
    /** The values of the parts. */
    private static final String FILE = "parts.json";
    /** The percents of a whole. */
    private static final int WHOLE = 100;

    /**
     * No instance.
     */
    private SceneParts()
    {
        super();
    }

    /**
     * Create a part.
     * 
     * @param name Its name in the file.
     * @return The part, its own copy.
     */
    static Map<String, Object> create(String name)
    {
        try (InputStream input = SceneParts.class.getResourceAsStream(FILE))
        {
            final JsonObject parts = new JsonReader().read(input.readAllBytes(), FILE).asObject();
            return ThemeDraft.copy(parts.get(name).asObject());
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    /**
     * Create a layer of a picture, that stands on the horizon.
     * 
     * @param image The name of the picture.
     * @param width Its width.
     * @param height Its height.
     * @param order Its order.
     * @return The layer.
     */
    static Map<String, Object> createLayer(String image, int width, int height, int order)
    {
        final Map<String, Object> layer = create("layer");
        layer.put(ThemePath.NAME, image.substring(0, image.lastIndexOf('.')));
        layer.put(SceneItem.IMAGE, image);
        layer.put(ThemePath.ORDER, Integer.valueOf(order));
        put(layer, ThemePath.PLACE, ThemePath.LINES, Integer.valueOf(height));
        put(layer, ThemePath.SCROLL, ThemePath.WRAP, Integer.valueOf(width));
        return layer;
    }

    /**
     * Change a member of a member.
     * 
     * @param object The object.
     * @param name The member.
     * @param member The member of the member.
     * @param value The value.
     */
    @SuppressWarnings("unchecked")
    private static void put(Map<String, Object> object, String name, String member, Object value)
    {
        ((Map<String, Object>) object.get(name)).put(member, value);
    }

    /**
     * Create a band of a plain colour, under the horizon.
     * 
     * @param order Its order.
     * @return The layer.
     */
    static Map<String, Object> createPlain(int order)
    {
        final Map<String, Object> layer = create("plain");
        layer.put(ThemePath.ORDER, Integer.valueOf(order));
        return layer;
    }

    /**
     * Create a ground in perspective.
     * 
     * @param image The name of the picture.
     * @return The ground, with the speeds of the original.
     */
    static Map<String, Object> createGround(String image)
    {
        final Map<String, Object> ground = create("ground");
        ground.put(SceneItem.IMAGE, image);
        return ground;
    }

    /**
     * Create the part of the camera of a scroll.
     * 
     * @param percent The part, in percents.
     * @return The terms, none for a layer that does not move.
     */
    static List<Object> createTerms(int percent)
    {
        final List<Object> terms = new ArrayList<>();
        if (percent > 0)
        {
            final int divisor = gcd(percent, WHOLE);
            terms.add(Map.of("num", Integer.valueOf(percent / divisor), "den", Integer.valueOf(WHOLE / divisor)));
        }
        return terms;
    }

    /**
     * Get the greatest common divisor.
     * 
     * @param one The first number, above 0.
     * @param two The second number.
     * @return The divisor.
     */
    private static int gcd(int one, int two)
    {
        return two == 0 ? one : gcd(two, one % two);
    }
}
