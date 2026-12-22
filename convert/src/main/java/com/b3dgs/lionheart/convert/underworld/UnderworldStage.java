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
package com.b3dgs.lionheart.convert.underworld;

import java.util.List;

/**
 * A stage of the Underworld: its files of the old remake and what its stage file says.
 * 
 * @param name The name of the stage.
 * @param file The name of its map, without extension.
 * @param places The name of its stage file, without extension.
 * @param next The name of the stage its exit leads to, {@code null} for none.
 * @param music The music.
 * @param victory The song of its victory in its music, {@link #NONE} for none.
 * @param loading {@code true} for a picture shown while it loads.
 */
record UnderworldStage(String name, String file, String places, String next, String music, int victory, boolean loading)
{
    /** No song. */
    static final int NONE = -1;
    /** Name of the second stage. */
    private static final String SECOND = "u-2";
    /** Name of the stage of the boss. */
    private static final String BOSS = "u-e";
    /** Name of the last map, and of the first stage file. */
    private static final String THIRD_FILE = "stage3";
    /** Folder of the world. */
    static final String WORLD = "worlds/underworld/";
    /** Name of the tileset, and of the stage whose palette it has. */
    static final String TILESET = "u-1";
    /** Music of the stages. */
    private static final String STAGES = "underworld";
    /** The stages, in their order. */
    static final List<UnderworldStage> ALL = List.of(new UnderworldStage(TILESET,
                                                                         "stage1",
                                                                         THIRD_FILE,
                                                                         SECOND,
                                                                         STAGES,
                                                                         NONE,
                                                                         true),
                                                     new UnderworldStage(SECOND,
                                                                         "stage2",
                                                                         "stage4",
                                                                         BOSS,
                                                                         STAGES,
                                                                         NONE,
                                                                         false),
                                                     new UnderworldStage(BOSS,
                                                                         THIRD_FILE,
                                                                         "stage5",
                                                                         null,
                                                                         "1-e",
                                                                         2,
                                                                         false));

    /**
     * Tell if the stage is the fight of the boss.
     * 
     * @return {@code true} with a victory.
     */
    boolean hasBoss()
    {
        return victory != NONE;
    }

    /**
     * Get the folder of a stage.
     * 
     * @param name The name of the stage.
     * @return The folder, with its last slash.
     */
    static String getFolder(String name)
    {
        return WORLD + "levels/" + name + "/";
    }
}
