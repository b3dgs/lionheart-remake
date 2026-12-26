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
package com.b3dgs.lionheart.hero;

/**
 * The harm of a hero: the push of a hit (hero.md, "9. Pushed"), the drowning (hero.md, "3. Eaten or drowned") and the
 * death (hero-fight.md, "Death").
 */
final class HeroHurt
{
    /** Steps of invulnerability left after a hit. */
    int pushed;
    /** No control and no change of direction. */
    boolean pushedFlag;
    /** The last hit came while he flew on his dragon: he blinks whatever the rule of the stage (owner). */
    boolean flying;
    /** Steps since he drowned, 0: not drowned. */
    int eaten;
    /** {@link #eaten} counts a drowning, not a meal of a plant. */
    boolean sinking;
    /** Steps of the death left, 0: alive ({@code dead} of hero-fight.md, "State"). */
    int dead;
    /** He does not move while dying ({@code freeze}). */
    boolean freeze;
    /** The death is over, the stage must restart ({@code really_dead}). */
    boolean reallyDead;
    /**
     * Nothing hurts nor kills him any more: from the victory to the end of the stage (requirement P11). Kept by
     * {@link #reset()}: a restart does not end it.
     */
    boolean safe;
    /** His death does not end: he stays on the ground and does not come back ({@link Hero#setOut(boolean)}). */
    boolean out;

    /**
     * Create the harm of the start of a life: none.
     */
    HeroHurt()
    {
        super();
    }

    /**
     * Put the harm of the start of a life: not pushed, not drowned, alive.
     */
    void reset()
    {
        pushed = 0;
        pushedFlag = false;
        flying = false;
        eaten = 0;
        sinking = false;
        dead = 0;
        freeze = false;
        reallyDead = false;
        out = false;
    }
}
