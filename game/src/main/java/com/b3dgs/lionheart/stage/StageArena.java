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
package com.b3dgs.lionheart.stage;

import java.util.List;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * The rules of a stage that is an arena, member {@code arena} of its stage file (docs/remake/battle.md, "Arena",
 * docs/remake/versus.md): each hero has the same hearts, all full, and no life, so his death ends his fight; the actors
 * live in the whole level, whatever the views.
 * 
 * @param hearts The hearts of each hero.
 * @param waves The key of the file of the waves, {@code null} for an arena without waves.
 * @param supply The key of the file of the supply, {@code null} for an arena without supply.
 * @param duel {@code true} if the heroes fight each other: their strokes hurt the others, and the last one alive wins.
 * @param starts The middle of each hero at the start, by player, meters; a player without one starts at the start of
 *            the level.
 */
public record StageArena(int hearts, ResourceKey waves, ResourceKey supply, boolean duel, List<Double> starts)
{
    /** Most hearts of a hero: those of the panel (hud-text.md, "State"). */
    private static final int MOST_HEARTS = 8;
    /** Members. */
    private static final Schema SCHEMA = new Schema();
    /** Hearts. */
    private static final Parameter<Integer> HEART_COUNT = SCHEMA.integer("hearts")
                                                           .description("Hearts of each hero, all full, no life.")
                                                           .min(Integer.valueOf(1))
                                                           .max(Integer.valueOf(MOST_HEARTS))
                                                           .required();
    /** Waves. */
    private static final Parameter<String> WAVES_FILE = SCHEMA.resourceKey("waves")
                                                         .description("File of the waves, none without.")
                                                         .minLength(1)
                                                         .optional();
    /** Supply. */
    private static final Parameter<String> SUPPLY_FILE = SCHEMA.resourceKey("supply")
                                                          .description("File of the supply, none without.")
                                                          .minLength(1)
                                                          .optional();
    /** Duel. */
    private static final Parameter<Boolean> DUEL_RULE = SCHEMA.bool("duel")
                                                         .description("The strokes of the heroes hurt the others, the "
                                                                      + "last one alive wins.")
                                                         .defaultValue(Boolean.FALSE);
    /** Starts. */
    private static final Parameter<List<Double>> START_COLUMNS = SCHEMA.real("starts")
                                                                .description("Middle of each hero at the start, by "
                                                                             + "player, meters.")
                                                                .list()
                                                                .defaultValue(List.of());

    static
    {
        SCHEMA.close();
    }

    /**
     * Keep the values.
     * 
     * @param hearts The hearts of each hero.
     * @param waves The key of the file of the waves, {@code null} for none.
     * @param supply The key of the file of the supply, {@code null} for none.
     * @param duel {@code true} if the heroes fight each other.
     * @param starts The middle of each hero at the start, by player, meters.
     */
    public StageArena
    {
        starts = List.copyOf(starts);
    }

    /**
     * Get the schema of the member.
     * 
     * @return The closed schema.
     */
    static Schema getSchema()
    {
        return SCHEMA;
    }

    /**
     * Read the member.
     * 
     * @param configuration The object of the arena.
     * @return The rules.
     */
    static StageArena read(Configuration configuration)
    {
        return new StageArena(HEART_COUNT.readInt(configuration),
                              readKey(WAVES_FILE, configuration),
                              readKey(SUPPLY_FILE, configuration),
                              DUEL_RULE.readBoolean(configuration),
                              START_COLUMNS.read(configuration));
    }

    /**
     * Read the key of a file that may be absent.
     * 
     * @param parameter The member.
     * @param configuration The object of the arena.
     * @return The key, {@code null} without the member.
     */
    private static ResourceKey readKey(Parameter<String> parameter, Configuration configuration)
    {
        return parameter.isPresent(configuration) ? new ResourceKey(parameter.read(configuration)) : null;
    }
}
