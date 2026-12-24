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

import com.b3dgs.lionheart.theme.SkyColor;

/**
 * The alternation of the two colours of the sky, step by step (docs/reference/specs/camera-display.md, "Alternating
 * effects", "Sky and key I"). A word is inverted bit by bit at each step and the second colour is taken when the result
 * is 0: it starts at 0 in a stage with the flag {@code INTERLACE}, which alternates, and at 2 in the others, which keep
 * the first colour. The key I inverts its bit 1: it stops the alternation or starts it, until the next stage.
 * 
 * <p>
 * The colour shown (requirement V4): without the flicker of the option "Original game", the mean of the two colours
 * while the sky alternates; with it, the colour of the step. A sky that does not alternate shows its first colour.
 * </p>
 */
public final class SkyAlternation
{
    /** Word of a stage that alternates. */
    private static final int ALTERNATE = 0;
    /** Word of a stage that does not alternate, and the bit the key I inverts. */
    private static final int STILL = 2;

    /** The word ({@code interlace}). */
    private int interlace;

    /**
     * Create the alternation of a stage.
     * 
     * @param alternate {@code true} if the stage has the flag {@code INTERLACE}.
     */
    public SkyAlternation(boolean alternate)
    {
        super();

        interlace = alternate ? ALTERNATE : STILL;
    }

    /**
     * Move by one step.
     */
    public void step()
    {
        interlace = ~interlace;
    }

    /**
     * Invert the alternation: the key I.
     */
    public void toggle()
    {
        interlace ^= STILL;
    }

    /**
     * Tell if the sky alternates.
     * 
     * @return {@code true} if the two colours are shown in turn.
     */
    public boolean isAlternating()
    {
        return interlace == ALTERNATE || interlace == ~ALTERNATE;
    }

    /**
     * Get the colour shown on the picture of this step.
     * 
     * @param flicker {@code true} with the flicker of the option "Original game".
     * @return The colour of the sky shown.
     */
    public SkyColor getShown(boolean flicker)
    {
        final SkyColor shown;
        if (isAlternating() && !flicker)
        {
            shown = SkyColor.MEAN;
        }
        else
        {
            shown = isAlternating() && interlace == 0 ? SkyColor.SECOND : SkyColor.FIRST;
        }
        return shown;
    }
}
