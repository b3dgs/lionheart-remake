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
package com.b3dgs.lionheart.editor;

import java.util.Locale;
import java.util.Map;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.JsonWriter;

/**
 * The colours of the generator applied to the base.
 * 
 * @param stops The two generated colours of each source, top and bottom.
 * @param maxLine The last line of the lists.
 * @param skyTop The top of the sky.
 * @param skyHorizon The horizon of the sky.
 * @param skyLines The entries of the sky.
 * @param basePrefix The prefix of the pictures of the base.
 * @param prefix The prefix of the pictures of the new theme.
 */
record DuskMapping(Map<Integer, int[]> stops,
                   int maxLine,
                   int skyTop,
                   int skyHorizon,
                   int skyLines,
                   String basePrefix,
                   String prefix)
{
    /**
     * Get the generated colour of a source at a share of the list.
     * 
     * @param source The source, {@code 0xRRGGBB}.
     * @param weight The share, 0 at the top.
     * @return The colour in three digits.
     */
    String color(int source, double weight)
    {
        final int[] two = stops.get(Integer.valueOf(source));
        return DuskTheme.amiga(DuskTheme.mix(two[0], two[1], weight));
    }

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
            case LONG -> writer.value(value.asLong());
            case DOUBLE -> writer.value(value.asDouble());
            case BOOLEAN -> writer.value(value.asBoolean());
            default -> writer.nullValue();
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
     * Write an object of the base.
     * 
     * @param writer The writer.
     * @param object The object.
     * @param weight The share of the list of the object, {@link Double#NaN} outside a list.
     */
    private void writeObject(JsonWriter writer, JsonObject object, double weight)
    {
        writer.beginObject();
        final boolean inGradation = !Double.isNaN(weight);
        for (int i = 0; i < object.size(); i++)
        {
            final String key = object.getKey(i);
            writer.name(key);
            if (DuskTheme.SKY.equals(key))
            {
                writeSky(writer, object.getValue(i).asObject());
            }
            else if (DuskTheme.GRADATION.equals(key))
            {
                write(writer, object.getValue(i), key, false, DuskTheme.MIDDLE);
            }
            else
            {
                double share = Double.isNaN(weight) ? DuskTheme.MIDDLE : weight;
                if (inGradation && object.has(DuskTheme.LINE) && maxLine > 0)
                {
                    share = object.get(DuskTheme.LINE).asInt() / (double) maxLine;
                }
                final boolean color = DuskTheme.COLOR.contains(key) || DuskTheme.COLORS.contains(key);
                write(writer, object.getValue(i), key, color, share);
            }
        }
        writer.endObject();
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
            writer.value(color(DuskTheme.parse(text), Double.isNaN(weight) ? DuskTheme.MIDDLE : weight));
        }
        else if (DuskTheme.IMAGE.equals(key) && text.startsWith(basePrefix))
        {
            writer.value(prefix + text.substring(basePrefix.length()));
        }
        else
        {
            writer.value(text);
        }
    }

    /**
     * Write the sky: the members of the base, its stops generated.
     * 
     * @param writer The writer.
     * @param sky The sky of the base.
     */
    private void writeSky(JsonWriter writer, JsonObject sky)
    {
        writer.beginObject();
        for (int i = 0; i < sky.size(); i++)
        {
            final String key = sky.getKey(i);
            writer.name(key);
            if (DuskTheme.STOPS.equals(key))
            {
                writer.beginArray();
                for (int line = 0; line <= skyLines; line += DuskTheme.SKY_STEP)
                {
                    final int rgb = DuskTheme.mix(skyTop, skyHorizon, line / (double) skyLines);
                    writer.beginObject()
                          .name(DuskTheme.LINE)
                          .value(line)
                          .name("first")
                          .value(DuskTheme.amiga(rgb))
                          .name("second")
                          .value(DuskTheme.amiga(rgb))
                          .name("mean")
                          .value(String.format(Locale.ROOT, "%06x", Integer.valueOf(rgb)))
                          .endObject();
                }
                writer.endArray();
            }
            else
            {
                write(writer, sky.getValue(i), key, false, Double.NaN);
            }
        }
        writer.endObject();
    }
}
