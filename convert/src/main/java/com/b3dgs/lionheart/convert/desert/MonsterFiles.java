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
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.picture.IndexedPicture;
import com.b3dgs.lionheart.convert.picture.SheetGrid;
import com.b3dgs.lionheart.core.Scale;

/**
 * The sprite sheets of the Desert (docs/remake/desert.md, "Actors"): the four monsters of
 * {@code original/desert/monsters}, each strip looking left followed by the same pictures turned to the right, and the
 * two explosions of the game, the pictures of world 1 ({@code original/objects/1_x}, objects 29 and 28) with each
 * colour number kept, so that they take the colours of the tiles of the Desert. The type files beside them are made by
 * hand.
 */
final class MonsterFiles
{
    /** Folder of the sprites. */
    static final String SPRITES = DesertStage.WORLD + "sprites/";
    /** Sheet of the scarab. */
    static final String SCARAB = "hole-jumper";
    /** Sheet of the scorpion. */
    static final String SCORPION = "striker";
    /** Sheet of the worm. */
    static final String WORM = "lurker";
    /** Sheet of the vulture. */
    static final String VULTURE = "wave-diver";
    /** Sheet of the big explosion. */
    static final String EXPLOSION_BIG = "explosion";
    /** Sheet of the small explosion. */
    static final String EXPLOSION_SMALL = "explosion-2";
    /** Extension of a picture. */
    private static final String PNG = ".png";
    /** Extension of a JSON file. */
    private static final String JSON = ".json";
    /** Loop of an animation played once. */
    private static final String ONCE = "once";
    /** Loop of an animation played again. */
    private static final String LOOP = "loop";
    /** Name of the animation of an explosion. */
    private static final String STAR = "star";
    /** Folder of the pictures of the objects of world 1. */
    private static final String OBJECTS = "objects/1_x/";
    /** Gap between two pictures of an object of the original, pixels. */
    private static final int GAP = 1;
    /** End of the comment of the sheet of an explosion. */
    private static final String COMMENT_EXPLOSION = " of original/objects/1_x, an explosion of world 1, each colour"
                                                    + " number kept. Pivot: top left corner of the cell. Converted"
                                                    + " from original/objects, never edited";
    /** Steps of each picture of an explosion. */
    private static final int EXPLOSION_STEPS = 4;
    /** An animation played once from its last picture to its first. */
    private static final String BACK = "back";
    /** Words of a strip. */
    private static final int STRIP_WORDS = 3;
    /** Word of the steps of an animation. */
    private static final int STEPS_WORD = 3;
    /** Word of the loop of an animation. */
    private static final int LOOP_WORD = 4;
    /** Word of the size of the pictures of an explosion. */
    private static final int SIZE_WORD = 3;
    /** Index of the rows in the size of a sheet. */
    private static final int ROWS_WORD = 3;
    /**
     * The sheets of the monsters: the sheet, the monster in {@code original/desert/monsters}, its strips in the order
     * of the rows ({@code <animation> <pictures> <steps>}, README, "Monsters"), then the animations of the sheet
     * ({@code <name> <row> <pictures> <steps> <loop>}, {@value #BACK} for once from the last picture). The row 2 n is
     * the strip n looking left, 2 n + 1 the same looking right; a part 0 looks right.
     */
    private static final String[][] MONSTERS =
    {
        {
            SCARAB, "scarab", "walk 8 4", "move 1 8 4 loop", "move-2 0 8 4 loop", "turn 0 1 4 once",
            "turn-2 1 1 4 once", "jump 1 1 4 once", "jump-2 1 1 4 once", "jump-3 1 1 4 once", "jump-4 1 1 4 once",
            "jump-5 0 1 4 once", "jump-6 0 1 4 once", "jump-7 0 1 4 once", "jump-8 0 1 4 once"
        },
        {
            SCORPION, "scorpion", "walk 8 6", "strike 6 6", "move 1 8 6 loop", "move-2 0 8 6 loop", "atck 3 6 6 once",
            "atck-2 2 6 6 once"
        },
        {
            WORM, "worm", "rise 6 8", "sway 8 8", "rise 1 6 8 once", "rise-2 0 6 8 once", "move 3 8 8 loop",
            "move-2 2 8 8 loop", "sink 1 6 8 back", "sink-2 0 6 8 back"
        },
        {
            VULTURE, "vulture", "fly 8 5", "move 1 8 5 loop", "move-2 0 8 5 loop"
        }
    };
    /** The explosions: the sheet, the object of {@code 1_x}, its pictures, their size. */
    private static final String[][] EXPLOSIONS =
    {
        {
            EXPLOSION_BIG, "29", "12", "32"
        },
        {
            EXPLOSION_SMALL, "28", "7", "16"
        }
    };

    /**
     * Write the sheets of the monsters and of the explosions.
     *
     * @param original The folder {@code original}.
     * @param palette The palette of the tiles of the Desert.
     * @param files The files written, by path.
     * @return The paths of the files of the original pictures of the game, the explosions.
     * @throws IOException If a picture cannot be read.
     */
    static List<String> write(Path original, int[] palette, Map<String, byte[]> files) throws IOException
    {
        final Path monsters = original.resolve(DesertConverter.NAME).resolve("monsters");
        for (final String[] monster : MONSTERS)
        {
            final List<Strip> strips = new ArrayList<>();
            final List<Animation> animations = new ArrayList<>();
            for (int i = 2; i < monster.length; i++)
            {
                final String[] words = monster[i].split(" ");
                if (words.length == STRIP_WORDS)
                {
                    strips.add(new Strip(words[0], Integer.parseInt(words[1]), Integer.parseInt(words[2])));
                }
                else
                {
                    final boolean back = BACK.equals(words[LOOP_WORD]);
                    animations.add(new Animation(words[0],
                                                 Integer.parseInt(words[1]),
                                                 frames(Integer.parseInt(words[2]), back),
                                                 Integer.parseInt(words[STEPS_WORD]),
                                                 back ? ONCE : words[LOOP_WORD]));
                }
            }
            writeMonster(monsters, monster[0], monster[1], strips, animations, files);
        }
        final List<String> written = new ArrayList<>();
        for (final String[] explosion : EXPLOSIONS)
        {
            writeExplosion(original, explosion, palette, files);
            written.add(SPRITES + explosion[0] + PNG);
            written.add(SPRITES + explosion[0] + JSON);
        }
        return written;
    }

    /**
     * Get the columns of the pictures of an animation.
     *
     * @param count The pictures.
     * @param reversed {@code true} from the last to the first.
     * @return The columns.
     */
    private static int[] frames(int count, boolean reversed)
    {
        final int[] frames = new int[count];
        for (int i = 0; i < count; i++)
        {
            frames[i] = reversed ? count - 1 - i : i;
        }
        return frames;
    }

    /**
     * Write the sheet of a monster: for each strip its pictures looking left, then the same turned to the right.
     *
     * @param monsters The folder of the pictures of the monsters.
     * @param sheet The name of the sheet.
     * @param monster The name of the monster in the folder.
     * @param strips The strips, in the order of the cells.
     * @param animations The animations.
     * @param files The files written, by path.
     * @throws IOException If a picture cannot be read.
     */
    private static void writeMonster(Path monsters,
                                     String sheet,
                                     String monster,
                                     List<Strip> strips,
                                     List<Animation> animations,
                                     Map<String, byte[]> files)
        throws IOException
    {
        final IndexedPicture[] pictures = new IndexedPicture[strips.size()];
        final int[] starts = new int[2 * pictures.length + 1];
        for (int i = 0; i < pictures.length; i++)
        {
            pictures[i] = IndexedPicture.read(monsters.resolve(monster + "-" + strips.get(i).name() + PNG));
            starts[2 * i + 1] = starts[2 * i] + strips.get(i).frames();
            starts[2 * i + 2] = starts[2 * i + 1] + strips.get(i).frames();
        }
        final int width = pictures[0].getWidth() / strips.get(0).frames();
        final int height = pictures[0].getHeight();
        final int count = starts[2 * pictures.length];
        final IndexedPicture strip = new IndexedPicture(count * width,
                                                        height,
                                                        pictures[0].getPalette(),
                                                        pictures[0].getTransparent());
        for (int i = 0; i < pictures.length; i++)
        {
            strip.copy(pictures[i], 0, 0, pictures[i].getWidth(), height, starts[2 * i] * width, 0);
            turn(pictures[i], width, strip, starts[2 * i + 1] * width);
        }
        final SheetGrid grid = SheetGrid.of(count, width, height);
        final IndexedPicture picture = grid.arrange(strip, width, height, IntStream.range(0, count).toArray());
        final String image = SPRITES + sheet + PNG;
        files.put(image, picture.toPng());
        files.put(SPRITES + sheet + JSON,
                  writeSheet(image,
                             new int[]
                             {
                                 width, height, grid.columns(), grid.rows()
                             },
                             starts,
                             animations,
                             "Cells: each strip original/desert/monsters/" + monster
                                         + "-<animation>.png looking left, then the same turned to the right."
                                         + " Pivot: top left corner of the cell. Converted from original/desert,"
                                         + " never edited"));
    }

    /**
     * Draw a strip turned to the right: each picture mirrored in its cell.
     *
     * @param strip The strip looking left.
     * @param width The width of a picture.
     * @param sheet The sheet.
     * @param left The column of the sheet, pixels.
     */
    private static void turn(IndexedPicture strip, int width, IndexedPicture sheet, int left)
    {
        for (int i = 0; i < strip.getWidth() * strip.getHeight(); i++)
        {
            final int x = i % strip.getWidth();
            final int y = i / strip.getWidth();
            sheet.set(left + x / width * width + width - 1 - x % width, y, strip.get(x, y));
        }
    }

    /**
     * Write the sheet of an explosion of world 1, each colour number kept, the pictures in rows.
     *
     * @param original The folder {@code original}.
     * @param explosion The sheet, the object of {@code 1_x}, its pictures, their size.
     * @param palette The palette of the tiles of the Desert.
     * @param files The files written, by path.
     * @throws IOException If the picture cannot be read.
     */
    private static void writeExplosion(Path original, String[] explosion, int[] palette, Map<String, byte[]> files)
        throws IOException
    {
        final IndexedPicture source = IndexedPicture.read(original.resolve(OBJECTS + explosion[1] + PNG));
        final int count = Integer.parseInt(explosion[2]);
        final int size = Integer.parseInt(explosion[SIZE_WORD]);
        final int across = source.getWidth() / (size + GAP);
        final SheetGrid grid = SheetGrid.of(count, size, size);
        final int columns = grid.columns();
        final IndexedPicture picture = new IndexedPicture(columns * size, grid.rows() * size, palette, 0);
        for (int i = 0; i < count * size * size; i++)
        {
            final int frame = i / (size * size);
            final int x = i % size;
            final int y = i / size % size;
            final int sx = frame % across * (size + GAP) + x;
            final int sy = frame / across * (size + GAP) + y;
            if (!source.isTransparent(sx, sy))
            {
                picture.set(frame % columns * size + x, frame / columns * size + y, source.get(sx, sy));
            }
        }
        final String image = SPRITES + explosion[0] + PNG;
        files.put(image, picture.toPng());
        files.put(SPRITES + explosion[0] + JSON,
                  writeSheet(image,
                             new int[]
                             {
                                 size, size, columns, grid.rows()
                             },
                             new int[1],
                             List.of(new Animation(STAR, 0, frames(count, false), EXPLOSION_STEPS, ONCE)),
                             "Cells: the pictures of the object " + explosion[1] + COMMENT_EXPLOSION));
    }

    /**
     * Write a sheet.
     *
     * @param image The key of the picture.
     * @param size The width and the height of a cell, the columns and the rows.
     * @param starts The first cell of each row of pictures.
     * @param animations The animations, the frames of each counted from its row.
     * @param comment The comment.
     * @return The bytes.
     */
    private static byte[] writeSheet(String image,
                                     int[] size,
                                     int[] starts,
                                     List<Animation> animations,
                                     String comment)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name("format").value("lionengine.sheet");
        writer.name("version").value(1);
        writer.name("image").value(image);
        writer.name("cellWidth").value(size[0]);
        writer.name("cellHeight").value(size[1]);
        writer.name("columns").value(size[2]);
        writer.name("rows").value(size[ROWS_WORD]);
        writer.name("pivotX").value(0);
        writer.name("pivotY").value(0);
        writer.name("animations").beginObject();
        for (final Animation animation : animations)
        {
            writer.name(animation.name()).beginObject();
            writer.name("frames").beginArray();
            for (final int frame : animation.frames())
            {
                writer.value((long) starts[animation.row()] + frame);
            }
            writer.endArray();
            writer.name("frameDuration").value(Scale.toSeconds(animation.steps()));
            writer.name("frameDurations").beginArray();
            for (int i = 0; i < animation.frames().length; i++)
            {
                writer.value(Scale.toSeconds(animation.steps()));
            }
            writer.endArray();
            writer.name(LOOP).value(animation.loop());
            writer.endObject();
        }
        writer.endObject();
        writer.name("comment").value(comment);
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Private constructor.
     */
    private MonsterFiles()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * A strip of {@code original/desert/monsters}.
     *
     * @param name The animation, end of the name of the picture.
     * @param frames The pictures.
     * @param steps The steps of each picture.
     */
    private record Strip(String name, int frames, int steps)
    {
    }

    /**
     * An animation of a sheet.
     *
     * @param name The name in the sheet.
     * @param row The row of its pictures, a strip looking left or right.
     * @param frames The pictures, columns of the row.
     * @param steps The steps of each picture.
     * @param loop {@value #LOOP} or {@value #ONCE}.
     */
    private record Animation(String name, int row, int[] frames, int steps, String loop)
    {
        /** The factor of the hash code. */
        private static final int HASH_PRIME = 31;

        /**
         * Compare the content of the pictures as well.
         *
         * @param other The other object.
         * @return {@code true} if the same animation.
         */
        @Override
        public boolean equals(Object other)
        {
            return other instanceof final Animation animation
                   && name.equals(animation.name)
                   && row == animation.row
                   && Arrays.equals(frames, animation.frames)
                   && steps == animation.steps
                   && loop.equals(animation.loop);
        }

        /**
         * Hash the content of the pictures as well.
         *
         * @return The hash code.
         */
        @Override
        public int hashCode()
        {
            int hash = name.hashCode();
            hash = HASH_PRIME * hash + row;
            hash = HASH_PRIME * hash + Arrays.hashCode(frames);
            hash = HASH_PRIME * hash + steps;
            return HASH_PRIME * hash + loop.hashCode();
        }

        /**
         * Describe the animation with the content of its pictures.
         *
         * @return The description.
         */
        @Override
        public String toString()
        {
            return "Animation[name=" + name + ", row=" + row + ", frames=" + Arrays.toString(frames) + ", steps="
                   + steps + ", loop=" + loop + "]";
        }
    }
}
