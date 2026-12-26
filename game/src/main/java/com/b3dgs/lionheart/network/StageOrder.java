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
package com.b3dgs.lionheart.network;

/**
 * Stage the host tells the guest to load, by numbers in the files that both have: no name and no path travels.
 * 
 * @param epoch The number of the stage in the session, from 0.
 * @param kind The kind of game.
 * @param story The number of the story in the list of the stories.
 * @param difficulty The number of the difficulty in the story.
 * @param stage The number of the stage in the story, for the version of the levels.
 * @param checkpoint The order of the checkpoint, -1 for the start.
 * @param amulet <code>true</code> when the amulet was found or the stage is a return to it.
 * @param passage The number of the passage to the stage, 0 for the loading picture.
 * @param debug <code>true</code> if the host found that both have the debug view, which opens his cheat mode.
 */
public record StageOrder(int epoch, GameKind kind, int story, int difficulty, int stage, int checkpoint, boolean amulet,
                         int passage, boolean debug)
{
    /**
     * Get the same order with what the host decided on the debug view.
     * 
     * @param allowed <code>true</code> if both machines have it.
     * @return The order.
     */
    public StageOrder withDebug(boolean allowed)
    {
        return new StageOrder(epoch, kind, story, difficulty, stage, checkpoint, amulet, passage, allowed);
    }
}
