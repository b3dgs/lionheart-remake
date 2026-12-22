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
package com.b3dgs.lionheart.save;

import java.util.ArrayList;
import java.util.List;

/**
 * The best times of the player, one for each stage, story set and difficulty he ended (docs/remake/speedrun.md).
 * 
 * @param times The times, one at most for each stage of a story set in a difficulty.
 */
public record BestTimes(List<BestTime> times)
{
    /** The time of a stage that was never ended. */
    public static final long NO_TIME = -1L;
    /** No time. */
    public static final BestTimes NONE = new BestTimes(List.of());

    /**
     * Keep the times.
     * 
     * @param times The times.
     */
    public BestTimes
    {
        times = List.copyOf(times);
    }

    /**
     * Get the best time of a stage.
     * 
     * @param story The name of the story set.
     * @param stage The id of the stage.
     * @param difficulty The name of the difficulty.
     * @return The time, steps of the play; {@link #NO_TIME} for none.
     */
    public long get(String story, String stage, String difficulty)
    {
        final BestTime wanted = new BestTime(story, stage, difficulty, NO_TIME);
        for (final BestTime time : times)
        {
            if (time.isSameRun(wanted))
            {
                return time.steps();
            }
        }
        return NO_TIME;
    }

    /**
     * Get the times once a stage was ended: its time takes the place of the best one only if it is shorter.
     * 
     * @param time The time of the stage.
     * @return The times, these ones if the time is not a new best.
     */
    public BestTimes with(BestTime time)
    {
        final long best = get(time.story(), time.stage(), time.difficulty());
        if (best != NO_TIME && time.steps() >= best)
        {
            return this;
        }
        final List<BestTime> changed = new ArrayList<>(times);
        changed.removeIf(time::isSameRun);
        changed.add(time);
        return new BestTimes(changed);
    }
}
