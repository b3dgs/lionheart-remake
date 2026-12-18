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

import java.util.List;

import com.b3dgs.lionengine.composition.ViewRenderer;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The first scene of the game, until the flow of the stages and the menus replace it (batches G13 and G21): an empty
 * world with its players, stepped at {@link Scale#RATE} per second, each player seeing it through his own view. Its
 * state changes only in {@link #update(double)}; {@link #render(double, double)} reads it.
 */
public final class FirstScene implements Scene
{
    /** The frame, cleared by the loop before each rendering. */
    private final CommandBuffer frame;
    /** The world of the play. */
    private final Simulation simulation;
    /** The view of the first player, the whole frame. */
    private final PlayerView view;
    /** Draws the content of the view: nothing in an empty world. */
    private final ViewRenderer content = (buffer, viewFrame) ->
    {
        // An empty world: the frame stays black.
    };

    /**
     * Create the scene in its initial state.
     * 
     * @param frame The frame to draw in.
     * @param size The logical size of the frame.
     * @param players The players, by index.
     * @throws IllegalArgumentException If there is no player.
     */
    public FirstScene(CommandBuffer frame, ViewSize size, List<Player> players)
    {
        super();

        this.frame = frame;
        simulation = new Simulation(Simulation.DEFAULT_SEED, players);
        view = new PlayerView(0, size);
        simulation.addCamera(view.getCamera());
    }

    /**
     * Get the world of the play.
     * 
     * @return The simulation.
     */
    public Simulation getSimulation()
    {
        return simulation;
    }

    /**
     * Get the view of the first player.
     * 
     * @return The view.
     */
    public PlayerView getView()
    {
        return view;
    }

    /**
     * Get the number of update steps since the start.
     * 
     * @return The step count.
     */
    public long getSteps()
    {
        return simulation.getStepCount();
    }

    /**
     * Get the simulated time since the start.
     * 
     * @return The time in seconds.
     */
    public double getTime()
    {
        return Scale.toSeconds(simulation.getStepCount());
    }

    @Override
    public void enter()
    {
        // Nothing to load in an empty world.
    }

    @Override
    public void update(double stepSeconds)
    {
        simulation.step(stepSeconds);
    }

    @Override
    public void render(double alpha, double unscaledDeltaSeconds)
    {
        view.getView().render(frame, alpha, content);
    }

    @Override
    public void exit()
    {
        // Nothing to save in an empty world.
    }

    @Override
    public void dispose()
    {
        // The scene holds no resource.
    }
}
