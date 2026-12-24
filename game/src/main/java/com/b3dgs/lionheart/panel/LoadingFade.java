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
package com.b3dgs.lionheart.panel;

/**
 * The fades of a loading picture, step by step (hud-text.md, "Loading pictures"). A step is a frame of the original
 * (50 per second). The picture fades in in 30 steps, one level of 15 every 2 steps (each colour component goes up by 1
 * per level, at most to its value), then the text fades in in 30 steps; the picture waits for the button while "Push
 * button" blinks (21 steps visible, 21 hidden, starting visible); then the text fades out in 30 steps and the picture
 * in 30 steps (each component goes down by 1 per level, at least to 0). The remake leaves the wait as soon as the
 * stage is loaded, without the button ({@link #leave()}, owner 2026-12-24).
 */
public final class LoadingFade
{
    /** Steps of a level. */
    public static final int LEVEL_STEPS = 2;
    /** Levels of a fade. */
    public static final int LEVELS = 15;
    /** Steps of a fade. */
    public static final int FADE_STEPS = LEVELS * LEVEL_STEPS;
    /** Steps of each half of the blink of "Push button". */
    public static final int BLINK_STEPS = 21;
    /** Highest level of the text, {@code $eee}. */
    public static final int TEXT_MAX = 14;
    /** Place of the red component. */
    private static final int RED = 16;
    /** Place of the green component. */
    private static final int GREEN = 8;
    /** Value of a colour component of the original, 4 bits, in a component of 8 bits. */
    private static final int COMPONENT = 17;

    /**
     * The phases, in order.
     */
    public enum Phase
    {
        /** The picture fades in. */
        PICTURE_IN,
        /** The text fades in. */
        TEXT_IN,
        /** The picture shows, until the button. */
        WAIT,
        /** The text fades out. */
        TEXT_OUT,
        /** The picture fades out. */
        PICTURE_OUT,
        /** Over: the picture is black. */
        DONE
    }

    /** The phase. */
    private Phase phase = Phase.PICTURE_IN;
    /** Steps in the phase. */
    private int steps;

    /**
     * Create the fade, at its first step.
     */
    public LoadingFade()
    {
        super();
    }

    /**
     * Go on by one step, without the button pressed.
     */
    public void step()
    {
        advance(false);
    }

    /**
     * Go on by one step, with the button pressed, which counts only while waiting.
     */
    public void stepPressed()
    {
        advance(true);
    }

    /**
     * Go on by one step.
     * 
     * @param button {@code true} if the button is pressed, only counts while waiting.
     */
    private void advance(boolean button)
    {
        steps++;
        switch (phase)
        {
            case PICTURE_IN -> next(FADE_STEPS, Phase.TEXT_IN);
            case TEXT_IN -> next(FADE_STEPS, Phase.WAIT);
            case WAIT -> release(button);
            case TEXT_OUT -> next(FADE_STEPS, Phase.PICTURE_OUT);
            case PICTURE_OUT -> next(FADE_STEPS, Phase.DONE);
            default ->
            {
                // Over.
            }
        }
    }

    /**
     * Leave the wait at once, without a step: the text fades out from the next step. Nothing happens in another phase.
     * The remake calls it as soon as the stage is loaded, so neither the wait nor "Push button" is ever shown (owner
     * 2026-12-24, docs/game.md, "Loading window").
     */
    public void leave()
    {
        release(phase == Phase.WAIT);
    }

    /**
     * Leave the wait if the button is pressed.
     * 
     * @param button {@code true} if the button is pressed.
     */
    private void release(boolean button)
    {
        if (button)
        {
            phase = Phase.TEXT_OUT;
            steps = 0;
        }
    }

    /**
     * Change phase after a number of steps.
     * 
     * @param count The steps of the phase.
     * @param following The phase after.
     */
    private void next(int count, Phase following)
    {
        if (steps >= count)
        {
            phase = following;
            steps = 0;
        }
    }

    /**
     * Get the phase.
     * 
     * @return The phase.
     */
    public Phase getPhase()
    {
        return phase;
    }

    /**
     * Check that the fades are over.
     * 
     * @return {@code true} once the picture is black.
     */
    public boolean isDone()
    {
        return phase == Phase.DONE;
    }

    /**
     * Get the level of the picture: the number of levels done of the fade in or of the fade out.
     * 
     * @return From 0 to 15: in the fade in, the picture shows each component up to this level; in the fade out, the
     *         palette minus this level.
     */
    public int getPictureLevel()
    {
        return switch (phase)
        {
            case PICTURE_IN -> steps / LEVEL_STEPS;
            case PICTURE_OUT -> steps / LEVEL_STEPS;
            default -> 0;
        };
    }

    /**
     * Get the colour of a colour of the picture at this step.
     * 
     * @param rgb The colour of the palette, {@code 0xRRGGBB} with components of 4 bits scaled by 17.
     * @return The colour shown, {@code 0xRRGGBB}.
     */
    public int getPictureColor(int rgb)
    {
        return switch (phase)
        {
            case PICTURE_IN -> fadeIn(rgb, getPictureLevel());
            case PICTURE_OUT -> fadeOut(rgb, getPictureLevel());
            case DONE -> 0;
            default -> rgb;
        };
    }

    /**
     * Get the level of the colour of the text, from 0 black to 14 ({@code $eee}, the highest of the original).
     * 
     * @return The level.
     */
    public int getTextLevel()
    {
        return switch (phase)
        {
            case PICTURE_IN -> 0;
            case TEXT_IN -> Math.max(0, steps / LEVEL_STEPS - 1);
            case WAIT -> TEXT_MAX;
            case TEXT_OUT -> Math.min(TEXT_MAX, LEVELS - steps / LEVEL_STEPS);
            default -> 0;
        };
    }

    /**
     * Get the colour of the text.
     * 
     * @return The colour, {@code 0xRRGGBB}, grey.
     */
    public int getTextColor()
    {
        final int level = getTextLevel() * COMPONENT;
        return level << RED | level << GREEN | level;
    }

    /**
     * Check "Push button": invisible before the wait, then blinking, visible first; the first step of the wait shows
     * it.
     * 
     * @return {@code true} if it shows.
     */
    public boolean isPushVisible()
    {
        return phase == Phase.WAIT && steps / BLINK_STEPS % 2 == 0;
    }

    /**
     * Fade a colour in: each component goes up by 1 per level, at most to its value.
     * 
     * @param rgb The colour of the palette, {@code 0xRRGGBB}.
     * @param level The level, from 0.
     * @return The colour.
     */
    public static int fadeIn(int rgb, int level)
    {
        return compose(rgb, level, true);
    }

    /**
     * Fade a colour out: each component goes down by 1 per level, at least to 0.
     * 
     * @param rgb The colour of the palette, {@code 0xRRGGBB}.
     * @param level The level, from 0.
     * @return The colour.
     */
    public static int fadeOut(int rgb, int level)
    {
        return compose(rgb, level, false);
    }

    /**
     * Fade the three components of a colour.
     * 
     * @param rgb The colour.
     * @param level The level.
     * @param in {@code true} to fade in.
     * @return The colour.
     */
    private static int compose(int rgb, int level, boolean in)
    {
        return component(rgb, RED, level, in) << RED | component(rgb, GREEN, level, in) << GREEN
               | component(rgb, 0, level, in);
    }

    /**
     * Fade a component.
     * 
     * @param rgb The colour.
     * @param shift The place of the component in the colour.
     * @param level The level.
     * @param in {@code true} to fade in.
     * @return The component, scaled back to 8 bits.
     */
    private static int component(int rgb, int shift, int level, boolean in)
    {
        final int value = (rgb >> shift & 0xFF) / COMPONENT;
        final int result = in ? Math.min(value, level) : Math.max(0, value - level);
        return result * COMPONENT;
    }
}
