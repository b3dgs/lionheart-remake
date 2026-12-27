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
 * The passes of the original end when the gate has left a screen of 320 columns. The remake goes on from there, faster
 * at each frame, in the frames left before the corridor: the gate leaves a wide frame too, never cut while it is in
 * view.
 * </p>
 * 
 * <p>
 * Pictures: the half of the gate, its last frame drawn. Tables: {@code durations} (runs of passes of the original:
 * number of passes, frames of each), {@code zoom} (first height, growth per pass, passes, width of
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
    /** Growth of the first frame after the passes of the original, less the growth added per frame. */
    private static final int RUSH = 2;

    /** The scene. */
    private final ScriptContext context;
    /** The frames of each pass shown. */
    private final int[] durations;
    /** The pass shown, from 1. */
    private int pass = 1;
    /** The frames since the last pass of the original, 0 before its end. */
    private int hurry;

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
        final int end = Durations.sum(durations);
        pass = time < end ? Durations.indexOf(durations, time) + 1 : durations.length;
        hurry = Math.max(0, time - end + 1);
    }

    /**
     * Get the height of the gate at the pass shown: after the passes of the original, 4 lines more at the first frame,
     * then 2 more lines at each frame than at the one before.
     * 
     * @return The height.
     */
    int getHeight()
    {
        final int last = context.scene().value(ZOOM, 0) + (pass - 1) * context.scene().value(ZOOM, 1);
        return last + hurry * (hurry + 1 + RUSH);
    }

    @Override
    public void draw(Shot shot)
    {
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
