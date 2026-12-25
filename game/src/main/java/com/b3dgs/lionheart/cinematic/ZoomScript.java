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

/**
 * The camera enters the gate (specs/cinematics.md 4.3, 8.2): four pieces of the last picture of the gate drawn larger
 * at each pass, the left jamb, its mirror, the lintel and its mirror. Divisions truncate.
 * 
 * <p>
 * Pictures: the half of the gate, its last frame drawn. Tables: {@code durations} (runs of passes: number of passes,
 * frames of each; the passes after them are black), {@code zoom} (first height, growth per pass, passes, width of
 * the jamb, width and height of the lintel).
 * </p>
 */
final class ZoomScript implements Script
{
    /** Middle of the screen. */
    private static final int CENTER_X = 160;
    /** Middle of the lines of the screen. */
    private static final int CENTER_Y = 72;
    /** Table of the zoom. */
    private static final String ZOOM = "zoom";
    /** Width of the half of the gate in the formula of the left edge of the jamb. */
    private static final int HALF = 112;

    /** The scene. */
    private final ScriptContext context;
    /** The frames of each pass shown. */
    private final int[] durations;
    /** The pass shown, from 1, 0 for none. */
    private int pass;

    /**
     * Create the script.
     * 
     * @param context The scene.
     */
    ZoomScript(ScriptContext context)
    {
        super();

        this.context = context;
        durations = Durations.expand(context.scene().table("durations"));
    }

    @Override
    public void step(int frame)
    {
        final int time = frame - context.scene().first();
        pass = time < Durations.sum(durations) ? Durations.indexOf(durations, time) + 1 : 0;
    }

    /**
     * Get the height of the gate at the pass shown.
     * 
     * @return The height, 0 for none.
     */
    int getHeight()
    {
        if (pass == 0)
        {
            return 0;
        }
        return context.scene().value(ZOOM, 0) + (pass - 1) * context.scene().value(ZOOM, 1);
    }

    @Override
    public void draw(Shot shot)
    {
        if (pass == 0)
        {
            return;
        }
        shot.setMargin(context.margin());
        final Picture gate = context.picture(0);
        final int frame = gate.frames() - 1;
        final int base = gate.height();
        final int h = getHeight();
        final int jamb = context.scene().value(ZOOM, 3);
        final int lintel = context.scene().value(ZOOM, 4);
        final int lintelHeight = context.scene().value(ZOOM, 5);
        final int y = CENTER_Y - h / 2;
        final int w = h * jamb / base;
        final Draw piece = Draw.of(gate, frame, 0, y).source(0, 0, jamb, base).size(w, h);
        shot.add(piece.at(CENTER_X - h * HALF / base, y));
        shot.add(piece.at(CENTER_X + h * lintel / base, y).mirrored());
        final int lw = h * lintel / base;
        final Draw top = Draw.of(gate, frame, 0, y)
                             .source(jamb, 0, lintel, lintelHeight)
                             .size(lw, h * lintelHeight / base);
        shot.add(top.at(CENTER_X - 1 - lw, y));
        shot.add(top.at(CENTER_X, y).mirrored());
    }
}
