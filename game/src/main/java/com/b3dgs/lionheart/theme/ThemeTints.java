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

import java.util.HashMap;
import java.util.Map;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;

/**
 * The member {@code tints} of a theme file: the colour registers of the stage and their colour shift
 * (requirement W4, docs/remake/third-cave.md).
 * 
 * <pre>
 * "tints": {"palette": ["000", "eca"], "shift": {"eca": "d9e", "765": "657"}, "objects": {"eca": "dae"}}
 * </pre>
 * 
 * <p>
 * The palette gives the {@value ThemeColor#REGISTER_COUNT} registers ({@link ThemeColor#registers(int[])}). The shift
 * then replaces each colour it names by its new one in every register, the registers at half brightness too, so a
 * stage takes the tiles and the objects of another one in other colours, without a second picture. A colour it does
 * not name is kept. The objects are drawn with the registers of the tiles; the member {@code objects} names the
 * colours of the palette that they alone show in another colour. A key that is not a colour of the palette is refused.
 * The member {@code groups} tints whole groups ({@link ThemeGroups}).
 * </p>
 */
final class ThemeTints
{
    /** Member of the colours of the registers. */
    private static final String MEMBER_PALETTE = "palette";
    /** Member of the shift of every register. */
    private static final String MEMBER_SHIFT = "shift";
    /** Member of the colours of the objects alone. */
    private static final String MEMBER_OBJECTS = "objects";

    /**
     * Read the colour registers of the tiles.
     * 
     * @param tints The part of the theme, {@code null} for none: every register black.
     * @return The {@value ThemeColor#REGISTER_COUNT} registers, {@code 0xRRGGBB}.
     * @throws com.b3dgs.lionengine.DefinitionException If the part is refused.
     */
    static int[] palette(JsonValue tints)
    {
        if (tints == null)
        {
            return new int[ThemeColor.REGISTER_COUNT];
        }
        final JsonObject object = ThemeJson.object(tints);
        final int[] source = source(object);
        return shift(object, MEMBER_SHIFT, source, source);
    }

    /**
     * Read the colour registers of the objects: those of the tiles, but the colours of the member {@code objects}.
     * 
     * @param tints The part of the theme, {@code null} for none: every register black.
     * @return The {@value ThemeColor#REGISTER_COUNT} registers, {@code 0xRRGGBB}.
     * @throws com.b3dgs.lionengine.DefinitionException If the part is refused.
     */
    static int[] objects(JsonValue tints)
    {
        final int[] palette = palette(tints);
        if (tints == null)
        {
            return palette;
        }
        final JsonObject object = ThemeJson.object(tints);
        return shift(object, MEMBER_OBJECTS, source(object), palette);
    }

    /**
     * Read the colour registers before the shift.
     * 
     * @param tints The part of the theme.
     * @return The registers.
     */
    private static int[] source(JsonObject tints)
    {
        final JsonArray array = ThemeJson.array(tints, MEMBER_PALETTE);
        if (array.size() > ThemeColor.COLORS)
        {
            throw ThemeJson.refuse(array, "At most " + ThemeColor.COLORS + " colours are expected");
        }
        final int[] colors = new int[array.size()];
        for (int i = 0; i < colors.length; i++)
        {
            colors[i] = ThemeJson.color(array.get(i));
        }
        return ThemeColor.registers(colors);
    }

    /**
     * Apply a member that names new colours to registers.
     * 
     * @param tints The part of the theme.
     * @param member The name of the member, that the part may lack.
     * @param source The registers before any shift, whose colours are the keys of the member.
     * @param colors The colours of the registers that the member does not name.
     * @return The new registers.
     */
    private static int[] shift(JsonObject tints, String member, int[] source, int[] colors)
    {
        final int[] shifted = colors.clone();
        if (tints.has(member))
        {
            final Map<Integer, Integer> changes = changes(ThemeJson.object(tints.get(member)), source);
            for (int i = 0; i < shifted.length; i++)
            {
                shifted[i] = changes.getOrDefault(Integer.valueOf(source[i]), Integer.valueOf(shifted[i])).intValue();
            }
        }
        return shifted;
    }

    /**
     * Read the new colour of each colour a member names.
     * 
     * @param object The member.
     * @param source The registers before any shift.
     * @return The new colours, by colour.
     */
    private static Map<Integer, Integer> changes(JsonObject object, int[] source)
    {
        final Map<Integer, Integer> changes = new HashMap<>();
        for (int i = 0; i < object.size(); i++)
        {
            final JsonValue value = object.getValue(i);
            changes.put(Integer.valueOf(key(object.getKey(i), value, source)), Integer.valueOf(ThemeJson.color(value)));
        }
        return changes;
    }

    /**
     * Read the colour that a key names.
     * 
     * @param key The key, a colour.
     * @param value The value of the key, for the refusal.
     * @param source The registers before any shift.
     * @return The colour, {@code 0xRRGGBB}.
     */
    private static int key(String key, JsonValue value, int[] source)
    {
        for (final int color : source)
        {
            if (key.equals(ThemeColor.name(color)))
            {
                return color;
            }
        }
        throw ThemeJson.refuse(value, "Not a colour of the palette: " + key);
    }

    /**
     * No instance.
     */
    private ThemeTints()
    {
        throw new UnsupportedOperationException();
    }
}
