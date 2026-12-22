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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionheart.stage.StageFile;

/**
 * The objects a stage creates by code, by role ({@link StageFile#ROLES}): the object numbers of the script of the
 * stages (docs/reference/formats/stage.md, "Script of the stages", offset 10), with the values of
 * docs/reference/specs/game-loop.md, "Stage script", and docs/reference/specs/objects-common.md, "Constants and
 * tables". Each number is an enemy index of the set of objects of the stage. The -1 of the script and the zeros of the
 * swings stand for none. The parts to destroy of the stages 9 to 14 of the script (1 and 1) are left out:
 * objects-common.md gives none for them, as only the worlds 1 and 3 place the generator of type 14. In 7_2 the stars
 * (18) and the swing (4, 6, 5, 17, the numbers of 7_1) are left out too: the set 7_e has the enemies 0 to 17 only,
 * its 17 is an explosion, and no swing (type 36) is placed in 7_2 (objects-swamp-tower.md, "Types").
 * 
 * <p>
 * A boss set is a switch inside its stage (bosses.md, "Switch to a boss stage"): 1_e keeps the row of 1_3 but both
 * explosions become its enemy 3 (bosses.md, "Swamp switch", step 3; objects-common.md, "Constants and tables"), and
 * the other numbers of 1_3 name no enemy of the set 1_e; 5_e keeps the row and the set of 5_1, the switch to the
 * airship loading nothing (bosses.md, "Metal dragon and airship"). The specs give no number for 6_e: it keeps the
 * row of 6_1 (TO BE DEFINED, docs/game.md "Kinds of a stage"), its enemies 9, 10 and 1 being of the same kinds.
 * </p>
 * 
 * <p>
 * The third cave of the remake, 2_3 ({@code convert.cave}), has the objects of 2_2.
 * </p>
 */
final class Roles
{
    /** No object for the role. */
    static final int NONE = -1;

    // CHECKSTYLE OFF: MagicNumber|MultipleStringLiterals
    /** Row of the stages of world 1. */
    private static final int[] SWAMP =
    {
        13, 14, 17, 19, 34, 35, NONE, NONE, NONE, NONE
    };
    /** Row of the stages of world 2. */
    private static final int[] TREES =
    {
        2, 1, NONE, NONE, NONE, 12, NONE, NONE, NONE, NONE
    };
    /** Row of the stages of world 3. */
    private static final int[] TOWER =
    {
        6, 7, 30, 31, 11, 36, 25, 26, 27, 33
    };
    /** Row of 5_1 and of its boss set 5_e. */
    private static final int[] RIDE =
    {
        3, 2, NONE, NONE, NONE, 9, 13, 15, 14, 16
    };
    /** Row of 6_1 and of its boss set 6_e. */
    private static final int[] FLIGHT =
    {
        9, 10, NONE, NONE, NONE, 1, NONE, NONE, NONE, NONE
    };
    /** Numbers of the roles, in the order of {@link StageFile#ROLES}, by stage. */
    private static final Map<String, int[]> NUMBERS = Map.ofEntries(Map.entry("1_1", SWAMP),
                                                                    Map.entry("1_2", SWAMP),
                                                                    Map.entry("1_3", SWAMP),
                                                                    Map.entry("1_e", new int[]
                                                                    {
                                                                        3, 3, NONE, NONE, NONE, NONE, NONE, NONE,
                                                                        NONE, NONE
                                                                    }),
                                                                    Map.entry("2_1", TREES),
                                                                    Map.entry("2_2", TREES),
                                                                    Map.entry("2_3", TREES),
                                                                    Map.entry("3_1", TOWER),
                                                                    Map.entry("3_2", TOWER),
                                                                    Map.entry("3_3", TOWER),
                                                                    Map.entry("4_1", new int[]
                                                                    {
                                                                        33, 32, NONE, NONE, NONE, 28, NONE, NONE,
                                                                        NONE, NONE
                                                                    }),
                                                                    Map.entry("5_1", RIDE),
                                                                    Map.entry("5_e", RIDE),
                                                                    Map.entry("6_1", FLIGHT),
                                                                    Map.entry("6_e", FLIGHT),
                                                                    Map.entry("7_1", new int[]
                                                                    {
                                                                        12, 13, NONE, NONE, NONE, 18, 4, 6, 5, 17
                                                                    }),
                                                                    Map.entry("7_2", new int[]
                                                                    {
                                                                        16, 17, NONE, NONE, NONE, NONE, NONE, NONE,
                                                                        NONE, NONE
                                                                    }),
                                                                    Map.entry("8_1", new int[]
                                                                    {
                                                                        14, 13, NONE, NONE, 3, 15, 6, 7, 8, 9
                                                                    }));
    // CHECKSTYLE ON: MagicNumber|MultipleStringLiterals

    /**
     * Get the objects of the roles of a stage.
     * 
     * @param stage The stage.
     * @return The enemy index of its set, by role, in the order of {@link StageFile#ROLES}, the roles without object
     *         left out.
     */
    static Map<String, Integer> of(Stage stage)
    {
        final Map<String, Integer> roles = new LinkedHashMap<>();
        final int[] numbers = NUMBERS.get(stage.id());
        if (numbers != null)
        {
            final List<String> names = StageFile.ROLES;
            for (int i = 0; i < names.size(); i++)
            {
                if (numbers[i] != NONE)
                {
                    roles.put(names.get(i), Integer.valueOf(numbers[i]));
                }
            }
        }
        return roles;
    }

    /**
     * Create the helper, never used.
     */
    private Roles()
    {
        throw new UnsupportedOperationException();
    }
}
