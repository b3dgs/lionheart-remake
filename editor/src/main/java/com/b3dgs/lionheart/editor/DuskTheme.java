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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.RasterPalette;
import com.b3dgs.lionengine.graphics.ThemeGenerator;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * A theme of the game made by the theme generator of the engine (requirement T3, batch G14): the key colours of an
 * hour (the sky at its top and at its horizon, the light and the shade, a contrast) and the limits of the Amiga (4 bits
 * per component) give each colour of a base theme its new value, and the sky its bands. The base keeps its layers,
 * ground, water and lists of colour changes: only their colours change, each one free to be changed by hand after.
 * 
 * <p>
 * Each colour of the base is a source colour of the generator: the colour changes of the lists of the tiles and of the
 * second playfield take the value at their line, from the light at the top of the list to the shade at its last line;
 * the registers, the layers, the ground and the water take the value at the middle. The sky is a stop every
 * {@value #SKY_STEP} entries from the top colour to the horizon colour at the last entry of the sky of the base.
 * </p>
 */
public final class DuskTheme
{
    /** Top of the sky at dusk, {@code 0xRRGGBB}. */
    public static final int SKY_TOP = 0x221144;
    /** Horizon of the sky at dusk, {@code 0xRRGGBB}. */
    public static final int SKY_HORIZON = 0xEE7733;
    /** Light at dusk, warm. */
    public static final int LIGHT = 0xFFAA66;
    /** Shade at dusk, cold. */
    public static final int SHADE = 0x332255;
    /** Contrast of the dusk. */
    public static final double CONTRAST = 0.5;
    /** Bits per component: the limits of the Amiga, on by default (requirement T3). */
    public static final int DEPTH = 4;
    /** Entries between two stops of the sky. */
    public static final int SKY_STEP = 8;

    /** Most bytes of a theme file. */
    private static final int MAX_THEME = 1 << 20;
    /** Member of a colour. */
    private static final String MEMBER_COLOR = "color";
    /** Member of the colours. */
    private static final String MEMBER_COLORS = "colors";
    /** Key of the generated palette, a name only: the game reads none. */
    private static final ResourceKey PALETTE = new ResourceKey("dusk-palette.png");
    /** Members whose string is a colour. */
    private static final Set<String> COLOR = Set.of(DuskTheme.MEMBER_COLOR);
    /** Members whose strings are colours. */
    private static final Set<String> COLORS = Set.of(DuskTheme.MEMBER_COLORS, "palette", "surface");
    /** Members of a picture of the theme folder. */
    private static final String IMAGE = "image";
    /** Member of the sky. */
    private static final String SKY = "sky";
    /** Member of the lists of colour changes. */
    private static final String GRADATION = "gradation";
    /** Member of a line. */
    private static final String LINE = "line";
    /** Member of the stops. */
    private static final String STOPS = "stops";
    /** Hexadecimal digits of a colour of the Amiga. */
    private static final int AMIGA_DIGITS = 3;
    /** Bits of a component. */
    private static final int BYTE = 8;
    /** Mask of a component. */
    private static final int COMPONENT = 0xFF;
    /** Mask of a colour. */
    private static final int RGB = 0xFFFFFF;
    /** Opaque alpha. */
    private static final int OPAQUE = 0xFF000000;
    /** Value of one step of 4 bits in 8 bits. */
    private static final int NIBBLE = 17;
    /** Radix of the colours. */
    private static final int HEX = 16;
    /** Red shift. */
    private static final int RED = 16;
    /** Middle of a list. */
    private static final double MIDDLE = 0.5;

    /**
     * Generate the theme from its base.
     * 
     * @param resources The resources of the game.
     * @param base The base theme file.
     * @param prefix The prefix of the pictures of the new theme, which replaces the one of the base (the name of the
     *            base file and a hyphen).
     * @return The bytes of the theme file.
     */
    public static byte[] generate(Resources resources, ResourceKey base, String prefix)
    {
        final JsonObject root = new JsonReader().read(resources.readBytes(base, MAX_THEME), base.path()).asObject();
        final List<Integer> sources = new ArrayList<>();
        collect(root, false, sources);
        final int maxLine = maxLine(root.has(GRADATION) ? root.get(GRADATION) : null);
        final int skyLines = lastStop(root.get(SKY).asObject());
        final JsonObject generated = generateColors(sources, skyLines, maxLine);
        final Map<Integer, int[]> stops = new LinkedHashMap<>();
        final JsonArray colors = generated.get(GRADATION).asObject().get(MEMBER_COLORS).asArray();
        for (int i = 0; i < colors.size(); i++)
        {
            final JsonObject color = colors.get(i).asObject();
            final JsonArray two = color.get(STOPS).asArray();
            stops.put(Integer.valueOf(parse(color.get("source").asString())),
                      new int[]
                      {
                          parse(two.get(0).asObject().get(MEMBER_COLOR).asString()),
                          parse(two.get(1).asObject().get(MEMBER_COLOR).asString())
                      });
        }
        final JsonArray sky = generated.get(SKY).asObject().get(STOPS).asArray();
        final Mapping mapping = new Mapping(stops,
                                            maxLine,
                                            parse(sky.get(0).asObject().get(MEMBER_COLOR).asString()),
                                            parse(sky.get(1).asObject().get(MEMBER_COLOR).asString()),
                                            skyLines,
                                            base.path().substring(base.path().lastIndexOf('/') + 1)
                                                .replace(".json", "-"),
                                            prefix);
        final JsonWriter writer = new JsonWriter();
        mapping.write(writer, root, null, false, Double.NaN);
        return writer.toBytes();
    }

    /**
     * Run the generator of the engine on the source colours.
     * 
     * @param sources The source colours, {@code 0xRRGGBB}, all different.
     * @param skyLines The entries of the sky.
     * @param maxLine The last line of the lists of colour changes.
     * @return The theme file of the engine it gives.
     */
    private static JsonObject generateColors(List<Integer> sources, int skyLines, int maxLine)
    {
        final PixelBuffer pixels = new PixelBuffer(sources.size(), 2);
        for (int i = 0; i < sources.size(); i++)
        {
            pixels.setPixel(i, 0, OPAQUE | sources.get(i).intValue());
            pixels.setPixel(i, 1, OPAQUE | sources.get(i).intValue());
        }
        final ThemeGenerator generator = new ThemeGenerator(SKY_TOP, SKY_HORIZON, LIGHT, SHADE, CONTRAST, DEPTH);
        final byte[] bytes = generator.generate(PALETTE, RasterPalette.of(pixels), skyLines, Math.max(1, maxLine));
        return new JsonReader().read(bytes, PALETTE.path()).asObject();
    }

    /**
     * Collect the colours of a value, each once.
     * 
     * @param value The value.
     * @param color {@code true} if a string of the value is a colour.
     * @param sources The colours found, {@code 0xRRGGBB}.
     */
    private static void collect(JsonValue value, boolean color, List<Integer> sources)
    {
        switch (value.getKind())
        {
            case OBJECT ->
            {
                final JsonObject object = value.asObject();
                for (int i = 0; i < object.size(); i++)
                {
                    final String key = object.getKey(i);
                    if (!SKY.equals(key))
                    {
                        collect(object.getValue(i), COLOR.contains(key) || COLORS.contains(key), sources);
                    }
                }
            }
            case ARRAY ->
            {
                final JsonArray array = value.asArray();
                for (int i = 0; i < array.size(); i++)
                {
                    collect(array.get(i), color, sources);
                }
            }
            case STRING ->
            {
                if (color)
                {
                    final Integer rgb = Integer.valueOf(parse(value.asString()));
                    if (!sources.contains(rgb))
                    {
                        sources.add(rgb);
                    }
                }
            }
            default ->
            {
                // No colour.
            }
        }
    }

    /**
     * Get the last line of the lists of colour changes.
     * 
     * @param gradation The lists, {@code null} for none.
     * @return The last line, 0 for none.
     */
    private static int maxLine(JsonValue gradation)
    {
        int max = 0;
        if (gradation == null)
        {
            return max;
        }
        if (gradation.getKind() == JsonValue.Kind.OBJECT)
        {
            final JsonObject object = gradation.asObject();
            if (object.has(LINE))
            {
                max = object.get(LINE).asInt();
            }
            for (int i = 0; i < object.size(); i++)
            {
                max = Math.max(max, maxLine(object.getValue(i)));
            }
        }
        else if (gradation.getKind() == JsonValue.Kind.ARRAY)
        {
            final JsonArray array = gradation.asArray();
            for (int i = 0; i < array.size(); i++)
            {
                max = Math.max(max, maxLine(array.get(i)));
            }
        }
        return max;
    }

    /**
     * Get the entry of the last stop of a sky.
     * 
     * @param sky The sky.
     * @return The entry.
     */
    private static int lastStop(JsonObject sky)
    {
        final JsonArray stops = sky.get(STOPS).asArray();
        return Math.max(SKY_STEP, stops.get(stops.size() - 1).asObject().get(LINE).asInt());
    }

    /**
     * Parse a colour: three hexadecimal digits of the Amiga, six, or six after {@code #}.
     * 
     * @param text The text.
     * @return The colour, {@code 0xRRGGBB}.
     */
    static int parse(String text)
    {
        final String digits = text.startsWith("#") ? text.substring(1) : text;
        if (digits.length() == AMIGA_DIGITS)
        {
            int rgb = 0;
            for (int i = 0; i < AMIGA_DIGITS; i++)
            {
                rgb = rgb << BYTE | Character.digit(digits.charAt(i), HEX) * NIBBLE;
            }
            return rgb;
        }
        return Integer.parseInt(digits, HEX) & RGB;
    }

    /**
     * Write a colour in three hexadecimal digits of the Amiga.
     * 
     * @param rgb The colour, {@code 0xRRGGBB}, rounded to 4 bits.
     * @return The text.
     */
    static String amiga(int rgb)
    {
        final StringBuilder text = new StringBuilder();
        for (int shift = RED; shift >= 0; shift -= BYTE)
        {
            text.append(Character.forDigit(Math.round((rgb >> shift & COMPONENT) / (float) NIBBLE), HEX));
        }
        return text.toString();
    }

    /**
     * Mix two colours, rounded to 4 bits per component.
     * 
     * @param first The first colour.
     * @param second The second colour.
     * @param weight The weight of the second, in [0, 1].
     * @return The colour.
     */
    static int mix(int first, int second, double weight)
    {
        int rgb = 0;
        for (int shift = RED; shift >= 0; shift -= BYTE)
        {
            final double a = first >> shift & COMPONENT;
            final double b = second >> shift & COMPONENT;
            final long value = Math.round((a + (b - a) * weight) / NIBBLE) * NIBBLE;
            rgb |= (int) value << shift;
        }
        return rgb;
    }

    /**
     * Create the generator.
     */
    private DuskTheme()
    {
        throw new UnsupportedOperationException();
    }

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
    private record Mapping(Map<Integer, int[]> stops,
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
            return amiga(mix(two[0], two[1], weight));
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
                case ARRAY ->
                {
                    writer.beginArray();
                    final JsonArray array = value.asArray();
                    for (int i = 0; i < array.size(); i++)
                    {
                        write(writer, array.get(i), null, color, weight);
                    }
                    writer.endArray();
                }
                case STRING -> writeString(writer, value.asString(), key, color, weight);
                case LONG -> writer.value(value.asLong());
                case DOUBLE -> writer.value(value.asDouble());
                case BOOLEAN -> writer.value(value.asBoolean());
                default -> writer.nullValue();
            }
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
                if (SKY.equals(key))
                {
                    writeSky(writer, object.getValue(i).asObject());
                }
                else if (GRADATION.equals(key))
                {
                    write(writer, object.getValue(i), key, false, MIDDLE);
                }
                else
                {
                    double share = Double.isNaN(weight) ? MIDDLE : weight;
                    if (inGradation && object.has(LINE) && maxLine > 0)
                    {
                        share = object.get(LINE).asInt() / (double) maxLine;
                    }
                    write(writer, object.getValue(i), key, COLOR.contains(key) || COLORS.contains(key), share);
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
                writer.value(color(parse(text), Double.isNaN(weight) ? MIDDLE : weight));
            }
            else if (IMAGE.equals(key) && text.startsWith(basePrefix))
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
                if (STOPS.equals(key))
                {
                    writer.beginArray();
                    for (int line = 0; line <= skyLines; line += SKY_STEP)
                    {
                        final int rgb = mix(skyTop, skyHorizon, line / (double) skyLines);
                        writer.beginObject()
                              .name(LINE)
                              .value(line)
                              .name("first")
                              .value(amiga(rgb))
                              .name("second")
                              .value(amiga(rgb))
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
}
