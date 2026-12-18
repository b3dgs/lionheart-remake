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
 * The harm of a hero: the push of a hit (hero.md, "9. Pushed") and the drowning (hero.md, "3. Eaten or drowned").
 */
final class HeroHurt
{
    /** Steps of invulnerability left after a hit. */
    int pushed;
    /** No control and no change of direction. */
    boolean pushedFlag;
    /** Steps since he drowned, 0: not drowned. */
    int eaten;

    /**
     * Create the harm of the start of a life: none.
     */
    HeroHurt()
    {
        super();
    }

    /**
     * Put the harm of the start of a life: not pushed, not drowned.
     */
    void reset()
    {
        pushed = 0;
        pushedFlag = false;
        eaten = 0;
    }
}
