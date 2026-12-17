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
package com.b3dgs.lionheart;

import java.util.Collections;
import java.util.Locale;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.platform.ScreenMode;
import com.b3dgs.lionengine.platform.WindowAppearance;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.render.ScalingPolicy;
import com.b3dgs.lionengine.resources.ClassPathProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionengine.runtime.LoopConfig;

/**
 * Shared game logic. Each launcher owns its window and renderer.
 */
public final class Game
{
    /** Update rate: the fixed steps of the game state per second, the one place that sets it. */
    public static final int RATE = 60;
    /** Folder of the game resources in the class path: the folder of this package, the root the editor registers. */
    public static final String RESOURCES = Game.class.getName()
                                                     .substring(0, Game.class.getName().lastIndexOf('.'))
                                                     .replace('.', '/');

    /**
     * Create the display request, covering the display without changing its current video mode.
     * 
     * @return The display request.
     */
    public static DisplayRequest display()
    {
        return new DisplayRequest(ScreenMode.FULL_WINDOW, null, null, ScalingPolicy.FIT, Collections.emptyList());
    }

    /**
     * Create the loop configuration of an update rate, the other values being the engine defaults.
     * 
     * @param rate The update steps per second, {@link #RATE} for the game.
     * @return The loop configuration.
     * @throws IllegalArgumentException If the rate is outside the range of {@link LoopConfig}.
     */
    public static LoopConfig loop(int rate)
    {
        return new LoopConfig(rate,
                              LoopConfig.DEFAULT_LAG_CAP_SECONDS,
                              LoopConfig.DEFAULT_TIME_SCALE,
                              LoopConfig.DEFAULT_SNAP_TOLERANCE_SECONDS,
                              LoopConfig.DEFAULT_INBOX_CAPACITY);
    }

    /**
     * Create the resources of the game, read from the class path under {@link #RESOURCES} on every platform.
     * 
     * @return The resources.
     */
    public static Resources createResources()
    {
        return new Resources(new ClassPathProvider(Game.class.getClassLoader(), RESOURCES));
    }

    /**
     * Start the game on the game thread of the calling platform.
     * 
     * @param platform The platform owning the window.
     * @param renderer The renderer to attach and to present frames with.
     */
    public static void start(Platform platform, RenderBackend renderer)
    {
        final StringTable strings = Strings.load(createResources(), Locale.getDefault().getLanguage());
        final WindowAppearance window = platform.getCapability(WindowAppearance.class);
        if (window != null)
        {
            window.setTitle(strings.get(Strings.TITLE));
        }
        platform.attach(renderer);
        final FirstScene scene = new FirstScene(platform.getLogicalWidth(), platform.getLogicalHeight());
        final GameLoop loop = new GameLoop(loop(RATE),
                                           new Log(platform.getLogSink()),
                                           scene::update,
                                           (alpha, delta) -> renderer.present(scene.render()));
        platform.start(loop, loop.getInbox());
    }

    /**
     * Private constructor.
     */
    private Game()
    {
        throw new UnsupportedOperationException();
    }
}
