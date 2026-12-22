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
import java.util.Locale;
import java.util.function.Function;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.audio.AudioBackend;
import com.b3dgs.lionengine.input.InputDevice;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.EffectiveResult;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.platform.ScreenMode;
import com.b3dgs.lionengine.platform.WindowAppearance;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.render.ScalingPolicy;
import com.b3dgs.lionengine.resources.ClassPathProvider;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.Clock;
import com.b3dgs.lionengine.runtime.LoopConfig;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.Filters;
import com.b3dgs.lionheart.view.OriginalScreen;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The application, shared by the launchers: each launcher owns its window, its renderer, its devices and the storage
 * of the player, creates the platform at the size of {@link #frame(int, int)} and calls
 * {@link #start(Platform, RenderBackend, Function, Function, ResourceProvider, boolean)}. The game never names a
 * platform: the launcher gives the storage ({@code FileStorageProvider.forUserData(Saves.GAME_ID)} on the desktop,
 * {@code ApplicationStorage.forFilesFolder(context)} on Android) and tells a development build
 * (docs/decisions/0009-development-build.md).
 */
public final class Game
{
    /**
     * Folder of the game resources in the class path: its root, which holds the folders of docs/architecture.md
     * ({@code strings/}, {@code worlds/}, {@code stories/}, ...). The editor registers it as the root of the data keys.
     */
    public static final String RESOURCES = "";
    /** The view of the game until the options choose one (batch G21). */
    public static final ViewMode VIEW = Options.DEFAULT_VIEW;
    /** Number of players of the story. */
    public static final int PLAYERS = 1;
    /** Maximum number of drawing commands in a frame. */
    public static final int COMMAND_CAPACITY = 4096;

    /**
     * Create the display request: the whole display without changing its video mode, the frame fitted with black
     * borders ({@link ViewSize#SCALING}), the output filters of the view ({@link Filters#request}, none until the
     * options choose one, batch G21).
     * 
     * @return The display request.
     */
    public static DisplayRequest display()
    {
        return new DisplayRequest(ScreenMode.FULL_WINDOW,
                                  null,
                                  null,
                                  ViewSize.SCALING,
                                  Filters.request(Filters.DEFAULT));
    }

    /**
     * Create the display request of the saved options: the filter and the scaling by whole multiples they choose.
     * 
     * @param options The options.
     * @return The display request, as {@link #display()} with the filter and the scaling policy of the options.
     */
    public static DisplayRequest display(Options options)
    {
        OutputFilter chosen = Filters.DEFAULT;
        for (final OutputFilter filter : Filters.offered(any -> true))
        {
            if (filter.id().equals(options.filter()))
            {
                chosen = filter;
            }
        }
        return new DisplayRequest(ScreenMode.FULL_WINDOW,
                                  null,
                                  null,
                                  options.wholeScaling() ? ScalingPolicy.INTEGER : ViewSize.SCALING,
                                  Filters.request(chosen));
    }

    /**
     * Create the display request of the options over a request already applied: its screen mode, its display mode and
     * its window are kept, the filter and the scaling policy are those of the options. The launcher menu applies it
     * after a change, whatever the launcher asked at the start (the whole display, or the window of the original
     * display).
     * 
     * @param current The request applied.
     * @param options The options.
     * @return The request.
     */
    public static DisplayRequest display(DisplayRequest current, Options options)
    {
        final DisplayRequest chosen = display(options);
        return new DisplayRequest(current.screenMode(),
                                  current.displayMode(),
                                  current.windowSize(),
                                  chosen.scalingPolicy(),
                                  chosen.filters());
    }

    /**
     * Create the display request of the options on a running platform: the request it applied with the filter and
     * the scaling policy of the options ({@link #display(DisplayRequest, Options)}), or the request of a start when it
     * applied none yet.
     * 
     * @param platform The platform.
     * @param options The options.
     * @return The request.
     */
    public static DisplayRequest display(Platform platform, Options options)
    {
        final EffectiveResult result = platform.getEffectiveResult();
        return result == null ? display(options) : display(result.requested(), options);
    }

    /**
     * Read the saved options of the player, before the platform exists: the view, the filter and the scaling of the
     * start are in them.
     * 
     * @param storage The writable storage of the launcher.
     * @return The options, the defaults at a first start.
     */
    public static Options readOptions(ResourceProvider storage)
    {
        return new Saves(storage, new Log()).loadOptions();
    }

    /**
     * Get the logical frame of the original display, whatever the screen: the base view of 320 x 240, the screen of
     * the loading pictures, in which the play draws its picture of 280 x 208 ({@link OriginalScreen}); start the game
     * with a {@link Launch} whose {@link Launch#original()} is {@code true}.
     * 
     * @return The size of {@link OriginalScreen#FRAME}.
     */
    public static ViewSize frameOriginal()
    {
        return OriginalScreen.FRAME;
    }

    /**
     * Get the logical frame of the game for a screen, the size to create the platform with.
     * 
     * @param screenWidth The width of the screen, in device pixels.
     * @param screenHeight The height of the screen, in device pixels.
     * @return The size of the frame of {@link #VIEW}.
     * @throws IllegalArgumentException If a size is not positive.
     */
    public static ViewSize frame(int screenWidth, int screenHeight)
    {
        return VIEW.size(screenWidth, screenHeight);
    }

    /**
     * Get the logical frame of the view of the saved options, the size to create the platform with.
     * 
     * @param screenWidth The width of the screen, in device pixels.
     * @param screenHeight The height of the screen, in device pixels.
     * @param options The saved options.
     * @return The size of the frame of {@link Options#view()}.
     * @throws IllegalArgumentException If a size is not positive.
     */
    public static ViewSize frame(int screenWidth, int screenHeight, Options options)
    {
        return options.view().size(screenWidth, screenHeight);
    }

    /**
     * Get the logical frame of the play for the view of the options on a running platform, the size the launcher
     * menu asks for when the player changes the view. The original display keeps {@link #frameOriginal()} instead.
     * 
     * @param platform The platform, whose surface is the screen or the window.
     * @param options The options.
     * @return The size of the frame of {@link Options#view()} for the surface of the platform, or for the shape of its
     *         logical frame while the surface is not known.
     */
    public static ViewSize frame(Platform platform, Options options)
    {
        final boolean surface = platform.getSurfaceWidth() > 0 && platform.getSurfaceHeight() > 0;
        final int width = surface ? platform.getSurfaceWidth() : platform.getLogicalWidth();
        final int height = surface ? platform.getSurfaceHeight() : platform.getLogicalHeight();
        return frame(width, height, options);
    }

    /**
     * Create the loop configuration of an update rate and a frame rate cap, the other values being the engine
     * defaults.
     * 
     * @param rate The update steps per second, {@link Scale#RATE} for the game.
     * @param maxFrameRate The highest frames per second the platform presents, {@link LoopDriver#UNCAPPED} for the
     *            refresh rate of the display, {@code rate} for one frame per step (the original display).
     * @return The loop configuration.
     * @throws IllegalArgumentException If the rate or the cap is outside the range of {@link LoopConfig}.
     */
    public static LoopConfig loop(int rate, int maxFrameRate)
    {
        return new LoopConfig(rate,
                              LoopConfig.DEFAULT_LAG_CAP_SECONDS,
                              LoopConfig.DEFAULT_TIME_SCALE,
                              LoopConfig.DEFAULT_SNAP_TOLERANCE_SECONDS,
                              LoopConfig.DEFAULT_INBOX_CAPACITY,
                              maxFrameRate);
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
     * Create the resources of the game behind other files, such as those of a level made before its play.
     * 
     * @param first The files read first.
     * @return The resources.
     */
    public static Resources createResources(ResourceProvider first)
    {
        return new Resources(first, new ClassPathProvider(Game.class.getClassLoader(), RESOURCES));
    }

    /**
     * Start the game without sound, on the clock of the system.
     * 
     * @param platform The platform owning the window.
     * @param renderer The renderer to attach and to present frames with.
     * @param devices Creates the input devices of the launcher over the inbox of the loop; they go to the first player.
     * @param storage The writable storage of the options and the saves of the player.
     * @param development {@code true} for a development build: the game starts on the gallery.
     */
    public static void start(Platform platform,
                             RenderBackend renderer,
                             Function<Inbox, List<InputDevice>> devices,
                             ResourceProvider storage,
                             boolean development)
    {
        final Launch launch = new Launch(devices,
                                         inbox -> null,
                                         storage,
                                         development,
                                         null,
                                         System::nanoTime,
                                         LoopDriver.UNCAPPED);
        start(platform, renderer, launch);
    }

    /**
     * Start the game on the clock of the system.
     * 
     * @param platform The platform owning the window.
     * @param renderer The renderer to attach and to present frames with.
     * @param devices Creates the input devices of the launcher over the inbox of the loop; they go to the first player.
     * @param audio Creates the audio backend of the launcher over the inbox of the loop, returns {@code null} for none
     *            (no line, no sound).
     * @param storage The writable storage of the options and the saves of the player.
     * @param development {@code true} for a development build: the game starts on the gallery.
     */
    public static void start(Platform platform,
                             RenderBackend renderer,
                             Function<Inbox, List<InputDevice>> devices,
                             Function<Inbox, AudioBackend> audio,
                             ResourceProvider storage,
                             boolean development)
    {
        final Launch launch = new Launch(devices,
                                         audio,
                                         storage,
                                         development,
                                         null,
                                         System::nanoTime,
                                         LoopDriver.UNCAPPED);
        start(platform, renderer, launch);
    }

    /**
     * Start the game without sound, on a clock.
     * 
     * @param platform The platform owning the window.
     * @param renderer The renderer to attach and to present frames with.
     * @param devices Creates the input devices of the launcher over the inbox of the loop; they go to the first player.
     * @param storage The writable storage of the options and the saves of the player.
     * @param development {@code true} for a development build: the game starts on the gallery.
     * @param clock The clock of the loop.
     */
    public static void start(Platform platform,
                             RenderBackend renderer,
                             Function<Inbox, List<InputDevice>> devices,
                             ResourceProvider storage,
                             boolean development,
                             Clock clock)
    {
        final Launch launch = new Launch(devices,
                                         inbox -> null,
                                         storage,
                                         development,
                                         null,
                                         clock,
                                         LoopDriver.UNCAPPED);
        start(platform, renderer, launch);
    }

    /**
     * Start the game on the clock of the system.
     * 
     * @param platform The platform owning the window.
     * @param renderer The renderer to attach and to present frames with.
     * @param devices Creates the input devices of the launcher over the inbox of the loop; they go to the first player.
     * @param audio Creates the audio backend of the launcher over the inbox of the loop, {@code null} result for none.
     * @param storage The writable storage of the options and the saves of the player.
     * @param development {@code true} for a development build: the game starts on the gallery.
     * @param clock The clock of the loop.
     */
    public static void start(Platform platform,
                             RenderBackend renderer,
                             Function<Inbox, List<InputDevice>> devices,
                             Function<Inbox, AudioBackend> audio,
                             ResourceProvider storage,
                             boolean development,
                             Clock clock)
    {
        final Launch launch = new Launch(devices,
                                         audio,
                                         storage,
                                         development,
                                         null,
                                         clock,
                                         LoopDriver.UNCAPPED);
        start(platform, renderer, launch);
    }

    /**
     * Start the game on the clock of the system, its frames capped (engine ADR-0448), in the original display or in
     * the view of the frame.
     * 
     * @param platform The platform owning the window.
     * @param renderer The renderer to attach and to present frames with.
     * @param devices Creates the input devices of the launcher over the inbox of the loop; they go to the first player.
     * @param audio Creates the audio backend of the launcher over the inbox of the loop, {@code null} result for none.
     * @param storage The writable storage of the options and the saves of the player.
     * @param development {@code true} for a development build: the game starts on the gallery.
     * @param maxFrameRate The highest frames per second the platform presents, {@link LoopDriver#UNCAPPED} for the
     *            refresh rate of the display, {@link Scale#RATE} for one frame per update step (the original display).
     * @param original {@code true} for the original display: the play draws its picture of 280 x 208 at the place of
     *            the Amiga in the frame ({@link OriginalScreen}), the platform window of the size of
     *            {@link #frameOriginal()}.
     */
    public static void start(Platform platform,
                             RenderBackend renderer,
                             Function<Inbox, List<InputDevice>> devices,
                             Function<Inbox, AudioBackend> audio,
                             ResourceProvider storage,
                             boolean development,
                             int maxFrameRate,
                             boolean original)
    {
        final Launch launch = new Launch(devices,
                                         audio,
                                         storage,
                                         development,
                                         null,
                                         System::nanoTime,
                                         maxFrameRate,
                                         original);
        start(platform, renderer, launch);
    }

    /**
     * Start the game on the game thread of the calling platform: read the options, choose the language of the texts,
     * then wire the scenes ({@link Startup}).
     * 
     * @param platform The platform owning the window.
     * @param renderer The renderer to attach and to present frames with.
     * @param launch What the launcher gives: devices, audio, storage, build, touch controls and clock.
     */
    public static void start(Platform platform, RenderBackend renderer, Launch launch)
    {
        final Log log = new Log(platform.getLogSink());
        final Saves saves = new Saves(launch.storage(), log);
        final Options options = saves.loadOptions();
        final StringTable strings = Strings.load(createResources(),
                                                 options.getLanguage(Locale.getDefault().getLanguage()));
        final WindowAppearance window = platform.getCapability(WindowAppearance.class);
        if (window != null)
        {
            window.setTitle(strings.get(Strings.TITLE));
        }
        Startup.run(platform, renderer, launch, saves, strings);
    }

    /**
     * Private constructor.
     */
    private Game()
    {
        throw new UnsupportedOperationException();
    }
}
