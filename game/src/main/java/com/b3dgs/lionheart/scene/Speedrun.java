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

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionheart.menu.LauncherModel;
import com.b3dgs.lionheart.save.BestTime;
import com.b3dgs.lionheart.save.BestTimes;
import com.b3dgs.lionheart.save.Saves;

/**
 * A run of the speedrun: one stage of a story set in a difficulty (docs/remake/speedrun.md). The best time is the
 * shortest one; its end tells the time, the best time before it and whether it is a new best.
 */
final class Speedrun extends ModeRun
{
    /**
     * Create a run.
     * 
     * @param saves The saves.
     * @param strings The texts.
     * @param story The name of the story set.
     * @param stage The id of the stage in the story set.
     * @param difficulty The name of the difficulty.
     */
    Speedrun(Saves saves, StringTable strings, String story, String stage, String difficulty)
    {
        super(saves, strings, story, stage, difficulty);
    }

    /**
     * Create the run of what is chosen in the launcher menu.
     * 
     * @param services The services of the launcher, with their saves.
     * @param model The model of the menu.
     * @return The run.
     */
    static Speedrun of(PlayServices services, LauncherModel model)
    {
        return new Speedrun(services.saves(),
                            services.strings(),
                            model.getStory(),
                            model.getStage(),
                            model.getOptions().difficulty());
    }

    @Override
    BestTimes keep(BestTimes times, BestTime time)
    {
        return times.with(time);
    }

    @Override
    void write(StringBuilder lines, Result result)
    {
        append(lines, TIME, result.steps());
        if (!result.best())
        {
            append(lines, BEST, result.before());
        }
        else if (result.before() == BestTimes.NO_TIME)
        {
            append(lines, NEW_BEST);
            append(lines, FIRST);
        }
        else
        {
            append(lines, NEW_BEST);
            append(lines, BEFORE, result.before());
        }
    }
}
