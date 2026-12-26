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

import java.util.List;
import java.util.Locale;

import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.view.Filters;
import com.b3dgs.lionheart.view.ViewMode;

/**
 * The options of the picture that the launcher menu reads and changes: the view, the original game, the filter, the
 * scaling and the effects. Each change is kept in the options of the model with the tune effect of a change
 * ({@link LauncherModel}).
 */
public final class LauncherPicture
{
    /** Prefix of the key of the name of a view. */
    private static final String VIEW_KEY = "launcher.view.";
    /** Prefix of the key of the name of a filter. */
    private static final String FILTER_KEY = "launcher.filter.";

    /** The model of the launcher menu. */
    private final LauncherModel model;

    /**
     * Create the options.
     * 
     * @param model The model of the launcher menu.
     */
    LauncherPicture(LauncherModel model)
    {
        super();

        this.model = model;
    }

    /**
     * Get the name of the view played as the player reads it: the view of the original in the original game
     * ({@link #isOriginalGame()}), else the view chosen.
     * 
     * @return The text.
     */
    public String getViewText()
    {
        final ViewMode view = isOriginalGame() ? ViewMode.ORIGINAL : model.getOptions().view();
        return model.text(VIEW_KEY + view.name().toLowerCase(Locale.ROOT));
    }

    /**
     * Tell if the player chooses the view, the dynamic effects of the cinematics and the ambience: not on the original
     * display, which fixes them, nor with the option "Original game", which sets them.
     * 
     * @return {@code true} if the rows of the view and of the effects change something.
     */
    public boolean isViewChosen()
    {
        return model.getFeatures().view() && !model.getOptions().originalGame();
    }

    /**
     * Change the view: the next one of {@link Options#VIEWS} or the one before, as a ring. The frame takes its size
     * when the game starts. Nothing changes when the display fixes the view or the option "Original game" sets it.
     * 
     * @param direction -1 or +1.
     */
    public void changeView(int direction)
    {
        if (isViewChosen())
        {
            final ViewMode view = LauncherValues.next(Options.VIEWS, model.getOptions().view(), direction);
            model.change(options -> options.view(view));
        }
    }

    /**
     * Tell if the option "Original game" is on: chosen, or forced by the original display.
     * 
     * @return {@code true} for the original game.
     */
    public boolean isOriginalGame()
    {
        return !model.getFeatures().view() || model.getOptions().originalGame();
    }

    /**
     * Switch the option "Original game" (docs/remake/views.md, "Decisions"): the view of the original, its rules, its
     * flicker and its flight, or the remake in the view chosen. The frame takes its size when the game starts. Nothing
     * changes on the original display, which forces it.
     */
    public void toggleOriginalGame()
    {
        if (model.getFeatures().view())
        {
            final boolean original = !model.getOptions().originalGame();
            model.change(options -> options.originalGame(original));
        }
    }

    /**
     * Tell if the dynamic effects of the cinematics are shown: chosen, never in the original game.
     * 
     * @return {@code true} if they are shown.
     */
    public boolean isCinematicEffectsShown()
    {
        return !isOriginalGame() && model.getOptions().cinematicEffects();
    }

    /**
     * Tell if the ambience of the worlds is shown (requirement S10): chosen, never in the original game.
     * 
     * @return {@code true} if it is shown.
     */
    public boolean isAmbienceShown()
    {
        return !isOriginalGame() && model.getOptions().ambience();
    }

    /**
     * Switch the ambience of the worlds (requirement S10), which the original game never shows: nothing changes on the
     * original display nor with the option "Original game".
     */
    public void toggleAmbience()
    {
        if (isViewChosen())
        {
            final boolean shown = !model.getOptions().ambience();
            model.change(options -> options.ambience(shown));
        }
    }

    /**
     * Tell if the panel of the play shows the level of the sword (requirement S1): chosen, never in the original game.
     * 
     * @return {@code true} if it is shown.
     */
    public boolean isSwordLevelShown()
    {
        return !isOriginalGame() && model.getOptions().swordLevel();
    }

    /**
     * Switch the level of the sword in the panel of the play (requirement S1), which the original game never shows:
     * nothing changes on the original display nor with the option "Original game".
     */
    public void toggleSwordLevel()
    {
        if (isViewChosen())
        {
            final boolean shown = !model.getOptions().swordLevel();
            model.change(options -> options.swordLevel(shown));
        }
    }

    /**
     * Get the filters offered: none, then those the renderer supports.
     * 
     * @return The ids of the filters.
     */
    public List<String> getFilters()
    {
        return Filters.offered(model.getFeatures().supported()).stream().map(OutputFilter::id).toList();
    }

    /**
     * Get the name of the filter chosen as the player reads it.
     * 
     * @return The text of its key when the strings have it, else the name of its id in capitals.
     */
    public String getFilterText()
    {
        final String id = model.getOptions().filter();
        final String name = id.substring(id.lastIndexOf(':') + 1);
        final String key = FILTER_KEY + name;
        return model.hasText(key) ? model.text(key) : name.toUpperCase(Locale.ROOT);
    }

    /**
     * Change the filter: the next one offered or the one before, as a ring. The display follows at once.
     * 
     * @param direction -1 or +1.
     */
    public void changeFilter(int direction)
    {
        final String filter = LauncherValues.next(getFilters(), model.getOptions().filter(), direction);
        model.change(options -> options.filter(filter));
        model.getRequests().display().accept(model.getOptions());
    }

    /**
     * Switch the scaling by whole multiples. The display follows at once.
     */
    public void toggleScaling()
    {
        final boolean whole = !model.getOptions().wholeScaling();
        model.change(options -> options.wholeScaling(whole));
        model.getRequests().display().accept(model.getOptions());
    }

    /**
     * Switch the dynamic effects of the cinematics (requirement S8), which the original game never shows: nothing
     * changes on the original display nor with the option "Original game".
     */
    public void toggleCinematicEffects()
    {
        if (isViewChosen())
        {
            final boolean effects = !model.getOptions().cinematicEffects();
            model.change(options -> options.cinematicEffects(effects));
        }
    }
}
