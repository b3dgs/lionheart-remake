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
package com.b3dgs.lionheart.scene;

import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionengine.runtime.LoopConfig;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionheart.input.Actions;

/**
 * The fast forward of the debug view (docs/remake/debug-view.md, "Fast forward"): while the action
 * {@link Actions#DEBUG_FAST_FORWARD} of the first player is held, the play on this machine and the cinematics run the
 * same steps {@link #SPEED} times faster, and the frames there is no time for are left out
 * ({@link GameLoop#setFastForward(double)}). The other scenes and the network games, whose machines follow the same
 * time, go on at their pace.
 */
final class FastForward
{
    /** The speed while the key is held: the flight of 6-1, 22095 steps of 1/50 second, in 22 seconds. */
    static final double SPEED = 20.0;

    /**
     * Tell if a scene can be accelerated.
     * 
     * @param scene The scene, {@code null} for none.
     * @return {@code true} for a play without network and a cinematic.
     */
    static boolean isAllowed(Scene scene)
    {
        return scene instanceof final PlayScene play && play.getLink() == null || scene instanceof CinematicScene;
    }

    /**
     * Create the fast forward of a start.
     * 
     * @param loop The loop of the scenes.
     * @param input The input of the first player, advanced by the scenes.
     * @return The fast forward.
     */
    static FastForward create(GameLoop loop, InputState input)
    {
        return new FastForward(loop, input);
    }

    /** The loop of the scenes. */
    private final GameLoop loop;
    /** The input of the first player. */
    private final InputState input;

    /**
     * Create the fast forward of a start.
     * 
     * @param loop The loop of the scenes.
     * @param input The input of the first player, advanced by the scenes.
     */
    private FastForward(GameLoop loop, InputState input)
    {
        super();

        this.loop = loop;
        this.input = input;
    }

    /**
     * Follow the key after a step: the step that reads it released, or that leaves the scene, is the last one fast.
     * 
     * @param scene The scene shown, {@code null} for none.
     */
    void step(Scene scene)
    {
        final boolean held = input.isDown(Actions.DEBUG_FAST_FORWARD) && isAllowed(scene);
        loop.setFastForward(held ? SPEED : LoopConfig.NO_FAST_FORWARD);
    }
}
