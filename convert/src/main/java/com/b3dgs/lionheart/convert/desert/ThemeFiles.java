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
package com.b3dgs.lionheart.convert.desert;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.theme.Ambience;
import com.b3dgs.lionheart.convert.theme.ThemeConverter;

/**
 * The theme file of a stage of the Desert in one of its three themes (docs/remake/desert.md, "Themes"): the sky and
 * the lists of the theme, the registers, the clouds of the swamp, the far and near mountains of the volcano, the plain
 * that slides line by line as the marsh, the quicksand as the lava of the volcano with the colours of the theme,
 * the sun or the moon, and the sand in the wind. Also the theme of the palette the tiles were drawn with.
 */
final class ThemeFiles
{
    /** The width a layer repeats after, pixels. */
    static final int PERIOD = 256;
    /** Lines of the plain. */
    static final int PLAIN_LINES = 128;
    /** Lines of the far mountains. */
    static final int FAR_LINES = 51;
    /** Lines of the near mountains. */
    static final int NEAR_LINES = 13;
    /** Number of entries before the first line in a list of colours. */
    private static final int LIST_OFFSET = 16;
    /** Number of the colour registers. */
    private static final int REGISTERS = 32;
    /** Last colour register of the tiles. */
    private static final int TILE_COLORS = 6;
    /** Colour register of black. */
    private static final int BLACK = 7;
    /** First colour register of the objects. */
    private static final int OBJECTS = 16;
    /** The colours of the registers of the objects, from {@link #OBJECTS}, as in the stages of the original. */
    private static final String[] OBJECT_COLORS = "000 fff fff fff fff fff fff fff fff fff fff fff fff 420 753 641"
                                                  .split(" ");
    /** Lines from the anchor of the near mountains. */
    private static final int NEAR_OFFSET = 51;
    /** Lines from the anchor of the plain. */
    private static final int PLAIN_OFFSET = 64;
    /** First period of the plain, its line 0. */
    private static final int PLAIN_FIRST = 161;
    /** Growth of the period of the plain from a line to the next. */
    private static final int PLAIN_STEP = 4;
    /** Divisor of the plain. */
    private static final int PLAIN_DIVISOR = 256;
    /** Width the scroll of the plain is taken modulo. */
    private static final int PLAIN_WRAP = 128;
    /** Origin of the scroll of the plain. */
    private static final int PLAIN_ORIGIN = 7;
    /** Origin of the scroll of the layers. */
    private static final int ORIGIN = 8;
    /** Divisor of the far mountains. */
    private static final int FAR_DIVISOR = 8;
    /** Divisor of the near mountains and of the horizon. */
    private static final int NEAR_DIVISOR = 4;
    /** Lines added to the horizon. */
    private static final int HORIZON_OFFSET = -14;
    /** Highest line of the horizon. */
    private static final int HORIZON_MAX = 128;
    /**
     * The bands of the clouds of the swamp, from the lowest: lines, first row in the picture, speed in 1/65536 pixel
     * per step, first value of the counter.
     */
    private static final int[][] BANDS =
    {
        {
            13, 115, 21845, 30
        },
        {
            13, 102, 32768, 45
        },
        {
            19, 83, 43690, 142
        },
        {
            21, 62, 65536, 73
        },
        {
            29, 33, 87381, 12
        },
        {
            33, 0, 98304, 111
        },
    };
    /** Index of the row in a band. */
    private static final int BAND_ROW = 1;
    /** Index of the speed in a band. */
    private static final int BAND_SPEED = 2;
    /** Index of the counter in a band. */
    private static final int BAND_COUNTER = 3;
    /** Rest line of the quicksand, from the bottom of the map. */
    private static final int WATER_LINE = -48;
    /** Shift of the wave of the volcano: 2 lines. */
    private static final int WATER_SHIFT = 5;
    /** Steps each picture of the waves is shown, as in the volcano. */
    private static final int WATER_STEPS = 8;
    /** Depth under the surface where the hero is lost, pixels. */
    private static final int WATER_MARGIN = 64;
    /** Member of the pictures of the waves, and key of their colours in {@code theme.tsv}. */
    private static final String WAVES_MEMBER = "waves";
    /** Member of the steps of a picture. */
    private static final String STEPS = "steps";
    /** Key of the pictures of the waves of the quicksand: 7 pictures of 32 x 16, one under the other. */
    static final String WAVES = DesertStage.WORLD + "theme/waves.png";
    /** Key of the pictures of a bubble of the quicksand: 8 pictures of 16 x 16, side by side. */
    static final String BUBBLES = DesertStage.WORLD + "theme/bubbles.png";
    /** Width of a place of a bubble, pixels ({@code Desert.java}, the waves in front: one bubble per 37 pixels). */
    private static final int BUBBLE_SPACING = 37;
    /** Steps from a bubble to the next one of a place. */
    private static final int BUBBLE_PERIOD = 200;
    /** Steps each picture of a bubble is shown. */
    private static final int BUBBLE_STEPS = 7;
    /** Line of the top of a bubble from the top of the waves: 11 lines above the surface, the waves 8. */
    private static final int BUBBLE_LINE = -3;
    /** Column of the left of the sun or the moon in the picture of the original: 29 right of the middle. */
    static final int LIGHT_X = 189;
    /** Line of the top of the sun or the moon. */
    static final int LIGHT_LINE = 26;
    /** Colour register of the hit flash. */
    private static final int FLASH = 1;
    /** Name of the clouds, of their picture and of their colours. */
    static final String CLOUDS = "clouds";
    /** Name of the far mountains. */
    static final String FAR = "mountains-far";
    /** Name of the near mountains. */
    static final String NEAR = "mountains-near";
    /** Name of the colours of the mountains. */
    static final String MOUNTAINS = "mountains";
    /** Name of the plain, of its picture and of its colours. */
    static final String PLAIN = "plain";
    /** Planes of the pictures of the mountains: seven colours. */
    private static final int MOUNTAIN_PLANES = 3;
    /** Name of the member of the format. */
    private static final String FORMAT = "format";
    /** Name of the format. */
    private static final String THEME_FORMAT = "lionheart.theme";
    /** Name of the member of the version. */
    private static final String VERSION = "version";
    /** Name of the member of the register of the flash. */
    private static final String FLASH_MEMBER = "flash";
    /** Name of the member of the sky. */
    private static final String SKY = "sky";
    /** Name of the member of the stops. */
    private static final String STOPS = "stops";
    /** Name of the member of the first colour. */
    private static final String FIRST = "first";
    /** Name of the member of a name. */
    private static final String NAME = "name";
    /** Name of the member of the order. */
    private static final String ORDER = "order";
    /** Name of the member of a fade. */
    private static final String FADE = "fade";
    /** Name of the member of a line. */
    private static final String LINE = "line";
    /** Name of the member of a colour. */
    private static final String COLOR = "color";
    /** Name of the member of the colours. */
    private static final String COLORS = "colors";
    /** Name of the member of an image. */
    private static final String IMAGE = "image";
    /** Name of the member of a place. */
    private static final String PLACE = "place";
    /** Name of the member of an anchor. */
    private static final String ANCHOR = "anchor";
    /** Name of the anchor of the horizon. */
    private static final String HORIZON = "horizon";
    /** Name of the member of an offset. */
    private static final String OFFSET = "offset";
    /** Name of the member of a number of lines. */
    private static final String LINES = "lines";
    /** Name of the member of the divisor. */
    private static final String DIVISOR = "divisor";
    /** Name of the member of the wrap. */
    private static final String WRAP = "wrap";
    /** Name of the member of the origin. */
    private static final String ORIGIN_MEMBER = "origin";
    /** Name of the member of the lines before the first where colours are written. */
    private static final String WRITTEN = "written";
    /** Name of the member of the playfield. */
    private static final String PLAYFIELD = "playfield";
    /** Name of the member of the planes. */
    private static final String PLANES = "planes";
    /** Extension of a picture. */
    private static final String PNG = ".png";

    /**
     * Write the theme of a stage in a theme.
     * 
     * @param stage The stage, for the list of its tiles.
     * @param colours The colours of the theme.
     * @param light The colours 1 to 3 of the picture of its sun or moon.
     * @return The bytes.
     */
    static byte[] write(DesertStage stage, ThemeColours colours, String[] light)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value(THEME_FORMAT);
        writer.name(VERSION).value(1);
        writeSky(writer, colours);
        writer.name("gradation").beginObject();
        writeList(writer, "background", colours.list(ThemeColours.BACKGROUND));
        writeList(writer, "foreground", colours.list(ThemeColours.FOREGROUND + stage.list()));
        writer.endObject();
        writePalette(writer, colours.sky().get(0)[1], colours.colours("tiles_0"));
        writer.name(FLASH_MEMBER).value(FLASH);
        writeLayers(writer, colours);
        writeGround(writer, colours);
        writeWater(writer, colours);
        writeLight(writer, colours, light);
        Ambience.writeDesert(writer);
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Write the theme of the palette the tiles were drawn with: the colours of the picture of the tiles, those of the
     * day at the middle of a map.
     * 
     * @param sky The colour 0, that no tile shows.
     * @param tiles The colours 1 to 6 of the picture of the tiles.
     * @return The bytes.
     */
    static byte[] writeDrawn(String sky, String[] tiles)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value(THEME_FORMAT);
        writer.name(VERSION).value(1);
        writer.name(SKY).beginObject();
        writer.name(STOPS).beginArray();
        writer.beginObject().name(LINE).value(0).name(FIRST).value(sky).endObject();
        writer.endArray();
        writer.endObject();
        writePalette(writer, sky, tiles);
        writer.name(FLASH_MEMBER).value(FLASH);
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Get the name of a layer picture of a theme.
     * 
     * @param theme The theme.
     * @param layer The layer.
     * @return The name of the picture in the folder of the themes.
     */
    static String picture(String theme, String layer)
    {
        return theme + "-" + layer + PNG;
    }

    /**
     * Write the sky: a stop where one of the two colours of an entry changes.
     * 
     * @param writer The writer.
     * @param colours The colours of the theme.
     */
    private static void writeSky(JsonWriter writer, ThemeColours colours)
    {
        writer.name(SKY).beginObject();
        writer.name(LINES).value(colours.sky().size());
        writer.name("extend").value("repeat-last");
        writer.name(DIVISOR).value(NEAR_DIVISOR);
        writer.name("interlace").value(true);
        writer.name(STOPS).beginArray();
        String last = null;
        for (final String[] row : colours.sky())
        {
            final String pair = row[1] + row[2];
            if (!pair.equals(last))
            {
                writer.beginObject();
                writer.name(LINE).value(Integer.parseInt(row[0]));
                writer.name(FIRST).value(row[1]);
                writer.name("second").value(row[2]);
                writer.name("mean").value(ThemeConverter.mean(row[1], row[2]));
                writer.endObject();
                last = pair;
            }
        }
        writer.endArray();
        writer.endObject();
    }

    /**
     * Write the changes of one list, by colour register.
     * 
     * @param writer The writer.
     * @param kind The name of the list.
     * @param entries The colour number and the value of each entry, by entry.
     */
    private static void writeList(JsonWriter writer, String kind, Map<Integer, String[]> entries)
    {
        final Map<Integer, List<int[]>> changes = new TreeMap<>();
        final Map<Integer, String> values = new TreeMap<>();
        final List<String> colors = new ArrayList<>();
        for (final Map.Entry<Integer, String[]> entry : entries.entrySet())
        {
            final Integer register = Integer.valueOf(entry.getValue()[0]);
            final String value = entry.getValue()[1];
            if (!value.equals(values.put(register, value)))
            {
                changes.computeIfAbsent(register, r -> new ArrayList<>()).add(new int[]
                {
                    entry.getKey().intValue() - LIST_OFFSET, colors.size()
                });
                colors.add(value);
            }
        }
        writer.name(kind).beginObject();
        for (final Map.Entry<Integer, List<int[]>> register : changes.entrySet())
        {
            writer.name(register.getKey().toString()).beginArray();
            for (final int[] change : register.getValue())
            {
                writer.beginObject();
                writer.name(LINE).value(change[0]);
                writer.name(COLOR).value(colors.get(change[1]));
                writer.endObject();
            }
            writer.endArray();
        }
        writer.endObject();
    }

    /**
     * Write the colour registers: the sky, the tiles, black, the background as the sky, then the objects and the hero
     * as in the stages of the original.
     * 
     * @param writer The writer.
     * @param sky The colour 0.
     * @param tiles The colours 1 to 6.
     */
    private static void writePalette(JsonWriter writer, String sky, String[] tiles)
    {
        final String[] registers = new String[REGISTERS];
        registers[0] = sky;
        System.arraycopy(tiles, 0, registers, 1, TILE_COLORS);
        registers[BLACK] = OBJECT_COLORS[0];
        for (int i = BLACK + 1; i < OBJECTS; i++)
        {
            registers[i] = sky;
        }
        System.arraycopy(OBJECT_COLORS, 0, registers, OBJECTS, REGISTERS - OBJECTS);
        writer.name("tints").beginObject();
        writer.name("palette").beginArray();
        for (final String register : registers)
        {
            writer.value(register);
        }
        writer.endArray();
        writer.endObject();
    }

    /**
     * Write the layers: the clouds, the far and the near mountains.
     * 
     * @param writer The writer.
     * @param colours The colours of the theme.
     */
    private static void writeLayers(JsonWriter writer, ThemeColours colours)
    {
        writer.name("layers").beginObject();
        writer.name(HORIZON).beginObject();
        writer.name("kind").value("map");
        writer.name(DIVISOR).value(NEAR_DIVISOR);
        writer.name(OFFSET).value(HORIZON_OFFSET);
        writer.name("max").value(HORIZON_MAX);
        writer.endObject();
        writer.name("list").beginArray();
        writeClouds(writer, colours);
        writeMountains(writer, colours, true);
        writeMountains(writer, colours, false);
        writer.endArray();
        writer.endObject();
    }

    /**
     * Write the clouds: six bands with the speeds of the swamp, stacked up from the horizon.
     * 
     * @param writer The writer.
     * @param colours The colours of the theme.
     */
    private static void writeClouds(JsonWriter writer, ThemeColours colours)
    {
        writer.beginObject();
        writer.name(NAME).value(CLOUDS);
        writer.name(IMAGE).value(picture(colours.name(), CLOUDS));
        writer.name(ORDER).value(0);
        writer.name(PLAYFIELD).value(2);
        writer.name(PLANES).value(2);
        writer.name(PLACE).beginObject();
        writer.name(ANCHOR).value(HORIZON);
        writer.name(OFFSET).value(0);
        writer.name("stack").value("up");
        writer.endObject();
        writeColours(writer, colours.colours(CLOUDS));
        writer.name("bands").beginArray();
        for (final int[] band : BANDS)
        {
            writer.beginObject();
            writer.name(LINES).value(band[0]);
            writer.name("row").value(band[BAND_ROW]);
            writer.name("speed").value(band[BAND_SPEED]);
            writer.name("counter").value(band[BAND_COUNTER]);
            writer.name(WRAP).value(PERIOD);
            writer.name(ORIGIN_MEMBER).value(ORIGIN);
            writer.endObject();
        }
        writer.endArray();
        writer.endObject();
    }

    /**
     * Write the far or the near mountains, as those of the volcano in seven colours; the far ones write their colours
     * at their first line.
     * 
     * @param writer The writer.
     * @param colours The colours of the theme.
     * @param far {@code true} for the far mountains.
     */
    private static void writeMountains(JsonWriter writer, ThemeColours colours, boolean far)
    {
        final String name = far ? FAR : NEAR;
        writer.beginObject();
        writer.name(NAME).value(name);
        writer.name(IMAGE).value(picture(colours.name(), name));
        writer.name(ORDER).value(far ? 1 : 2);
        writer.name(PLAYFIELD).value(2);
        writer.name(PLANES).value(MOUNTAIN_PLANES);
        writer.name(PLACE).beginObject();
        writer.name(ANCHOR).value(HORIZON);
        writer.name(OFFSET).value(far ? 0 : NEAR_OFFSET);
        writer.name(LINES).value(far ? FAR_LINES : NEAR_LINES);
        writer.endObject();
        writeScroll(writer, far ? FAR_DIVISOR : NEAR_DIVISOR, PERIOD, ORIGIN);
        writeColours(writer, colours.colours(MOUNTAINS));
        if (far)
        {
            writer.name(WRITTEN).value(0);
        }
        writer.endObject();
    }

    /**
     * Write the plain: 128 lines, the line {@code n} slides by {@code (161 + 4 n) x d / 256}.
     * 
     * @param writer The writer.
     * @param colours The colours of the theme.
     */
    private static void writeGround(JsonWriter writer, ThemeColours colours)
    {
        writer.name("ground").beginObject();
        writer.name(IMAGE).value(picture(colours.name(), PLAIN));
        writeColours(writer, colours.colours(PLAIN));
        writer.name(WRITTEN).value(0);
        writer.name(PLACE).beginObject();
        writer.name(ANCHOR).value(HORIZON);
        writer.name(OFFSET).value(PLAIN_OFFSET);
        writer.name(LINES).value(PLAIN_LINES);
        writer.endObject();
        writeScroll(writer, 2, PLAIN_WRAP, PLAIN_ORIGIN);
        writer.name(DIVISOR).value(PLAIN_DIVISOR);
        writer.name("periods").beginArray();
        int period = PLAIN_FIRST;
        for (int n = 0; n < PLAIN_LINES; n++)
        {
            writer.value(period);
            period += PLAIN_STEP;
        }
        writer.endArray();
        writer.endObject();
    }

    /**
     * Write the quicksand: the lava of the volcano with the colours of the theme, its own pictures of waves and its
     * bubbles.
     * 
     * @param writer The writer.
     * @param colours The colours of the theme.
     */
    private static void writeWater(JsonWriter writer, ThemeColours colours)
    {
        writer.name("water").beginObject();
        writer.name(LINE).value(WATER_LINE);
        writer.name("shift").value(WATER_SHIFT);
        writer.name("climb").value(0);
        writer.name(COLOR).value(colours.get("quicksand"));
        writer.name(FADE).value(colours.get(FADE));
        writer.name("surface").beginArray();
        for (final String colour : colours.colours(WAVES_MEMBER))
        {
            writer.value(colour);
        }
        writer.endArray();
        writer.name(STEPS).value(WATER_STEPS);
        writer.name("wobble").value(false);
        writer.name("cover").value(true);
        writer.name("margin").value(WATER_MARGIN);
        writer.name(WAVES_MEMBER).value(WAVES);
        writer.name("bubbles").beginObject();
        writer.name(IMAGE).value(BUBBLES);
        writer.name("spacing").value(BUBBLE_SPACING);
        writer.name("period").value(BUBBLE_PERIOD);
        writer.name(STEPS).value(BUBBLE_STEPS);
        writer.name(LINE).value(BUBBLE_LINE);
        writer.endObject();
        writer.endObject();
    }

    /**
     * Write the sun or the moon: its colours are the sky the distances of the theme lower.
     * 
     * @param writer The writer.
     * @param colours The colours of the theme.
     * @param sources The colours 1 to 3 of the picture of the sun or the moon.
     */
    private static void writeLight(JsonWriter writer, ThemeColours colours, String[] sources)
    {
        final String body = colours.get("body");
        final String[] offsets = colours.colours("body_offsets");
        writer.name("light").beginObject();
        writer.name(IMAGE).value(DesertStage.WORLD + "theme/" + body + PNG);
        writer.name("x").value(LIGHT_X);
        writer.name(LINE).value(LIGHT_LINE);
        writer.name(COLORS).beginArray();
        for (int i = 0; i < sources.length; i++)
        {
            writer.beginObject();
            writer.name("source").value(sources[i]);
            writer.name(OFFSET).value(Integer.parseInt(offsets[i]));
            writer.endObject();
        }
        writer.endArray();
        writer.endObject();
    }

    /**
     * Write a scroll of one part of the camera.
     * 
     * @param writer The writer.
     * @param divisor The denominator of the part.
     * @param wrap The width the scroll is taken modulo.
     * @param origin The pixels added.
     */
    private static void writeScroll(JsonWriter writer, int divisor, int wrap, int origin)
    {
        writer.name("scroll").beginObject();
        writer.name("terms").beginArray();
        writer.beginObject().name("num").value(1).name("den").value(divisor).endObject();
        writer.endArray();
        writer.name(WRAP).value(wrap);
        writer.name(ORIGIN_MEMBER).value(origin);
        writer.endObject();
    }

    /**
     * Write the colours of the indexes 1 and up of a picture.
     * 
     * @param writer The writer.
     * @param colors The colours.
     */
    private static void writeColours(JsonWriter writer, String[] colors)
    {
        writer.name(COLORS).beginArray();
        for (final String colour : colors)
        {
            writer.value(colour);
        }
        writer.endArray();
    }

    /**
     * Create the helper, never used.
     */
    private ThemeFiles()
    {
        throw new UnsupportedOperationException();
    }
}
