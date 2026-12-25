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
 * The gate of the first part of the intro opens (specs/cinematics.md 4.2, 8.1): the closed gate, then the six
 * pictures of its left half, the right half their mirror.
 * 
 * <p>
 * Pictures: the closed gate, then the pictures of the half. Tables: {@code durations} (frames of the closed gate,
 * then of each picture), {@code places} (x of the left half, x of the right half).
 * </p>
 * 
 * <p>
 * Effects of the remake: {@code fall}, over the gate from the frame it moves ({@link SceneEffects}).
 * </p>
 */
final class GateScript implements Script
{
    /** Table of the places. */
    private static final String PLACES = "places";

    /** The scene. */
    private final ScriptContext context;
    /** The picture shown: 0 for the closed gate, then 1 + the picture of the half. */
    private int shown;
    /** The frames since the gate moved, negative before. */
    private int moved;

    /**
     * Create the script.
     * 
     * @param context The scene.
     */
    GateScript(ScriptContext context)
    {
        super();

        this.context = context;
    }

    @Override
    public void step(int frame)
    {
        final int[] durations = context.scene().table("durations");
        shown = Durations.indexOf(durations, frame - context.scene().first());
        moved = frame - context.scene().first() - durations[0];
    }

    @Override
    public void draw(Shot shot)
    {
        shot.setMargin(context.margin());
        final int left = context.scene().value(PLACES, 0);
        if (shown == 0)
        {
            shot.add(Draw.of(context.picture(0), 0, left, 0));
        }
        else
        {
            final Picture half = context.picture(1);
            final int frame = Math.min(shown - 1, half.frames() - 1);
            shot.add(Draw.of(half, frame, left, 0));
            shot.add(Draw.of(half, frame, context.scene().value(PLACES, 1), 0).mirrored());
        }
        SceneEffects.addFall(shot, context, moved);
    }
}
