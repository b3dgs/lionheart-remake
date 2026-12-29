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
package com.b3dgs.lionheart.desktop;

import java.util.function.IntFunction;

import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.composition.GameFactory;
import com.b3dgs.lionengine.platform.DisplayMode;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.LogicalSize;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.platform.ScreenMode;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Start of the game in an OpenGL window, without AWT: the platform is created with the widest frame of the view of the
 * player, which it can always narrow, then the frame takes the shape of the screen the platform tells, before the game
 * is created. The original display keeps its frame, its window takes the largest scale of the screen.
 */
final class OpenGlStart implements GameFactory
{
    /**
     * Get the logical frame the platform is created with.
     * 
     * @param original {@code true} for the original display.
     * @param options The options of the player.
     * @return The frame of the original display, else the widest one of the view of the options.
     */
    static ViewSize getFrame(boolean original, Options options)
    {
        return original ? Game.frameOriginal() : Game.frame(Integer.MAX_VALUE, 1, options);
    }

    /**
     * Get the display request the platform is created with, with the vertical synchronization of the options
     * (requirement V12), which an OpenGL window turns on and off.
     * 
     * @param original {@code true} for the original display, in a window.
     * @param options The options of the player.
     * @return The request.
     */
    static DisplayRequest getDisplay(boolean original, Options options)
    {
        final DisplayRequest display = original ? Game.display().withScreenMode(ScreenMode.WINDOWED)
                                                : Game.display(options);
        return display.withVerticalSync(Game.getVerticalSync(options));
    }

    /** {@code true} for the original display. */
    private final boolean original;
    /** Options of the player. */
    private final Options options;
    /** Factory of the game for the refresh rate of the screen. */
    private final IntFunction<GameFactory> game;

    /**
     * Create the start.
     * 
     * @param original {@code true} for the original display.
     * @param options The options of the player.
     * @param game The factory of the game for the refresh rate of the screen, hertz, 0 when it is not known.
     */
    OpenGlStart(boolean original, Options options, IntFunction<GameFactory> game)
    {
        this.original = original;
        this.options = options;
        this.game = game;
    }

    @Override
    public Scene create(GameContext context)
    {
        final Platform platform = context.getPlatform();
        final DisplayMode screen = platform.getEffectiveResult().effective().displayMode();
        if (original)
        {
            platform.apply(platform.getDisplayRequest()
                                   .withWindowSize(Desktop.displayOriginal(screen.width(), screen.height())
                                                          .windowSize()));
        }
        else
        {
            final ViewSize frame = Game.frame(screen.width(), screen.height(), options);
            final LogicalSize applied = platform.setLogicalSize(new LogicalSize(frame.width(), frame.height()));
            context.getWiring().getCommands().resize(applied.width(), applied.height());
        }
        return game.apply(screen.refreshRate()).create(context);
    }
}
