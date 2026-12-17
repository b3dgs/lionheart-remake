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
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionheart.FirstScene;
import com.b3dgs.lionheart.Game;

/**
 * The playtest hook of the game: the initial scene run by the editor, one update of {@link Game#RATE} per step of a
 * script. The initial scene has no level file: a script names it {@value #LEVEL}. Replace it with the play scene of
 * the game at a level file when the game has levels.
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
        return new Run(new FirstScene(context.platform().getLogicalWidth(), context.platform().getLogicalHeight()),
                       context.backend());
    }

    /**
     * A run of the initial scene.
     */
    private static final class Run implements PlaytestRun
    {
        /** The scene. */
        private final FirstScene scene;
        /** The renderer of the pictures. */
        private final RenderBackend backend;

        /**
         * Create a run.
         * 
         * @param scene The scene in its initial state.
         * @param backend The renderer of the pictures.
         */
        Run(FirstScene scene, RenderBackend backend)
        {
            this.scene = scene;
            this.backend = backend;
        }

        @Override
        public void step(ActionFrame input)
        {
            scene.update(1.0 / Game.RATE);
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
            backend.present(scene.render());
        }

        @Override
        public void close()
        {
            // The scene holds no resource.
        }
    }
}
