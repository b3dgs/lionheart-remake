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

/**
 * Where the cheat mode ({@link PlayCheats}) can be used, decided here only (requirement P13; owner, 2026-12-26): in
 * what one player plays for himself, the story, the training and the random levels. In the speedrun, the battle, the
 * versus, the co-op and every game over the network, its keys answer nothing, but with the debug view allowed to the
 * program ({@link DeveloperMode#hasDebug()}); over the network, with the debug view allowed to the host and to his
 * guest ({@link HostLink#hasDebug()}).
 */
final class CheatRule
{
    /**
     * Tell if a play can use the cheat mode.
     * 
     * @param players The players of the play, those of the other machine included.
     * @param counted {@code true} if the result of the play counts: a speedrun, a battle or a versus.
     * @param debug {@code true} if the debug view is allowed to every machine of the play.
     * @return {@code true} if it can.
     */
    static boolean isAllowed(int players, boolean counted, boolean debug)
    {
        return debug || players == 1 && !counted;
    }

    /**
     * Private constructor.
     */
    private CheatRule()
    {
        throw new UnsupportedOperationException();
    }
}
