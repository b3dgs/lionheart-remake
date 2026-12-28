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

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.Tables;
import com.b3dgs.lionheart.convert.picture.IndexedPicture;
import com.b3dgs.lionheart.convert.picture.SheetGrid;
import com.b3dgs.lionheart.core.Scale;

/**
 * The sheets of the boss of the Desert (docs/remake/desert.md, "Boss"), from {@code original/desert/boss}: one sheet
 * for each of the 14 parts of {@code parts.tsv}, its pictures looking left then the same turned to the
 * right, with an animation of each move of {@code animations.tsv} and the place of the corner of its
 * picture at each frame in its offsets file, from the middle of the feet on the ground line; three sheets of boxes
 * without picture that follow the parts, the head (the box of the skull) and the two claws (the box at the tip of each
 * hand); and the thrown bone.
 */
final class BossFiles
{
    /** Start of the name of the sheet of a part. */
    static final String PREFIX = "boss-";
    /** Sheet of the thrown bone. */
    static final String SHOT = "lobbed-shot";
    /** Sheet of the head: the box of the skull. */
    static final String HEAD = "head";
    /** Sheet of the claw of the far hand. */
    static final String CLAW_FAR = "claw-far";
    /** Sheet of the claw of the near hand. */
    static final String CLAW = "claw";
    /** Animation of the stand, again and again. */
    static final String STAND = "stand";
    /** Animation of the walk, again and again. */
    static final String WALK = "walk";
    /** Animation of the death, a picture each {@value #DIE_STEPS} steps. */
    static final String DIE = "die";
    /** Animation of the thrown bone, again and again. */
    static final String MOVE = "move";
    /** The moves of {@code animations.tsv}, in the order of the sheets. */
    static final List<String> MODES = List.of("assemble", STAND, WALK, "slam", "spit", "hurt", "fall", DIE);
    /** The table of the parts. */
    private static final String PARTS = "parts.tsv";
    /** Separator of the words of a cell of {@code animations.tsv}. */
    private static final String SPACE = " ";
    /** The far hand. */
    private static final String HAND_FAR = "hand-far";
    /** The near hand. */
    private static final String HAND = "hand";
    /** Member of the animations. */
    private static final String ANIMATIONS = "animations";
    /** Member of the format. */
    private static final String FORMAT = "format";
    /** Member of the version. */
    private static final String VERSION = "version";
    /** Steps of a picture of the death. */
    static final int DIE_STEPS = 2;
    /** Distance of the middle of the box of a claw from the point of the picture of its hand, pixels. */
    static final int CLAW_DISTANCE = 20;
    /** Size of the box of a claw, pixels. */
    static final int CLAW_BOX = 24;
    /** Distance from the point under which a pixel of a hand is not a claw, pixels. */
    static final int CLAW_NEAR = 12;
    /** Shift of the box of the skull looking right, so that it is the mirror of the box looking left, pixels. */
    static final int SKULL_SHIFT = 2;
    /** Size of the picture without pixel of the boxes, pixels. */
    static final int BOX_SIZE = 96;
    /** Pictures of the thrown bone. */
    static final int SHOT_PICTURES = 8;
    /** Steps of each picture of the thrown bone. */
    static final int SHOT_STEPS = 3;
    /** The picture without pixel of the boxes. */
    static final String BOX = PREFIX + "box";
    /** Extension of a picture. */
    private static final String PNG = ".png";
    /** Extension of a JSON file. */
    private static final String JSON = ".json";
    /** End of the name of an offsets file. */
    private static final String OFFSETS = "-offsets";
    /** Separator of the part looking left. */
    private static final String LEFT = "-2";
    /** Column of the width in {@code parts.tsv}. */
    private static final int WIDTH = 1;
    /** Column of the height. */
    private static final int HEIGHT = 2;
    /** Column of the pictures. */
    private static final int PICTURES = 3;
    /** Column of the point x. */
    private static final int POINT_X = 4;
    /** Column of the point y. */
    private static final int POINT_Y = 5;
    /** Column of the places in {@code animations.tsv}. */
    private static final int PLACES = 3;
    /** Name of the member of the loop. */
    private static final String LOOP = "loop";
    /** End of the comment of a sheet. */
    private static final String CONVERTED = " Pivot: top left corner of the cell. Converted from original/desert, never"
                                            + " edited";

    /**
     * Private constructor.
     */
    private BossFiles()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Get the parts in the order they are drawn, from the back to the front, then the head and the claws.
     *
     * @param original The folder {@code original}.
     * @return The names of the sheets, without {@value #PREFIX}.
     * @throws IOException If the table cannot be read.
     */
    static List<String> getParts(Path original) throws IOException
    {
        final List<String> parts = new ArrayList<>();
        parts.add(HEAD);
        for (final String[] row : Tables.rows(folder(original).resolve(PARTS)))
        {
            parts.add(row[0]);
        }
        parts.add(CLAW_FAR);
        parts.add(CLAW);
        return parts;
    }

    /**
     * Get the folder of the boss.
     *
     * @param original The folder {@code original}.
     * @return The folder.
     */
    private static Path folder(Path original)
    {
        return original.resolve(DesertConverter.NAME).resolve("boss");
    }

    /**
     * Write the sheets of the boss.
     *
     * @param original The folder {@code original}.
     * @param files The files written, by path.
     * @throws IOException If a picture or a table cannot be read.
     */
    static void write(Path original, Map<String, byte[]> files) throws IOException
    {
        final Path boss = folder(original);
        final Map<String, Part> parts = new LinkedHashMap<>();
        for (final String[] row : Tables.rows(boss.resolve(PARTS)))
        {
            parts.put(row[0],
                      new Part(row[0],
                               Integer.parseInt(row[WIDTH]),
                               Integer.parseInt(row[HEIGHT]),
                               Integer.parseInt(row[PICTURES]),
                               Integer.parseInt(row[POINT_X]),
                               Integer.parseInt(row[POINT_Y]),
                               IndexedPicture.read(boss.resolve(row[0] + PNG))));
        }
        final Map<String, Map<String, int[][]>> moves = new LinkedHashMap<>();
        for (final String[] row : Tables.rows(boss.resolve("animations.tsv")))
        {
            final String[] pictures = row[2].split(SPACE);
            final String[] places = row[PLACES].split(SPACE);
            final int[][] frames = new int[pictures.length][];
            for (int i = 0; i < frames.length; i++)
            {
                final String[] place = places[i].split(",");
                frames[i] = new int[]
                {
                    Integer.parseInt(pictures[i]), Integer.parseInt(place[0]), Integer.parseInt(place[1])
                };
            }
            moves.computeIfAbsent(row[0], key -> new LinkedHashMap<>()).put(row[1], frames);
        }
        final IndexedPicture box = new IndexedPicture(BOX_SIZE,
                                                      BOX_SIZE,
                                                      parts.values().iterator().next().picture().getPalette(),
                                                      0);
        files.put(MonsterFiles.SPRITES + BOX + PNG, box.toPng());
        for (final Part part : parts.values())
        {
            writePart(part, moves.get(part.name()), files);
        }
        final Part skull = parts.get("skull");
        writeBox(HEAD, skull, moves.get(skull.name()), null, files);
        writeBox(CLAW_FAR, parts.get(HAND_FAR), moves.get(HAND_FAR), getTips(parts.get(HAND_FAR)), files);
        writeBox(CLAW, parts.get(HAND), moves.get(HAND), getTips(parts.get(HAND)), files);
        writeShot(IndexedPicture.read(boss.resolve("bone.png")), files);
    }

    /**
     * Get the middle of the box of the claws of each picture of a hand: the point of the picture plus
     * {@value #CLAW_DISTANCE} pixels toward the middle of the pixels of the claws, those further than
     * {@value #CLAW_NEAR} pixels from the point on the side away from the end of the bone (its farthest pixel).
     *
     * @param hand The hand.
     * @return The middle of each picture looking left, x then y, pixels of the picture.
     */
    static int[][] getTips(Part hand)
    {
        final int[][] tips = new int[hand.pictures()][];
        for (int p = 0; p < tips.length; p++)
        {
            double farX = 0.0;
            double farY = 0.0;
            for (int i = 0; i < hand.width() * hand.height(); i++)
            {
                final int column = i % hand.width();
                final int row = i / hand.width();
                final double x = column + 0.5 - hand.pointX();
                final double y = row + 0.5 - hand.pointY();
                if (!hand.picture().isTransparent(p * hand.width() + column, row)
                    && x * x + y * y > farX * farX + farY * farY)
                {
                    farX = x;
                    farY = y;
                }
            }
            double sumX = 0.0;
            double sumY = 0.0;
            for (int i = 0; i < hand.width() * hand.height(); i++)
            {
                final int column = i % hand.width();
                final int row = i / hand.width();
                final double x = column + 0.5 - hand.pointX();
                final double y = row + 0.5 - hand.pointY();
                if (!hand.picture().isTransparent(p * hand.width() + column, row)
                    && Math.hypot(x, y) > CLAW_NEAR
                    && x * farX + y * farY < 0.0)
                {
                    sumX += x;
                    sumY += y;
                }
            }
            final double length = Math.hypot(sumX, sumY);
            tips[p] = new int[]
            {
                (int) Math.round(hand.pointX() + CLAW_DISTANCE * sumX / length),
                (int) Math.round(hand.pointY() + CLAW_DISTANCE * sumY / length)
            };
        }
        return tips;
    }

    /**
     * Write the sheet of a part: its pictures looking left, then turned to the right, and its offsets.
     *
     * @param part The part.
     * @param moves The frames of each move: picture, x, y of the corner looking left.
     * @param files The files written, by path.
     * @throws IOException If the picture cannot be written.
     */
    private static void writePart(Part part, Map<String, int[][]> moves, Map<String, byte[]> files)
        throws IOException
    {
        final int cells = 2 * part.pictures();
        final SheetGrid grid = SheetGrid.of(cells, part.width(), part.height());
        final IndexedPicture sheet = grid.arrange(turn(part), part.width(), part.height(), getAll(cells));
        final String name = PREFIX + part.name();
        final String image = MonsterFiles.SPRITES + name + PNG;
        files.put(image, sheet.toPng());
        final Map<String, int[]> frames = new LinkedHashMap<>();
        final Map<String, int[][]> offsets = new LinkedHashMap<>();
        for (final String mode : MODES)
        {
            final int[][] move = moves.get(mode);
            final int[] right = new int[move.length];
            final int[] left = new int[move.length];
            final int[][] rightPlaces = new int[move.length][];
            final int[][] leftPlaces = new int[move.length][];
            for (int i = 0; i < move.length; i++)
            {
                right[i] = part.pictures() + move[i][0];
                left[i] = move[i][0];
                rightPlaces[i] = new int[]
                {
                    -move[i][1] - part.width(), move[i][2]
                };
                leftPlaces[i] = new int[]
                {
                    move[i][1], move[i][2]
                };
            }
            frames.put(mode, right);
            frames.put(mode + LEFT, left);
            offsets.put(mode, rightPlaces);
            offsets.put(mode + LEFT, leftPlaces);
        }
        files.put(MonsterFiles.SPRITES + name + JSON,
                  writeSheet(image,
                             new int[]
                             {
                                 part.width(), part.height(), grid.columns(), grid.rows()
                             },
                             frames,
                             "Cells: original/desert/boss/" + part.name() + ".png looking left, then the same turned"
                                     + " to the right. Animations: a move of animations.tsv, part 0 looking right,"
                                     + " part 1 looking left." + CONVERTED));
        files.put(MonsterFiles.SPRITES + name + OFFSETS + JSON, writeOffsets(offsets));
    }

    /**
     * Get every cell of a sheet.
     *
     * @param count The number of cells.
     * @return The numbers, from 0.
     */
    private static int[] getAll(int count)
    {
        return IntStream.range(0, count).toArray();
    }

    /**
     * Draw the pictures of a part looking left, then under them the same turned to the right.
     *
     * @param part The part.
     * @return The picture of the sheet.
     */
    private static IndexedPicture turn(Part part)
    {
        final IndexedPicture strip = part.picture();
        final IndexedPicture sheet = new IndexedPicture(strip.getWidth(),
                                                        2 * part.height(),
                                                        strip.getPalette(),
                                                        strip.getTransparent());
        sheet.copy(strip, 0, 0, strip.getWidth(), part.height(), 0, 0);
        for (int i = 0; i < strip.getWidth() * part.height(); i++)
        {
            final int x = i % strip.getWidth();
            final int y = i / strip.getWidth();
            sheet.set(x / part.width() * part.width() + part.width() - 1 - x % part.width(),
                      part.height() + y,
                      strip.get(x, y));
        }
        return sheet;
    }

    /**
     * Write the sheet of a box that follows a part, without picture: the box of the skull, or of the claws of a hand.
     *
     * @param name The name of the sheet, after {@value #PREFIX}.
     * @param part The part it follows.
     * @param moves The frames of each move of the part.
     * @param tips The middle of the box of the claws in each picture looking left, {@code null} for the skull.
     * @param files The files written, by path.
     */
    private static void writeBox(String name, Part part, Map<String, int[][]> moves, int[][] tips,
                                 Map<String, byte[]> files)
    {
        final Map<String, int[]> frames = new LinkedHashMap<>();
        final Map<String, int[][]> offsets = new LinkedHashMap<>();
        final int half = CLAW_BOX / 2;
        for (final String mode : MODES)
        {
            final int[][] move = moves.get(mode);
            final int[][] rightPlaces = new int[move.length][];
            final int[][] leftPlaces = new int[move.length][];
            for (int i = 0; i < move.length; i++)
            {
                final int x = move[i][1];
                final int y = move[i][2];
                if (tips == null)
                {
                    rightPlaces[i] = new int[]
                    {
                        -x - part.width() + SKULL_SHIFT, y
                    };
                    leftPlaces[i] = new int[]
                    {
                        x, y
                    };
                }
                else
                {
                    final int[] tip = tips[move[i][0]];
                    rightPlaces[i] = new int[]
                    {
                        -x - tip[0] - half, y + tip[1] - half
                    };
                    leftPlaces[i] = new int[]
                    {
                        x + tip[0] - half, y + tip[1] - half
                    };
                }
            }
            frames.put(mode, new int[move.length]);
            frames.put(mode + LEFT, new int[move.length]);
            offsets.put(mode, rightPlaces);
            offsets.put(mode + LEFT, leftPlaces);
        }
        final String sheet = PREFIX + name;
        files.put(MonsterFiles.SPRITES + sheet + JSON,
                  writeSheet(MonsterFiles.SPRITES + BOX + PNG,
                             new int[]
                             {
                                 BOX_SIZE, BOX_SIZE, 1, 1
                             },
                             frames,
                             "Cells: one without pixel. A box that follows the part " + part.name()
                                     + " (docs/remake/desert.md, \"Boss\"), part 0 looking right." + CONVERTED));
        files.put(MonsterFiles.SPRITES + sheet + OFFSETS + JSON, writeOffsets(offsets));
    }

    /**
     * Write the sheet of the thrown bone: its pictures, one every {@value #SHOT_STEPS} steps, again and again.
     *
     * @param bone The picture {@code bone.png}.
     * @param files The files written, by path.
     * @throws IOException If the picture cannot be written.
     */
    private static void writeShot(IndexedPicture bone, Map<String, byte[]> files) throws IOException
    {
        final String image = MonsterFiles.SPRITES + SHOT + PNG;
        final int width = bone.getWidth() / SHOT_PICTURES;
        final SheetGrid grid = SheetGrid.of(SHOT_PICTURES, width, bone.getHeight());
        final int[] frames = getAll(SHOT_PICTURES);
        files.put(image, grid.arrange(bone, width, bone.getHeight(), frames).toPng());
        final Map<String, int[]> animations = new LinkedHashMap<>();
        animations.put(MOVE, frames);
        files.put(MonsterFiles.SPRITES + SHOT + JSON,
                  writeSheet(image,
                             new int[]
                             {
                                 width, bone.getHeight(), grid.columns(), grid.rows()
                             },
                             animations,
                             "Cells: original/desert/boss/bone.png." + CONVERTED));
    }

    /**
     * Write a sheet: each animation one picture per step, the death {@value #DIE_STEPS} steps a picture, the bone
     * {@value #SHOT_STEPS}; the stand, the walk and the bone again and again, the others once.
     *
     * @param image The key of the picture.
     * @param size The width and the height of a cell, the columns and the rows.
     * @param animations The cells of each animation, by name.
     * @param comment The comment.
     * @return The bytes.
     */
    private static byte[] writeSheet(String image, int[] size, Map<String, int[]> animations, String comment)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value("lionengine.sheet");
        writer.name(VERSION).value(1);
        writer.name("image").value(image);
        writer.name("cellWidth").value(size[0]);
        writer.name("cellHeight").value(size[1]);
        writer.name("columns").value(size[2]);
        writer.name("rows").value(size[PICTURES]);
        writer.name("pivotX").value(0);
        writer.name("pivotY").value(0);
        writer.name(ANIMATIONS).beginObject();
        for (final Map.Entry<String, int[]> animation : animations.entrySet())
        {
            final String mode = animation.getKey().replace(LEFT, "");
            final int steps;
            if (DIE.equals(mode))
            {
                steps = DIE_STEPS;
            }
            else if (MOVE.equals(mode))
            {
                steps = SHOT_STEPS;
            }
            else
            {
                steps = 1;
            }
            writer.name(animation.getKey()).beginObject();
            writer.name("frames").beginArray();
            for (final int frame : animation.getValue())
            {
                writer.value(frame);
            }
            writer.endArray();
            writer.name("frameDuration").value(Scale.toSeconds(steps));
            writer.name(LOOP).value(STAND.equals(mode) || WALK.equals(mode) || MOVE.equals(mode) ? LOOP : "once");
            writer.endObject();
        }
        writer.endObject();
        writer.name("comment").value(comment);
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Write an offsets file: the place of the corner of the picture at each frame, from the middle of the feet on the
     * ground line, pixels, y downwards.
     *
     * @param offsets The places of each animation, by name.
     * @return The bytes.
     */
    private static byte[] writeOffsets(Map<String, int[][]> offsets)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value("lionheart.offsets");
        writer.name(VERSION).value(1);
        writer.name(ANIMATIONS).beginObject();
        for (final Map.Entry<String, int[][]> animation : offsets.entrySet())
        {
            writer.name(animation.getKey()).beginObject();
            writer.name("offsetX").value(0);
            writer.name("offsetY").value(0);
            writer.name("offsets").beginArray();
            for (final int[] offset : animation.getValue())
            {
                writer.beginArray();
                writer.value(offset[0]);
                writer.value(offset[1]);
                writer.endArray();
            }
            writer.endArray();
            writer.endObject();
        }
        writer.endObject();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * A part of {@code parts.tsv}.
     *
     * @param name The name.
     * @param width The width of a picture, pixels.
     * @param height The height.
     * @param pictures The pictures.
     * @param pointX The point of each picture the animations place, x.
     * @param pointY The point, y.
     * @param picture Its pictures side by side.
     */
    record Part(String name, int width, int height, int pictures, int pointX, int pointY, IndexedPicture picture)
    {
    }
}
