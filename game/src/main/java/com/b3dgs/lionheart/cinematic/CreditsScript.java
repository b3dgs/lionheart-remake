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
package com.b3dgs.lionheart.cinematic;

import java.util.List;

/**
 * The credits of the extro ({@code scrollCredits 00850}, specs/cinematics.md 11.4) over a still picture. A pass is one
 * line and {@code pace} frames, 4 as measured on the A500 (specs/cinematics.md 8.7, owner 2026-12-21: the slow
 * scroll, in place of the 2 programmed frames of D2 in DEVIATIONS.md): the text plane moves up by one
 * line; a line counter, 1 at the start, reaches 0 when the next entries are printed at the line under the screen, the
 * counter then set to the wait of the last one. The end of the list stops the scroll, the program then waits for a
 * press.
 * 
 * <p>
 * Pictures: the background. Tables: {@code credits} (first frame, frames of a pass, line under the screen, rows from a
 * line to the next, colour of the text).
 * </p>
 */
final class CreditsScript implements Script
{
    /** Table of the credits. */
    private static final String CREDITS = "credits";
    /** Index of the frames of a pass. */
    private static final int PACE = 1;
    /** Index of the line under the screen. */
    private static final int UNDER = 2;
    /** Index of the rows of a line of text. */
    private static final int ROWS = 3;
    /** Index of the colour. */
    private static final int COLOR = 4;

    /** The context. */
    private final ScriptContext context;
    /** The entries. */
    private final List<Credits.Entry> entries;
    /** The pass where each entry is printed, from 1. */
    private final int[] printed;
    /** The pass that reads the end of the list. */
    private final int end;
    /** The pass shown, from 1, 0 before the first. */
    private int pass;

    /**
     * Create the script.
     * 
     * @param context The context.
     */
    CreditsScript(ScriptContext context)
    {
        super();

        this.context = context;
        entries = context.credits().entries();
        printed = new int[entries.size()];
        int at = 1;
        for (int i = 0; i < printed.length; i++)
        {
            printed[i] = at;
            at += entries.get(i).lines();
        }
        end = at;
    }

    @Override
    public void step(int frame)
    {
        final int time = frame - context.scene().value(CREDITS, 0);
        pass = time < 0 ? 0 : Math.min(end, time / context.scene().value(CREDITS, PACE) + 1);
    }

    /**
     * Get the pass shown.
     * 
     * @return The pass, from 1, 0 before the first.
     */
    int getPass()
    {
        return pass;
    }

    /**
     * Get the pass that reads the end of the list, where the scroll stops.
     * 
     * @return The pass.
     */
    int getEnd()
    {
        return end;
    }

    /**
     * Get the row of an entry at the pass shown: printed at the line under the screen after its pass, it moves up by
     * one line at each pass.
     * 
     * @param index The entry.
     * @return The row of its top, from the top of the screen.
     */
    int getRow(int index)
    {
        return context.scene().value(CREDITS, UNDER) + 1 - pass + printed[index];
    }

    @Override
    public void draw(Shot shot)
    {
        shot.add(Draw.of(context.picture(0), 0, 0, 0));
        final int color = Palettes.toRgb(context.colors().get(context.scene().value(CREDITS, COLOR)));
        final int rows = context.scene().value(CREDITS, ROWS);
        for (int i = 0; i < printed.length && printed[i] < pass; i++)
        {
            final int row = getRow(i);
            if (row > -rows * 2)
            {
                final Credits.Entry entry = entries.get(i);
                shot.add(new Text(entry.text(), entry.large(), entry.x(), row, rows, color, 1.0F, true));
            }
        }
    }
}
