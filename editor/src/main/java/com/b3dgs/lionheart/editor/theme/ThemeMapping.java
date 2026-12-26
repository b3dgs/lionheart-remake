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

import java.util.HashSet;
import java.util.Set;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.theme.ThemeAmbience;
import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * Writes a base theme again with the generated colours: the lists, the registers, the pictures and the sky; every
 * other value is copied.
 * 
 * @param tones The colours.
 * @param maxLine The last line of the list written, 0 out of a list.
 * @param sky The lines of the sky of the base.
 * @param basePrefix The prefix of the pictures of the base.
 * @param prefix The prefix of the pictures of the new theme.
 */
record ThemeMapping(ThemeTones tones, int maxLine, ThemeSkyLines sky, String basePrefix, String prefix)
{
    /**
     * Factor of the offsets of the light source, the entries of the sky its colours are taken from under its own: the
     * generated sky goes evenly to its horizon, where the one of the swamp does most of its way in its lower half.
     */
    private static final int LIGHT_DEPTH = 2;
    /** Column of the sun in the picture of the original. */
    private static final int SUN_X = 200;
    /** Line of the sun in the picture of the original. */
    private static final int SUN_LINE = 10;
    /**
     * Entries of the sky of the colours of the sun, from its edge to its middle: as far down as its last line can go
     * without the colours behind the ground, when the camera is at the bottom of a map.
     */
    private static final int[] SUN_OFFSETS =
    {
        36, 50, 64
    };
    /** Member of a layer: its playfield. */
    private static final String PLAYFIELD = "playfield";
    /** Member of a layer or of the ground: the colours of the indexes in its picture. */
    private static final String KEYS = "keys";
    /** Member of a colour of the light source: the colour in its picture. */
    private static final String SOURCE = "source";
    /** Member of a colour of the light source: the entries under its own. */
    private static final String OFFSET = "offset";

    /**
     * Write a value of the base with its colours changed.
     * 
     * @param writer The writer.
     * @param value The value.
     * @param key The member of the value, {@code null} for an element.
     * @param color {@code true} if a string of the value is a colour.
     * @param weight The share of the list of the value, {@link Double#NaN} outside a list.
     */
    void write(JsonWriter writer, JsonValue value, String key, boolean color, double weight)
    {
        switch (value.getKind())
        {
            case OBJECT -> writeObject(writer, value.asObject(), weight);
            case ARRAY -> writeArray(writer, value.asArray(), color, weight);
            case STRING -> writeString(writer, value.asString(), key, color, weight);
            default -> writer.value(value);
        }
    }

    /**
     * Write an array of the base.
     * 
     * @param writer The writer.
     * @param array The array.
     * @param color {@code true} if a string of the array is a colour.
     * @param weight The share of the list of the array, {@link Double#NaN} outside a list.
     */
    private void writeArray(JsonWriter writer, JsonArray array, boolean color, double weight)
    {
        writer.beginArray();
        for (int i = 0; i < array.size(); i++)
        {
            write(writer, array.get(i), null, color, weight);
        }
        writer.endArray();
    }

    /**
     * Write an object of the base. A layer whose pixels are found by its colours is given those of the base as its
     * keys: its picture is not changed, and its colours can be changed by hand.
     * 
     * @param writer The writer.
     * @param object The object.
     * @param weight The share of the list of the object, {@link Double#NaN} outside a list.
     */
    private void writeObject(JsonWriter writer, JsonObject object, double weight)
    {
        writer.beginObject();
        for (int i = 0; i < object.size(); i++)
        {
            final String key = object.getKey(i);
            if (!isReplaced(object, key))
            {
                writer.name(key);
                writeMember(writer, object, i, weight);
            }
        }
        if (object.has(PLAYFIELD) && object.has(ThemeMaker.COLORS) && !object.has(KEYS))
        {
            writer.name(KEYS).value(object.get(ThemeMaker.COLORS));
        }
        if (object.has(ThemeMaker.SKY))
        {
            writeAdded(writer, getPalette(object));
        }
        writer.endObject();
    }

    /**
     * Write the value of a member of an object of the base.
     * 
     * @param writer The writer, after the name of the member.
     * @param object The object.
     * @param index The index of the member.
     * @param weight The share of the list of the object, {@link Double#NaN} outside a list.
     */
    private void writeMember(JsonWriter writer, JsonObject object, int index, double weight)
    {
        final String key = object.getKey(index);
        final JsonValue value = object.getValue(index);
        switch (key)
        {
            case ThemeMaker.SKY -> writeSky(writer, value.asObject());
            case ThemeMaker.LIGHT -> writeLight(writer, value);
            case ThemeMaker.GROUND -> writeGround(writer, value.asObject());
            case ThemeMaker.GRADATION -> writeLists(writer, value.asObject());
            default ->
            {
                final boolean color = ThemeColors.COLOR.contains(key) || ThemeColors.COLORS.contains(key);
                write(writer, value, key, color, getShare(object, weight));
            }
        }
    }

    /**
     * Tell if a member of the root of the base is replaced by one of the choices.
     * 
     * @param object The object of the member.
     * @param key The member.
     * @return {@code true} if it is not taken from the base.
     */
    private static boolean isReplaced(JsonObject object, String key)
    {
        return object.has(ThemeMaker.SKY)
               && (AmigaLimits.DEPTH.equals(key)
                   || ThemeChoices.AMBIENCE_NAME.equals(key));
    }

    /**
     * Write the members of the root that the choices add: the depth of the colours computed by the game inside the
     * limits of the Amiga, and the ambience.
     * 
     * @param writer The writer.
     * @param palette The palette of the base, by register, {@code 0xRRGGBB}.
     */
    private void writeAdded(JsonWriter writer, int[] palette)
    {
        if (tones.choices().limits())
        {
            writer.name(AmigaLimits.DEPTH).value(ThemeColor.AMIGA_DEPTH);
        }
        final ThemeAmbience ambience = ThemeAmbiences.of(tones.choices().ambience(), palette);
        if (ambience != null)
        {
            writer.name(ThemeChoices.AMBIENCE_NAME);
            ThemeAmbiences.write(writer, ambience);
        }
    }

    /**
     * Get the palette of the base.
     * 
     * @param theme The root of the base.
     * @return The colours by register, {@code 0xRRGGBB}.
     */
    private static int[] getPalette(JsonObject theme)
    {
        final JsonArray colors = theme.get("tints").asObject().get("palette").asArray();
        final int[] palette = new int[colors.size()];
        for (int i = 0; i < palette.length; i++)
        {
            palette[i] = ThemeColors.parse(colors.get(i).asString());
        }
        return palette;
    }

    /**
     * Write the lists of colour changes: each one goes from the light to the shade, at its own last line.
     * 
     * @param writer The writer.
     * @param lists The lists of the base.
     */
    private void writeLists(JsonWriter writer, JsonObject lists)
    {
        writer.beginObject();
        for (int i = 0; i < lists.size(); i++)
        {
            writer.name(lists.getKey(i));
            new ThemeMapping(tones, ThemeMaker.lastLine(lists.getValue(i)), sky, basePrefix, prefix)
                .writeObject(writer, lists.getValue(i).asObject(), ThemeMaker.MIDDLE);
        }
        writer.endObject();
    }

    /**
     * Get the share of the colours of an object between the light and the shade.
     * 
     * @param object The object.
     * @param weight The share of the list of the object, {@link Double#NaN} outside a list.
     * @return The share of its line in a list, else the one given.
     */
    private double getShare(JsonObject object, double weight)
    {
        if (!Double.isNaN(weight) && object.has(ThemeMaker.LINE) && maxLine > 0)
        {
            return object.get(ThemeMaker.LINE).asInt() / (double) maxLine;
        }
        return weight;
    }

    /**
     * Write a string of the base.
     * 
     * @param writer The writer.
     * @param text The string.
     * @param key The member of the string, {@code null} for an element.
     * @param color {@code true} if the string is a colour.
     * @param weight The share of the list.
     */
    private void writeString(JsonWriter writer, String text, String key, boolean color, double weight)
    {
        if (color)
        {
            writer.value(ThemeColors.format(tones.color(ThemeColors.parse(text),
                                                        Double.isNaN(weight) ? ThemeMaker.MIDDLE : weight)));
        }
        else if (ThemeMaker.IMAGE.equals(key) && text.startsWith(basePrefix))
        {
            writer.value(prefix + text.substring(basePrefix.length()));
        }
        else
        {
            writer.value(text);
        }
    }

    /**
     * Write the ground: its colours, each one its own so that its drawing is seen, and those of the base as its keys,
     * its picture being the one of the base.
     * 
     * @param writer The writer.
     * @param ground The ground of the base.
     */
    private void writeGround(JsonWriter writer, JsonObject ground)
    {
        writer.beginObject();
        for (int i = 0; i < ground.size(); i++)
        {
            final String key = ground.getKey(i);
            writer.name(key);
            if (ThemeMaker.COLORS.equals(key))
            {
                writeGroundColors(writer, ground.getValue(i).asArray());
            }
            else
            {
                write(writer, ground.getValue(i), key, false, Double.NaN);
            }
        }
        if (ground.has(ThemeMaker.COLORS) && !ground.has(KEYS))
        {
            writer.name(KEYS).value(ground.get(ThemeMaker.COLORS));
        }
        writer.endObject();
    }

    /**
     * Write the colours of the ground, no two the same.
     * 
     * @param writer The writer.
     * @param colors The colours of the ground of the base.
     */
    private void writeGroundColors(JsonWriter writer, JsonArray colors)
    {
        final Set<Integer> taken = new HashSet<>();
        writer.beginArray();
        for (int i = 0; i < colors.size(); i++)
        {
            final int source = ThemeColors.parse(colors.get(i).asString());
            final int rgb = tones.free(tones.color(source, ThemeMaker.MIDDLE), taken);
            taken.add(Integer.valueOf(rgb));
            writer.value(ThemeColors.format(rgb));
        }
        writer.endArray();
    }

    /**
     * Write the light source, its colours taken from the sky: the sun of a day, else the one of the base.
     * 
     * @param writer The writer.
     * @param light The light source of the base.
     */
    private void writeLight(JsonWriter writer, JsonValue light)
    {
        if (tones.choices().hour().hasSun())
        {
            writeSun(writer);
            return;
        }
        final JsonObject object = light.asObject();
        writer.beginObject();
        for (int i = 0; i < object.size(); i++)
        {
            writer.name(object.getKey(i));
            if (ThemeMaker.COLORS.equals(object.getKey(i)))
            {
                final JsonArray colors = object.getValue(i).asArray();
                writer.beginArray();
                for (int j = 0; j < colors.size(); j++)
                {
                    final JsonObject color = colors.get(j).asObject();
                    writer.beginObject()
                          .name(SOURCE)
                          .value(color.get(SOURCE))
                          .name(OFFSET)
                          .value((long) color.get(OFFSET).asInt() * LIGHT_DEPTH)
                          .endObject();
                }
                writer.endArray();
            }
            else
            {
                writer.value(object.getValue(i));
            }
        }
        writer.endObject();
    }

    /**
     * Write the sun.
     * 
     * @param writer The writer.
     */
    private static void writeSun(JsonWriter writer)
    {
        writer.beginObject()
              .name(ThemeMaker.IMAGE)
              .value(SunPicture.IMAGE)
              .name("x")
              .value(SUN_X)
              .name(ThemeMaker.LINE)
              .value(SUN_LINE)
              .name(ThemeMaker.COLORS)
              .beginArray();
        final int[] sources = SunPicture.getSources();
        for (int i = 0; i < sources.length; i++)
        {
            writer.beginObject()
                  .name(SOURCE)
                  .value(ThemeColors.format(sources[i]))
                  .name(OFFSET)
                  .value(SUN_OFFSETS[i])
                  .endObject();
        }
        writer.endArray().endObject();
    }

    /**
     * Write the sky: the members of the base, its stops generated, a stop where the colour changes.
     * 
     * @param writer The writer.
     * @param base The sky of the base.
     */
    private void writeSky(JsonWriter writer, JsonObject base)
    {
        writer.beginObject();
        for (int i = 0; i < base.size(); i++)
        {
            writer.name(base.getKey(i));
            if (ThemeMaker.STOPS.equals(base.getKey(i)))
            {
                writeStops(writer);
            }
            else
            {
                writer.value(base.getValue(i));
            }
        }
        writer.endObject();
    }

    /**
     * Write the stops of the sky: those of the air where the colour changes, then those of the ground.
     * 
     * @param writer The writer.
     */
    private void writeStops(JsonWriter writer)
    {
        writer.beginArray();
        int[] last = new int[0];
        for (int line = 0; line <= sky.horizon(); line++)
        {
            final int[] two = tones.sky(line / (double) Math.max(1, sky.horizon()));
            if (last.length == 0 || two[0] != last[0] || two[1] != last[1])
            {
                writeStop(writer, line, two[0], two[1]);
                last = two;
            }
        }
        for (final ThemeSkyLines.Stop stop : sky.ground())
        {
            writeStop(writer,
                      stop.line(),
                      tones.color(stop.first(), ThemeMaker.MIDDLE),
                      tones.color(stop.second(), ThemeMaker.MIDDLE));
        }
        writer.endArray();
    }

    /**
     * Write a stop of the sky.
     * 
     * @param writer The writer.
     * @param line The entry.
     * @param first The first colour, {@code 0xRRGGBB}.
     * @param second The colour shown in turn with the first.
     */
    private static void writeStop(JsonWriter writer, int line, int first, int second)
    {
        int mean = 0;
        for (int i = 0; i < ThemeColors.COMPONENTS; i++)
        {
            final int sum = ThemeColors.getComponent(first, i) + ThemeColors.getComponent(second, i);
            mean = mean << ThemeColors.BYTE | (sum + 1) / 2;
        }
        writer.beginObject()
              .name(ThemeMaker.LINE)
              .value(line)
              .name("first")
              .value(ThemeColors.format(first))
              .name(ThemeSkyLines.SECOND)
              .value(ThemeColors.format(second))
              .name("mean")
              .value(ThemeColors.formatLong(mean))
              .endObject();
    }
}
