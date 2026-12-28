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

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.platform.LogicalSize;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionengine.runtime.SceneManager;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.menu.LauncherScene;
import com.b3dgs.lionheart.network.Lobby;
import com.b3dgs.lionheart.network.NetworkAccess;
import com.b3dgs.lionheart.network.NetworkVersion;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * One of the two machines of a network game: its scenes, its saves and its player, without a window.
 */
final class NetworkMachine implements AutoCloseable
{
    /** The size of the frame. */
    private static final ViewSize SIZE = new ViewSize(426, 240);
    /** The view of the options, with the real launcher menu. */
    static final ViewSize CHOSEN = new ViewSize(384, 240);

    /** The scenes. */
    private final SceneManager scenes = new SceneManager();
    /** The frame. */
    private final CommandBuffer frame = new CommandBuffer(SIZE.width(), SIZE.height(), Game.COMMAND_CAPACITY);
    /** The player. */
    private final List<Player> players = Actions.createPlayers(1);
    /** The files of the saves. */
    private final MemoryProvider files = new MemoryProvider();
    /** The saves. */
    private final Saves saves = new Saves(files, new Log((level, message, error) ->
    {
        // Silent
    }));
    /** The scenes of the menu. */
    private final MenuScenes menus;
    /** The sessions. */
    private final Lobby lobby;
    /** The scenes of the network. */
    private final NetworkScenes network;

    /**
     * Create the machine, its launcher menu shown.
     * 
     * @param access The network.
     * @param launcher {@code true} for the real launcher menu, {@code false} for an empty one.
     */
    NetworkMachine(NetworkAccess access, boolean launcher)
    {
        this(access, launcher, DeveloperMode.OFF);
    }

    /**
     * Create the machine, its launcher menu shown.
     * 
     * @param access The network.
     * @param launcher {@code true} for the real launcher menu, {@code false} for an empty one.
     * @param developer What is added for a developer.
     */
    NetworkMachine(NetworkAccess access, boolean launcher, DeveloperMode developer)
    {
        super();

        saves.loadOptions();
        final HeadlessPlatform platform = new HeadlessPlatform(SIZE.width(),
                                                               SIZE.height(),
                                                               Game.display(),
                                                               new Log().getSink());
        platform.setLogicalSize(new LogicalSize(SIZE.width(), SIZE.height()));
        final PlayServices services = new PlayServices(Game.createResources(),
                                                       new RecordingBackend(),
                                                       Strings.load(Game.createResources(), Strings.REFERENCE),
                                                       AudioSetup.createSilent(Game.createResources()),
                                                       null,
                                                       null,
                                                       developer,
                                                       saves,
                                                       null,
                                                       null,
                                                       null,
                                                       null);
        menus = new MenuScenes(services,
                               scenes::switchTo,
                               FrameSwitch.frame(platform, frame, SIZE),
                               players,
                               false,
                               filter -> true,
                               Scale.RATE);
        menus.setOverlay(scenes::push, scenes::pop);
        if (launcher)
        {
            final NetworkStart start = new NetworkStart(menus, frame, players.get(0), access);
            final LauncherFlow flow = new LauncherFlow(menus, scenes::switchTo, frame, players, false);
            flow.setFiles(new PackagedFiles(null));
            flow.setNetwork(start);
            lobby = start.getLobby();
            menus.setLauncher(flow::create);
            menus.setView(options -> CHOSEN, size ->
            {
                // No cinematic
            });
        }
        else
        {
            lobby = new Lobby(access, () -> NetworkVersion.compute(Game.createResources()));
            lobby.setDebug(developer.hasDebug());
            menus.setLauncher(Home::new);
        }
        network = new NetworkScenes(menus, frame, players.get(0), lobby::setEnd);
        scenes.switchTo(menus.start());
        update();
    }

    /**
     * Run a step.
     */
    void update()
    {
        scenes.update(0.02);
        frame.clear();
        scenes.render(1.0, 0.02);
        if (getScene() instanceof Home)
        {
            lobby.update();
        }
    }

    /**
     * Hold or release a button.
     * 
     * @param action The button.
     * @param down {@code true} to hold it.
     */
    void hold(Action action, boolean down)
    {
        players.get(0).getState().setHeld(action, down);
    }

    /**
     * Get the sessions of the launcher menu.
     * 
     * @return The sessions.
     */
    Lobby getLobby()
    {
        return lobby;
    }

    /**
     * Get the scenes of the network.
     * 
     * @return The scenes.
     */
    NetworkScenes getNetwork()
    {
        return network;
    }

    /**
     * Show a scene.
     * 
     * @param scene The scene.
     */
    void show(Scene scene)
    {
        scenes.switchTo(scene);
    }

    /**
     * Get the scene shown.
     * 
     * @return The scene.
     */
    Scene getScene()
    {
        return scenes.getActive();
    }

    /**
     * Tell if the launcher menu is shown.
     * 
     * @return {@code true} if so.
     */
    boolean isHome()
    {
        return getScene() instanceof Home || getScene() instanceof LauncherScene;
    }

    /**
     * Get the size of the play.
     * 
     * @return The size.
     */
    ViewSize getSize()
    {
        return menus.getSize();
    }

    /**
     * Get the play shown.
     * 
     * @return The play, {@code null} without one.
     */
    StagePlay getPlay()
    {
        StagePlay play = null;
        if (getScene() instanceof final PlayScene scene)
        {
            play = scene.isLoading() ? null : scene.getPlay();
        }
        else if (getScene() instanceof final GuestScene scene)
        {
            play = scene.isLoading() ? null : scene.getPlay();
        }
        return play;
    }

    /**
     * Get the saves.
     * 
     * @return The saves.
     */
    Saves getSaves()
    {
        return saves;
    }

    /**
     * Get the files written.
     * 
     * @return The files.
     */
    MemoryProvider getFiles()
    {
        return files;
    }

    @Override
    public void close()
    {
        lobby.close();
        final Scene scene = getScene();
        if (scene != null)
        {
            scene.exit();
        }
    }

    /**
     * Stands for the launcher menu.
     */
    private static final class Home implements Scene
    {
        /**
         * Create the scene.
         */
        Home()
        {
            super();
        }

        @Override
        public void enter()
        {
            // Nothing shown.
        }

        @Override
        public void update(double stepSeconds)
        {
            // Nothing to do.
        }

        @Override
        public void render(double alpha, double unscaledDeltaSeconds)
        {
            // Nothing shown.
        }

        @Override
        public void exit()
        {
            // Nothing held.
        }
    }
}
