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
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * A difficulty file, {@code difficulties/<difficulty>.json}: a difficulty is data (requirement P1), its hearts, its
 * tries, its continues, the strength of the hero and the version of the levels it plays. The values of the original
 * are in docs/reference/specs/game-loop.md, "New game and difficulty": normal 4 hearts and 6 continues, hard and
 * lionhard 3 and 3, 3 tries each; lionhard halves the strength.
 * 
 * <pre>
 * {"format": "lionheart.difficulty", "version": 1, "title": "difficulty.normal", "hearts": 4, "tries": 3,
 *  "continues": 6, "strength": 1.0, "levels": "normal"}
 * </pre>
 * 
 * @param title The key of the name of the difficulty in the strings files.
 * @param hearts The hearts at the start of a game, and their maximum until crystals add more.
 * @param tries The tries of a game and of each continue, the first one included.
 * @param continues The continues of a game.
 * @param strength The factor of the strength of the strokes of the hero, 1 for the original rule (x the sword level).
 * @param levels The version of each stage this difficulty plays, as the stage files name it ({@link StageFile}).
 */
public record DifficultyFile(String title, int hearts, int tries, int continues, double strength, String levels)
{
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "difficulty";
    /** Newest version of the format. */
    public static final int VERSION = 1;
    /** Most hearts of the hero (docs/reference/specs/game-loop.md, "New game and difficulty"). */
    public static final int MAX_HEARTS = 8;

    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Name of the difficulty. */
    private static final Parameter<String> TITLE_MEMBER = SCHEMA.text("title")
                                                                .description("Key of its name in the strings.")
                                                                .minLength(1)
                                                                .required();
    /** Hearts at the start. */
    private static final Parameter<Integer> HEARTS_MEMBER = SCHEMA.integer("hearts")
                                                                  .description("Hearts at the start of a game.")
                                                                  .min(Integer.valueOf(1))
                                                                  .max(Integer.valueOf(MAX_HEARTS))
                                                                  .required();
    /** Tries of a game. */
    private static final Parameter<Integer> TRIES_MEMBER = SCHEMA.integer("tries")
                                                                 .description("Tries of a game and of each continue.")
                                                                 .min(Integer.valueOf(1))
                                                                 .required();
    /** Continues of a game. */
    private static final Parameter<Integer> CONTINUES_MEMBER = SCHEMA.integer("continues")
                                                                     .description("Continues of a game.")
                                                                     .min(Integer.valueOf(0))
                                                                     .required();
    /** Strength of the hero. */
    private static final Parameter<Double> STRENGTH_MEMBER = SCHEMA.real("strength")
                                                                   .description(
                                                                       "Factor of the strength of the strokes.")
                                                                   .min(Double.valueOf(0.0))
                                                                   .required();
    /** Version of the levels. */
    private static final Parameter<String> LEVELS_MEMBER = SCHEMA.text("levels")
                                                                 .description("Version of the stages: normal, hard...")
                                                                 .minLength(1)
                                                                 .required();

    static
    {
        SCHEMA.close();
    }

    /**
     * Get the schema of the root of the file, for the editor.
     * 
     * @return The closed schema.
     */
    public static Schema getSchema()
    {
        return SCHEMA;
    }

    /**
     * Load a difficulty file, or its override.
     * 
     * @param resources The resources of the game.
     * @param key The key of the file.
     * @return The difficulty.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused, with its name and the field.
     */
    public static DifficultyFile load(Resources resources, ResourceKey key)
    {
        return read(DataFiles.read(resources, key));
    }

    /**
     * Read the root of a difficulty file.
     * 
     * @param root The root of the document.
     * @return The difficulty.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is refused, with its source and the field.
     */
    public static DifficultyFile read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final DifficultyFile difficulty = new DifficultyFile(TITLE_MEMBER.read(configuration),
                                                             HEARTS_MEMBER.readInt(configuration),
                                                             TRIES_MEMBER.readInt(configuration),
                                                             CONTINUES_MEMBER.readInt(configuration),
                                                             STRENGTH_MEMBER.readDouble(configuration),
                                                             LEVELS_MEMBER.read(configuration));
        configuration.checkAllRead();
        return difficulty;
    }
}
