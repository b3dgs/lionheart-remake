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
 * The assisted jump of a hero (requirement P4): the option of his player and its counters.
 */
public final class HeroAssist
{
    /** Assisted jump (requirement P4). */
    boolean enabled;
    /** Steps left to jump after he walked off an edge, with the assisted jump. */
    int coyote;
    /** Steps left of a jump asked in the air, with the assisted jump. */
    int buffer;

    /**
     * Create the assisted jump of the start: off.
     */
    HeroAssist()
    {
        super();
    }

    /**
     * Tell whether the jump is assisted (requirement P4).
     * 
     * @return {@code true} if assisted.
     */
    public boolean isEnabled()
    {
        return enabled;
    }

    /**
     * Set the assisted jump (requirement P4, the option {@code assistedJump} of the player).
     * 
     * @param assisted {@code true} to assist the jump.
     */
    public void setEnabled(boolean assisted)
    {
        enabled = assisted;
    }

    /**
     * Put the assisted jump of the start: off, no step left.
     */
    void reset()
    {
        enabled = false;
        coyote = 0;
        buffer = 0;
    }
}
