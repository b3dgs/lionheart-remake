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
package com.b3dgs.lionheart.convert.beginner;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionheart.convert.level.Stage;

/**
 * A stage of the story of the beginner made by the converter: the stages that the story takes as they are in the
 * original (6-e and 7-2) are not listed.
 * 
 * @param stage The stage: its id, its world, its tileset, its set of objects.
 * @param model The stage of the original whose theme, songs, actors and rules it has.
 * @param width The width of its map in tiles, {@code 0} for the map of the original of the same name as its file.
 * @param height The height of its map in tiles, {@code 0} for the map of the original.
 * @param loading {@code true} to show the picture of its world while it loads: the first stage of a world of the
 *            script of the original.
 */
record BeginnerStage(Stage stage, Stage model, int width, int height, boolean loading)
{
    // CHECKSTYLE OFF: MultipleStringLiterals|MagicNumber
    /** The stages, in the order of the story, each boss part after its stage. */
    static final List<BeginnerStage> ALL = List.of(of("swamp", 381, 50, "1_3", true),
                                                   of("swamp_boss", 0, 0, "1_e", false),
                                                   of("spider_cave", 156, 30, "2_1", false),
                                                   of("ancient_town", 381, 50, "3_3", true),
                                                   of("lava", 381, 50, "4_1", true),
                                                   of("secret", 231, 50, "8_1", false),
                                                   of("airship", 384, 20, "5_1", true),
                                                   of("airship_boss", 146, 64, "5_e", false),
                                                   of("dragonfly", 0, 0, "6_1", true),
                                                   of("tower", 43, 153, "7_1", true));
    // CHECKSTYLE ON: MultipleStringLiterals|MagicNumber

    /**
     * Create a stage from its model.
     * 
     * @param id The id of the stage.
     * @param width The width of its map in tiles, {@code 0} for the map of the model.
     * @param height The height of its map in tiles, {@code 0} for the map of the model.
     * @param model The id of the stage of the original.
     * @param loading {@code true} to show the picture of its world.
     * @return The stage.
     */
    private static BeginnerStage of(String id, int width, int height, String model, boolean loading)
    {
        final Stage from = Stage.ALL.stream().filter(stage -> stage.id().equals(model)).findFirst().orElseThrow();
        final Stage stage = new Stage(id,
                                      from.world(),
                                      from.tileset(),
                                      from.file(),
                                      Stage.Hard.NONE,
                                      from.objects(),
                                      from.ride());
        return new BeginnerStage(stage, from, width, height, loading);
    }

    /**
     * Get every stage an exit of the story of the beginner can lead to.
     * 
     * @return The stages of the converter, then those of the original.
     */
    static List<Stage> getTargets()
    {
        final List<Stage> targets = new ArrayList<>();
        ALL.forEach(stage -> targets.add(stage.stage()));
        targets.addAll(Stage.ALL);
        return targets;
    }

    /**
     * Tell if the stage has a map of its own.
     * 
     * @return {@code true} for a table of tiles, {@code false} for the map of the model.
     */
    boolean hasMap()
    {
        return width > 0;
    }
}
