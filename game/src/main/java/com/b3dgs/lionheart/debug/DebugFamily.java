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
package com.b3dgs.lionheart.debug;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionheart.input.Actions;

/**
 * The families of the debug view of a development build (requirement G8, docs/remake/debug-view.md), each with the
 * action that switches it. The state of the heroes and the hit points are shown at the start of a play, as before the
 * other ones existed.
 */
public enum DebugFamily
{
    /** The state of each hero, in text. */
    STATE(Actions.DEBUG_STATE, true),
    /** The hit points of the actors that can be hit. */
    HIT_POINTS(Actions.DEBUG_HIT_POINTS, true),
    /** The layers of the picture: their commands, the lines of those of the theme. */
    LAYERS(Actions.DEBUG_LAYERS, false),
    /** What the collision sees of the tiles, and the marks of the cells. */
    TILES(Actions.DEBUG_TILES, false),
    /** The boxes of the heroes and of the actors. */
    BOXES(Actions.DEBUG_BOXES, false),
    /** The start, the checkpoints and the exits of the level. */
    MARKERS(Actions.DEBUG_MARKERS, false),
    /** The window the actors are created and removed around, reduced in a corner. */
    WINDOW(Actions.DEBUG_WINDOW, false),
    /** The statistics of the frames, in every scene. */
    STATISTICS(Actions.DEBUG_STATISTICS, false);

    /** The action that switches the family. */
    private final Action action;
    /** {@code true} if shown at the start. */
    private final boolean shown;

    /**
     * Create the family.
     * 
     * @param action The action that switches it.
     * @param shown {@code true} if shown at the start.
     */
    DebugFamily(Action action, boolean shown)
    {
        this.action = action;
        this.shown = shown;
    }

    /**
     * Get the action that switches the family.
     * 
     * @return The action.
     */
    public Action getAction()
    {
        return action;
    }

    /**
     * Tell if the family is shown at the start.
     * 
     * @return {@code true} if shown.
     */
    public boolean isShownAtStart()
    {
        return shown;
    }
}
