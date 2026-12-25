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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionengine.editor.ThemeGenerator;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.RasterPalette;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * A theme of the game made by the theme generator of the engine from a few choices (requirement T3): the key colours of
 * an hour (the sky at its top and at its horizon, the light and the shade), a contrast, a warmth and the limits of the
 * Amiga give each colour of a base theme its new value, and the sky its lines. The base keeps its layers, ground, water
 * and lists of colour changes: only their colours change, each one free to be changed by hand after.
 * 
 * <p>
 * Each colour of the base is a source colour of the generator: the colour changes of the lists of the tiles and of the
 * second playfield take the value at their line, from the light at the top of the list to the shade at its last line;
 * the registers, the layers, the ground and the water take the value at the middle. The sky goes evenly from its top to
 * its horizon, where the sky of the base ends or falls to the colours seen behind its ground, recoloured as the rest
 * ({@link ThemeSkyLines}).
 * </p>
 * 
 * <p>
 * The game finds the index of a pixel of a picture by its colour ({@code keys} of a layer, else {@code colors}). A
 * layer is given the colours of the base as {@code keys}, its picture being a copy; the format has no {@code keys} for
 * the ground, so the palette of its picture takes the new colours, each one its own.
 * </p>
 */
public final class ThemeMaker
{
    /** Member of the sky. */
    static final String SKY = "sky";
    /** Member of the lists of colour changes. */
    static final String GRADATION = "gradation";
    /** Member of the layers. */
    static final String LAYERS = "layers";
    /** Member of the ground. */
    static final String GROUND = "ground";
    /** Member of the light source. */
    static final String LIGHT = "light";
    /** Member of a picture of the theme folder. */
    static final String IMAGE = "image";
    /** Member of the colours of a picture. */
    static final String COLORS = "colors";
    /** Member of a line. */
    static final String LINE = "line";
    /** Member of a colour. */
    static final String COLOR = "color";
    /** Member of the stops. */
    static final String STOPS = "stops";
    /** Middle of a list. */
    static final double MIDDLE = 0.5;
    /** Extension of a theme file. */
    static final String JSON = ".json";

    /** Bits per component inside the limits of the Amiga. */
    private static final int AMIGA_DEPTH = 4;
    /** Bits per component out of the limits. */
    private static final int FULL_DEPTH = 8;
    /** Most bytes of a file read. */
    private static final int MAX_FILE = 1 << 20;
    /** Key of the generated palette, a name only: the game reads none. */
    private static final ResourceKey PALETTE = new ResourceKey("theme-palette.png");
    /** Opaque alpha. */
    private static final int OPAQUE = 0xFF000000;

    /**
     * Make a theme from its choices.
     * 
     * @param resources The resources of the game.
     * @param key The theme file made: its pictures are beside it, their names start with its name.
     * @param choices The choices.
     * @return The files made, by key, the theme file first.
     * @throws IllegalArgumentException If the theme is out of the limits of the Amiga that the choices keep, each line
     *             and colour in excess named.
     */
    public static Map<ResourceKey, byte[]> make(Resources resources, ResourceKey key, ThemeChoices choices)
    {
        final ResourceKey base = choices.base();
        final JsonObject root = DataFiles.read(resources, base).asObject();
        final ThemeSkyLines sky = ThemeSkyLines.read(root);
        final ThemeTones tones = createTones(root, sky, choices);
        final ThemeMapping mapping = new ThemeMapping(tones, 0, sky, prefix(base), prefix(key));
        final JsonWriter writer = new JsonWriter();
        mapping.write(writer, root, null, false, Double.NaN);
        final byte[] theme = writer.toBytes();
        final JsonObject made = new JsonReader().read(theme, key.path()).asObject();
        if (choices.limits())
        {
            checkLimits(made);
        }
        final Map<ResourceKey, byte[]> files = new LinkedHashMap<>();
        files.put(key, theme);
        addPictures(resources, root, base, key, files);
        if (root.has(GROUND) && root.get(GROUND).asObject().has(COLORS))
        {
            final JsonObject ground = made.get(GROUND).asObject();
            files.computeIfPresent(new ResourceKey(folder(key) + ground.get(IMAGE).asString()),
                                   (picture, png) -> recolor(png, root.get(GROUND).asObject(), ground));
        }
        return files;
    }

    /**
     * Check that a theme is inside the limits of the Amiga.
     * 
     * @param theme The theme.
     * @throws IllegalArgumentException If it is not, with each line and colour in excess.
     */
    private static void checkLimits(JsonObject theme)
    {
        final List<AmigaLimits.Excess> excess = AmigaLimits.check(theme);
        if (!excess.isEmpty())
        {
            throw new IllegalArgumentException(excess.stream()
                                                     .map(AmigaLimits.Excess::getMessage)
                                                     .collect(Collectors.joining(System.lineSeparator())));
        }
    }

    /**
     * Copy the pictures of the layers and of the ground that are named after the base.
     * 
     * @param resources The resources of the game.
     * @param root The root of the base.
     * @param base The base theme file.
     * @param key The theme file made.
     * @param files The files made.
     */
    private static void addPictures(Resources resources,
                                    JsonObject root,
                                    ResourceKey base,
                                    ResourceKey key,
                                    Map<ResourceKey, byte[]> files)
    {
        final List<JsonObject> drawn = new ArrayList<>();
        if (root.has(LAYERS))
        {
            final JsonArray layers = root.get(LAYERS).asObject().get("list").asArray();
            for (int i = 0; i < layers.size(); i++)
            {
                drawn.add(layers.get(i).asObject());
            }
        }
        if (root.has(GROUND))
        {
            drawn.add(root.get(GROUND).asObject());
        }
        for (final JsonObject part : drawn)
        {
            if (part.has(IMAGE) && part.get(IMAGE).asString().startsWith(prefix(base)))
            {
                final String image = part.get(IMAGE).asString();
                files.put(new ResourceKey(folder(key) + prefix(key) + image.substring(prefix(base).length())),
                          resources.readBytes(new ResourceKey(folder(base) + image), MAX_FILE));
            }
        }
    }

    /**
     * Give the picture of the ground its new colours.
     * 
     * @param png The picture.
     * @param before The ground of the base.
     * @param after The ground made.
     * @return The picture changed.
     */
    private static byte[] recolor(byte[] png, JsonObject before, JsonObject after)
    {
        final JsonArray from = before.get(COLORS).asArray();
        final JsonArray to = after.get(COLORS).asArray();
        final Map<Integer, Integer> changes = new HashMap<>();
        for (int i = 0; i < from.size(); i++)
        {
            changes.put(Integer.valueOf(ThemeColors.parse(from.get(i).asString())),
                        Integer.valueOf(ThemeColors.parse(to.get(i).asString())));
        }
        return PngPalette.recolor(png, changes);
    }

    /**
     * Get the folder of a file.
     * 
     * @param key The file.
     * @return The folder with its final {@code /}.
     */
    static String folder(ResourceKey key)
    {
        return key.path().substring(0, key.path().lastIndexOf('/') + 1);
    }

    /**
     * Get the start of the names of the pictures of a theme.
     * 
     * @param theme The theme file.
     * @return The name of the file and a hyphen.
     */
    static String prefix(ResourceKey theme)
    {
        return theme.path().substring(folder(theme).length()).replace(JSON, "-");
    }

    /**
     * Run the generator of the engine on the colours of the base.
     * 
     * @param root The root of the base.
     * @param sky The lines of its sky.
     * @param choices The choices.
     * @return The colours.
     */
    private static ThemeTones createTones(JsonObject root, ThemeSkyLines sky, ThemeChoices choices)
    {
        final List<Integer> sources = new ArrayList<>(sky.getGroundColors());
        collect(root, false, sources);
        final Hour hour = choices.hour();
        final ThemeGenerator generator = new ThemeGenerator(hour.getSkyTop(),
                                                            hour.getSkyHorizon(),
                                                            hour.getLight(),
                                                            hour.getShade(),
                                                            choices.contrast(),
                                                            choices.limits() ? AMIGA_DEPTH : FULL_DEPTH);
        final Map<Integer, int[]> stops = new HashMap<>();
        for (int first = 0; first < sources.size(); first += RasterPalette.MAX_COLORS)
        {
            final int last = Math.min(sources.size(), first + RasterPalette.MAX_COLORS);
            final JsonObject generated = generate(generator, sources.subList(first, last), maxLine(root));
            final JsonArray colors = generated.get(GRADATION).asObject().get(COLORS).asArray();
            for (int i = 0; i < colors.size(); i++)
            {
                final JsonObject color = colors.get(i).asObject();
                final JsonArray two = color.get(STOPS).asArray();
                stops.put(Integer.valueOf(ThemeColors.parse(color.get("source").asString())),
                          new int[]
                          {
                              colorOf(two.get(0)), colorOf(two.get(1))
                          });
            }
        }
        return new ThemeTones(stops, hour.getSkyTop(), hour.getSkyHorizon(), choices);
    }

    /**
     * Run the generator of the engine.
     * 
     * @param generator The generator.
     * @param sources The source colours, {@code 0xRRGGBB}, all different.
     * @param maxLine The last line of the lists of colour changes.
     * @return The theme file of the engine it gives.
     */
    private static JsonObject generate(ThemeGenerator generator, List<Integer> sources, int maxLine)
    {
        final PixelBuffer pixels = new PixelBuffer(sources.size(), 2);
        for (int i = 0; i < sources.size(); i++)
        {
            pixels.setPixel(i, 0, OPAQUE | sources.get(i).intValue());
            pixels.setPixel(i, 1, OPAQUE | sources.get(i).intValue());
        }
        final int last = Math.max(1, maxLine);
        final byte[] bytes = generator.generate(PALETTE, RasterPalette.of(pixels), last, last);
        return new JsonReader().read(bytes, PALETTE.path()).asObject();
    }

    /**
     * Get the colour of a stop.
     * 
     * @param stop The stop.
     * @return The colour, {@code 0xRRGGBB}.
     */
    private static int colorOf(JsonValue stop)
    {
        return ThemeColors.parse(stop.asObject().get(COLOR).asString());
    }

    /**
     * Collect the colours of a value, each once, but those of the sky.
     * 
     * @param value The value.
     * @param color {@code true} if a string of the value is a colour.
     * @param sources The colours found, {@code 0xRRGGBB}.
     */
    private static void collect(JsonValue value, boolean color, List<Integer> sources)
    {
        if (value.getKind() == JsonValue.Kind.OBJECT)
        {
            final JsonObject object = value.asObject();
            for (int i = 0; i < object.size(); i++)
            {
                final String key = object.getKey(i);
                if (!SKY.equals(key))
                {
                    collect(object.getValue(i),
                            ThemeColors.COLOR.contains(key) || ThemeColors.COLORS.contains(key),
                            sources);
                }
            }
        }
        else if (value.getKind() == JsonValue.Kind.ARRAY)
        {
            final JsonArray array = value.asArray();
            for (int i = 0; i < array.size(); i++)
            {
                collect(array.get(i), color, sources);
            }
        }
        else if (color && value.getKind() == JsonValue.Kind.STRING)
        {
            final Integer rgb = Integer.valueOf(ThemeColors.parse(value.asString()));
            if (!sources.contains(rgb))
            {
                sources.add(rgb);
            }
        }
    }

    /**
     * Get the last line of the lists of colour changes of a theme.
     * 
     * @param root The root of the theme.
     * @return The last line, 0 for none.
     */
    private static int maxLine(JsonObject root)
    {
        return root.has(GRADATION) ? lastLine(root.get(GRADATION)) : 0;
    }

    /**
     * Get the last line of a value.
     * 
     * @param value The value.
     * @return The last line, 0 for none.
     */
    static int lastLine(JsonValue value)
    {
        int max = 0;
        if (value.getKind() == JsonValue.Kind.OBJECT)
        {
            final JsonObject object = value.asObject();
            if (object.has(LINE))
            {
                max = object.get(LINE).asInt();
            }
            for (int i = 0; i < object.size(); i++)
            {
                max = Math.max(max, lastLine(object.getValue(i)));
            }
        }
        else if (value.getKind() == JsonValue.Kind.ARRAY)
        {
            final JsonArray array = value.asArray();
            for (int i = 0; i < array.size(); i++)
            {
                max = Math.max(max, lastLine(array.get(i)));
            }
        }
        return max;
    }

    /**
     * No instance.
     */
    private ThemeMaker()
    {
        throw new UnsupportedOperationException();
    }
}
