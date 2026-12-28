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
import java.io.File;
import java.net.URL;
import java.security.CodeSource;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntFunction;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.composition.GameFactory;
import com.b3dgs.lionengine.composition.LaunchOptions;
import com.b3dgs.lionengine.launcher.awt.AwtLauncher;
import com.b3dgs.lionengine.launcher.desktop.DesktopLauncher;
import com.b3dgs.lionengine.launcher.lwjgl.LwjglLauncher;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.ScreenMode;
import com.b3dgs.lionengine.platform.WindowSize;
import com.b3dgs.lionengine.resources.FileStorageProvider;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionheart.core.DataFolder;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.scene.DeveloperMode;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.scene.GameSetup;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Borderless desktop launcher, over the launcher of the engine, which owns the window, the keyboard and the mouse, the
 * gamepads and the sound line ({@link LwjglLauncher}, {@link AwtLauncher}). Close with the system window shortcut: the
 * scenes are left, then the sound line is closed. The options and the saves go to the per-user data folder of the
 * game, the screenshots of F12 to the pictures folder of the user ({@link DesktopFolders}); the folder {@code data}
 * beside the application replaces and adds files of the game. The window is drawn with OpenGL, its output filters and
 * the effects of the cinematics on the graphics card; it is an AWT window, drawn by the processor, where OpenGL is not
 * available or with the argument {@value DesktopLauncher#AWT_ARGUMENT} ({@link DesktopLauncher#isOpenGl}).
 * The OpenGL start never calls AWT ({@link OpenGlStart}): on macOS the OpenGL window hangs once AWT has started.
 * The argument {@value #DEBUG} adds the debug view to the game, the argument {@value #DEVELOPMENT} starts
 * a development build, on the gallery (docs/decisions/0009-development-build.md).
 */
public final class Desktop
{
    /** Argument of the debug view in the plays of the game, which starts as for a player. */
    public static final String DEBUG = "--debug";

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
     * @param args The arguments: none, or {@value #DEBUG}, {@value #DEVELOPMENT}, {@value #ORIGINAL} and
     *            {@value DesktopLauncher#AWT_ARGUMENT}, in any order.
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        final boolean original = Arrays.asList(args).contains(ORIGINAL);
        final ResourceProvider storage = FileStorageProvider.forUserData(Saves.GAME_ID);
        final Log log = new Log();
        final CodeSource code = Desktop.class.getProtectionDomain().getCodeSource();
        final URL location = code == null ? null : code.getLocation();
        final DataFolder data = Game.openDataFolder(DesktopFolders.getData(location, log), log);
        final Options options = Game.readOptions(storage, log);
        final File screenshots = DesktopFolders.getScreenshots(System.getenv(), System.getProperty("user.home"), log);
        final ResourceProvider pictures = new FileStorageProvider(screenshots);
        final DeveloperMode developer = getDeveloperMode(args);
        final IntFunction<GameFactory> game =
            rate -> Game.createFactory(new GameSetup(storage,
                                                     developer,
                                                     null,
                                                     original,
                                                     pictures,
                                                     getRefreshRate(original, rate),
                                                     data,
                                                     null));
        final ViewSize widest = OpenGlStart.getFrame(original, options);
        final LaunchOptions launch = createOptions(widest, original, data, log);
        // Not DesktopLauncher.launch, which asks the machine again for OpenGL with a hidden window
        if (DesktopLauncher.isOpenGl(launch, args))
        {
            LwjglLauncher.launch(launch.withDisplay(OpenGlStart.getDisplay(original, options)),
                                 new OpenGlStart(original, options, game));
        }
        else
        {
            launchAwt(original, options, data, log, game);
        }
    }

    /**
     * Run the game in an AWT window, its frame of the shape of the screen AWT tells.
     * 
     * @param original {@code true} for the original display.
     * @param options The options of the player.
     * @param data The data folder of the player, {@code null} for none.
     * @param log The log of the game.
     * @param game The factory of the game for the refresh rate of the screen, hertz.
     */
    private static void launchAwt(boolean original,
                                  Options options,
                                  DataFolder data,
                                  Log log,
                                  IntFunction<GameFactory> game)
    {
        final DisplayMode mode = GraphicsEnvironment.getLocalGraphicsEnvironment()
                                                    .getDefaultScreenDevice()
                                                    .getDisplayMode();
        final ViewSize frame = original ? Game.frameOriginal()
                                        : Game.frame(mode.getWidth(), mode.getHeight(), options);
        final DisplayRequest display = original ? displayOriginal(mode.getWidth(), mode.getHeight())
                                                : Game.display(options);
        AwtLauncher.launch(createOptions(frame, original, data, log).withDisplay(display),
                           game.apply(mode.getRefreshRate()));
    }

    /**
     * Create the options of the engine launcher, but the display request, which depends on the window chosen with them.
     * The saves of the game are in its own storage, and its title is the localized one it gives the window.
     * 
     * @param frame The logical frame.
     * @param original {@code true} for the original display.
     * @param data The data folder of the player, whose shaders replace those of the game, {@code null} for none.
     * @param log The log of the game.
     * @return The options.
     */
    static LaunchOptions createOptions(ViewSize frame, boolean original, DataFolder data, Log log)
    {
        return LaunchOptions.of(Saves.GAME_ID, frame.width(), frame.height())
                            .withLoop(Game.loop(Scale.RATE, getMaxFrameRate(original)))
                            .withCommandCapacity(Game.COMMAND_CAPACITY)
                            .withShaders(Game.createPlayerResources(data))
                            .withLog(log);
    }

    /**
     * Get what the arguments add for a developer.
     * 
     * @param args The arguments.
     * @return The mode: a development build with {@value #DEVELOPMENT}, else the debug view with {@value #DEBUG}.
     */
    static DeveloperMode getDeveloperMode(String... args)
    {
        final List<String> arguments = Arrays.asList(args);
        if (arguments.contains(DEVELOPMENT))
        {
            return DeveloperMode.DEVELOPMENT;
        }
        return arguments.contains(DEBUG) ? DeveloperMode.DEBUG : DeveloperMode.OFF;
    }

    /**
     * Get the frame rate cap of the loop (engine ADR-0448): one frame per update step on the original display, 50 per
     * second as on a PAL display whatever the refresh rate of the monitor; the refresh rate otherwise, the drawing
     * interpolated between steps. Below the refresh rate the engine paces the frames without vertical synchronization,
     * whatever the option (requirement V12).
     * 
     * @param original {@code true} for the original display ({@value #ORIGINAL}).
     * @return {@link Scale#RATE} on the original display, {@link LoopDriver#UNCAPPED} otherwise.
     */
    static int getMaxFrameRate(boolean original)
    {
        return original ? Scale.RATE : LoopDriver.UNCAPPED;
    }

    /**
     * Get the refresh rate of the display, for the flicker of the option "Original game" (requirement V4): the original
     * display is fixed at 50, one frame per update step; else the rate of the mode of the screen, which the game never
     * changes.
     * 
     * @param original {@code true} for the original display ({@value #ORIGINAL}).
     * @param rate The rate of the mode of the screen, hertz.
     * @return The rate, hertz, {@link DisplayMode#REFRESH_RATE_UNKNOWN} (0) when the system does not tell it.
     */
    static int getRefreshRate(boolean original, int rate)
    {
        return original ? Scale.RATE : rate;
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
        return Game.display()
                   .withScreenMode(ScreenMode.WINDOWED)
                   .withWindowSize(new WindowSize(frame.width() * scale, frame.height() * scale));
    }

    /**
     * Private constructor.
     */
    private Desktop()
    {
        throw new UnsupportedOperationException();
    }
}
