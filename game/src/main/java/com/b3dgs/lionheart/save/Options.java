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
 * @param story The name of the story played, the folder of {@code stories/} (requirement P2).
 * @param difficulty The name of the difficulty played, the file of {@code difficulties/} without extension.
 * @param wholeScaling {@code true} to scale the frame by whole multiples only (ADR 0003), {@code false} to fit.
 * @param touchLeftHanded {@code true} for the touch controls with the pad at the right.
 * @param touchSize The size of the touch controls, from 0 (small) to {@link #TOUCH_SIZES} - 1 (large).
 * @param jumpWithUp {@code true} if the stick up jumps (one button, the original default), {@code false}
 *            if only the jump button does (two buttons, menu.md, "What the values change in the game").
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
                      List<Bindings> bindings,
                      String story,
                      String difficulty,
                      boolean wholeScaling,
                      boolean touchLeftHanded,
                      int touchSize,
                      boolean jumpWithUp)
{
    /** The language of the system, the default. */
    public static final String SYSTEM_LANGUAGE = "system";
    /** The story of a first start. */
    public static final String DEFAULT_STORY = "lionheart";
    /** The difficulty of a first start. */
    public static final String DEFAULT_DIFFICULTY = "normal";
    /** The number of sizes of the touch controls. */
    public static final int TOUCH_SIZES = 3;
    /** The size of the touch controls of a first start, the medium one. */
    public static final int DEFAULT_TOUCH_SIZE = 1;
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
                                                      List.of(Actions.createDefaultBindings()),
                                                      DEFAULT_STORY,
                                                      DEFAULT_DIFFICULTY,
                                                      false,
                                                      false,
                                                      DEFAULT_TOUCH_SIZE,
                                                      true);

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
     * @param story The name of the story played.
     * @param difficulty The name of the difficulty played.
     * @param wholeScaling The scaling by whole multiples.
     * @param touchLeftHanded The touch controls for the left hand.
     * @param touchSize The size of the touch controls.
     * @param jumpWithUp The stick up jumps.
     * @throws IllegalArgumentException If the size of the touch controls is out of its range.
     */
    public Options
    {
        if (touchSize < 0 || touchSize >= TOUCH_SIZES)
        {
            throw new IllegalArgumentException("Touch size " + touchSize);
        }
        bindings = List.copyOf(bindings);
    }

    /**
     * Keep the values, the story, the scaling and the touch controls of a first start.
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
    public Options(ViewMode view,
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
        this(view,
             originalFlicker,
             originalHalfRate,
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
             false,
             DEFAULT_TOUCH_SIZE,
             true);
    }

    /**
     * Start a change of the options.
     * 
     * @return A builder holding these options.
     */
    public Builder change()
    {
        return new Builder(this);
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

    /**
     * A copy of the options in change: set what changes, then {@link #build()}.
     */
    public static final class Builder
    {
        /** The view. */
        private ViewMode view;
        /** The flicker of the original. */
        private boolean originalFlicker;
        /** The half rate of the original. */
        private boolean originalHalfRate;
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
        /** The touch controls for the left hand. */
        private boolean touchLeftHanded;
        /** The size of the touch controls. */
        private int touchSize;
        /** The stick up jumps. */
        private boolean jumpWithUp;

        /**
         * Create the builder.
         * 
         * @param options The options to start from.
         */
        private Builder(Options options)
        {
            super();

            view = options.view;
            originalFlicker = options.originalFlicker;
            originalHalfRate = options.originalHalfRate;
            filter = options.filter;
            swordLevel = options.swordLevel;
            assistedJump = options.assistedJump;
            language = options.language;
            musicVolume = options.musicVolume;
            effectsVolume = options.effectsVolume;
            bindings = options.bindings;
            story = options.story;
            difficulty = options.difficulty;
            wholeScaling = options.wholeScaling;
            touchLeftHanded = options.touchLeftHanded;
            touchSize = options.touchSize;
            jumpWithUp = options.jumpWithUp;
        }

        /**
         * Set the view.
         * 
         * @param view The view.
         * @return This builder.
         */
        public Builder view(ViewMode view)
        {
            this.view = view;
            return this;
        }

        /**
         * Set the flicker of the original.
         * 
         * @param originalFlicker The flicker.
         * @return This builder.
         */
        public Builder originalFlicker(boolean originalFlicker)
        {
            this.originalFlicker = originalFlicker;
            return this;
        }

        /**
         * Set the 25 pictures per second.
         * 
         * @param originalHalfRate The half rate.
         * @return This builder.
         */
        public Builder originalHalfRate(boolean originalHalfRate)
        {
            this.originalHalfRate = originalHalfRate;
            return this;
        }

        /**
         * Set the output filter.
         * 
         * @param filter The id of the filter.
         * @return This builder.
         */
        public Builder filter(String filter)
        {
            this.filter = filter;
            return this;
        }

        /**
         * Set the assisted jump.
         * 
         * @param assistedJump The assisted jump.
         * @return This builder.
         */
        public Builder assistedJump(boolean assistedJump)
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
        public Builder language(String language)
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
        public Builder musicVolume(double musicVolume)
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
        public Builder effectsVolume(double effectsVolume)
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
        public Builder bindings(List<Bindings> bindings)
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
        public Builder story(String story)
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
        public Builder difficulty(String difficulty)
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
        public Builder wholeScaling(boolean wholeScaling)
        {
            this.wholeScaling = wholeScaling;
            return this;
        }

        /**
         * Set the hand of the touch controls.
         * 
         * @param touchLeftHanded {@code true} for the left hand.
         * @return This builder.
         */
        public Builder touchLeftHanded(boolean touchLeftHanded)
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
        public Builder touchSize(int touchSize)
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
        public Builder jumpWithUp(boolean jumpWithUp)
        {
            this.jumpWithUp = jumpWithUp;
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
                               originalFlicker,
                               originalHalfRate,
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
                               touchLeftHanded,
                               touchSize,
                               jumpWithUp);
        }
    }
}
