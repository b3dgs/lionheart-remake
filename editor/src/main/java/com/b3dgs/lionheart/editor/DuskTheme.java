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
    static final Set<String> COLOR = Set.of(DuskTheme.MEMBER_COLOR);
    /** Members whose strings are colours. */
    static final Set<String> COLORS = Set.of(DuskTheme.MEMBER_COLORS, "palette", "surface");
    /** Members of a picture of the theme folder. */
    static final String IMAGE = "image";
    /** Member of the sky. */
    static final String SKY = "sky";
    /** Member of the lists of colour changes. */
    static final String GRADATION = "gradation";
    /** Member of a line. */
    static final String LINE = "line";
    /** Member of the stops. */
    static final String STOPS = "stops";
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
    static final double MIDDLE = 0.5;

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
        final DuskMapping mapping = new DuskMapping(stops,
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
            case OBJECT -> collectObject(value.asObject(), sources);
            case ARRAY -> collectArray(value.asArray(), color, sources);
            case STRING -> collectString(value.asString(), color, sources);
            default ->
            {
                // No colour.
            }
        }
    }

    /**
     * Collect the colours of an object, but its sky.
     * 
     * @param object The object.
     * @param sources The colours found, {@code 0xRRGGBB}.
     */
    private static void collectObject(JsonObject object, List<Integer> sources)
    {
        for (int i = 0; i < object.size(); i++)
        {
            final String key = object.getKey(i);
            if (!SKY.equals(key))
            {
                collect(object.getValue(i), COLOR.contains(key) || COLORS.contains(key), sources);
            }
        }
    }

    /**
     * Collect the colours of an array.
     * 
     * @param array The array.
     * @param color {@code true} if a string of the array is a colour.
     * @param sources The colours found, {@code 0xRRGGBB}.
     */
    private static void collectArray(JsonArray array, boolean color, List<Integer> sources)
    {
        for (int i = 0; i < array.size(); i++)
        {
            collect(array.get(i), color, sources);
        }
    }

    /**
     * Collect the colour of a string, once.
     * 
     * @param text The string.
     * @param color {@code true} if the string is a colour.
     * @param sources The colours found, {@code 0xRRGGBB}.
     */
    private static void collectString(String text, boolean color, List<Integer> sources)
    {
        if (color)
        {
            final Integer rgb = Integer.valueOf(parse(text));
            if (!sources.contains(rgb))
            {
                sources.add(rgb);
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
            text.append(Character.forDigit((int) Math.round((rgb >> shift & COMPONENT) / (double) NIBBLE), HEX));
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
}
