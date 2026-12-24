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

import java.util.List;

/**
 * A stage of the Desert: its files in {@code original/desert} and what its stage file says.
 * 
 * @param name The name of the stage in the game.
 * @param file The name of its files in {@code original/desert}, without extension: {@code stage-1}.
 * @param list The suffix of its list of the tiles in {@code lists.tsv}: {@code 1} for {@code FOR-1}.
 * @param theme The theme its stage file names.
 * @param next The name of the stage its exit leads to, {@code null} for none.
 * @param music The music.
 * @param victory The song of its victory in its music, {@link #NONE} for none.
 * @param loading {@code true} for a picture shown while it loads.
 */
record DesertStage(String name,
                   String file,
                   String list,
                   String theme,
                   String next,
                   String music,
                   int victory,
                   boolean loading)
{
    /** No song. */
    static final int NONE = -1;
    /** Folder of the world. */
    static final String WORLD = "worlds/desert/";
    /** Name of the tileset, and of the theme whose palette it has. */
    static final String TILESET = "desert";
    /** The three themes, in the order of a day. */
    static final List<String> THEMES = List.of("dawn", "day", "dusk");
    /** Name of the second stage. */
    private static final String SECOND = "d-2";
    /** Name of the stage of the boss. */
    private static final String BOSS = "d-e";
    /** Music of the two stages, of the name of the tileset. */
    private static final String STAGES = TILESET;
    /** Music of the boss, and of its victory: the one of the bosses of worlds 1 and 4. */
    private static final String BOSS_MUSIC = "1-e";
    /** The stages, in their order. */
    static final List<DesertStage> ALL = List.of(new DesertStage("d-1",
                                                                 "stage-1",
                                                                 "1",
                                                                 THEMES.get(0),
                                                                 SECOND,
                                                                 STAGES,
                                                                 NONE,
                                                                 true),
                                                 new DesertStage(SECOND,
                                                                 "stage-2",
                                                                 "2",
                                                                 THEMES.get(1),
                                                                 BOSS,
                                                                 STAGES,
                                                                 NONE,
                                                                 false),
                                                 new DesertStage(BOSS,
                                                                 "stage-boss",
                                                                 "boss",
                                                                 THEMES.get(2),
                                                                 null,
                                                                 BOSS_MUSIC,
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
     * Get the name of the theme of the stage in one of the three themes.
     * 
     * @param shown The theme: {@code dawn}, {@code day} or {@code dusk}.
     * @return The name of the theme file, without extension: {@code d-1-dawn}.
     */
    String getTheme(String shown)
    {
        return name + "-" + shown;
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
