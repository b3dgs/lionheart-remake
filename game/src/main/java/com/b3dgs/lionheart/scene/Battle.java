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
 * A run of the battle: the waves of an arena in a difficulty (docs/remake/battle.md). It ends after the last wave or
 * at the death of the hero. The best time is the longest one held; its end tells whether the battle is won, the time
 * held and the best time.
 */
final class Battle extends ModeRun
{
    /** Key of the text of a victory. */
    static final String WON = "battle.won";
    /** Key of the text of a defeat. */
    static final String LOST = "battle.lost";

    /**
     * Create a run.
     * 
     * @param saves The saves.
     * @param strings The texts.
     * @param story The name of the story set.
     * @param stage The id of the stage in the story set.
     * @param difficulty The name of the difficulty.
     */
    Battle(Saves saves, StringTable strings, String story, String stage, String difficulty)
    {
        super(saves, strings, story, stage, difficulty);
    }

    /**
     * Create the run of the mode chosen in the launcher menu.
     * 
     * @param services The services of the launcher, with their saves.
     * @param model The model of the menu.
     * @return The run.
     */
    static Battle of(PlayServices services, LauncherModel model)
    {
        return new Battle(services.saves(),
                          services.strings(),
                          model.getTimeStory(),
                          model.getTimeStage(),
                          model.getOptions().difficulty());
    }

    @Override
    BestTimes keep(BestTimes times, BestTime time)
    {
        return times.withLongest(time);
    }

    @Override
    void write(StringBuilder lines, Result result)
    {
        append(lines, result.won() ? WON : LOST);
        append(lines, TIME, result.steps());
        if (result.best())
        {
            append(lines, NEW_BEST);
        }
        else
        {
            append(lines, BEST, result.before());
        }
    }
}
