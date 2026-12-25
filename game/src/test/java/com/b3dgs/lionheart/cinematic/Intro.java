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
package com.b3dgs.lionheart.cinematic;

import java.util.Set;

import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.scene.Game;

/**
 * The intro of the resources, for the tests.
 */
final class Intro
{
    /** The resources. */
    static final Resources RESOURCES = Game.createResources();
    /** The folder of the intro. */
    static final String FOLDER = "cinematics/intro/";
    /** The timeline. */
    static final CinematicFile FILE = CinematicFile.load(RESOURCES, CinematicFile.INTRO);
    /** The pictures. */
    static final PictureTable PICTURES = PictureTable.load(RESOURCES, FOLDER);

    /**
     * No instance.
     */
    private Intro()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Create a player of the intro.
     * 
     * @param seed The seed of the random numbers.
     * @return The player.
     */
    static CinematicPlayer player(long seed)
    {
        return new CinematicPlayer(FILE, PICTURES, seed, Set.of(), Credits.NONE);
    }

    /**
     * Create a player of the intro with the dynamic effects of the remake.
     * 
     * @param seed The seed of the random numbers.
     * @return The player.
     */
    static CinematicPlayer effects(long seed)
    {
        return new CinematicPlayer(FILE, PICTURES, seed, Set.of(), Credits.NONE, new CinematicOptions(true, 0));
    }

    /**
     * Step a player until it shows a frame of the recording.
     * 
     * @param player The player.
     * @param frame The frame.
     */
    static void until(CinematicPlayer player, int frame)
    {
        while (player.getFrame() < frame && !player.isFinished())
        {
            player.step(false);
        }
    }

    /**
     * Get the palette of a picture.
     * 
     * @param name The picture.
     * @return The colours.
     */
    static int[] palette(String name)
    {
        return PICTURES.get(name).palette();
    }
}
