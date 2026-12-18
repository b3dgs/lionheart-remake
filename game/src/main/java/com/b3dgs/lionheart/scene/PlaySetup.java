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
package com.b3dgs.lionheart.scene;

import java.util.Map;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.sound.Tracks;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * What a play of one stage is made of until the stage files name their objects (batch G13): the stage file, the
 * placement of its objects and the actor type file of each enemy index of the placement.
 * 
 * @param stage The key of the stage file.
 * @param placement The key of the placement file of the objects.
 * @param enemies The actor type file of each enemy index of the placement.
 */
public record PlaySetup(ResourceKey stage, ResourceKey placement, Map<Integer, ResourceKey> enemies)
{
    /** Folder of the stage of the test world that the owner plays. */
    private static final String TEST_STAGE = "worlds/test/levels/moves/";
    /**
     * The test level of the hero ({@code worlds/test}), the scene the launchers start on: its training dummy is the
     * enemy 0 of its placement.
     */
    public static final PlaySetup TEST = new PlaySetup(new ResourceKey(TEST_STAGE + "stage.json"),
                                                       new ResourceKey(TEST_STAGE + "dummy-placement.json"),
                                                       Map.of(Integer.valueOf(0),
                                                              new ResourceKey("worlds/test/sprites/dummy-type.json")));
    /** Separator of the world and the stage in the name of a theme. */
    private static final char SEPARATOR = '-';
    /** Extension of a theme file. */
    private static final String EXTENSION = ".json";

    /**
     * Create a setup.
     * 
     * @param stage The key of the stage file.
     * @param placement The key of the placement file of the objects.
     * @param enemies The actor type file of each enemy index of the placement.
     */
    public PlaySetup
    {
        enemies = Map.copyOf(enemies);
    }

    /**
     * Get the music of a stage from the name of its theme file, {@code <world>-<stage>.json} as the converter names
     * them (the stage file names no music yet, batch G13).
     * 
     * @param file The stage file.
     * @return The song of the stage, {@code null} if the name of its theme does not give one.
     */
    public static Track getMusic(StageFile file)
    {
        final String path = file.theme().path();
        final String name = path.substring(path.lastIndexOf('/') + 1);
        final int separator = name.indexOf(SEPARATOR);
        Track track = null;
        if (separator > 0 && name.endsWith(EXTENSION) && isNumber(name.substring(0, separator)))
        {
            final int world = Integer.parseInt(name.substring(0, separator));
            track = Tracks.stage(world, name.substring(0, name.length() - EXTENSION.length()), false);
        }
        return track;
    }

    /**
     * Tell whether a text is a number of digits.
     * 
     * @param text The text.
     * @return {@code true} for digits only.
     */
    private static boolean isNumber(String text)
    {
        return !text.isEmpty() && text.chars().allMatch(Character::isDigit);
    }
}
