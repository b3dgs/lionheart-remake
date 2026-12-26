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
 * The extro of the game, for the tests.
 */
final class Extro
{
    /** The resources of the game. */
    static final Resources RESOURCES = Game.createResources();
    /** The folder of the extro. */
    static final String FOLDER = "cinematics/extro/";
    /** The timeline. */
    static final CinematicFile FILE = CinematicFile.load(RESOURCES, CinematicFile.EXTRO);
    /** The pictures. */
    static final PictureTable PICTURES = PictureTable.load(RESOURCES, FOLDER);
    /** The credits. */
    static final Credits CREDITS = Credits.load(RESOURCES, Credits.EXTRO);
    /** The flag of the ending with the amulet. */
    static final String AMULET = "amulet";
    /** The flag of the ending without the amulet. */
    static final String NO_AMULET = "no-amulet";

    /**
     * No instance.
     */
    private Extro()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Create a player of an ending.
     * 
     * @param amulet {@code true} for the ending with the amulet.
     * @return The player.
     */
    static CinematicPlayer player(boolean amulet)
    {
        return new CinematicPlayer(FILE, PICTURES, 1L, Set.of(amulet ? AMULET : NO_AMULET), CREDITS);
    }

    /**
     * Create a player of the ending with the amulet, with the dynamic effects of the remake.
     * 
     * @param width The width of the frame.
     * @return The player.
     */
    static CinematicPlayer effects(int width)
    {
        return new CinematicPlayer(FILE, PICTURES, 1L, Set.of(AMULET), CREDITS, CinematicOptions.of(true, width));
    }

    /**
     * Step a player until a frame of the recording, without press.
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
}
