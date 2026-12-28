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

import java.io.File;
import java.util.Locale;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.composition.GameFactory;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.platform.ScreenMode;
import com.b3dgs.lionengine.platform.VerticalSync;
import com.b3dgs.lionengine.platform.WindowAppearance;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.render.ScalingPolicy;
import com.b3dgs.lionengine.resources.ClassPathProvider;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.LoopConfig;
import com.b3dgs.lionheart.core.DataFolder;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.PlayerBindings;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.Filters;
import com.b3dgs.lionheart.view.OriginalScreen;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The application, shared by the launchers, whose window has the size of {@link #frame(int, int)}. On the desktop the
 * engine launches it: its launcher owns the window, the renderer, the devices and the sound, and calls the factory of
 * {@link #createFactory(GameSetup)}. On Android the launcher of the game owns them and calls
 * {@link #start(Platform, RenderBackend, Launch)}. Both are wired by the same code ({@link Startup}). The game never
 * names a platform: the launcher gives the storage ({@code FileStorageProvider.forUserData(Saves.GAME_ID)} on the
 * desktop, {@code ApplicationStorage.forFilesFolder(context)} on Android) and tells a development build
 * (docs/decisions/0009-development-build.md).
 */
public final class Game
{
    /**
     * Folder of the game resources in the class path: its root, which holds the folders of docs/architecture.md
     * ({@code strings/}, {@code worlds/}, {@code stories/}, ...). The editor registers it as the root of the data keys.
     */
    public static final String RESOURCES = "";
    /** The view of the game until the options choose one. */
    public static final ViewMode VIEW = Options.DEFAULT_VIEW;
    /** Number of players of the story. */
    public static final int PLAYERS = 1;
    /** Number of players on one device, created at the start; a mode plays with the first of them. */
    public static final int LOCAL_PLAYERS = PlayerBindings.PLAYERS;
    /** Maximum number of drawing commands in a frame. */
    public static final int COMMAND_CAPACITY = 4096;

    /**
     * Open the data folder of the player (requirement G7), once at the start: the launcher gives it to the game in its
     * {@link GameSetup}, and to what else creates resources ({@link #createPlayerResources(DataFolder)}).
     * 
     * @param folder The folder, {@code null} or missing for none.
     * @param log The log of the game, told of a folder used.
     * @return The data folder, {@code null} for none.
     */
    public static DataFolder openDataFolder(File folder, Log log)
    {
        final DataFolder data = DataFolder.of(folder);
        if (data != null)
        {
            log.log(LogLevel.WARNING, "Data folder " + data.getFolder());
        }
        return data;
    }

    /**
     * Create the display request: the whole display without changing its video mode, the frame fitted with black
     * borders ({@link ViewSize#SCALING}), the output filters of the view ({@link Filters#request}, none until the
     * options choose one).
     * 
     * @return The display request.
     */
    public static DisplayRequest display()
    {
        return DisplayRequest.of(ScreenMode.FULL_WINDOW)
                             .withScalingPolicy(ViewSize.SCALING)
                             .withFilters(Filters.request(Filters.DEFAULT));
    }

    /**
     * Create the display request of the saved options: the filter and the scaling by whole multiples they choose. The
     * vertical synchronization is the one of the platform: a launcher whose platform turns it on and off adds the one
     * of the options ({@link #getVerticalSync(Options)}).
     * 
     * @param options The options.
     * @return The display request, as {@link #display()} with the filter and the scaling policy of the options.
     */
    public static DisplayRequest display(Options options)
    {
        return display(display(), options);
    }

    /**
     * Create the display request of the options over a request already given: its screen mode, its display mode and
     * its window are kept, the filter and the scaling policy are those of the options. The launcher menu applies it
     * after a change, whatever the launcher asked at the start (the whole display, or the window of the original
     * display).
     * 
     * @param current The request given.
     * @param options The options.
     * @return The request.
     */
    public static DisplayRequest display(DisplayRequest current, Options options)
    {
        OutputFilter chosen = Filters.DEFAULT;
        for (final OutputFilter filter : Filters.offered(any -> true))
        {
            if (filter.id().equals(options.filter()))
            {
                chosen = filter;
            }
        }
        return current.withScalingPolicy(options.wholeScaling() ? ScalingPolicy.INTEGER : ViewSize.SCALING)
                      .withFilters(Filters.request(chosen));
    }

    /**
     * Get the vertical synchronization the player chose (requirement V12), for the request of a platform that turns it
     * on and off ({@link #isVerticalSyncOffered(Platform)}).
     * 
     * @param options The options.
     * @return {@link VerticalSync#ON} or {@link VerticalSync#OFF}.
     */
    public static VerticalSync getVerticalSync(Options options)
    {
        return options.verticalSync() ? VerticalSync.ON : VerticalSync.OFF;
    }

    /**
     * Tell if the player chooses the vertical synchronization: where the platform can turn it on and off.
     * 
     * @param platform The platform.
     * @return {@code true} if it accepts both, {@code false} when it fixes the synchronization.
     */
    static boolean isVerticalSyncOffered(Platform platform)
    {
        return platform.isVerticalSyncSupported(VerticalSync.ON) && platform.isVerticalSyncSupported(VerticalSync.OFF);
    }

    /**
     * Create the display request of the options on a running platform: the last request given to it with the filter
     * and the scaling policy of the options ({@link #display(DisplayRequest, Options)}), and their vertical
     * synchronization where the player chooses it, else the one of the platform.
     * 
     * @param platform The platform.
     * @param options The options.
     * @return The request.
     */
    public static DisplayRequest display(Platform platform, Options options)
    {
        final VerticalSync sync = isVerticalSyncOffered(platform) ? getVerticalSync(options) : VerticalSync.DEFAULT;
        return display(platform.getDisplayRequest(), options).withVerticalSync(sync);
    }

    /**
     * Read the saved options of the player, before the platform exists: the view, the filter and the scaling of the
     * start are in them.
     * 
     * @param storage The writable storage of the launcher.
     * @param log The log of the game, told of options refused.
     * @return The options, the defaults at a first start.
     */
    public static Options readOptions(ResourceProvider storage, Log log)
    {
        return new Saves(storage, log).loadOptions();
    }

    /**
     * Get the logical frame of the original display, whatever the screen: the base view of 320 x 240, the screen of
     * the loading pictures, in which the play draws its picture of 280 x 208 ({@link OriginalScreen}); start the game
     * with a {@link GameSetup} whose {@link GameSetup#original()} is {@code true}.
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
     * @return The size of the frame of {@link Options#playedView()}: the view of the original with the option
     *         "Original game", else the view chosen.
     * @throws IllegalArgumentException If a size is not positive.
     */
    public static ViewSize frame(int screenWidth, int screenHeight, Options options)
    {
        return options.playedView().size(screenWidth, screenHeight);
    }

    /**
     * Get the logical frame of the play for the view of the options on a running platform, the size the launcher
     * menu asks for when the player changes the view. The original display keeps {@link #frameOriginal()} instead.
     * 
     * @param platform The platform, whose surface is the screen or the window.
     * @param options The options.
     * @return The size of the frame of {@link Options#playedView()} for the surface of the platform, or for the shape
     *         of its logical frame while the surface is not known.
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
        return LoopConfig.DEFAULT.withUpdateRate(rate).withMaxFrameRate(maxFrameRate);
    }

    /**
     * Create the resources of the game, read from the class path under {@link #RESOURCES} on every platform, without
     * any file of the player.
     * 
     * @return The resources.
     */
    public static Resources createResources()
    {
        return new Resources(createPackaged());
    }

    /**
     * Create the resources of the game behind other files, without any file of the player.
     * 
     * @param first The files read first.
     * @return The resources.
     */
    public static Resources createResources(ResourceProvider first)
    {
        return new Resources(first, createPackaged());
    }

    /**
     * Create the resources of the game behind the data folder of the player if there is one.
     * 
     * @param data The data folder, {@code null} for none.
     * @return The resources.
     */
    public static Resources createPlayerResources(DataFolder data)
    {
        return data == null ? createResources() : new Resources(data, createPackaged());
    }

    /**
     * Create the resources of the game behind other files, such as those of a level made before its play.
     * 
     * @param data The data folder of the player, {@code null} for none.
     * @param first The files read first.
     * @return The resources.
     */
    public static Resources createPlayerResources(DataFolder data, ResourceProvider first)
    {
        return data == null ? createResources(first)
                            : new Resources(first, data.behind(first), createPackaged());
    }

    /**
     * Create the provider of the files of the package.
     * 
     * @return The provider.
     */
    private static ResourceProvider createPackaged()
    {
        return new ClassPathProvider(Game.class.getClassLoader(), RESOURCES);
    }

    /**
     * Read the options, choose the language of the texts, name the window, then wire the scenes ({@link Startup}).
     * 
     * @param frontEnd What the game is wired on.
     * @param setup What only the game knows of its start.
     * @return The end of the game, to run once its scenes are left and before its sound is closed.
     */
    private static Runnable wire(FrontEnd frontEnd, GameSetup setup)
    {
        final Saves saves = new Saves(setup.storage(), frontEnd.log());
        final Options options = saves.loadOptions();
        final StringTable strings = Strings.load(createPlayerResources(setup.dataFolder()),
                                                 options.getLanguage(Locale.getDefault().getLanguage()));
        final WindowAppearance window = frontEnd.platform().getCapability(WindowAppearance.class);
        if (window != null)
        {
            window.setTitle(strings.get(Strings.TITLE));
        }
        return Startup.create(frontEnd, setup, saves, strings);
    }

    /**
     * Create the factory of the game for a launcher of the engine, whose options hold the loop
     * ({@link #loop(int, int)}), the capacity of the frame ({@link #COMMAND_CAPACITY}) and the shaders of the effects
     * ({@link #createPlayerResources(DataFolder)}). The launcher starts the game, then ends it once its loop has
     * stopped: the scenes left, the saves written ({@code GameContext.onClose}), then the audio backend and the devices
     * closed, which are the launcher's.
     * 
     * @param setup What only the game knows of its start.
     * @return The factory, which gives the first scene to the scene manager itself and returns {@code null}.
     */
    public static GameFactory createFactory(GameSetup setup)
    {
        return context ->
        {
            context.onClose(wire(FrontEnd.of(context), setup));
            return null;
        };
    }

    /**
     * Create the game on the game thread of the calling platform, for a launcher which opens its devices and its sound
     * itself.
     * 
     * @param platform The platform owning the window.
     * @param renderer The renderer to attach and to present frames with.
     * @param launch What the launcher gives: devices, audio, storage, build, touch controls, clock and log.
     * @return The game, to start then to close.
     */
    public static GameRun create(Platform platform, RenderBackend renderer, Launch launch)
    {
        final FrontEnd frontEnd = FrontEnd.of(platform, renderer, launch);
        return new GameRun(frontEnd.wiring(), wire(frontEnd, launch.setup()), frontEnd::close);
    }

    /**
     * Create the game and start it ({@link #create}), on a platform whose start returns at once: Android, or the
     * headless platform of a test.
     * 
     * @param platform The platform owning the window.
     * @param renderer The renderer to attach and to present frames with.
     * @param launch What the launcher gives.
     * @return The game, started, to close once its loop has stopped.
     */
    public static GameRun start(Platform platform, RenderBackend renderer, Launch launch)
    {
        final GameRun run = create(platform, renderer, launch);
        run.start();
        return run;
    }

    /**
     * Private constructor.
     */
    private Game()
    {
        throw new UnsupportedOperationException();
    }
}
