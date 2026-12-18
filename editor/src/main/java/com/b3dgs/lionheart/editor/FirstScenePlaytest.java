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

import com.b3dgs.lionengine.editor.PlaytestContext;
import com.b3dgs.lionengine.editor.PlaytestGame;
import com.b3dgs.lionengine.editor.PlaytestProbe;
import com.b3dgs.lionengine.editor.PlaytestRun;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.scene.FirstScene;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The playtest hook of the game: the initial scene run by the editor, one step of the game ({@link Scale#STEP_SECONDS})
 * per step of a script, whatever the rate the editor assumes, the input of the script given to the first player. The
 * initial scene has no level file: a script names it {@value #LEVEL}. Replace it with the play scene of the game at a
 * level file when the game has levels (batch G13).
 */
final class FirstScenePlaytest implements PlaytestGame
{
    /** The level key of the initial scene in a script. */
    static final String LEVEL = "first-scene";
    /** The probe of the update count. */
    static final String STEPS = "steps";
    /** The probe of the simulated time. */
    static final String TIME = "time";

    /** The probes of the game. */
    private static final List<PlaytestProbe> PROBES = List.of(PlaytestProbe.number(STEPS, "", "Update steps run."),
                                                              PlaytestProbe.number(TIME, "s", "Simulated time."));

    /**
     * Create the hook.
     */
    FirstScenePlaytest()
    {
        super();
    }

    @Override
    public List<PlaytestProbe> getProbes()
    {
        return PROBES;
    }

    @Override
    public PlaytestRun start(PlaytestContext context)
    {
        if (!LEVEL.equals(context.level().path()))
        {
            throw new IllegalArgumentException("The game plays only the level " + LEVEL + ": " + context.level());
        }
        final ViewSize size = new ViewSize(context.platform().getLogicalWidth(),
                                           context.platform().getLogicalHeight());
        final CommandBuffer frame = new CommandBuffer(size.width(), size.height(), Game.COMMAND_CAPACITY);
        return new Run(new FirstScene(frame, size, Actions.createPlayers(Game.PLAYERS)), frame, context.backend());
    }

    /**
     * A run of the initial scene.
     */
    private static final class Run implements PlaytestRun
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
        Run(FirstScene scene, CommandBuffer frame, RenderBackend backend)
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
            if (STEPS.equals(probe))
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
}
