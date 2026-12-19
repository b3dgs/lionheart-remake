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
 * The place of the boss part: its cage, the centre and the line of the hero, the speed of the forced scrolling.
 */
final class BossPlace
{
    /** Left of the cage, {@code heroX}, pixels. */
    int cageLeft;
    /** Right of the cage, {@code heroX}, pixels. */
    int cageRight;
    /** Wanted {@code heroY - screenY}. */
    int heroCenter;
    /** Last {@code heroY - screenY}. */
    int heroCenterEnd;
    /** The line of the hero in the picture of the boss part, {@link BossSwitch#NO_LINE} for the one of the stage. */
    int heroLine = BossSwitch.NO_LINE;
    /** Speed of the forced scrolling of the boss part, 16.16 pixels by step. */
    int force;

    /**
     * Create the state of the start.
     */
    BossPlace()
    {
        super();
    }
}
