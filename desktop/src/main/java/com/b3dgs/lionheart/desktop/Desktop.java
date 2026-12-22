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

import java.awt.DisplayMode;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.audio.AudioBackend;
import com.b3dgs.lionengine.audio.javasound.JavaSoundBackend;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.ScreenMode;
import com.b3dgs.lionengine.platform.WindowSize;
import com.b3dgs.lionengine.platform.awt.AwtPlatform;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionengine.resources.file.FileStorageProvider;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Borderless desktop launcher. Close with the system window shortcut. The options and the saves go to the per-user
 * data folder of the game, the screenshots of F12 to the pictures folder of the user ({@link DesktopLaunch}); the
 * argument {@value #DEVELOPMENT} starts a development build, on the gallery (docs/decisions/0009-development-build.md).
 */
public final class Desktop
{
    /** Argument of a development build. */
    public static final String DEVELOPMENT = "--development";

    /**
     * Argument of the original display: the frame of 320 x 240 in a window at a whole scale, the play in its picture
     * of 280 x 208 at the place of the Amiga, 50 steps per second.
     */
    public static final String ORIGINAL = "--original";

    /** Width kept free on the screen around the original window, in pixels. */
    static final int MARGIN_WIDTH = 40;
    /** Height kept free on the screen around the original window, in pixels. */
    static final int MARGIN_HEIGHT = 100;

    /**
     * Main function.
     * 
     * @param args The arguments: none, or {@value #DEVELOPMENT} and {@value #ORIGINAL}, in any order.
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        final DisplayMode mode = GraphicsEnvironment.getLocalGraphicsEnvironment()
                                                    .getDefaultScreenDevice()
                                                    .getDisplayMode();
        final boolean original = Arrays.asList(args).contains(ORIGINAL);
        final ResourceProvider storage = FileStorageProvider.forUserData(Saves.GAME_ID);
        final Options options = Game.readOptions(storage);
        final ViewSize frame = original ? Game.frameOriginal()
                                        : Game.frame(mode.getWidth(), mode.getHeight(), options);
        final AwtPlatform platform = new AwtPlatform(frame.width(),
                                                     frame.height(),
                                                     original ? displayOriginal(mode.getWidth(),
                                                                                     mode.getHeight())
                                                              : Game.display(options),
                                                     new Log().getSink());
        Game.start(platform,
                   new AwtRenderBackend(platform),
                   DesktopLaunch.create(platform,
                                        storage,
                                        Arrays.asList(args).contains(DEVELOPMENT),
                                        original,
                                        getRefreshRate(original, mode)));
    }

    /**
     * Get the frame rate cap of the loop (engine ADR-0448): one frame per update step on the original display, 50 per
     * second as on a PAL display whatever the refresh rate of the monitor; the refresh rate otherwise, the drawing
     * interpolated between steps.
     * 
     * @param original {@code true} for the original display ({@value #ORIGINAL}).
     * @return {@link Scale#RATE} on the original display, {@link LoopDriver#UNCAPPED} otherwise.
     */
    static int getMaxFrameRate(boolean original)
    {
        return original ? Scale.RATE : LoopDriver.UNCAPPED;
    }

    /**
     * Get the refresh rate of the display, for the option "original flicker" (requirement V4): the original display is
     * fixed at 50, one frame per update step; else the rate of the mode of the screen, which the game never changes.
     * 
     * @param original {@code true} for the original display ({@value #ORIGINAL}).
     * @param mode The mode of the screen.
     * @return The rate, hertz, {@link DisplayMode#REFRESH_RATE_UNKNOWN} (0) when the system does not tell it.
     */
    static int getRefreshRate(boolean original, DisplayMode mode)
    {
        return original ? Scale.RATE : mode.getRefreshRate();
    }

    /**
     * Create the display request of the original display: a window of the largest whole scale of the original frame
     * that fits the screen, keeping {@value #MARGIN_WIDTH} by {@value #MARGIN_HEIGHT} pixels free for the border and
     * the task bar (TO BE DEFINED: the simplest rule). The video mode and its refresh rate are never changed.
     * 
     * @param screenWidth The width of the screen, in device pixels.
     * @param screenHeight The height of the screen, in device pixels.
     * @return The request, {@link ScreenMode#WINDOWED}.
     */
    static DisplayRequest displayOriginal(int screenWidth, int screenHeight)
    {
        final ViewSize frame = Game.frameOriginal();
        final int scale = Math.clamp(Math.min((screenWidth - MARGIN_WIDTH) / frame.width(),
                                            (screenHeight - MARGIN_HEIGHT) / frame.height()),
                                  1,
                                  Integer.MAX_VALUE);
        return new DisplayRequest(ScreenMode.WINDOWED,
                                  null,
                                  new WindowSize(frame.width() * scale, frame.height() * scale),
                                  Game.display().scalingPolicy(),
                                  Game.display().filters());
    }

    /**
     * Open the default sound line.
     * 
     * @param inbox The inbox of the loop, which receives the ends of the voices.
     * @return The backend, {@code null} without a sound line: the game plays without sound.
     */
    static AudioBackend createAudio(Inbox inbox)
    {
        try
        {
            return new JavaSoundBackend(inbox);
        }
        catch (final IllegalStateException exception)
        {
            new Log().log(LogLevel.INFO, "No sound: " + exception.getMessage());
            return null;
        }
    }

    /**
     * Private constructor.
     */
    private Desktop()
    {
        throw new UnsupportedOperationException();
    }
}
