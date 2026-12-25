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
package com.b3dgs.lionheart.view;

/**
 * The steps of the slide of the colours from a theme to another one (docs/remake/themes.md, "Slide between two
 * themes"): one step by step of the play, {@value #STEPS} from a theme to the other. Walking back slides back from
 * where the colours are.
 */
final class SlideSteps
{
    /** Steps of a whole slide: 2 seconds (docs/remake/transition-and-random-levels.md, question 7). */
    static final int STEPS = 100;

    /** The steps towards the other theme, from 0, the theme alone, to {@value #STEPS}, the other one alone. */
    private int count;

    /**
     * Create the steps, at one of the themes.
     * 
     * @param other {@code true} to start at the other theme.
     */
    SlideSteps(boolean other)
    {
        super();

        settle(other);
    }

    /**
     * Go one step towards a theme.
     * 
     * @param other {@code true} for the other theme, {@code false} for the theme.
     */
    void step(boolean other)
    {
        count = Math.clamp((long) count + (other ? 1 : -1), 0, STEPS);
    }

    /**
     * Go to a theme at once.
     * 
     * @param other {@code true} for the other theme, {@code false} for the theme.
     */
    void settle(boolean other)
    {
        count = other ? STEPS : 0;
    }

    /**
     * Get the part of the other theme in the colours.
     * 
     * @return The part, from 0 to 1.
     */
    double getPart()
    {
        return (double) count / STEPS;
    }
}
