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
package com.b3dgs.lionheart.menu;

import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.save.Saves;

/**
 * The saved story that the row Continue of the first panel resumes: the one of the mode, the story set and the
 * difficulty chosen, the co-op having its own (docs/remake/launcher.md, "Continue"). A save that is still at the start
 * of its first stage resumes nothing: it is what a new game, a game over and the end of the story leave.
 */
public final class LauncherContinue
{
    /** The model. */
    private final LauncherModel model;
    /** The saves. */
    private final Saves saves;
    /** The save looked for last, {@code null} to look for it again. */
    private String looked;
    /** The id of the stage reached in the save looked for last, {@code null} for none. */
    private String stage;

    /**
     * Create the saved story.
     * 
     * @param model The model.
     * @param saves The saves.
     */
    LauncherContinue(LauncherModel model, Saves saves)
    {
        super();

        this.model = model;
        this.saves = saves;
    }

    /**
     * Look for the save again: a story may have been played since.
     */
    public void refresh()
    {
        looked = null;
    }

    /**
     * Tell if there is a story to resume.
     * 
     * @return {@code true} if so.
     */
    public boolean isOffered()
    {
        return getStage() != null;
    }

    /**
     * Get the stage reached in the save of the choices made.
     * 
     * @return The id of the stage, {@code null} if there is nothing to resume.
     */
    public String getStage()
    {
        if (!model.getMode().isStory())
        {
            return null;
        }
        final String story = model.getMode().isCoop() ? model.getStory() + Saves.SHARED : model.getStory();
        final String difficulty = model.getOptions().difficulty();
        final String wanted = story + "/" + difficulty;
        if (!wanted.equals(looked))
        {
            looked = wanted;
            stage = saves.findProgress(story, difficulty).filter(this::isStarted).map(Progress::stage).orElse(null);
        }
        return stage;
    }

    /**
     * Tell if a progress is past the start of the story chosen, in a stage that the story still has.
     * 
     * @param progress The progress.
     * @return {@code true} if so.
     */
    private boolean isStarted(Progress progress)
    {
        final boolean first = progress.stage().equals(model.getStartStage());
        return model.getStages().contains(progress.stage())
               && (!first || progress.checkpoint() != Progress.NO_CHECKPOINT);
    }

    /**
     * Get what the first panel says of the save.
     * 
     * @return The stage reached.
     */
    public String getText()
    {
        return model.text("launcher.stage-reached", getStage());
    }
}
