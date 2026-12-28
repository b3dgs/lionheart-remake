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
package com.b3dgs.lionheart.convert.picture;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.picture.HeroFrames.Frame;
import com.b3dgs.lionheart.convert.picture.HeroFrames.Trail;
import com.b3dgs.lionheart.core.Rgb12;

/**
 * The data files of the hero: the sheets ({@code lionengine.sheet}), the table of the pictures
 * ({@code lionheart.hero-frames}) and the strokes ({@code lionheart.hero-strokes}).
 */
final class HeroData
{
    /** Duration of a step of the original in seconds is 1 / this. */
    private static final double STEPS = 50.0;
    /** Version of the table of the pictures. */
    private static final int FRAMES_VERSION = 2;
    /** Duration of a picture of a pose, in steps. */
    private static final int POSE_STEPS = 4;
    /** Width of a picture of two columns, taken away to get the shift of the mirror. */
    private static final int MIRROR_WIDTH = 32;
    /** Pixels between {@code heroX} and the axis of the mirror. */
    private static final int HERO_TO_AXIS = 18;
    /** Number of colours of the sword trail. */
    private static final int TRAIL_COLORS = 3;
    /** Digits of the number of a sword level. */
    private static final int HEX = 16;
    /** Number of values of a component. */
    private static final int COMPONENT = 256;
    /** Name of the member of the format. */
    private static final String FORMAT = "format";
    /** Name of the member of the version. */
    private static final String VERSION = "version";
    /** Name of the member of the frames. */
    private static final String FRAMES = "frames";
    /** Name of the member of the height. */
    private static final String HEIGHT = "height";
    /** Name of the member of the left offset. */
    private static final String LEFT = "left";
    /** Name of the member of the right offset. */
    private static final String RIGHT = "right";
    /** Name of the member of the comment. */
    private static final String COMMENT = "comment";
    /** Name of the member of the horizontal offsets. */
    private static final String X = "x";
    /** Name of the member of the vertical offset. */
    private static final String Y = "y";
    /** Name of the member of the picture. */
    private static final String PICTURE = "picture";
    /** Name of the member of the columns. */
    private static final String COLUMNS = "columns";
    /** Name of the member of the horizontal pivot. */
    private static final String PIVOT_X = "pivotX";
    /** Name of the member of the vertical pivot. */
    private static final String PIVOT_Y = "pivotY";
    /** Prefix of the name of the animation of a stroke. */
    private static final String STROKE = "stroke-";
    /** Value of an animation that plays once. */
    private static final String ONCE = "once";
    /** Value of an animation that loops. */
    private static final String LOOP = "loop";
    /** Colours of the first three palette entries by sword level, 3 digits RGB each. */
    private static final String[] SWORDS =
    {
        "9A9 787 666", "4B6 290 060", "DC0 980 760", "FD0 F60 F30",
    };
    /** Poses: file of the original, name of the animation, how it plays. */
    private static final String[] POSES =
    {
        "running;run;loop", "standing;stand;once", "jumping;jump;once", "sliding;slide;once", "wackeln;totter;loop",
        "handling;hang;once", "swinging;swing;loop", "klettern;climb;loop", "kneeling;kneel;once",
        "get_ready;ready;once", "die;die;once", "happy;happy;once", "hero_riding;ride;loop", "hero_flying;fly;loop",
        "fly_attack;fly-attack;once",
    };
    /** Index of the field of the name of an animation in a pose. */
    private static final int POSE_NAME = 1;
    /** Index of the field of the way an animation plays in a pose. */
    private static final int POSE_LOOP = 2;

    /**
     * Write a sheet of the hero.
     * 
     * @param image The key of the image.
     * @param sheet The sheet.
     * @param palette The palette of the pictures.
     * @param frames The pictures, or {@code null} for a sheet without animations.
     * @return The bytes.
     */
    static byte[] sheet(String image, HeroPictures.Sheet sheet, int[] palette, Map<Integer, Frame> frames)
    {
        final HeroPictures.Cell cell = sheet.cell();
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value("lionengine.sheet");
        writer.name(VERSION).value(1);
        writer.name("image").value(image);
        writer.name("cellWidth").value(cell.width());
        writer.name("cellHeight").value(cell.height());
        writer.name(COLUMNS).value(sheet.grid().columns());
        writer.name("rows").value(sheet.grid().rows());
        writer.name(PIVOT_X).value(cell.pivotX());
        writer.name(PIVOT_Y).value(cell.pivotY());
        if (frames != null)
        {
            writer.name("animations").beginObject();
            poses(writer, sheet, frames);
            for (final Strokes.Stroke stroke : Strokes.all())
            {
                animation(writer,
                          sheet,
                          STROKE + stroke.name(),
                          stroke.runs().stream().map(Strokes.Run::picture).toList(),
                          stroke.runs().stream().map(Strokes.Run::steps).toList(),
                          ONCE);
            }
            writer.endObject();
        }
        writer.name("templates").beginObject();
        templates(writer, palette);
        writer.endObject();
        writer.name(COMMENT)
              .value("Cells: the pictures of the table of the original, their numbers in frames.json. Pivot: line"
                     + " of heroY, 18 pixels right of heroX. Converted from original/hero, never edited");
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Write the animation of each pose.
     * 
     * @param writer The writer.
     * @param sheet The sheet, that has the animations of its pictures.
     * @param frames The pictures.
     */
    private static void poses(JsonWriter writer, HeroPictures.Sheet sheet, Map<Integer, Frame> frames)
    {
        for (final String pose : POSES)
        {
            final String[] fields = pose.split(";");
            final List<Integer> stages = new ArrayList<>();
            for (final Frame frame : frames.values())
            {
                if (frame.file().equals(fields[0]))
                {
                    stages.add(frame.stage());
                }
            }
            animation(writer,
                      sheet,
                      fields[POSE_NAME],
                      stages,
                      stages.stream().map(s -> POSE_STEPS).toList(),
                      fields[POSE_LOOP]);
        }
    }

    /**
     * Write an animation, nothing when the sheet has none of its pictures.
     * 
     * @param writer The writer.
     * @param sheet The sheet.
     * @param name The name.
     * @param pictures The numbers of the pictures in the table.
     * @param steps The duration of each cell in steps of 1/50 second.
     * @param loop {@code loop} or {@code once}.
     * @throws IllegalStateException If the sheet has only some of the pictures.
     */
    private static void animation(JsonWriter writer,
                                  HeroPictures.Sheet sheet,
                                  String name,
                                  List<Integer> pictures,
                                  List<Integer> steps,
                                  String loop)
    {
        final List<Integer> cells = pictures.stream().map(sheet::getCell).filter(cell -> cell >= 0).toList();
        if (cells.isEmpty())
        {
            return;
        }
        if (cells.size() != pictures.size())
        {
            throw new IllegalStateException("Animation " + name + ": pictures in two sheets");
        }
        writer.name(name).beginObject();
        writer.name(FRAMES).beginArray();
        for (final int cell : cells)
        {
            writer.value(cell);
        }
        writer.endArray();
        writer.name("frameDuration").value(Collections.min(steps) / STEPS);
        writer.name("frameDurations").beginArray();
        for (final int step : steps)
        {
            writer.value(step / STEPS);
        }
        writer.endArray();
        writer.name(LOOP).value(loop);
        writer.endObject();
    }

    /**
     * Write the templates of the sword levels: the first three colours of the palette to those of each level.
     * 
     * @param writer The writer.
     * @param palette The palette of the pictures.
     */
    private static void templates(JsonWriter writer, int[] palette)
    {
        for (int level = 0; level < SWORDS.length; level++)
        {
            final int[] colors = getSwordColors(level + 1);
            writer.name("sword-" + (level + 1)).beginObject();
            for (int i = 0; i < TRAIL_COLORS; i++)
            {
                writer.name(hex(palette[i + 1])).value(hex(colors[i]));
            }
            writer.endObject();
        }
    }

    /**
     * Get the colours of a level of the sword.
     * 
     * @param level The level, from 1.
     * @return Its three colours, the lightest first, {@code 0xRRGGBB}.
     */
    static int[] getSwordColors(int level)
    {
        return Arrays.stream(SWORDS[level - 1].split(" ")).mapToInt(HeroData::expand).toArray();
    }

    /**
     * Expand a colour of three digits.
     * 
     * @param digits The digits, red, green and blue, 0 to F.
     * @return The RGB value, each digit repeated: {@code FD0} gives {@code FFDD00}.
     */
    private static int expand(String digits)
    {
        int rgb = 0;
        for (final char digit : digits.toCharArray())
        {
            rgb = rgb * COMPONENT + Rgb12.widen(Character.digit(digit, HEX));
        }
        return rgb;
    }

    /**
     * Get a colour as text.
     * 
     * @param rgb The RGB value.
     * @return The colour as {@code #RRGGBB}.
     */
    private static String hex(int rgb)
    {
        return String.format("#%06X", rgb);
    }

    /**
     * Write the table of the pictures.
     * 
     * @param frames The pictures.
     * @param bodies The sheets of the bodies.
     * @param trail The sheet of the trails.
     * @return The bytes.
     */
    static byte[] frames(Map<Integer, Frame> frames, List<HeroPictures.Sheet> bodies, HeroPictures.Sheet trail)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value("lionheart.hero-frames");
        writer.name(VERSION).value(FRAMES_VERSION);
        writer.name("heroToPivot").value(HERO_TO_AXIS);
        writer.name(COMMENT)
              .value("sheet and cell: where the body of the picture is. trailCell: the cell of hero-trail.json with its"
                     + " trail, for a picture that has one. Pixels, y down. x and y are the offsets"
                     + " of the table of the original: the box of a picture is"
                     + " 16 x columns wide, its bottom is heroY + y, its left is heroX + 2 + x. They are already in"
                     + " the pixels of the cell; mirror is the shift to the right to apply to the mirrored picture"
                     + " to be where the original puts it looking left");
        writer.name(FRAMES).beginArray();
        for (final Frame frame : frames.values())
        {
            frame(writer, frame, bodies, trail);
        }
        writer.endArray();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Write a picture of the table.
     * 
     * @param writer The writer.
     * @param frame The picture.
     * @param bodies The sheets of the bodies.
     * @param trail The sheet of the trails.
     */
    private static void frame(JsonWriter writer,
                              Frame frame,
                              List<HeroPictures.Sheet> bodies,
                              HeroPictures.Sheet trail)
    {
        writer.beginObject();
        writer.name(PICTURE).value(frame.stage());
        for (final HeroPictures.Sheet sheet : bodies)
        {
            if (sheet.getCell(frame.stage()) >= 0)
            {
                writer.name("sheet").value(sheet.name());
                writer.name("cell").value(sheet.getCell(frame.stage()));
            }
        }
        if (trail.getCell(frame.stage()) >= 0)
        {
            writer.name("trailCell").value(trail.getCell(frame.stage()));
        }
        writer.name("file").value(frame.file());
        writer.name(COLUMNS).value(frame.columns());
        writer.name(HEIGHT).value(frame.height());
        writer.name(X).beginObject();
        writer.name(LEFT).value(frame.left());
        writer.name(RIGHT).value(frame.right());
        writer.endObject();
        writer.name(Y).value((long) frame.y() - HeroFrames.NO_OFFSET);
        writer.name("mirror").value((long) frame.left() + frame.right() + frame.boxWidth() - MIRROR_WIDTH);
        writer.name("trails").beginArray();
        for (final Trail box : frame.trails())
        {
            writer.beginObject();
            writer.name(X).beginObject();
            writer.name(LEFT).value(box.left());
            writer.name(RIGHT).value(box.right());
            writer.endObject();
            writer.name(Y).value(box.y());
            writer.name(HEIGHT).value(box.height());
            writer.endObject();
        }
        writer.endArray();
        writer.endObject();
    }

    /**
     * Write the strokes.
     * 
     * @param frames The pictures.
     * @return The bytes.
     */
    static byte[] strokes(Map<Integer, Frame> frames)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value("lionheart.hero-strokes");
        writer.name(VERSION).value(1);
        writer.name(COMMENT)
              .value("Steps of 1/50 second. runs: the picture of frames.json shown for a number of steps, and whether"
                     + " the sword trail of that picture is drawn (false for a picture without one, or for a stroke"
                     + " that is coming back)");
        writer.name("strokes").beginArray();
        for (final Strokes.Stroke stroke : Strokes.all())
        {
            writer.beginObject();
            writer.name("number").value(stroke.number());
            writer.name("name").value(stroke.name());
            writer.name("animation").value(STROKE + stroke.name());
            writer.name("strength").value(stroke.strength());
            writer.name("length").value(stroke.length());
            writer.name("hitFrom").value(stroke.hitFrom());
            writer.name("hitTo").value(stroke.hitTo());
            writer.name("counter").value(stroke.counter());
            writer.name("runs").beginArray();
            for (final Strokes.Run run : stroke.runs())
            {
                writer.beginObject();
                writer.name(PICTURE).value(run.picture());
                writer.name("steps").value(run.steps());
                writer.name("trail").value(!run.star() && !frames.get(run.picture()).trails().isEmpty());
                writer.endObject();
            }
            writer.endArray();
            writer.endObject();
        }
        writer.endArray();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Create the helper, never used.
     */
    private HeroData()
    {
        throw new UnsupportedOperationException();
    }
}
