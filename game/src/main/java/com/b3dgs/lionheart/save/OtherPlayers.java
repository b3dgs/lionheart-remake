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
package com.b3dgs.lionheart.save;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * The member {@code others} of the save of a co-op: what each player after the first one keeps, by index.
 */
final class OtherPlayers
{
    /** Schema of what a player after the first one keeps. */
    static final Schema SCHEMA = new Schema();
    /** Most hearts of the player. */
    private static final Parameter<Integer> HEARTS = SCHEMA.integer("maxHearts")
                                                           .description("Most hearts of his hero.")
                                                           .min(Integer.valueOf(1))
                                                           .required();
    /** Tries of the player. */
    private static final Parameter<Integer> TRIES = SCHEMA.integer("tries")
                                                          .description("Tries left.")
                                                          .min(Integer.valueOf(0))
                                                          .required();
    /** Crystals of the player. */
    private static final Parameter<Integer> CRYSTALS = SCHEMA.integer("crystals")
                                                             .description("Crystals.")
                                                             .min(Integer.valueOf(0))
                                                             .required();
    /** Sword of the player. */
    private static final Parameter<Integer> SWORD = SCHEMA.integer("sword")
                                                          .description("Sword level, from 1.")
                                                          .min(Integer.valueOf(1))
                                                          .required();

    static
    {
        SCHEMA.close();
    }

    /**
     * Read what the players keep.
     * 
     * @param rows The members, by player.
     * @return Their values.
     */
    static List<Progress.Other> read(List<Configuration> rows)
    {
        final List<Progress.Other> others = new ArrayList<>();
        for (final Configuration other : rows)
        {
            others.add(new Progress.Other(HEARTS.readInt(other),
                                          TRIES.readInt(other),
                                          CRYSTALS.readInt(other),
                                          SWORD.readInt(other)));
        }
        return others;
    }

    /**
     * Write what the players keep.
     * 
     * @param writer The writer of the save, its member named.
     * @param others Their values.
     */
    static void write(JsonWriter writer, List<Progress.Other> others)
    {
        writer.beginArray();
        for (final Progress.Other other : others)
        {
            writer.beginObject();
            writer.name(HEARTS.getName()).value(other.maxHearts());
            writer.name(TRIES.getName()).value(other.tries());
            writer.name(CRYSTALS.getName()).value(other.crystals());
            writer.name(SWORD.getName()).value(other.sword());
            writer.endObject();
        }
        writer.endArray();
    }

    /**
     * Private constructor.
     */
    private OtherPlayers()
    {
        throw new UnsupportedOperationException();
    }
}
