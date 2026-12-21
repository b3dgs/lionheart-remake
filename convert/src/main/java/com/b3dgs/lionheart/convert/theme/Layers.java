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
package com.b3dgs.lionheart.convert.theme;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.level.Stage;
import com.b3dgs.lionheart.convert.picture.IndexedPicture;

/**
 * The parallax layers of a stage ({@code docs/reference/formats/copper.md}, "Parallax of world 1 and 4" and
 * "Parallax of
 * the ride"), written as the members {@code layers} and {@code ground} of its theme, and the pictures they draw,
 * copied
 * from {@code original/backgrounds} into the theme folder of the world ({@code 1_1-clouds.png} becomes
 * {@code 1-1-clouds.png}), with their keys ({@link LayerKeys}).
 * The treetops and the wood of the ride are read from their pictures of indexes, the files
 * named {@code -raw} ({@code 5_1-wood-raw.png} becomes {@code 5-1-wood.png}): the files without it have the colours of
 * each line, as on the screen ({@code docs/reference/formats/plf.md}, "Colours of the pictures of the ride"), and the
 * game gives these colours from the list. A stage without a layer has neither member.
 * Lines are lines of the view of the original,
 * 0 to 207 from the top of the screen; pictures are drawn from the pixel {@code origin} of their scroll.
 * 
 * <p>
 * The member {@code layers}:
 * </p>
 * <ul>
 * <li>{@code horizon}: the line {@code bergePos} the layers hang from, {@code kind} {@code map}: {@code min(max,
 * (mapHeight x 16 - cameraY) / divisor + offset)}; {@code kind} {@code ride}: {@code min(max, (h - height) x
 * numerator /
 * denominator + offset)} with {@code h = mapHeight x 16 - cameraY}, rounded towards 0;</li>
 * <li>{@code camera} (ride only): {@code counter}, the pixels the camera moves each frame in place of the hero;</li>
 * <li>{@code list}: the layers, {@code order} 0 being the farthest, each with {@code name}, {@code image} (a file
 * of the
 * theme folder), {@code playfield} (1 or 2, 0 for sprites) and {@code planes}; {@code place}: {@code anchor}
 * ({@code top}, {@code horizon}, {@code ride-u}: {@code horizon + 64}, {@code ride-h}: {@code h}, {@code
 * ride-foreground}: {@code (h - 64) x 120 / 100 - 45}), {@code offset} from the anchor, {@code lines} (none: down
 * to the
 * end of the view), {@code end} (the anchor where it stops, for a layer that starts at the top) and {@code align}
 * ({@code bottom}: the last row of the picture on the last line); {@code scroll}: the horizontal position of the
 * left of
 * the view in the picture, {@code (sum of the terms: camera x num / den, each rounded down) mod wrap}, plus
 * {@code origin} (no term: fixed); {@code bands} (clouds): from the horizon upward, the bands of {@code lines},
 * from the
 * picture {@code row}, moving by {@code speed} (16.16 pixels each frame) from the {@code counter} (pixels), the
 * counter
 * wrapping at {@code wrap}; {@code frames} (mount): the number of pictures side by side, chosen like a scroll;
 * {@code follow} (mount): the layer follows the hero at this pixel offset; the mount is placed from {@code h} minus
 * {@code s}, the lower height of its picture (41 to 46 lines);</li>
 * </ul>
 * 
 * <p>
 * The member {@code ground} is the 2.5D ground (marsh, lava): its {@code image}, {@code place} and {@code scroll}
 * as a
 * layer for the line 0, and {@code periods}, the period of each line: the line {@code n} is shifted by
 * {@code periods[n] x d / divisor} with {@code d} the scroll.
 * </p>
 */
final class Layers
{
    // CHECKSTYLE OFF: LineLength|MagicNumber|MultipleStringLiterals|ExecutableStatementCount
    /** Stage 1_1. */
    private static final String ID_11 = "1_1";
    /** Stage 1_2. */
    private static final String ID_12 = "1_2";
    /** Stage 1_3. */
    private static final String ID_13 = "1_3";
    /** Stage 4_1. */
    private static final String ID_41 = "4_1";
    /** Stage 5_1. */
    private static final String ID_51 = "5_1";
    /** Stage 5_e. */
    private static final String ID_5E = "5_e";
    /** Name of the member of the place. */
    private static final String PLACE = "place";
    /** Name of the member of the anchor. */
    private static final String ANCHOR = "anchor";
    /** Name of the member of the offset. */
    private static final String OFFSET = "offset";
    /** Name of the member of the number of lines. */
    private static final String LINES = "lines";
    /** Name of the member of the scroll. */
    private static final String SCROLL = "scroll";
    /** Name of the member of the image. */
    private static final String IMAGE = "image";
    /** Name of the layer and of its picture. */
    private static final String NAME_CLOUDS = "clouds";
    /** Name of the layer and of its picture. */
    private static final String NAME_MOUNTAINS = "mountains";
    /** Name of the layer and of its picture. */
    private static final String NAME_STARS = "stars";
    /** Name of the layer and of its picture. */
    private static final String NAME_FOREGROUND = "foreground";
    /** Name of the anchor of the horizon. */
    private static final String HORIZON = "horizon";
    /** Name of the anchor of the top of the view. */
    private static final String TOP = "top";
    /** Name of the anchor of the line {@code horizon + 64} of the ride. */
    private static final String RIDE_U = "ride-u";
    /** Name of the anchor of the line {@code h} of the ride. */
    private static final String RIDE_H = "ride-h";
    /** Name of the member of the wrap. */
    private static final String WRAP = "wrap";
    /** Name of the member of the origin. */
    private static final String ORIGIN = "origin";
    /** Name of the member of the number of planes. */
    private static final String PLANES = "planes";
    /** Name of the member {@code layers}. */
    private static final String LAYERS_MEMBER = "layers";
    /** Name of the member {@code order}. */
    private static final String ORDER = "order";
    /** Name of the member {@code playfield}. */
    private static final String PLAYFIELD = "playfield";
    /** Name of the member {@code counter}. */
    private static final String COUNTER = "counter";
    /** Name of the member {@code terms}. */
    private static final String TERMS = "terms";
    /** Name of the member {@code ground}. */
    private static final String GROUND = "ground";
    /** Name of the member of a divisor. */
    private static final String DIVISOR = "divisor";
    /** Offset of the horizon of the first level of world 1 and of world 4, in lines. */
    private static final int HORIZON_OFFSET_HIGH = -14;
    /** Offset of the horizon of the other levels of world 1, in lines. */
    private static final int HORIZON_OFFSET_LOW = 19;
    /** Width in pixels of the pictures of world 1, where their scroll wraps. */
    private static final int WORLD1_WRAP = 160;
    /** Number of planes of the layers drawn in front, of eight colours. */
    private static final int PLANES_FRONT = 3;
    /** Pixels the camera moves each frame in place of the hero, in the ride. */
    private static final int CAMERA_COUNTER = 3;
    /** Height of the picture of the ride, in lines. */
    private static final int RIDE_HEIGHT = 224;
    /** Denominator of the horizon of the ride. */
    private static final int RIDE_DENOMINATOR = 120;
    /** Offset of the horizon of the ride, in lines. */
    private static final int RIDE_OFFSET = -112;
    /** Offset from {@code h} of the upper part of the mount, in lines. */
    private static final int MOUNT_UPPER_OFFSET = -88;
    /** Offset from the hero of the upper part of the mount, in pixels. */
    private static final int MOUNT_UPPER_FOLLOW = 13;
    /** Offset from the hero of the lower part of the mount, in pixels. */
    private static final int MOUNT_LOWER_FOLLOW = -17;
    /** Number of pictures of the mount side by side, and wrap of its scroll. */
    private static final int MOUNT_FRAMES = 14;
    /** Denominator of the second term of the scroll of the ground of the ride. */
    private static final int RIDE_GROUND_DENOMINATOR = 6;
    /** Denominator of the second term of the scroll of the foreground of the ride. */
    private static final int RIDE_FOREGROUND_DENOMINATOR = 3;
    /** Offset from {@code h} of the strip of 5_e, in lines. */
    private static final int STRIP_OFFSET = -80;
    /** Pixels the picture is drawn from, measured on {@code original/screens}: the second playfield starts in. */
    private static final int SHIFT = 8;
    /** Pixels the picture of the marsh and the lava is drawn from, measured on {@code original/screens}. */
    private static final int GROUND_SHIFT = 7;
    /** Pixels the picture of the stars is drawn from, measured on {@code original/screens} (4_1). */
    private static final int STARS_SHIFT = 23;
    /** Number of lines of the near mountains of world 4. */
    private static final int NEAR_LINES = 13;
    /** Number of lines of the far mountains of world 4. */
    private static final int FAR_LINES = 51;
    /** Number of lines of the mountains of world 1. */
    private static final int MOUNTAIN_LINES = 64;
    /** Number of lines of the marsh and lava. */
    private static final int GROUND_LINES = 96;
    /** Extension of the pictures. */
    private static final String PNG = ".png";
    /** Suffix of the pictures of indexes of the ride in the original, before the extension. */
    private static final String RAW = "-raw";
    /** Folder of the pictures of the layers in the original. */
    private static final String BACKGROUNDS = "backgrounds/";
    /**
     * Lines before their first line where the mountains of world 1, the marsh, the lava, the wood and the foreground of
     * the ride write their colours (the foreground: its colours of 32361 at its first line, copper.md, "Parallax of the
     * ride", so that it shows the colours of its picture, owner 2026-12-21; no entry of {@code .BCK} falls below it).
     */
    private static final int WRITTEN_AT_TOP = 0;
    /** Lines before their first line where the far mountains of world 4 write their colours (interrupt of h - 2). */
    private static final int WRITTEN_FAR = 2;
    /** A layer that does not write its colours: the list of the background gives them. */
    private static final int WRITTEN_NONE = -1;
    /** Mask of a colour channel. */
    private static final int CHANNEL = 0xFF;
    /** Bits of a colour channel. */
    private static final int CHANNEL_BITS = 8;
    /** Number of the channels of a colour. */
    private static final int CHANNELS = 3;
    /** Value of a channel of 8 bits that repeats one digit: 0x11. */
    private static final int REPEATED = 0x11;

    /** Column of the lines of a band of {@link #CLOUDS}. */
    private static final int CLOUD_LINES = 0;
    /** Column of the first row of a band of {@link #CLOUDS}. */
    private static final int CLOUD_ROW = 1;
    /** Column of the speed of a band of {@link #CLOUDS}. */
    private static final int CLOUD_SPEED = 2;
    /** Column of the first counter of a band of {@link #CLOUDS}. */
    private static final int CLOUD_COUNTER = 3;
    /** Bands of the clouds, from the lowest: lines, first row, speed (16.16 pixels each frame), first counter. */
    private static final int[][] CLOUDS = {{13, 115, 0x5555, 30}, {13, 102, 0x8000, 45}, {19, 83, 0xAAAA, 142},
                                           {21, 62, 0x10000, 73}, {29, 33, 0x15555, 12}, {33, 0, 0x18000, 111}};
    /** Treetops of the ride, from the front: picture, lines, and numerator of the speed (over 100). */
    private static final int[][] TREETOPS = {{5, 32, 50}, {4, 24, 33}, {3, 16, 25}, {2, 12, 20}, {1, 8, 16}};

    /**
     * Check if the stage has parallax layers.
     * 
     * @param stage The stage.
     * @return {@code true} if it has.
     */
    static boolean has(Stage stage)
    {
        return !sources(stage).isEmpty() || ID_5E.equals(stage.id());
    }

    /**
     * Get the pictures of a stage, as the names of their original file in {@code original/backgrounds}.
     * 
     * @param stage The stage.
     * @return The names, without folder.
     */
    static List<String> sources(Stage stage)
    {
        final String id = stage.id();
        final List<String> sources = new ArrayList<>();
        if (ID_11.equals(id) || ID_12.equals(id) || ID_13.equals(id))
        {
            sources.add(id + "-clouds" + PNG);
            sources.add(id + "-mountains" + PNG);
            sources.add(id + "-marsh" + PNG);
        }
        else if (ID_41.equals(id))
        {
            sources.add(id + "-stars" + PNG);
            sources.add(id + "-mountains_far" + PNG);
            sources.add(id + "-mountains_near" + PNG);
            sources.add(id + "-lava" + PNG);
        }
        else if (ID_51.equals(id))
        {
            for (final int[] treetops : TREETOPS)
            {
                sources.add(id + "-treetops" + treetops[0] + RAW + PNG);
            }
            sources.add(id + "-wood" + RAW + PNG);
            sources.add(id + "-mount_upper" + PNG);
            sources.add(id + "-mount_lower" + PNG);
            sources.add(id + "-fakeground" + PNG);
            sources.add(id + "-ground" + PNG);
            sources.add(id + "-foreground" + PNG);
        }
        return sources;
    }

    /**
     * Get the name of a picture in the resources.
     * 
     * @param source The name of the original file.
     * @return The name in the theme folder: lowercase, hyphenated, without the suffix {@code -raw}.
     */
    static String name(String source)
    {
        return source.replace(RAW + PNG, PNG).replace('_', '-');
    }

    /**
     * Write the members {@code layers} and {@code ground} of the theme of a stage, if it has layers.
     * 
     * @param writer The writer, in the object of the theme.
     * @param stage The stage.
     * @param original The folder of the original.
     * @throws IOException If a table or a picture cannot be read.
     */
    static void write(JsonWriter writer, Stage stage, Path original) throws IOException
    {
        final String id = stage.id();
        final Pictures pictures = new Pictures(original.resolve(BACKGROUNDS), id + "-", stage.getName() + "-");
        if (ID_11.equals(id) || ID_12.equals(id) || ID_13.equals(id))
        {
            writeWorld1(writer, pictures, ID_11.equals(id));
            writeGround(writer, pictures, "marsh", original);
        }
        else if (ID_41.equals(id))
        {
            writeWorld4(writer, pictures);
            writeGround(writer, pictures, "lava", original);
        }
        else if (ID_51.equals(id))
        {
            writeRide(writer, pictures);
        }
        else if (ID_5E.equals(id))
        {
            writeStrip(writer);
        }
    }

    /**
     * Write the layers of world 1.
     * 
     * @param writer The writer.
     * @param pictures The pictures of the stage.
     * @param first {@code true} for the first level, which has a higher horizon.
     * @throws IOException If a picture cannot be read.
     */
    private static void writeWorld1(JsonWriter writer, Pictures pictures, boolean first) throws IOException
    {
        final String prefix = pictures.prefix();
        writer.name(LAYERS_MEMBER).beginObject();
        writer.name(HORIZON).beginObject().name("kind").value("map");
        writer.name(DIVISOR).value(first ? 4 : 8).name(OFFSET)
              .value(first ? HORIZON_OFFSET_HIGH : HORIZON_OFFSET_LOW);
        writer.name("max").value(128).endObject();
        writer.name("list").beginArray();
        writer.beginObject().name("name").value(NAME_CLOUDS).name(IMAGE).value(prefix + NAME_CLOUDS + PNG);
        writer.name(ORDER).value(0).name(PLAYFIELD).value(2).name(PLANES).value(2);
        writer.name(PLACE).beginObject().name(ANCHOR).value(HORIZON).name(OFFSET).value(0);
        writer.name("stack").value("up").endObject();
        colors(writer, pictures.read(NAME_CLOUDS), 2, WRITTEN_NONE);
        writer.name("bands").beginArray();
        for (final int[] band : CLOUDS)
        {
            writer.beginObject().name(LINES).value(band[CLOUD_LINES]).name("row").value(band[CLOUD_ROW]);
            writer.name("speed").value(band[CLOUD_SPEED]).name(COUNTER).value(band[CLOUD_COUNTER]);
            writer.name(WRAP).value(WORLD1_WRAP).name(ORIGIN).value(SHIFT).endObject();
        }
        writer.endArray().endObject();
        writer.beginObject().name("name").value(NAME_MOUNTAINS).name(IMAGE).value(prefix + NAME_MOUNTAINS + PNG);
        writer.name(ORDER).value(1).name(PLAYFIELD).value(2).name(PLANES).value(PLANES_FRONT);
        place(writer, HORIZON, 0, MOUNTAIN_LINES);
        scroll(writer, WORLD1_WRAP, SHIFT, 1, 4);
        colors(writer, pictures.read(NAME_MOUNTAINS), PLANES_FRONT, WRITTEN_AT_TOP);
        writer.endObject();
        writer.endArray().endObject();
    }

    /**
     * Write the layers of world 4.
     * 
     * @param writer The writer.
     * @param pictures The pictures of the stage.
     * @throws IOException If a picture cannot be read.
     */
    private static void writeWorld4(JsonWriter writer, Pictures pictures) throws IOException
    {
        final String prefix = pictures.prefix();
        writer.name(LAYERS_MEMBER).beginObject();
        writer.name(HORIZON).beginObject().name("kind").value("map");
        writer.name(DIVISOR).value(4).name(OFFSET).value(HORIZON_OFFSET_HIGH).name("max").value(128).endObject();
        writer.name("list").beginArray();
        writer.beginObject().name("name").value(NAME_STARS).name(IMAGE).value(prefix + NAME_STARS + PNG);
        writer.name(ORDER).value(0).name(PLAYFIELD).value(2).name(PLANES).value(2);
        writer.name(PLACE).beginObject().name(ANCHOR).value(TOP).name(OFFSET).value(0);
        writer.name("end").value(HORIZON);
        writer.name("align").value("bottom").endObject();
        writer.name(SCROLL).beginObject().name(TERMS).beginArray().endArray();
        writer.name(WRAP).value(0).name(ORIGIN).value(STARS_SHIFT).endObject();
        colors(writer, pictures.read(NAME_STARS), 2, WRITTEN_NONE);
        writer.endObject();
        writer.beginObject().name("name").value("mountains-far").name(IMAGE).value(prefix + "mountains-far" + PNG);
        writer.name(ORDER).value(1).name(PLAYFIELD).value(2).name(PLANES).value(2);
        place(writer, HORIZON, 0, FAR_LINES);
        scroll(writer, 256, SHIFT, 1, 8);
        colors(writer, pictures.read("mountains_far"), 2, WRITTEN_FAR);
        writer.endObject();
        writer.beginObject().name("name").value("mountains-near").name(IMAGE).value(prefix + "mountains-near" + PNG);
        writer.name(ORDER).value(2).name(PLAYFIELD).value(2).name(PLANES).value(2);
        place(writer, HORIZON, FAR_LINES, NEAR_LINES);
        scroll(writer, 256, SHIFT, 1, 4);
        colors(writer, pictures.read("mountains_near"), 2, WRITTEN_NONE);
        writer.endObject();
        writer.endArray().endObject();
    }

    /**
     * Write the layers of the ride.
     * 
     * @param writer The writer.
     * @param pictures The pictures of the stage.
     * @throws IOException If a picture cannot be read.
     */
    private static void writeRide(JsonWriter writer, Pictures pictures) throws IOException
    {
        final String prefix = pictures.prefix();
        writer.name(LAYERS_MEMBER).beginObject();
        writer.name(HORIZON).beginObject().name("kind").value("ride").name("height").value(RIDE_HEIGHT);
        writer.name("numerator").value(100);
        writer.name("denominator").value(RIDE_DENOMINATOR).name(OFFSET).value(RIDE_OFFSET)
              .name("max").value(128).endObject();
        writer.name("camera").beginObject().name(COUNTER).value(CAMERA_COUNTER).endObject();
        writer.name("list").beginArray();
        int order = writeTreetops(writer, pictures);
        writer.beginObject().name("name").value("band").name("color").value("233");
        writer.name(ORDER).value(order).name(PLAYFIELD).value(2).name(PLANES).value(2);
        order++;
        place(writer, RIDE_U, 0, 64);
        writer.endObject();
        writer.beginObject().name("name").value("wood").name(IMAGE).value(prefix + "wood" + PNG);
        writer.name(ORDER).value(order).name(PLAYFIELD).value(2).name(PLANES).value(PLANES_FRONT);
        order++;
        place(writer, RIDE_U, 64, 0);
        scroll(writer, 256, 0, 1, 2);
        colors(writer, pictures.read("wood" + RAW), PLANES_FRONT, WRITTEN_AT_TOP);
        writer.endObject();
        mount(writer, "mount-upper", prefix, order, MOUNT_UPPER_OFFSET, MOUNT_UPPER_FOLLOW);
        order++;
        mount(writer, "mount-lower", prefix, order, -64, MOUNT_LOWER_FOLLOW);
        order++;
        writer.beginObject().name("name").value(GROUND).name(IMAGE).value(prefix + GROUND + PNG);
        writer.name(ORDER).value(order).name(PLAYFIELD).value(1).name(PLANES).value(PLANES_FRONT);
        order++;
        place(writer, RIDE_H, -64, 0);
        scroll(writer, 256, 0, 1, 1, 1, RIDE_GROUND_DENOMINATOR);
        writer.endObject();
        writer.beginObject().name("name").value(NAME_FOREGROUND).name(IMAGE).value(prefix + NAME_FOREGROUND + PNG);
        writer.name(ORDER).value(order).name(PLAYFIELD).value(2).name(PLANES).value(PLANES_FRONT);
        place(writer, "ride-foreground", 0, 0);
        scroll(writer, 256, 0, 1, 1, 1, RIDE_FOREGROUND_DENOMINATOR);
        colors(writer, pictures.read(NAME_FOREGROUND), PLANES_FRONT, WRITTEN_AT_TOP);
        writer.endObject();
        writer.endArray().endObject();
    }

    /**
     * Write the treetops of the ride, from the farthest, stacked upward from {@code horizon + 64}.
     * 
     * @param writer The writer, in the list of the layers.
     * @param pictures The pictures of the stage.
     * @return The order of the next layer.
     * @throws IOException If a picture cannot be read.
     */
    private static int writeTreetops(JsonWriter writer, Pictures pictures) throws IOException
    {
        int order = 0;
        int up = 0;
        for (int i = TREETOPS.length - 1; i >= 0; i--)
        {
            up += TREETOPS[i][1];
        }
        for (int i = TREETOPS.length - 1; i >= 0; i--)
        {
            final int[] treetops = TREETOPS[i];
            writer.beginObject().name("name").value("treetops-" + treetops[0]);
            writer.name(IMAGE).value(pictures.prefix() + "treetops" + treetops[0] + PNG);
            writer.name(ORDER).value(order).name(PLAYFIELD).value(2).name(PLANES).value(2);
            order++;
            place(writer, RIDE_U, -up, treetops[1]);
            scroll(writer, 64, 0, treetops[2], 100);
            colors(writer, pictures.read("treetops" + treetops[0] + RAW), 2, WRITTEN_NONE);
            writer.endObject();
            up -= treetops[1];
        }
        return order;
    }

    /**
     * Write a part of the mount, drawn as sprites at the line {@code h + offset - s}, {@code s} its lower height.
     * 
     * @param writer The writer.
     * @param name The name of the layer.
     * @param prefix The prefix of the pictures.
     * @param order The order of the layer.
     * @param offset The offset from {@code h}.
     * @param follow The offset from the hero.
     */
    private static void mount(JsonWriter writer, String name, String prefix, int order, int offset, int follow)
    {
        writer.beginObject().name("name").value(name).name(IMAGE).value(prefix + name + PNG);
        writer.name(ORDER).value(order).name(PLAYFIELD).value(0).name(PLANES).value(4);
        place(writer, RIDE_H, offset, 0);
        writer.name("frames").value(MOUNT_FRAMES).name(SCROLL).beginObject().name(TERMS).beginArray();
        term(writer, 1, 8);
        writer.endArray().name(WRAP).value(MOUNT_FRAMES).name(ORIGIN).value(0).endObject();
        writer.name("follow").value(follow).endObject();
    }

    /**
     * Write the strip of 5_e, drawn above the ground with the picture of the ride.
     * 
     * @param writer The writer.
     */
    private static void writeStrip(JsonWriter writer)
    {
        writer.name(LAYERS_MEMBER).beginObject();
        writer.name("camera").beginObject().name(COUNTER).value(CAMERA_COUNTER).endObject();
        writer.name("list").beginArray();
        writer.beginObject().name("name").value("strip").name(IMAGE).value("5-1-fakeground" + PNG);
        writer.name(ORDER).value(0).name(PLAYFIELD).value(1).name(PLANES).value(PLANES_FRONT);
        place(writer, RIDE_H, STRIP_OFFSET, 0);
        scroll(writer, 16, 0, 1, 1);
        writer.endObject();
        writer.endArray().endObject();
    }

    /**
     * Write the 2.5D ground: marsh or lava.
     * 
     * @param writer The writer.
     * @param pictures The pictures of the stage.
     * @param part The part of the name of the picture: {@code marsh} or {@code lava}.
     * @param original The folder of the original.
     * @throws IOException If the table or the picture cannot be read.
     */
    private static void writeGround(JsonWriter writer, Pictures pictures, String part, Path original)
            throws IOException
    {
        final Path table = original.resolve("tables/marsh_period.tsv");
        final List<String> lines = Files.readAllLines(table, StandardCharsets.UTF_8);
        writer.name(GROUND).beginObject();
        writer.name(IMAGE).value(pictures.prefix() + part + PNG);
        colors(writer, pictures.read(part), 2, WRITTEN_AT_TOP);
        place(writer, HORIZON, MOUNTAIN_LINES, GROUND_LINES);
        scroll(writer, 128, GROUND_SHIFT, 1, 2);
        writer.name(DIVISOR).value(256);
        writer.name("periods").beginArray();
        for (int i = 1; i < lines.size(); i++)
        {
            if (!lines.get(i).isBlank())
            {
                writer.value(Integer.parseInt(lines.get(i).split("\t")[1]));
            }
        }
        writer.endArray().endObject();
    }

    /**
     * Write the colours of a picture of the second playfield: the colours of its indexes 1 and up, which are also the
     * values of the registers 9 and up (copper.md, "Second playfield: colours and planes"), and the lines before its
     * first line where the layer writes them in the registers, if it does: else the list of the background gives
     * them. When two indexes that the pixels use share a colour, {@code keys} gives the colours of the indexes 1 and up
     * in the picture of the theme ({@link LayerKeys}), by which the game finds the index of a pixel.
     * 
     * @param writer The writer, in the object of the layer.
     * @param picture The picture.
     * @param planes The planes of the layer: {@code 2^planes - 1} colours.
     * @param written The lines before its first line where it writes them, {@link #WRITTEN_NONE} if it does not.
     */
    private static void colors(JsonWriter writer, IndexedPicture picture, int planes, int written)
    {
        final int[] palette = picture.getPalette();
        final int count = (1 << planes) - 1;
        if (palette.length <= count)
        {
            throw new IllegalArgumentException("Too few colours in a picture of " + planes + " planes");
        }
        writer.name("colors").beginArray();
        for (int i = 1; i <= count; i++)
        {
            writer.value(color(palette[i]));
        }
        writer.endArray();
        final int[] keys = LayerKeys.of(picture);
        if (!Arrays.equals(keys, 1, count + 1, palette, 1, count + 1))
        {
            writer.name("keys").beginArray();
            for (int i = 1; i <= count; i++)
            {
                writer.value(color(keys[i]));
            }
            writer.endArray();
        }
        if (written != WRITTEN_NONE)
        {
            writer.name("written").value(written);
        }
    }

    /**
     * Get the text of a colour: three digits when it is a colour of the Amiga, else six.
     * 
     * @param rgb The colour, {@code 0xRRGGBB}.
     * @return The text, lowercase.
     */
    static String color(int rgb)
    {
        final StringBuilder digits = new StringBuilder(CHANNELS);
        boolean amiga = true;
        for (int channel = CHANNELS - 1; channel >= 0; channel--)
        {
            final int value = rgb >> channel * CHANNEL_BITS & CHANNEL;
            amiga &= value % REPEATED == 0;
            digits.append(Integer.toHexString(value / REPEATED));
        }
        return amiga ? digits.toString() : String.format("%06x", Integer.valueOf(rgb));
    }

    /**
     * Write the place of a layer.
     * 
     * @param writer The writer.
     * @param anchor The anchor.
     * @param offset The offset from the anchor, in lines.
     * @param lines The number of lines, 0 for down to the end of the view.
     */
    private static void place(JsonWriter writer, String anchor, int offset, int lines)
    {
        writer.name(PLACE).beginObject().name(ANCHOR).value(anchor).name(OFFSET).value(offset);
        if (lines > 0)
        {
            writer.name(LINES).value(lines);
        }
        writer.endObject();
    }

    /**
     * Write the scroll of a layer.
     * 
     * @param writer The writer.
     * @param wrap The width of the repetition, in pixels.
     * @param origin The pixel of the picture shown first at the camera 0.
     * @param fractions The terms of the position, each a numerator and a denominator.
     */
    private static void scroll(JsonWriter writer, int wrap, int origin, int... fractions)
    {
        writer.name(SCROLL).beginObject().name(TERMS).beginArray();
        for (int i = 0; i < fractions.length; i += 2)
        {
            term(writer, fractions[i], fractions[i + 1]);
        }
        writer.endArray().name(WRAP).value(wrap).name(ORIGIN).value(origin).endObject();
    }

    /**
     * Write a term of a scroll.
     * 
     * @param writer The writer.
     * @param numerator The numerator.
     * @param denominator The denominator.
     */
    private static void term(JsonWriter writer, int numerator, int denominator)
    {
        writer.beginObject().name("num").value(numerator).name("den").value(denominator).endObject();
    }

    /**
     * Create the helper, never used.
     */
    private Layers()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * The pictures of the layers of a stage.
     * 
     * @param folder The folder of the pictures in the original.
     * @param source The prefix of their names in the original, {@code 1_1-} for example.
     * @param prefix The prefix of their names in the theme folder, {@code 1-1-} for example.
     */
    private record Pictures(Path folder, String source, String prefix)
    {
        /**
         * Read a picture of the original.
         * 
         * @param part The part of its name after the prefix, without extension, as in the original.
         * @return The picture.
         * @throws IOException If the picture cannot be read.
         */
        IndexedPicture read(String part) throws IOException
        {
            return IndexedPicture.read(folder.resolve(source + part + PNG));
        }
    }
    // CHECKSTYLE ON: LineLength|MagicNumber|MultipleStringLiterals|ExecutableStatementCount
}
