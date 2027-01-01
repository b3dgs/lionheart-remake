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

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Locale;

import com.b3dgs.lionengine.LoopControl;
import com.b3dgs.lionengine.composition.GameWiring;
import com.b3dgs.lionengine.composition.LoopHook;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.platform.SystemCursor;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionengine.runtime.SceneManager;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.debug.DebugStatistics;
import com.b3dgs.lionheart.debug.Screenshots;
import com.b3dgs.lionheart.gallery.GalleryScene;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.menu.LauncherScene;
import com.b3dgs.lionheart.menu.MenuScene;

/**
 * What a start does around the steps and the frames of its scenes ({@link GameWiring}): the scaling of the window
 * given before the scene is drawn, black instead of a scene that must not be seen in it
 * ({@link FrameSwitch#follow(Scene)}), then once the frame is presented the screenshot asked by the key F12 of the
 * first player ({@link Screenshots}, owner 2026-12-21) and the system cursor shown over the menus, which take the
 * clicks of the mouse, and the gallery, hidden over the play, the cinematics and the loading pictures (owner,
 * 2026-12-21). With the debug view, the statistics of the frames are drawn over every scene ({@link DebugStatistics})
 * and a key accelerates the play ({@link FastForward}).
 * 
 * <p>
 * The time a load of a stage took is not caught up: after a step or a frame that loaded a stage (a scene of the play
 * entered or a stage changed, {@link LoadScene}), the time elapsed is dropped at the next frame of the loop
 * ({@link LoopControl#dropLag()}). Without it, the steps of the loading picture that the load delayed run all at once,
 * up to the lag cap of a quarter second (12 steps of the 30 of its fade in, hud-text.md "FadePictureIn"), and the
 * picture seems to fade in too fast. The original loads without counting the time either.
 * </p>
 */
final class FrameRender implements LoopHook, AutoCloseable
{
    /** The platform, with the logical size of the frame. */
    private final Platform platform;
    /** The frame. */
    private final CommandBuffer frame;
    /** The scaling of the frame in the window. */
    private final FrameSwitch window;
    /** The scenes. */
    private final SceneManager scenes;
    /** The loop that steps and draws the scenes. */
    private final LoopControl loop;
    /** The renderer. */
    private final RenderBackend renderer;
    /** The screenshots. */
    private final Screenshots screenshots;
    /** The cursor of the platform, {@code null} where the system draws none. */
    private final SystemCursor cursor;
    /** The input of the first player. */
    private final InputState input;
    /** The statistics of the frames, {@code null} without the debug view. */
    private DebugStatistics statistics;
    /** The fast forward, {@code null} without the debug view. */
    private FastForward fast;
    /** {@code true} when the key was pressed in a step since the last frame drawn. */
    private boolean tapped;
    /** {@code true} when the scene is seen in the frame drawn, {@code false} for black. */
    private boolean seen = true;

    /**
     * Create the drawing of the frames of a start, to set as the hook of its wiring.
     * 
     * @param frontEnd What the start is wired on.
     * @param folder The writable folder of the screenshots, {@code null} for none.
     * @param input The input of the first player, advanced by the scenes.
     */
    FrameRender(FrontEnd frontEnd, ResourceProvider folder, InputState input)
    {
        super();

        final GameWiring wiring = frontEnd.wiring();
        platform = frontEnd.platform();
        cursor = platform.getCapability(SystemCursor.class);
        frame = wiring.getCommands();
        window = new FrameSwitch(platform, frame);
        scenes = wiring.getScenes();
        loop = wiring.getLoop();
        renderer = frontEnd.renderer();
        screenshots = new Screenshots(renderer, folder, frontEnd.log());
        this.input = input;
    }

    /**
     * Count the frames and the steps from now on, drawn when their action switches them on: the debug view.
     * 
     * @param counted The statistics, closed with this.
     */
    void setStatistics(DebugStatistics counted)
    {
        statistics = counted;
    }

    /**
     * Follow the key of the fast forward from now on: the debug view.
     * 
     * @param forward The fast forward.
     */
    void setFastForward(FastForward forward)
    {
        fast = forward;
    }

    /**
     * Show the system cursor over the menus, the launcher menu included, and the gallery, hide it elsewhere; asked only
     * on a change.
     * 
     * @param cursor The cursor of the platform, {@code null} where the system draws none.
     * @param scene The scene shown, {@code null} for none.
     */
    static void showCursor(SystemCursor cursor, Scene scene)
    {
        final boolean visible = scene instanceof MenuScene || scene instanceof LauncherScene
                                || scene instanceof GalleryScene;
        if (cursor != null && cursor.isVisible() != visible)
        {
            cursor.setVisible(visible);
        }
    }

    /**
     * Describe what a scene shows, for the name of a screenshot: the stage and the place of the first hero in its map,
     * in pixels from its top left (his middle, his feet), else the kind of scene.
     * 
     * @param scene The scene shown, {@code null} for none.
     * @return The label, letters, digits, hyphens and underscores.
     */
    static String describe(Scene scene)
    {
        final String label;
        if (scene instanceof final PlayScene play && play.getPlay() != null && !play.isLoading())
        {
            final StagePlay stage = play.getPlay();
            final Transformable place = stage.getPlace(0);
            final String level = stage.getStage().getFile().level().path();
            final int folder = level.lastIndexOf('/');
            label = Screenshots.label(level.substring(level.lastIndexOf('/', folder - 1) + 1, folder),
                                      Scale.toPixels(place.getX()),
                                      Scale.toPixelsY(place.getY() - place.getHeight() / 2.0,
                                                      stage.getStage().getHeightPixels()));
        }
        else if (scene == null)
        {
            label = "none";
        }
        else
        {
            label = scene.getClass().getSimpleName().replace("Scene", "").toLowerCase(Locale.ROOT);
        }
        return label;
    }

    /**
     * Drop the time elapsed at the next frame if the scene of the play loaded a stage.
     */
    private void dropLoad()
    {
        if (scenes.getActive() instanceof final LoadScene play && play.takeLoaded())
        {
            loop.dropLag();
        }
    }

    /**
     * Keep the press of the key seen by the step just run: the edge of a step is seen by that step only, so a tap
     * shorter than a frame, or a frame of several steps, would be missed at the render. The statistics count the step,
     * and the fast forward follows its key.
     */
    @Override
    public void afterStep()
    {
        tapped |= input.wasPressed(Actions.SCREENSHOT);
        if (statistics != null)
        {
            statistics.step(input);
        }
        if (fast != null)
        {
            fast.step(scenes.getActive());
        }
        dropLoad();
    }

    @Override
    public void beforeRender()
    {
        final boolean pressed = tapped || input.isDown(Actions.SCREENSHOT);
        tapped = false;
        screenshots.follow(pressed, () -> describe(scenes.getActive()));
        seen = window.follow(scenes.getActive());
    }

    @Override
    public void beforePresent(double alpha, double unscaledDeltaSeconds)
    {
        if (!seen)
        {
            frame.clear();
        }
        if (statistics != null)
        {
            statistics.render(frame, renderer, unscaledDeltaSeconds);
        }
    }

    @Override
    public void afterRender()
    {
        if (screenshots.isRequested())
        {
            screenshots.take(LocalDateTime.now(ZoneId.systemDefault()),
                             platform.getLogicalWidth(),
                             platform.getLogicalHeight());
        }
        showCursor(cursor, scenes.getActive());
        dropLoad();
    }

    @Override
    public void close()
    {
        if (statistics != null)
        {
            statistics.close();
            statistics = null;
        }
    }
}
