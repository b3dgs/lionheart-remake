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

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.platform.LifecycleListener;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.runtime.Clock;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionengine.runtime.LoopConfig;
import com.b3dgs.lionengine.runtime.RenderCallback;
import com.b3dgs.lionengine.runtime.SceneManager;
import com.b3dgs.lionengine.runtime.UpdateCallback;

/**
 * The update and the rendering of the scenes that do not catch up the time a load of a stage took: after a step or
 * a rendering that loaded a stage (a scene of the play entered or a stage changed), the loop is paused and resumed
 * at once, so its next frame drops the time elapsed (engine {@link GameLoop#resume()}: no catch-up). Without it,
 * the steps of the loading picture that the load delayed run all at once, up to the lag cap of a quarter second
 * (12 steps of the 30 of its fade in, hud-text.md "FadePictureIn"), and the picture seems to fade in too fast. The
 * original loads without counting the time either. Nothing is dropped while the platform is in the background: its
 * own pause is kept.
 */
final class LoadSteps implements UpdateCallback, RenderCallback, LifecycleListener
{
    /** The scenes. */
    private final SceneManager scenes;
    /** The rendering of the scenes. */
    private final RenderCallback render;
    /** Called after each step of the scenes. */
    private final Runnable stepped;
    /** The loop, {@code null} until set. */
    private GameLoop loop;
    /** {@code true} while the platform is in the foreground. */
    private boolean foreground = true;

    /**
     * Create the update and the rendering.
     * 
     * @param scenes The scenes.
     * @param render The rendering of the scenes and the frame.
     */
    LoadSteps(SceneManager scenes, RenderCallback render)
    {
        this(scenes, render, () ->
        {
            // Nothing to follow
        });
    }

    /**
     * Create the update and the rendering.
     * 
     * @param scenes The scenes.
     * @param render The rendering of the scenes and the frame.
     * @param stepped Called after each step of the scenes, once their input is advanced.
     */
    LoadSteps(SceneManager scenes, RenderCallback render, Runnable stepped)
    {
        super();

        this.scenes = scenes;
        this.render = render;
        this.stepped = stepped;
    }

    /**
     * Create the loop of the scenes, which does not catch up the loads, and follow the foreground of the platform.
     * 
     * @param platform The platform, which tells its foreground.
     * @param config The configuration of the loop.
     * @param clock The clock of the loop.
     * @param log The log.
     * @param scenes The scenes.
     * @param render The rendering of the scenes and the frame.
     * @param stepped Called after each step of the scenes.
     * @return The loop.
     */
    static GameLoop createLoop(Platform platform,
                               LoopConfig config,
                               Clock clock,
                               Log log,
                               SceneManager scenes,
                               RenderCallback render,
                               Runnable stepped)
    {
        final LoadSteps steps = new LoadSteps(scenes, render, stepped);
        final GameLoop loop = new GameLoop(config, clock, log, steps, steps);
        steps.setLoop(loop);
        platform.addLifecycleListener(steps);
        return loop;
    }

    /**
     * Set the loop that steps the scenes.
     * 
     * @param loop The loop.
     */
    void setLoop(GameLoop loop)
    {
        this.loop = loop;
    }

    /**
     * Drop the time elapsed at the next frame if the scene of the play loaded a stage.
     */
    private void dropLoad()
    {
        if (scenes.getActive() instanceof final PlayScene play && play.takeLoaded() && foreground && loop != null)
        {
            loop.pause();
            loop.resume();
        }
    }

    @Override
    public void update(double stepSeconds)
    {
        scenes.update(stepSeconds);
        stepped.run();
        dropLoad();
    }

    @Override
    public void render(double alpha, double unscaledDeltaSeconds)
    {
        render.render(alpha, unscaledDeltaSeconds);
        dropLoad();
    }

    @Override
    public void onForegroundChanged(boolean foreground)
    {
        this.foreground = foreground;
    }
}
