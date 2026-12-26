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
 * A fight of the versus (docs/remake/versus.md): one round in an arena whose heroes fight each other. It ends when one
 * player at most is alive. Its end tells who won, or that nobody did, and how long it lasted; no time is kept.
 */
final class Versus extends ModeRun
{
    /** Key of the text of a victory, with the number of the player. */
    static final String WON = "versus.won";
    /** Key of the text of a draw. */
    static final String DRAW = "versus.draw";

    /**
     * Create a fight.
     * 
     * @param saves The saves, never changed.
     * @param strings The texts.
     * @param story The name of the story set.
     * @param stage The id of the stage in the story set.
     * @param difficulty The name of the difficulty.
     */
    Versus(Saves saves, StringTable strings, String story, String stage, String difficulty)
    {
        super(saves, strings, story, stage, difficulty);
    }

    /**
     * Create the fight of the mode chosen in the launcher menu.
     * 
     * @param services The services of the launcher, with their saves.
     * @param model The model of the menu.
     * @return The fight.
     */
    static Versus of(PlayServices services, LauncherModel model)
    {
        return new Versus(services.saves(),
                          services.strings(),
                          model.getTimeStory(),
                          model.getTimeStage(),
                          model.getOptions().difficulty());
    }

    /**
     * Create the run of the guest of a network game.
     * 
     * @param services The services of the launcher.
     * @param game What is played.
     * @return The run.
     */
    static Versus of(PlayServices services, NetworkGame game)
    {
        final String story = StorySaves.getStoryName(game.story());
        return new Versus(services.saves(),
                          services.strings(),
                          story,
                          story,
                          StorySaves.getDifficultyName(game.difficulty()));
    }

    @Override
    BestTimes keep(BestTimes times, BestTime time)
    {
        return times;
    }

    @Override
    void write(StringBuilder lines, Result result)
    {
        if (result.winner() == PlayArena.NOBODY)
        {
            append(lines, DRAW);
        }
        else
        {
            appendPlayer(lines, WON, result.winner());
        }
        append(lines, TIME, result.steps());
    }
}
