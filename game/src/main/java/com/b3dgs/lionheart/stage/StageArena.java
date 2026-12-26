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

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * The rules of a stage that is an arena, member {@code arena} of its stage file (docs/remake/battle.md, "Arena"): each
 * hero has the same hearts, all full, and no life, so his death ends his fight; the actors live in the whole level,
 * whatever the views.
 * 
 * @param hearts The hearts of each hero.
 * @param waves The key of the file of the waves, {@code null} for an arena without waves.
 */
public record StageArena(int hearts, ResourceKey waves)
{
    /** Most hearts of a hero: those of the panel (hud-text.md, "State"). */
    private static final int MOST_HEARTS = 8;
    /** Members. */
    private static final Schema SCHEMA = new Schema();
    /** Hearts. */
    private static final Parameter<Integer> HEARTS = SCHEMA.integer("hearts")
                                                           .description("Hearts of each hero, all full, no life.")
                                                           .min(Integer.valueOf(1))
                                                           .max(Integer.valueOf(MOST_HEARTS))
                                                           .required();
    /** Waves. */
    private static final Parameter<String> WAVES = SCHEMA.resourceKey("waves")
                                                         .description("File of the waves, none without.")
                                                         .minLength(1)
                                                         .optional();

    static
    {
        SCHEMA.close();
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
        return new StageArena(HEARTS.readInt(configuration),
                              WAVES.isPresent(configuration) ? new ResourceKey(WAVES.read(configuration)) : null);
    }
}
