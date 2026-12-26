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

import com.b3dgs.lionheart.panel.Prompt;

/**
 * The time of a play, counted in its steps and never read from the clock of the machine, so the same inputs give the
 * same time (docs/remake/speedrun.md). It has no time any more once the play was quit or the cheat mode was on.
 */
final class SpeedrunClock
{
    /** The steps counted, {@link PlayScene#NOT_ENDED} for a play without time. */
    private long steps;
    /** The fight of the arena of the play is decided, never in a stage that is no arena: the time stands. */
    private boolean decided;

    /**
     * Create the clock, at zero.
     */
    private SpeedrunClock()
    {
        super();
    }

    /**
     * Create a clock, at zero.
     * 
     * @return The clock.
     */
    static SpeedrunClock create()
    {
        return new SpeedrunClock();
    }

    /**
     * Follow a step of the play, once it was run: a step under a prompt (the pause, the question of the quit) does not
     * count, nor one after the step the fight of an arena is decided in ({@link PlayArena#isDecided()}). The cheat
     * mode ends the count for good: its keys change the stage and the hero.
     * 
     * @param play The play.
     */
    void step(StagePlay play)
    {
        if (play.getCheats().isOn())
        {
            cancel();
        }
        else if (hasTime() && play.getPrompt() == Prompt.NONE && !decided)
        {
            steps++;
            decided = play.getArena() != null && play.getArena().isDecided();
        }
    }

    /**
     * Forget the time, for good.
     */
    void cancel()
    {
        steps = PlayScene.NOT_ENDED;
    }

    /**
     * Tell if the play still has a time.
     * 
     * @return {@code true} until {@link #cancel()} or the cheat mode.
     */
    boolean hasTime()
    {
        return steps != PlayScene.NOT_ENDED;
    }

    /**
     * Get the time.
     * 
     * @return The steps counted, {@link PlayScene#NOT_ENDED} for a play without time.
     */
    long getSteps()
    {
        return steps;
    }

    /**
     * Show the time of the host of a network game.
     * 
     * @param shown The steps counted, {@link PlayScene#NOT_ENDED} for a play without time.
     */
    void show(long shown)
    {
        steps = shown;
    }
}
