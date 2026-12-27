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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.graphics.PngDecoder;
import com.b3dgs.lionengine.resources.FileProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.theme.ThemeAmbience;
import com.b3dgs.lionheart.theme.ThemeColor;
import com.b3dgs.lionheart.theme.ThemeFile;
import com.b3dgs.lionheart.theme.ThemeLayer;
import com.b3dgs.lionheart.theme.ThemeLight;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Test {@link ThemeMaker} and the themes it made: day, dawn, dusk and cold.
 */
final class ThemeMakerTest
{
    /** Mask of a colour. */
    private static final int RGB = 0xFFFFFF;
    /** Colours of the ground of the swamp, the first one, seen through, included. */
    private static final int GROUND_COLORS = 4;

    /**
     * Get the colours of the pixels of a picture that are not transparent.
     * 
     * @param png The picture.
     * @return The colours, {@code 0xRRGGBB}.
     * @throws IOException If it cannot be read.
     */
    private static Set<Integer> getColors(byte[] png) throws IOException
    {
        final Set<Integer> colors = new HashSet<>();
        for (final int argb : new PngDecoder().decode(new ByteArrayInputStream(png)).copyPixels())
        {
            if (argb >>> Integer.SIZE - ThemeColors.BYTE != 0)
            {
                colors.add(Integer.valueOf(argb & RGB));
            }
        }
        return colors;
    }

    /**
     * Get colours as a set.
     * 
     * @param colors The colours.
     * @return The set.
     */
    private static Set<Integer> toSet(int[] colors)
    {
        final Set<Integer> set = new HashSet<>();
        Arrays.stream(colors).forEach(color -> set.add(Integer.valueOf(color)));
        return set;
    }

    /**
     * Test that the files of a theme are the bytes its kept choices give, on every machine.
     * 
     * @param name The theme.
     * @throws IOException If a file cannot be read.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "day", "dawn", "dusk", "cold"
    })
    void testSameBytes(String name) throws IOException
    {
        final ResourceKey key = ThemeData.key(name);
        final ThemeChoices choices = ThemeChoices.load(ThemeData.RESOURCES, ThemeFiles.choicesOf(key));
        final Map<ResourceKey, byte[]> files = ThemeMaker.make(ThemeData.RESOURCES, key, choices);

        assertEquals(4, files.size());
        for (final Map.Entry<ResourceKey, byte[]> file : files.entrySet())
        {
            assertArrayEquals(Files.readAllBytes(new File(ThemeData.FOLDER, file.getKey().path()).toPath()),
                              file.getValue(),
                              file.getKey().path());
        }
    }

    /**
     * Test that a theme is inside the limits of the Amiga.
     * 
     * @param name The theme.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "day", "dawn", "dusk", "cold"
    })
    void testLimits(String name)
    {
        assertEquals(List.of(), new ThemeFiles(ThemeData.FOLDER).check(ThemeData.key(name)));
    }

    /**
     * Test that the game finds the index of every pixel of the pictures of a theme: the mountains, the clouds and the
     * ground are filled, not drawn as outlines.
     * 
     * @param name The theme.
     * @throws IOException If a picture cannot be read.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "day", "dawn", "dusk", "cold"
    })
    void testPicturesFilled(String name) throws IOException
    {
        final ResourceKey key = ThemeData.key(name);
        final String folder = ThemeMaker.folder(key);
        final ThemeParts parts = ThemeParts.of(ThemeFile.load(ThemeData.RESOURCES, key));
        for (final ThemeLayer layer : parts.layers().list())
        {
            final byte[] png = ThemeData.RESOURCES.readBytes(new ResourceKey(folder + layer.image()), 1 << 20);
            assertEquals(toSet(layer.keys()), getColors(png), layer.image());
        }
        final byte[] ground = ThemeData.RESOURCES.readBytes(new ResourceKey(folder + parts.ground().image()), 1 << 20);
        final Set<Integer> colors = getColors(ground);
        assertEquals(GROUND_COLORS, colors.size());
        assertTrue(colors.containsAll(toSet(parts.ground().keys())), colors.toString());
    }

    /**
     * Test that the sky goes from its top to its horizon, then falls to the colours seen through the ground.
     */
    @Test
    void testSky()
    {
        final ThemeParts parts = ThemeParts.of(ThemeFile.load(ThemeData.RESOURCES, ThemeData.DUSK));
        final ThemeSkyLines lines = ThemeSkyLines.read(ThemeMakerTest.read(ThemeChoices.DEFAULT.base()));

        assertEquals(192, lines.horizon());
        assertEquals(224, lines.ground().get(0).line());
        assertEquals(Hour.DUSK.getSkyTop(), parts.sky().first()[parts.sky().stop(0)]);
        assertEquals(Hour.DUSK.getSkyHorizon(), parts.sky().first()[parts.sky().stop(192)]);
        assertEquals(Hour.DUSK.getSkyHorizon(), parts.sky().first()[parts.sky().stop(223)]);
        assertNotEquals(Hour.DUSK.getSkyHorizon(), parts.sky().first()[parts.sky().stop(224)]);
    }

    /**
     * Read a theme file.
     * 
     * @param key The file.
     * @return Its root.
     */
    private static JsonObject read(ResourceKey key)
    {
        return new JsonReader().read(ThemeData.RESOURCES.readBytes(key, 1 << 20), key.path()).asObject();
    }

    /**
     * Test that out of the limits a theme has colours of 8 bits per component, which the check names.
     */
    @Test
    void testWithoutLimits()
    {
        final ThemeChoices choices = new ThemeChoices(Hour.DUSK, 0.3, 0.6, false, ThemeChoices.DEFAULT.base());
        final byte[] bytes = ThemeMaker.make(ThemeData.RESOURCES, ThemeData.DUSK, choices).get(ThemeData.DUSK);
        final JsonObject theme = new JsonReader().read(bytes, "dusk.json").asObject();

        assertFalse(AmigaLimits.check(theme).isEmpty());
        assertEquals(List.of(),
                     AmigaLimits.check(new JsonReader().read(ThemeMaker.make(ThemeData.RESOURCES,
                                                                             ThemeData.DUSK,
                                                                             new ThemeChoices(Hour.DUSK,
                                                                                              0.3,
                                                                                              0.6,
                                                                                              true,
                                                                                              choices.base()))
                                                                       .get(ThemeData.DUSK),
                                                             "dusk.json")
                                                       .asObject()));
    }

    /**
     * Test that every theme of the choices can be made: the ends of the warmth and of the contrast give each colour of
     * the ground its own.
     */
    @Test
    void testEnds()
    {
        for (final Hour hour : Hour.values())
        {
            for (final double warmth : new double[]
            {
                -1.0, 0.0, 1.0
            })
            {
                for (final double contrast : new double[]
                {
                    0.0, 1.0
                })
                {
                    final ThemeChoices choices = new ThemeChoices(hour,
                                                                  warmth,
                                                                  contrast,
                                                                  true,
                                                                  ThemeChoices.DEFAULT.base());
                    final byte[] bytes = ThemeMaker.make(ThemeData.RESOURCES, ThemeData.DUSK, choices)
                                                   .get(ThemeData.DUSK);
                    final int[] ground = ThemeParts.of(ThemeFile.read(new JsonReader().read(bytes, "dusk.json")))
                                                   .ground()
                                                   .colors();
                    assertEquals(ground.length, toSet(ground).size(), choices.toString());
                }
            }
        }
    }

    /**
     * Test that a base whose list changes two colours on one line is refused inside the limits, its line and its colour
     * named, and made out of them.
     * 
     * @param folder The folder of the base.
     * @throws IOException If the base cannot be copied.
     */
    @Test
    void testBaseOutOfLimits(@TempDir Path folder) throws IOException
    {
        ThemeData.copy(folder);
        final Path base = folder.resolve(ThemeChoices.DEFAULT.base().path());
        final String text = Files.readString(base);
        final String changed = text.replaceFirst("\"line\": 17,", "\"line\": 16,");
        assertNotEquals(text, changed);
        Files.writeString(base, changed);
        final Resources resources = new Resources(new FileProvider(folder.toFile()));

        final String message = assertThrows(IllegalArgumentException.class,
                                            () -> ThemeMaker.make(resources, ThemeData.DUSK, ThemeChoices.DEFAULT))
                                                                                                                   .getMessage();

        assertTrue(message.contains("gradation.foreground.2, line 16, colour "), message);
        assertEquals(1, message.lines().count(), message);
        final ThemeChoices free = new ThemeChoices(Hour.DAY, 0.0, 0.5, false, ThemeChoices.DEFAULT.base());
        assertEquals(4, ThemeMaker.make(resources, ThemeData.DUSK, free).size());
    }

    /**
     * Test the pictures: each one is the one of the base, byte for byte, the theme alone gives its colours.
     */
    @Test
    void testPictures()
    {
        final String base = "worlds/world-1/theme/1-1-";
        for (final String name : new String[]
        {
            "marsh", "mountains", "clouds"
        })
        {
            assertArrayEquals(ThemeData.RESOURCES.readBytes(new ResourceKey(base + name + ".png"), 1 << 20),
                              ThemeData.RESOURCES.readBytes(new ResourceKey("worlds/custom/theme/dusk-" + name + ".png"),
                                                            1 << 20),
                              name);
        }
    }

    /**
     * Test the light of the hours: the sun, a picture of the repository, by day, the moon of the original else.
     */
    @Test
    void testSun()
    {
        for (final String name : new String[]
        {
            "day", "cold"
        })
        {
            final ThemeLight light = ThemeParts.of(ThemeFile.load(ThemeData.RESOURCES, ThemeData.key(name))).light();
            assertEquals(SunPicture.IMAGE, light.image());
            assertArrayEquals(SunPicture.getSources(), light.sources());
        }
        assertEquals("panel/moon.png",
                     ThemeParts.of(ThemeFile.load(ThemeData.RESOURCES, ThemeData.DUSK)).light().image());
    }

    /**
     * Test the ambience of the choices: the snow of the cold theme, none in the others, and the depth of the colours
     * computed written with the limits alone.
     */
    @Test
    void testAmbience()
    {
        final ThemeFile cold = ThemeFile.load(ThemeData.RESOURCES, ThemeData.key("cold"));
        assertEquals(ThemeAmbience.Kind.SNOW, ThemeParts.of(cold).ambience().kind());
        assertEquals(ThemeColor.AMIGA_DEPTH, cold.colorDepth());
        assertNull(ThemeParts.of(ThemeFile.load(ThemeData.RESOURCES, ThemeData.DUSK)).ambience());
        for (final String name : ThemeAmbiences.names())
        {
            final ThemeChoices choices = new ThemeChoices(Hour.DAY, 0.0, 0.5, false, ThemeChoices.DEFAULT.base(), name);
            final byte[] bytes = ThemeMaker.make(ThemeData.RESOURCES, ThemeData.DUSK, choices).get(ThemeData.DUSK);
            final ThemeFile theme = ThemeFile.read(new JsonReader().read(bytes, "dusk.json"));
            final ThemeAmbience ambience = ThemeParts.of(theme).ambience();
            assertEquals(name, ambience == null ? ThemeChoices.NO_AMBIENCE : ambience.kind().getName());
            assertEquals(ThemeColor.FULL_DEPTH, theme.colorDepth());
        }
    }

    /**
     * Test a base one of whose pictures is named after another theme (5-e draws the strip of 5-1): every layer and
     * ground picture of the theme made is made with it, under its own name.
     */
    @Test
    void testPicturesOfAnotherTheme()
    {
        final ThemeChoices choices = new ThemeChoices(Hour.DUSK,
                                                      0.0,
                                                      0.5,
                                                      false,
                                                      new ResourceKey("worlds/world-5/theme/5-e.json"));
        final Map<ResourceKey, byte[]> files = ThemeMaker.make(ThemeData.RESOURCES, ThemeData.DUSK, choices);
        final ThemeParts parts = ThemeParts.of(ThemeFile.read(new JsonReader().read(files.get(ThemeData.DUSK),
                                                                                    "dusk.json")));

        assertEquals("dusk-5-1-fakeground.png", parts.layers().list().get(0).image());
        final ResourceKey picture = new ResourceKey("worlds/custom/theme/dusk-5-1-fakeground.png");
        assertArrayEquals(ThemeData.RESOURCES.readBytes(new ResourceKey("worlds/world-5/theme/5-1-fakeground.png"),
                                                        1 << 20),
                          files.get(picture),
                          files.keySet().toString());
    }
}
