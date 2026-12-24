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
import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.core.Scale;

/**
 * The monsters of the files of objects of the Desert as records of a placement file (docs/remake/desert.md,
 * "Actors"): the object of the set of each one, its type, the place of its picture from the middle and the ground of
 * the file, and its parameters. The numbers that nobody chose are those of the nearest monster of world 1.
 */
final class ActorRecords
{
    /** The type files of the set of the stages, by object number. */
    static final List<String> ENEMIES = List.of("hole-jumper",
                                                "striker",
                                                "passive-part",
                                                "lurker",
                                                "wave-diver",
                                                MonsterFiles.EXPLOSION_BIG,
                                                MonsterFiles.EXPLOSION_SMALL);
    /** Object of the big explosion. */
    static final int EXPLOSION_BIG = 5;
    /** Object of the small explosion. */
    static final int EXPLOSION_SMALL = 6;
    /** Speed of the scarab, 100 for 1 pixel per step: the quickest walker of type 3 of world 1 (1-3). */
    static final int SCARAB_SPEED = 100;
    /** Speed of the scorpion, 100 for 1 pixel per step: the walker of type 7 of world 1. */
    static final int SCORPION_SPEED = 50;
    /** Reach of the scorpion, pixels from its middle to the middle of the hero. */
    static final int SCORPION_REACH = 48;
    /** Hit points of the scorpion: the walker of type 7 of world 1. */
    static final int SCORPION_HITS = 15;
    /** Distance at which the worm rises, pixels: the alien of type 24 of world 1. */
    static final int WORM_DISTANCE = 128;
    /** Steps the worm sways, then stays hidden: the pause of the alien of type 24 of world 1. */
    static final int WORM_STEPS = 150;
    /** Hit points of the worm: the alien of type 24 of world 1. */
    static final int WORM_HITS = 30;
    /** Half width of the flight of the vulture, pixels. */
    static final int VULTURE_WIDTH = 96;
    /** Speed of the vulture, 16 for 1 pixel per step: the flying shell of type 26 of world 1. */
    static final int VULTURE_SPEED = 16;
    /** Depth of a dive of the vulture, pixels. */
    static final int VULTURE_DEPTH = 128;
    /** Hit points of the vulture: the flyer of type 23 of world 1, any hit makes it fall. */
    static final int VULTURE_HITS = 1;
    /** Column of the kind of an object. */
    private static final int KIND = 0;
    /** Column of the middle of an object. */
    private static final int X = 1;
    /** Column of the ground of an object. */
    private static final int Y = 2;
    /** Column of the left end of a walk. */
    private static final int FROM = 3;
    /** Column of the right end of a walk. */
    private static final int TO = 4;

    /** The scarab: walks between two columns, type 3. */
    static final Monster SCARAB = new Monster("scarab", 0, 3, 48, 32, 27);
    /** The scorpion: walks and strikes, type 105. */
    static final Monster SCORPION = new Monster("scorpion", 1, 105, 96, 64, 62);
    /** The worm: rises from the ground and sways, type 106. */
    static final Monster WORM = new Monster("worm", 3, 106, 80, 80, 76);
    /** The vulture: flies in waves and dives, type 107. */
    static final Monster VULTURE = new Monster("vulture", 4, 107, 96, 80, 40);
    /** Sheet of the type of the boss, its head. */
    static final String BOSS_SHEET = "crumbling-boss";
    /**
     * The boss: its record is the middle of its feet on the ground line (docs/remake/desert.md, "Boss"), type 108,
     * the first object after those of the other stages.
     */
    static final Monster BOSS = new Monster("boss", 7, 108, 0, 0, 0);
    /** The monsters. */
    static final List<Monster> MONSTERS = List.of(SCARAB, SCORPION, WORM, VULTURE, BOSS);

    /**
     * Get the records of the monsters of a file of objects, in its order.
     *
     * @param objects The rows of the file, without its header.
     * @return The records.
     */
    static List<Record> read(List<String[]> objects)
    {
        final List<Record> records = new ArrayList<>();
        for (final String[] object : objects)
        {
            for (final Monster monster : MONSTERS)
            {
                if (monster.kind().equals(object[KIND]))
                {
                    records.add(get(monster, object));
                }
            }
        }
        return records;
    }

    /**
     * Get the record of a monster.
     *
     * @param monster The monster.
     * @param object The row of the file of objects.
     * @return The record.
     */
    private static Record get(Monster monster, String[] object)
    {
        final int x = Integer.parseInt(object[X]);
        final int top = Integer.parseInt(object[Y]) - monster.baseLine();
        final int half = monster.width() / 2;
        final int[] params;
        int left = x - half;
        if (monster == SCARAB)
        {
            left = Integer.parseInt(object[FROM]) - half;
            params = new int[]
            {
                SCARAB_SPEED, (Integer.parseInt(object[TO]) - half) / Scale.TILE_PIXELS
            };
        }
        else if (monster == SCORPION)
        {
            params = new int[]
            {
                SCORPION_SPEED,
                Integer.parseInt(object[FROM]),
                Integer.parseInt(object[TO]),
                SCORPION_REACH,
                SCORPION_HITS
            };
        }
        else if (monster == WORM)
        {
            params = new int[]
            {
                WORM_DISTANCE, WORM_STEPS, WORM_HITS
            };
        }
        else if (monster == BOSS)
        {
            params = new int[0];
        }
        else
        {
            params = new int[]
            {
                VULTURE_WIDTH, VULTURE_SPEED, VULTURE_DEPTH, VULTURE_HITS
            };
        }
        return new Record(monster, left, top, params);
    }

    /**
     * Write the records in a placement file: the area of a record is one meter, its top left corner the top left
     * corner of the picture.
     *
     * @param writer The writer, in the array of the objects.
     * @param records The records.
     * @param height The height of the map, cells.
     */
    static void write(JsonWriter writer, List<Record> records, int height)
    {
        int number = 1;
        for (final Record placed : records)
        {
            writer.beginObject();
            writer.name("record").value(number);
            writer.name("enemy").value(placed.monster().enemy());
            writer.name("type").value(placed.monster().type());
            writer.name("area").beginArray();
            writer.value(Scale.toMeters(placed.left()));
            writer.value(height - Scale.toMeters(placed.top()) - 1.0);
            writer.value(1.0);
            writer.value(1.0);
            writer.endArray();
            writer.name("attached").value(0);
            writer.name("delay").value(0.0);
            writer.name("flags").value(0);
            writer.name("params").beginArray();
            for (final int param : placed.params())
            {
                writer.value(param);
            }
            writer.endArray();
            writer.endObject();
            number++;
        }
    }

    /**
     * Private constructor.
     */
    private ActorRecords()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * A monster of the files of objects.
     *
     * @param kind The name in the files of objects.
     * @param enemy The object of the set.
     * @param type The type.
     * @param width The width of its picture, pixels.
     * @param height The height of its picture, pixels.
     * @param baseLine The pixels from the top of its picture to the ground; for a flyer, to its line.
     */
    record Monster(String kind, int enemy, int type, int width, int height, int baseLine)
    {
    }

    /**
     * A record.
     *
     * @param monster The monster.
     * @param left The left of its picture, pixels.
     * @param top The top of its picture, pixels from the top of the map.
     * @param params The parameters.
     */
    record Record(Monster monster, int left, int top, int[] params)
    {
        /** The factor of the hash code. */
        private static final int HASH_PRIME = 31;

        /**
         * Compare the content of the parameters as well.
         *
         * @param other The other object.
         * @return {@code true} if the same record.
         */
        @Override
        public boolean equals(Object other)
        {
            return other instanceof final Record record
                   && monster.equals(record.monster)
                   && left == record.left
                   && top == record.top
                   && Arrays.equals(params, record.params);
        }

        /**
         * Hash the content of the parameters as well.
         *
         * @return The hash code.
         */
        @Override
        public int hashCode()
        {
            int hash = monster.hashCode();
            hash = HASH_PRIME * hash + left;
            hash = HASH_PRIME * hash + top;
            return HASH_PRIME * hash + Arrays.hashCode(params);
        }

        /**
         * Describe the record with the content of its parameters.
         *
         * @return The description.
         */
        @Override
        public String toString()
        {
            return "Record[monster=" + monster + ", left=" + left + ", top=" + top + ", params="
                   + Arrays.toString(params) + "]";
        }
    }
}
