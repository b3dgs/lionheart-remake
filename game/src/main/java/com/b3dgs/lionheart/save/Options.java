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

import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.PlayerBindings;
import com.b3dgs.lionheart.view.ViewMode;

/**
 * The options of the player, written in {@code options.json} ({@link OptionsFile}).
 * 
 * @param view The view the player chose, {@link ViewMode#BASE} or {@link ViewMode#WIDE} (requirement V1): the one
 *            played when {@code originalGame} is off.
 * @param originalGame {@code true} for the option "Original game" (docs/remake/views.md, "Decisions"): the view of the
 *            original ({@link ViewMode#ORIGINAL}) and every rule of the original mode, the flicker of the original on
 *            a display of 50 Hz or a multiple of it (requirement V4), the flight of 6_1 and 6_e at 25 pictures per
 *            second (V5), no dynamic effect in the cinematics nor in the play; {@code false} for the remake in the view
 *            chosen.
 * @param filter The id of the output filter of the engine (requirement V7), {@code lionengine:none} for none.
 * @param swordLevel {@code true} to show the sword level in the panel (requirement S1).
 * @param assistedJump {@code true} for the assisted jump (requirement P4).
 * @param language The language of the texts, {@link #SYSTEM_LANGUAGE} for the language of the system.
 * @param musicVolume The volume of the music, from 0 to 1.
 * @param effectsVolume The volume of the effects, from 0 to 1.
 * @param bindings The bindings of the actions of each player, by index (requirement P5).
 * @param story The name of the story played, the folder of {@code stories/} (requirement P2).
 * @param difficulty The name of the difficulty played, the file of {@code difficulties/} without extension.
 * @param wholeScaling {@code true} to scale the frame by whole multiples only (ADR 0003), {@code false} to fit.
 * @param verticalSync {@code true} for the vertical synchronization, each picture shown whole, {@code false} without it
 *            (requirement V12); read only where the player has the choice.
 * @param touchLeftHanded {@code true} for the touch controls with the pad at the right.
 * @param touchSize The size of the touch controls, from 0 (small) to {@link #TOUCH_SIZES} - 1 (large).
 * @param jumpWithUp {@code true} if the stick up jumps (one button, the original default), {@code false}
 *            if only the jump button does (two buttons, menu.md, "What the values change in the game").
 * @param dynamicEffects {@code true} for the dynamic effects of the remake (docs/remake/cinematic-effects.md and
 *            docs/remake/themes.md): those of the cinematics (rays of the sun, flame of the candle, dust, wind) and the
 *            ambience of the themes in the play, as leaves, fog, rain or dust, with its sounds; {@code false} for none
 *            of them. Never in the original game.
 * @param mode The id of the mode of the game chosen in the launcher menu ({@code menu.GameMode}).
 * @param stage The id of the stage a stage mode plays, in the story chosen; empty for the first stage of the story.
 * @param seed The seed of the level of the mode that makes it from one, from 0 to {@link #SEEDS} - 1.
 * @param splitScreen {@code true} for a view for each player of the co-op, side by side, {@code false} for
 *             one that they share (docs/remake/coop.md, "Split screen").
 */
public record Options(ViewMode view,
                      boolean originalGame,
                      String filter,
                      boolean swordLevel,
                      boolean assistedJump,
                      String language,
                      double musicVolume,
                      double effectsVolume,
                      List<Bindings> bindings,
                      String story,
                      String difficulty,
                      boolean wholeScaling,
                      boolean verticalSync,
                      boolean touchLeftHanded,
                      int touchSize,
                      boolean jumpWithUp,
                      boolean dynamicEffects,
                      String mode,
                      String stage,
                      int seed,
                      boolean splitScreen)
{
    /** The language of the system, the default. */
    public static final String SYSTEM_LANGUAGE = "system";
    /** The story of a first start. */
    public static final String DEFAULT_STORY = "lionheart";
    /** The difficulty of a first start. */
    public static final String DEFAULT_DIFFICULTY = "normal";
    /** The mode of a first start: the story. */
    public static final String DEFAULT_MODE = "story";
    /** The stage of the stage modes of a first start: none named, the first stage of the story. */
    public static final String DEFAULT_STAGE = "";
    /** The number of seeds of the levels made from one. */
    public static final int SEEDS = 10_000;
    /** The number of sizes of the touch controls. */
    public static final int TOUCH_SIZES = 3;
    /** The size of the touch controls of a first start, the medium one. */
    public static final int DEFAULT_TOUCH_SIZE = 1;
    /** The views the player chooses, in their order: the view of the original is the option "Original game". */
    public static final List<ViewMode> VIEWS = List.of(ViewMode.BASE, ViewMode.WIDE);
    /** The view until the player chooses one: TO BE DEFINED by the owner (docs/game.md, "Open points"). */
    public static final ViewMode DEFAULT_VIEW = ViewMode.WIDE;
    /** The options of a first start: original game off, sword level shown, full volumes, the default bindings. */
    public static final Options DEFAULT = new Options(DEFAULT_VIEW,
                                                      false,
                                                      OutputFilter.NONE.id(),
                                                      true,
                                                      false,
                                                      SYSTEM_LANGUAGE,
                                                      1.0,
                                                      1.0,
                                                      List.of(Actions.createDefaultBindings()),
                                                      DEFAULT_STORY,
                                                      DEFAULT_DIFFICULTY,
                                                      false,
                                                      true,
                                                      false,
                                                      DEFAULT_TOUCH_SIZE,
                                                      true,
                                                      true,
                                                      DEFAULT_MODE,
                                                      DEFAULT_STAGE,
                                                      0,
                                                      false);

    /**
     * Keep the values.
     * 
     * @param view The view.
     * @param originalGame The option "Original game".
     * @param filter The id of the output filter.
     * @param swordLevel The sword level shown.
     * @param assistedJump The assisted jump.
     * @param language The language of the texts.
     * @param musicVolume The volume of the music.
     * @param effectsVolume The volume of the effects.
     * @param bindings The bindings of each player.
     * @param story The name of the story played.
     * @param difficulty The name of the difficulty played.
     * @param wholeScaling The scaling by whole multiples.
     * @param verticalSync The vertical synchronization.
     * @param touchLeftHanded The touch controls for the left hand.
     * @param touchSize The size of the touch controls.
     * @param jumpWithUp The stick up jumps.
     * @param dynamicEffects The dynamic effects of the cinematics and of the play.
     * @param mode The id of the mode of the game.
     * @param stage The id of the stage of the stage modes.
     * @param seed The seed of the levels made from one.
     * @param splitScreen The view for each player of the co-op.
     * @throws IllegalArgumentException If the view is the one of the original, which only the option "Original game"
     *             gives, or if the size of the touch controls or the seed is out of its range.
     */
    public Options
    {
        if (view == ViewMode.ORIGINAL)
        {
            throw new IllegalArgumentException("The view of the original is the option Original game");
        }
        if (touchSize < 0 || touchSize >= TOUCH_SIZES)
        {
            throw new IllegalArgumentException("Touch size " + touchSize);
        }
        if (seed < 0 || seed >= SEEDS)
        {
            throw new IllegalArgumentException("Seed " + seed);
        }
        bindings = List.copyOf(bindings);
    }

    /**
     * Keep the values, the story, the scaling, the synchronization, the touch controls, the dynamic effects and the
     * mode of a first start.
     * 
     * @param view The view.
     * @param originalGame The option "Original game".
     * @param filter The id of the output filter.
     * @param swordLevel The sword level shown.
     * @param assistedJump The assisted jump.
     * @param language The language of the texts.
     * @param musicVolume The volume of the music.
     * @param effectsVolume The volume of the effects.
     * @param bindings The bindings of each player.
     */
    public Options(ViewMode view,
                   boolean originalGame,
                   String filter,
                   boolean swordLevel,
                   boolean assistedJump,
                   String language,
                   double musicVolume,
                   double effectsVolume,
                   List<Bindings> bindings)
    {
        this(view,
             originalGame,
             filter,
             swordLevel,
             assistedJump,
             language,
             musicVolume,
             effectsVolume,
             bindings,
             DEFAULT_STORY,
             DEFAULT_DIFFICULTY,
             false,
             true,
             false,
             DEFAULT_TOUCH_SIZE,
             true,
             true,
             DEFAULT_MODE,
             DEFAULT_STAGE,
             0,
             false);
    }

    /**
     * Get the view played: the one of the original with the option "Original game", else the one chosen.
     * 
     * @return The view, {@link ViewMode#ORIGINAL} with the option "Original game", else {@link #view()}.
     */
    public ViewMode playedView()
    {
        return originalGame ? ViewMode.ORIGINAL : view;
    }

    /**
     * Tell if the dynamic effects of the remake are shown: chosen, and never in the original game.
     * 
     * @return {@code true} if {@link #dynamicEffects()} is on and {@link #originalGame()} off.
     */
    public boolean showsDynamicEffects()
    {
        return dynamicEffects && !originalGame;
    }

    /**
     * Start a change of the options.
     * 
     * @return A builder holding these options.
     */
    public OptionsBuilder change()
    {
        return new OptionsBuilder(this);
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
        return Actions.createDefaultBindings(player);
    }

    /**
     * Get the bindings the first players play with: those of the options, but no key plays for two of them
     * ({@link PlayerBindings#separate(List, Bindings)}).
     * 
     * @param players The number of players.
     * @return The bindings of each player, by index, a new list.
     */
    public List<Bindings> getBindingsOf(int players)
    {
        final List<Bindings> all = new ArrayList<>(players);
        for (int player = 0; player < players; player++)
        {
            all.add(PlayerBindings.separate(all, getBindings(player)));
        }
        return all;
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
