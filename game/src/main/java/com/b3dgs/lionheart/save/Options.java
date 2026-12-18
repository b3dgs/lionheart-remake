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

import java.util.List;

import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.view.ViewMode;

/**
 * The options of the player, written in {@code options.json} ({@link OptionsFile}).
 * 
 * @param view The view (requirement V1).
 * @param originalFlicker {@code true} for the flicker of the original skies and waves (requirement V4), {@code false}
 *            for the mean of the two colours.
 * @param originalHalfRate {@code true} to draw 6_1 and 6_e at 25 pictures per second (requirement V5), {@code false} at
 *            the rate of the screen.
 * @param filter The id of the output filter of the engine (requirement V7), {@code lionengine:none} for none.
 * @param swordLevel {@code true} to show the sword level in the panel (requirement S1).
 * @param assistedJump {@code true} for the assisted jump (requirement P4).
 * @param language The language of the texts, {@link #SYSTEM_LANGUAGE} for the language of the system.
 * @param musicVolume The volume of the music, from 0 to 1.
 * @param effectsVolume The volume of the effects, from 0 to 1.
 * @param bindings The bindings of the actions of each player, by index (requirement P5).
 */
public record Options(ViewMode view,
                      boolean originalFlicker,
                      boolean originalHalfRate,
                      String filter,
                      boolean swordLevel,
                      boolean assistedJump,
                      String language,
                      double musicVolume,
                      double effectsVolume,
                      List<Bindings> bindings)
{
    /** The language of the system, the default. */
    public static final String SYSTEM_LANGUAGE = "system";
    /** The view until the player chooses one: TO BE DEFINED by the owner (docs/game.md, "Open points"). */
    public static final ViewMode DEFAULT_VIEW = ViewMode.WIDE;
    /** The options of a first start: every option of the original off, full volumes, the default bindings. */
    public static final Options DEFAULT = new Options(DEFAULT_VIEW,
                                                      false,
                                                      false,
                                                      OutputFilter.NONE.id(),
                                                      false,
                                                      false,
                                                      SYSTEM_LANGUAGE,
                                                      1.0,
                                                      1.0,
                                                      List.of(Actions.createDefaultBindings()));

    /**
     * Keep the values.
     * 
     * @param view The view.
     * @param originalFlicker The flicker of the original.
     * @param originalHalfRate The 25 pictures per second of 6_1 and 6_e.
     * @param filter The id of the output filter.
     * @param swordLevel The sword level shown.
     * @param assistedJump The assisted jump.
     * @param language The language of the texts.
     * @param musicVolume The volume of the music.
     * @param effectsVolume The volume of the effects.
     * @param bindings The bindings of each player.
     */
    public Options
    {
        bindings = List.copyOf(bindings);
    }

    /**
     * Get the bindings of a player: his own, or the default ones when the options have none for him.
     * 
     * @param player The index of the player.
     * @return The bindings.
     */
    public Bindings getBindings(int player)
    {
        if (player < bindings.size())
        {
            return bindings.get(player);
        }
        return Actions.createDefaultBindings();
    }

    /**
     * Get the language of the texts.
     * 
     * @param system The language of the system.
     * @return The language of the options, the one of the system if they name none.
     */
    public String getLanguage(String system)
    {
        if (SYSTEM_LANGUAGE.equals(language))
        {
            return system;
        }
        return language;
    }
}
