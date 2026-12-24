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
package com.b3dgs.lionheart.view;

import com.b3dgs.lionheart.hero.Hero;

/**
 * The {@code climbOffset} of a hero who hangs or climbs (docs/reference/specs/camera-display.md, "Camera, vertical",
 * 3): the vertical shift that {@link StageCamera} is given so that catching a rope or a ledge does not move the view.
 */
public final class ClimbOffset
{
    /**
     * Full {@code climbOffset} of a hero who hangs (camera-display.md, "Constants and tables": 52, 44 in world 6, whose
     * rules are not done here).
     */
    public static final int FULL = 52;

    /**
     * Get the vertical shift of the camera for a hero who hangs or climbs ({@code climbOffset}, camera-display.md,
     * "Camera, vertical", 3; hero.md, "Climb"): {@code heroY} is his hands when he hangs, and the shift keeps his feet
     * where they were, so catching a rope or a ledge does not move the view. Climbing down from a rope (CLIMB and
     * ONROPE) or up (CLIMB and HANG): {@code F - min(climbCount, F)}; hanging: {@code F}; else 0.
     * 
     * <p>
     * The counter is taken from 0: the original reads it after the first step of the climb up, at 0 (hero.md,
     * "Climb": the shift is 52 at its start).
     * </p>
     * 
     * @param hero The hero.
     * @return The shift, in pixels, 0 to {@value #FULL}.
     */
    public static int get(Hero hero)
    {
        return get(hero.isClimbing(), hero.isOnRope(), hero.isHanging(), hero.getClimbCount());
    }

    /**
     * Get the vertical shift of the camera for the state of a hero, as {@link #get(Hero)}.
     * 
     * @param climbing {@code true} if he climbs up or down (CLIMB).
     * @param onRope {@code true} if he stands on a rope (ONROPE).
     * @param hanging {@code true} if he hangs, climbing up included (HANG).
     * @param climbCount The progress of the climb ({@code climbCount}).
     * @return The shift, in pixels, 0 to {@value #FULL}.
     */
    public static int get(boolean climbing, boolean onRope, boolean hanging, int climbCount)
    {
        final int offset;
        if (climbing && (onRope || hanging))
        {
            offset = FULL - Math.clamp(climbCount, 0, FULL);
        }
        else if (hanging)
        {
            offset = FULL;
        }
        else
        {
            offset = 0;
        }
        return offset;
    }

    /**
     * Private constructor: static methods only.
     */
    private ClimbOffset()
    {
        throw new UnsupportedOperationException();
    }
}
