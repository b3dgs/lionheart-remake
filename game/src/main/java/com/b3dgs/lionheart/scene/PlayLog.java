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

import java.util.function.Consumer;

import com.b3dgs.lionheart.core.Event;
import com.b3dgs.lionheart.core.EventKind;

/**
 * What a playtest reads of the events of a play: the effects asked in the last step, by number, and the pickups taken
 * since the start. A listener of the events of the simulation, the same the sound service reads.
 */
public final class PlayLog implements Consumer<Event>
{
    /** The effects asked in the last step, by number. */
    private final boolean[] heard = new boolean[StagePlay.EFFECTS];
    /** The pickups taken since the start. */
    private int pickups;

    /**
     * Create the log.
     */
    PlayLog()
    {
        super();
    }

    /**
     * Forget the effects of the last step, at the start of a step.
     */
    void clear()
    {
        for (int i = 0; i < heard.length; i++)
        {
            heard[i] = false;
        }
    }

    /**
     * Tell whether an effect was asked in the last step.
     * 
     * @param effect The number of the effect.
     * @return {@code true} if it was asked.
     */
    public boolean isHeard(int effect)
    {
        return effect >= 0 && effect < heard.length && heard[effect];
    }

    /**
     * Get the pickups taken.
     * 
     * @return The count.
     */
    public int getPickups()
    {
        return pickups;
    }

    @Override
    public void accept(Event event)
    {
        if (event.getKind() == EventKind.SOUND && event.getValue() >= 0 && event.getValue() < heard.length)
        {
            heard[event.getValue()] = true;
        }
        else if (event.getKind() == EventKind.PICKUP)
        {
            pickups++;
        }
    }
}
