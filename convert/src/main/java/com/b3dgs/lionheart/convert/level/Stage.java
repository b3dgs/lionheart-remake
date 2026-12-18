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
package com.b3dgs.lionheart.convert.level;

import java.util.List;

/**
 * A stage of the original: where its files are, which tileset and set of objects it uses, and how its hard version
 * is made (docs/reference/formats/stage.md, docs/reference/specs/game-loop.md, "Order of the stages").
 * 
 * @param id The name in the original, such as {@code 1_1}.
 * @param world The number of its world, the folder {@code worlds/world-<n>}.
 * @param tileset The name of its tileset, the stage whose tile picture it uses.
 * @param file The name of its map file in {@code original/levels}.
 * @param hard How the hard version differs.
 * @param script The number of the stage in the script of the game, {@code 0} for a boss set, a part of another stage.
 * @param objects The set of the types of objects of {@code enemies.tsv}.
 * @param ride {@code true} if the hero rides (script flag of the ride).
 */
public record Stage(String id, int world, String tileset, String file, Hard hard, int script, String objects,
                    boolean ride)
{
    /** How the hard version of a stage differs from the normal one. */
    public enum Hard
    {
        /** One version for every difficulty. */
        NONE,
        /** A map of another size: a level of its own. */
        OWN,
        /** The same size, the hard map and objects as differences of the level. */
        DIFFERENCES
    }

    /** Name of the extension of a normal map. */
    private static final String NORMAL = "MAP";
    /** Name of the extension of a hard map. */
    private static final String HARD_EXTENSION = "HMA";

    // CHECKSTYLE OFF: MultipleStringLiterals|LineLength
    /** Every stage, in the order of the script, each boss set after its stage. */
    public static final List<Stage> ALL = List.of(new Stage("1_1", 1, "1_1", "1_1", Hard.OWN, 1, "1_x", false),
                                                  new Stage("2_1", 2, "2_1", "2_1", Hard.OWN, 2, "2_x", false),
                                                  new Stage("1_2", 1, "1_1", "1_2", Hard.DIFFERENCES, 3, "1_x", false),
                                                  new Stage("2_2", 2, "2_1", "2_2", Hard.OWN, 4, "2_x", false),
                                                  new Stage("1_3", 1, "1_1", "1_3", Hard.DIFFERENCES, 5, "1_x", false),
                                                  new Stage("1_e", 1, "1_e", "1_e", Hard.NONE, 0, "1_e", false),
                                                  new Stage("3_1", 3, "3_1", "3_1", Hard.OWN, 6, "3_x", false),
                                                  new Stage("3_2", 3, "3_1", "3_2", Hard.OWN, 7, "3_x", false),
                                                  new Stage("3_3", 3, "3_1", "3_3", Hard.DIFFERENCES, 8, "3_x", false),
                                                  new Stage("4_1", 4, "4_1", "4_1", Hard.DIFFERENCES, 9, "4_x", false),
                                                  new Stage("5_1", 5, "5_1", "5_1", Hard.DIFFERENCES, 10, "5_x", true),
                                                  new Stage("5_e", 5, "5_e", "5_e", Hard.NONE, 0, "5_x", false),
                                                  new Stage("6_1", 6, "6_1", "6_1", Hard.DIFFERENCES, 11, "6_x", false),
                                                  new Stage("6_e", 6, "6_e", "6_e", Hard.NONE, 0, "6_e", false),
                                                  new Stage("7_1", 7, "7_1", "7_1", Hard.DIFFERENCES, 12, "7_x", false),
                                                  new Stage("7_2", 7, "7_2", "7_e", Hard.NONE, 13, "7_e", false),
                                                  new Stage("8_1", 8, "8_1", "8_1", Hard.DIFFERENCES, 14, "8_x",
                                                            false));
    // CHECKSTYLE ON: MultipleStringLiterals|LineLength

    /**
     * Get the name of a stage in the resources: lowercase and hyphenated.
     * 
     * @return The name, such as {@code 1-1}.
     */
    public String getName()
    {
        return id.replace('_', '-');
    }

    /**
     * Get the folder of the world of the stage.
     * 
     * @return The folder, such as {@code worlds/world-1}.
     */
    public String getWorldFolder()
    {
        return "worlds/world-" + world;
    }

    /**
     * Get the folder of the files of the stage.
     * 
     * @return The folder, such as {@code worlds/world-1/levels/1-1}.
     */
    public String getFolder()
    {
        return getWorldFolder() + "/levels/" + getName();
    }

    /**
     * Get the name of the file of a map.
     * 
     * @param hard {@code true} for the hard map.
     * @return The name, such as {@code 1_1.HMA}.
     */
    public String getMapFile(boolean hard)
    {
        return file + "." + (hard && this.hard != Hard.NONE ? HARD_EXTENSION : NORMAL);
    }

    /**
     * Get a stage by its number in the script.
     * 
     * @param script The number, from 1.
     * @return The stage.
     * @throws IllegalArgumentException If no stage has this number.
     */
    public static Stage ofScript(int script)
    {
        for (final Stage stage : ALL)
        {
            if (stage.script == script)
            {
                return stage;
            }
        }
        throw new IllegalArgumentException("No stage " + script);
    }

    /**
     * Get the key of the tileset file of the stage.
     * 
     * @return The key, such as {@code worlds/world-1/tilesets/1-1.json}.
     */
    public String getTilesetKey()
    {
        return getWorldFolder() + "/tilesets/" + tileset.replace('_', '-') + ".json";
    }
}
