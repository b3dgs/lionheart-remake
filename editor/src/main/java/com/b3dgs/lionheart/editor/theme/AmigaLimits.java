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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * The limits of the Amiga over a theme file (requirement T3): each colour is one of 4,096, 4 bits per component, and a
 * list of the gradation changes one colour register per line, as the copper of the original does.
 * 
 * <p>
 * The {@code mean} of a stop of the sky is no colour of the Amiga but what the eye sees of two shown in turn, and the
 * sky changes the colour 0 alone, once per line at most (its reader refuses two stops of one line): neither is
 * checked. The background and the foreground are two lists, each with its own change per line.
 * </p>
 * 
 * <p>
 * The colours that the game computes, the lines of a filled sky and the tints by group, are inside the limits when the
 * theme has {@code "colorDepth": 4}: without it, each of these members is in excess.
 * </p>
 */
public final class AmigaLimits
{
    /** Member of the lists of colour changes. */
    private static final String GRADATION = "gradation";
    /** Member of the depth of the colours that the game computes. */
    static final String DEPTH = "colorDepth";
    /** Member of the filling of the sky. */
    private static final String FILL = "fill";
    /** Member of the tints. */
    private static final String TINTS = "tints";
    /** Member of the tints by group. */
    private static final String GROUPS = "groups";
    /** Member of a line. */
    private static final String LINE = "line";
    /** Separator of the members of a place. */
    private static final char DOT = '.';

    /**
     * Check a theme.
     * 
     * @param theme The root of the theme file.
     * @return What is in excess, in the order of the file, empty if nothing is.
     */
    public static List<Excess> check(JsonObject theme)
    {
        final List<Excess> found = new ArrayList<>();
        checkObject(theme, "", Excess.NO_LINE, found);
        if (!theme.has(DEPTH) || theme.get(DEPTH).asInt() != ThemeColor.AMIGA_DEPTH)
        {
            if (hasComputed(theme, ThemeMaker.SKY, FILL) && theme.get(ThemeMaker.SKY).asObject().get(FILL).asBoolean())
            {
                found.add(createComputed(ThemeMaker.SKY + DOT + FILL));
            }
            if (hasComputed(theme, TINTS, GROUPS))
            {
                found.add(createComputed(TINTS + DOT + GROUPS));
            }
        }
        if (theme.has(GRADATION))
        {
            final JsonObject gradation = theme.get(GRADATION).asObject();
            for (int i = 0; i < gradation.size(); i++)
            {
                checkLines(gradation.getValue(i).asObject(), GRADATION + DOT + gradation.getKey(i), found);
            }
        }
        return found;
    }

    /**
     * Tell if a theme has a member whose colours are computed.
     * 
     * @param theme The theme.
     * @param part A part of it.
     * @param member The member of the part.
     * @return {@code true} if it is there.
     */
    private static boolean hasComputed(JsonObject theme, String part, String member)
    {
        return theme.has(part) && theme.get(part).asObject().has(member);
    }

    /**
     * Create the excess of a member whose colours are computed, in a theme without the depth of the Amiga.
     * 
     * @param place The member.
     * @return The excess.
     */
    private static Excess createComputed(String place)
    {
        return new Excess(place,
                          Excess.NO_LINE,
                          "computed",
                          "8 bits per component without \"" + DEPTH + "\": " + ThemeColor.AMIGA_DEPTH);
    }

    /**
     * Check that a list changes one register per line.
     * 
     * @param list The list, its changes by register.
     * @param place The place of the list.
     * @param found What is in excess.
     */
    private static void checkLines(JsonObject list, String place, List<Excess> found)
    {
        final Map<Integer, String> used = new HashMap<>();
        for (int i = 0; i < list.size(); i++)
        {
            final String register = list.getKey(i);
            final JsonArray changes = list.getValue(i).asArray();
            for (int j = 0; j < changes.size(); j++)
            {
                final JsonObject change = changes.get(j).asObject();
                final int line = change.get(LINE).asInt();
                final String first = used.putIfAbsent(Integer.valueOf(line), register);
                if (first != null)
                {
                    found.add(new Excess(place + DOT + register,
                                         line,
                                         change.get("color").asString(),
                                         "a second change on its line, after the colour " + first));
                }
            }
        }
    }

    /**
     * Check the colours of an object.
     * 
     * @param object The object.
     * @param place Its place.
     * @param line The line it is on, {@link Excess#NO_LINE} for none.
     * @param found What is in excess.
     */
    private static void checkObject(JsonObject object, String place, int line, List<Excess> found)
    {
        final int own = object.has(LINE) ? object.get(LINE).asInt() : line;
        for (int i = 0; i < object.size(); i++)
        {
            final String key = object.getKey(i);
            checkValue(object.getValue(i),
                       place.isEmpty() ? key : place + DOT + key,
                       own,
                       ThemeColors.COLOR.contains(key) || ThemeColors.COLORS.contains(key),
                       found);
        }
    }

    /**
     * Check the colours of a value.
     * 
     * @param value The value.
     * @param place Its place.
     * @param line The line it is on.
     * @param color {@code true} if a string of the value is a colour.
     * @param found What is in excess.
     */
    private static void checkValue(JsonValue value, String place, int line, boolean color, List<Excess> found)
    {
        if (value.getKind() == JsonValue.Kind.OBJECT)
        {
            checkObject(value.asObject(), place, line, found);
        }
        else if (value.getKind() == JsonValue.Kind.ARRAY)
        {
            final JsonArray array = value.asArray();
            for (int i = 0; i < array.size(); i++)
            {
                checkValue(array.get(i), place + '[' + i + ']', line, color, found);
            }
        }
        else if (color && value.getKind() == JsonValue.Kind.STRING
                 && !ThemeColors.isAmiga(ThemeColors.parse(value.asString())))
        {
            found.add(new Excess(place, line, value.asString(), "not one of the 4,096 colours of the Amiga"));
        }
    }

    /**
     * No instance.
     */
    private AmigaLimits()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * What is out of the limits.
     * 
     * @param place The place in the file, its members separated by dots.
     * @param line The line of the list, {@link #NO_LINE} for a colour of no line.
     * @param color The colour, as written.
     * @param reason Why it is out of the limits.
     */
    public record Excess(String place, int line, String color, String reason)
    {
        /** No line. */
        public static final int NO_LINE = Integer.MIN_VALUE;

        /**
         * Get the message shown to the user.
         * 
         * @return The place, the line, the colour and the reason.
         */
        public String getMessage()
        {
            final String at = line == NO_LINE ? "" : String.format(Locale.ROOT, ", line %d", Integer.valueOf(line));
            return place + at + ", colour " + color + ": " + reason;
        }
    }
}
