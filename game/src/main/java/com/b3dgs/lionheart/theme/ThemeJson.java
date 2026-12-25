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
import java.util.Locale;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;

/**
 * The reading of the members of the parts of a theme file: each refusal names the file, its line and the member.
 */
final class ThemeJson
{
    /**
     * Get an object.
     * 
     * @param value The value.
     * @return The object.
     * @throws DefinitionException If the value is not an object.
     */
    static JsonObject object(JsonValue value)
    {
        if (value.getKind() != JsonValue.Kind.OBJECT)
        {
            throw refuse(value, "An object is expected");
        }
        return value.asObject();
    }

    /**
     * Get a required member.
     * 
     * @param object The object.
     * @param name The name of the member.
     * @return The member.
     * @throws DefinitionException If the member is missing.
     */
    static JsonValue member(JsonObject object, String name)
    {
        if (!object.has(name))
        {
            throw refuse(object, "Missing member " + name);
        }
        return object.get(name);
    }

    /**
     * Get a required whole number.
     * 
     * @param object The object.
     * @param name The name of the member.
     * @return The number.
     * @throws DefinitionException If the member is missing or not a whole number.
     */
    static int integer(JsonObject object, String name)
    {
        final JsonValue value = member(object, name);
        if (value.getKind() != JsonValue.Kind.LONG)
        {
            throw refuse(value, "A whole number is expected");
        }
        return value.asInt();
    }

    /**
     * Get an optional whole number.
     * 
     * @param object The object.
     * @param name The name of the member.
     * @param fallback The value when the member is missing.
     * @return The number.
     * @throws DefinitionException If the member is not a whole number.
     */
    static int integer(JsonObject object, String name, int fallback)
    {
        if (object.has(name))
        {
            return integer(object, name);
        }
        return fallback;
    }

    /**
     * Get a required whole number between two bounds.
     * 
     * @param object The object.
     * @param name The name of the member.
     * @param min The least value.
     * @param max The most value.
     * @return The number.
     * @throws DefinitionException If the member is missing, not a whole number or out of the bounds.
     */
    static int integer(JsonObject object, String name, int min, int max)
    {
        final int number = integer(object, name);
        if (number < min || number > max)
        {
            throw refuse(object.get(name), String.format(Locale.ROOT,
                                                         "A whole number from %d to %d is expected",
                                                         Integer.valueOf(min),
                                                         Integer.valueOf(max)));
        }
        return number;
    }

    /**
     * Get a required number between two bounds.
     * 
     * @param object The object.
     * @param name The name of the member.
     * @param min The least value.
     * @param max The most value.
     * @return The number.
     * @throws DefinitionException If the member is missing, not a number or out of the bounds.
     */
    static double number(JsonObject object, String name, double min, double max)
    {
        final JsonValue value = member(object, name);
        if (value.getKind() != JsonValue.Kind.LONG && value.getKind() != JsonValue.Kind.DOUBLE
            || value.asDouble() < min
            || value.asDouble() > max)
        {
            throw refuse(value, String.format(Locale.ROOT,
                                               "A number from %s to %s is expected",
                                               Double.valueOf(min),
                                               Double.valueOf(max)));
        }
        return value.asDouble();
    }

    /**
     * Get an optional number between two bounds.
     * 
     * @param object The object.
     * @param name The name of the member.
     * @param fallback The value when the member is missing.
     * @param min The least value.
     * @param max The most value.
     * @return The number.
     * @throws DefinitionException If the member is not a number or out of the bounds.
     */
    static double number(JsonObject object, String name, double fallback, double min, double max)
    {
        return object.has(name) ? number(object, name, min, max) : fallback;
    }

    /**
     * Refuse a member that an object does not have.
     * 
     * @param object The object.
     * @param names The names of its members.
     * @throws DefinitionException If the object has another member.
     */
    static void checkMembers(JsonObject object, String... names)
    {
        for (int i = 0; i < object.size(); i++)
        {
            if (!Arrays.asList(names).contains(object.getKey(i)))
            {
                throw refuse(object.getValue(i), "Unknown member " + object.getKey(i));
            }
        }
    }

    /**
     * Get a required text.
     * 
     * @param object The object.
     * @param name The name of the member.
     * @return The text.
     * @throws DefinitionException If the member is missing or not a text.
     */
    static String text(JsonObject object, String name)
    {
        final JsonValue value = member(object, name);
        if (value.getKind() != JsonValue.Kind.STRING)
        {
            throw refuse(value, "A text is expected");
        }
        return value.asString();
    }

    /**
     * Get an optional text.
     * 
     * @param object The object.
     * @param name The name of the member.
     * @return The text, {@code null} when the member is missing.
     * @throws DefinitionException If the member is not a text.
     */
    static String optionalText(JsonObject object, String name)
    {
        if (object.has(name))
        {
            return text(object, name);
        }
        return null;
    }

    /**
     * Get an optional flag.
     * 
     * @param object The object.
     * @param name The name of the member.
     * @return The flag, {@code false} when the member is missing.
     * @throws DefinitionException If the member is not a boolean.
     */
    static boolean flag(JsonObject object, String name)
    {
        if (!object.has(name))
        {
            return false;
        }
        final JsonValue value = object.get(name);
        if (value.getKind() != JsonValue.Kind.BOOLEAN)
        {
            throw refuse(value, "A boolean is expected");
        }
        return value.asBoolean();
    }

    /**
     * Get a required array.
     * 
     * @param object The object.
     * @param name The name of the member.
     * @return The array.
     * @throws DefinitionException If the member is missing or not an array.
     */
    static JsonArray array(JsonObject object, String name)
    {
        final JsonValue value = member(object, name);
        if (value.getKind() != JsonValue.Kind.ARRAY)
        {
            throw refuse(value, "An array is expected");
        }
        return value.asArray();
    }

    /**
     * Get a required colour.
     * 
     * @param object The object.
     * @param name The name of the member.
     * @return The colour, {@code 0xRRGGBB}.
     * @throws DefinitionException If the member is missing or not a colour.
     */
    static int color(JsonObject object, String name)
    {
        return color(member(object, name));
    }

    /**
     * Get a colour: three hexadecimal digits {@code RGB} of the Amiga, or six {@code RRGGBB}.
     * 
     * @param value The value.
     * @return The colour, {@code 0xRRGGBB}.
     * @throws DefinitionException If the value is not a colour.
     */
    static int color(JsonValue value)
    {
        if (value.getKind() != JsonValue.Kind.STRING)
        {
            throw refuse(value, "A colour is expected");
        }
        try
        {
            return ThemeColor.parse(value.asString());
        }
        catch (final IllegalArgumentException exception)
        {
            final DefinitionException refused = refuse(value, exception.getMessage());
            refused.initCause(exception);
            throw refused;
        }
    }

    /**
     * Get an optional list of colours.
     * 
     * @param object The object.
     * @param name The name of the member.
     * @return The colours, {@code 0xRRGGBB}, empty when the member is missing.
     * @throws DefinitionException If the member is not a list of colours.
     */
    static int[] colors(JsonObject object, String name)
    {
        if (!object.has(name))
        {
            return new int[0];
        }
        final JsonArray array = array(object, name);
        final int[] colors = new int[array.size()];
        for (int i = 0; i < colors.length; i++)
        {
            colors[i] = color(array.get(i));
        }
        return colors;
    }

    /**
     * Create the refusal of a value.
     * 
     * @param value The value refused.
     * @param message The reason.
     * @return The exception.
     */
    static DefinitionException refuse(JsonValue value, String message)
    {
        return new DefinitionException(message, value.getSource(), value.getLine(), value.getColumn(), value.getPath());
    }

    /**
     * No instance.
     */
    private ThemeJson()
    {
        throw new UnsupportedOperationException();
    }
}
