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

import com.b3dgs.lionheart.view.PlayerView;

/**
 * The steps a play waits without the game, then those it is drawn black, after a load, and after a death in the view of
 * the original mode (game-loop.md, "The 43 black frames of a lost life"; {@link StagePlay}).
 */
final class PlayWaits
{
    /** {@code true} for the waits of the original. */
    private final boolean original;
    /** Steps left without the game. */
    private int wait;
    /** Steps of the game left drawn black. */
    private int black;

    /**
     * Create the waits of a load.
     * 
     * @param original {@code true} for the waits of the original, {@code false} for none.
     */
    private PlayWaits(boolean original)
    {
        super();

        this.original = original;
        wait = original ? StagePlay.LOAD_WAIT : 0;
        black = original ? StagePlay.BLACK_STEPS : 0;
    }

    /**
     * Create the waits of a load.
     * 
     * @param original {@code true} for the waits of the original, {@code false} for none.
     * @return The waits.
     */
    static PlayWaits create(boolean original)
    {
        return new PlayWaits(original);
    }

    /**
     * Tell if the play waits without the game.
     * 
     * @return {@code true} while it waits.
     */
    boolean isWaiting()
    {
        return wait > 0;
    }

    /**
     * Tell if the play is drawn black.
     * 
     * @return {@code true} while it waits, then for the first steps of the game.
     */
    boolean isBlack()
    {
        return wait > 0 || black > 0;
    }

    /**
     * Count a step without the game.
     */
    void stepWait()
    {
        wait = Math.max(0, wait - 1);
    }

    /**
     * Count a step of the game.
     */
    void stepGame()
    {
        black = Math.max(0, black - 1);
    }

    /**
     * Show the play from its first step, without the steps of a load: after a link that names its passage.
     */
    void showAtOnce()
    {
        wait = 0;
        black = 0;
    }

    /**
     * Draw the play black for {@link StagePlay#BLACK_STEPS} steps: the keys of no stage of the cheat mode.
     */
    void blacken()
    {
        black = StagePlay.BLACK_STEPS;
    }

    /**
     * Wait after a restart of the stage, drawn black then, in the view of the original mode only
     * ({@link StagePlay}).
     * 
     * @param view The view of the first player.
     */
    void restart(PlayerView view)
    {
        if (original && view.isOriginal())
        {
            wait = StagePlay.RESTART_WAIT;
            black = StagePlay.BLACK_STEPS;
        }
    }
}
