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
package com.b3dgs.lionheart.convert.theme;

import com.b3dgs.lionheart.convert.level.Stage;

/**
 * The loading picture of a stage: the picture {@code <world>_x.png} of {@code original/pictures}, shown while the stage
 * loads when the flag {@code PICTURE} of its script row is set (stages 1_1, 3_1, 4_1, 5_1, 6_1 and 7_1, world 2 has no
 * picture, {@code docs/reference/specs/game-loop.md}, "Stage script"). It is written once for each world, as
 * {@value #FILE} in the theme folder of the world.
 */
public final class Loading
{
    /** Name of the picture in the theme folder. */
    public static final String FILE = "loading.png";

    /** The stages that show their picture while they load. */
    private static final String[] STAGES = {"1_1", "3_1", "4_1", "5_1", "6_1", "7_1"};

    /**
     * Get the key of the picture shown while a stage loads.
     * 
     * @param stage The stage.
     * @return The key in the resources, {@code null} if the stage shows no picture.
     */
    public static String picture(Stage stage)
    {
        for (final String id : STAGES)
        {
            if (id.equals(stage.id()))
            {
                return stage.getWorldFolder() + "/theme/" + FILE;
            }
        }
        return null;
    }

    /**
     * Get the name of the original picture of a world.
     * 
     * @param world The world, from 1 to 8.
     * @return The name of the file in {@code original/pictures}.
     */
    public static String source(int world)
    {
        return world + "_x.png";
    }

    /**
     * Create the helper, never used.
     */
    private Loading()
    {
        throw new UnsupportedOperationException();
    }
}
