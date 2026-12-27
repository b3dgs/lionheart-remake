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
import com.b3dgs.lionheart.view.ViewMode;

/**
 * A copy of the options in change: set what changes, then {@link #build()}.
 */
public final class OptionsBuilder
{
    /** The view. */
    private ViewMode view;
    /** The option "Original game". */
    private boolean originalGame;
    /** The output filter. */
    private String filter;
    /** The sword level. */
    private boolean swordLevel;
    /** The assisted jump. */
    private boolean assistedJump;
    /** The language. */
    private String language;
    /** The volume of the music. */
    private double musicVolume;
    /** The volume of the effects. */
    private double effectsVolume;
    /** The bindings. */
    private List<Bindings> bindings;
    /** The story. */
    private String story;
    /** The difficulty. */
    private String difficulty;
    /** The scaling by whole multiples. */
    private boolean wholeScaling;
    /** The vertical synchronization. */
    private boolean verticalSync;
    /** The touch controls for the left hand. */
    private boolean touchLeftHanded;
    /** The size of the touch controls. */
    private int touchSize;
    /** The stick up jumps. */
    private boolean jumpWithUp;
    /** The dynamic effects of the cinematics and of the play. */
    private boolean dynamicEffects;
    /** The mode of the game. */
    private String mode;
    /** The stage of the stage modes. */
    private String stage;
    /** The seed of the levels made from one. */
    private int seed;
    /** The view for each player of the co-op. */
    private boolean splitScreen;

    /**
     * Create the builder.
     * 
     * @param options The options to start from.
     */
    OptionsBuilder(Options options)
    {
        super();

        view = options.view();
        originalGame = options.originalGame();
        filter = options.filter();
        swordLevel = options.swordLevel();
        assistedJump = options.assistedJump();
        language = options.language();
        musicVolume = options.musicVolume();
        effectsVolume = options.effectsVolume();
        bindings = options.bindings();
        story = options.story();
        difficulty = options.difficulty();
        wholeScaling = options.wholeScaling();
        verticalSync = options.verticalSync();
        touchLeftHanded = options.touchLeftHanded();
        touchSize = options.touchSize();
        jumpWithUp = options.jumpWithUp();
        dynamicEffects = options.dynamicEffects();
        mode = options.mode();
        stage = options.stage();
        seed = options.seed();
        splitScreen = options.splitScreen();
    }

    /**
     * Set the view chosen.
     * 
     * @param view The view, {@link ViewMode#BASE} or {@link ViewMode#WIDE}.
     * @return This builder.
     */
    public OptionsBuilder view(ViewMode view)
    {
        this.view = view;
        return this;
    }

    /**
     * Set the option "Original game".
     * 
     * @param originalGame {@code true} for the original game.
     * @return This builder.
     */
    public OptionsBuilder originalGame(boolean originalGame)
    {
        this.originalGame = originalGame;
        return this;
    }

    /**
     * Set the output filter.
     * 
     * @param filter The id of the filter.
     * @return This builder.
     */
    public OptionsBuilder filter(String filter)
    {
        this.filter = filter;
        return this;
    }

    /**
     * Set the option that shows the level of the sword.
     * 
     * @param swordLevel {@code true} to show the level of the sword in the panel.
     * @return This builder.
     */
    public OptionsBuilder swordLevel(boolean swordLevel)
    {
        this.swordLevel = swordLevel;
        return this;
    }

    /**
     * Set the assisted jump.
     * 
     * @param assistedJump The assisted jump.
     * @return This builder.
     */
    public OptionsBuilder assistedJump(boolean assistedJump)
    {
        this.assistedJump = assistedJump;
        return this;
    }

    /**
     * Set the language.
     * 
     * @param language The language, or {@link Options#SYSTEM_LANGUAGE}.
     * @return This builder.
     */
    public OptionsBuilder language(String language)
    {
        this.language = language;
        return this;
    }

    /**
     * Set the volume of the music.
     * 
     * @param musicVolume The volume, from 0 to 1.
     * @return This builder.
     */
    public OptionsBuilder musicVolume(double musicVolume)
    {
        this.musicVolume = musicVolume;
        return this;
    }

    /**
     * Set the volume of the effects.
     * 
     * @param effectsVolume The volume, from 0 to 1.
     * @return This builder.
     */
    public OptionsBuilder effectsVolume(double effectsVolume)
    {
        this.effectsVolume = effectsVolume;
        return this;
    }

    /**
     * Set the bindings.
     * 
     * @param bindings The bindings of each player.
     * @return This builder.
     */
    public OptionsBuilder bindings(List<Bindings> bindings)
    {
        this.bindings = bindings;
        return this;
    }

    /**
     * Set the story.
     * 
     * @param story The name of the story.
     * @return This builder.
     */
    public OptionsBuilder story(String story)
    {
        this.story = story;
        return this;
    }

    /**
     * Set the difficulty.
     * 
     * @param difficulty The name of the difficulty.
     * @return This builder.
     */
    public OptionsBuilder difficulty(String difficulty)
    {
        this.difficulty = difficulty;
        return this;
    }

    /**
     * Set the scaling by whole multiples.
     * 
     * @param wholeScaling The scaling.
     * @return This builder.
     */
    public OptionsBuilder wholeScaling(boolean wholeScaling)
    {
        this.wholeScaling = wholeScaling;
        return this;
    }

    /**
     * Set the vertical synchronization.
     * 
     * @param verticalSync {@code true} to show each picture whole, {@code false} without synchronization.
     * @return This builder.
     */
    public OptionsBuilder verticalSync(boolean verticalSync)
    {
        this.verticalSync = verticalSync;
        return this;
    }

    /**
     * Set the hand of the touch controls.
     * 
     * @param touchLeftHanded {@code true} for the left hand.
     * @return This builder.
     */
    public OptionsBuilder touchLeftHanded(boolean touchLeftHanded)
    {
        this.touchLeftHanded = touchLeftHanded;
        return this;
    }

    /**
     * Set the size of the touch controls.
     * 
     * @param touchSize The size, from 0 to {@link Options#TOUCH_SIZES} - 1.
     * @return This builder.
     */
    public OptionsBuilder touchSize(int touchSize)
    {
        this.touchSize = touchSize;
        return this;
    }

    /**
     * Set the jump with the stick up.
     * 
     * @param jumpWithUp {@code true} if the stick up jumps, {@code false} if only the jump button does.
     * @return This builder.
     */
    public OptionsBuilder jumpWithUp(boolean jumpWithUp)
    {
        this.jumpWithUp = jumpWithUp;
        return this;
    }

    /**
     * Set the dynamic effects.
     * 
     * @param dynamicEffects {@code true} for the effects of the remake in the cinematics and in the play, {@code false}
     *            for the pictures and the sounds of the original alone.
     * @return This builder.
     */
    public OptionsBuilder dynamicEffects(boolean dynamicEffects)
    {
        this.dynamicEffects = dynamicEffects;
        return this;
    }

    /**
     * Set the mode of the game.
     * 
     * @param mode The id of the mode.
     * @return This builder.
     */
    public OptionsBuilder mode(String mode)
    {
        this.mode = mode;
        return this;
    }

    /**
     * Set the seed of the levels made from one.
     * 
     * @param seed The seed, from 0 to {@link Options#SEEDS} - 1.
     * @return This builder.
     */
    public OptionsBuilder seed(int seed)
    {
        this.seed = seed;
        return this;
    }

    /**
     * Set the views of the co-op.
     * 
     * @param splitScreen {@code true} for a view for each player, {@code false} for one that they share.
     * @return This builder.
     */
    public OptionsBuilder splitScreen(boolean splitScreen)
    {
        this.splitScreen = splitScreen;
        return this;
    }

    /**
     * Set the stage of the stage modes.
     * 
     * @param stage The id of the stage in the story, empty for its first stage.
     * @return This builder.
     */
    public OptionsBuilder stage(String stage)
    {
        this.stage = stage;
        return this;
    }

    /**
     * Build the options.
     * 
     * @return The options.
     * @throws IllegalArgumentException If a value is out of its range.
     */
    public Options build()
    {
        return new Options(view,
                           originalGame,
                           filter,
                           swordLevel,
                           assistedJump,
                           language,
                           musicVolume,
                           effectsVolume,
                           bindings,
                           story,
                           difficulty,
                           wholeScaling,
                           verticalSync,
                           touchLeftHanded,
                           touchSize,
                           jumpWithUp,
                           dynamicEffects,
                           mode,
                           stage,
                           seed,
                           splitScreen);
    }
}
