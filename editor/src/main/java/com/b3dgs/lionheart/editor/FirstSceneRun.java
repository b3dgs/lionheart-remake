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
package com.b3dgs.lionheart.editor;

import java.util.List;

import com.b3dgs.lionengine.editor.PlaytestRun;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.scene.FirstScene;

/**
 * A run of the initial scene in the editor: one step of the game per step of a script, the scene drawn in its frame.
 */
final class FirstSceneRun implements PlaytestRun
{
    /** The scene. */
    private final FirstScene scene;
    /** The frame the scene draws in. */
    private final CommandBuffer frame;
    /** The renderer of the pictures. */
    private final RenderBackend backend;

    /**
     * Create a run.
     * 
     * @param scene The scene in its initial state.
     * @param frame The frame the scene draws in.
     * @param backend The renderer of the pictures.
     */
    FirstSceneRun(FirstScene scene, CommandBuffer frame, RenderBackend backend)
    {
        this.scene = scene;
        this.frame = frame;
        this.backend = backend;
    }

    @Override
    public void step(ActionFrame input)
    {
        scene.getSimulation().step(Scale.STEP_SECONDS, List.of(input));
    }

    @Override
    public Object getValue(String probe)
    {
        final Object value;
        if (FirstScenePlaytest.STEPS.equals(probe))
        {
            value = Long.valueOf(scene.getSteps());
        }
        else
        {
            value = Double.valueOf(scene.getTime());
        }
        return value;
    }

    @Override
    public boolean isEnded()
    {
        return false;
    }

    @Override
    public void draw()
    {
        frame.clear();
        // The state at the end of the step: the whole of the last step drawn.
        scene.render(1.0, Scale.STEP_SECONDS);
        backend.present(frame);
    }

    @Override
    public void close()
    {
        // The scene holds no resource.
    }
}
