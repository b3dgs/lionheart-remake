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
import java.util.function.Supplier;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.audio.AudioBackend;
import com.b3dgs.lionengine.composition.BackgroundAudioPause;
import com.b3dgs.lionengine.input.InputDevice;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionengine.runtime.LoopConfig;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionengine.runtime.SceneManager;
import com.b3dgs.lionheart.cinematic.effect.EffectFilter;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.debug.DebugStatistics;
import com.b3dgs.lionheart.gallery.AudioJukebox;
import com.b3dgs.lionheart.gallery.GalleryScene;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.DeviceSet;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The wiring of a start: the frame of the logical size, switched for the menu in high resolution ({@link FrameSwitch}),
 * the scenes, the loop at {@link Scale#RATE} that updates them and presents each frame, the players with the bindings
 * of the options and their devices, the saves written and the sound paused when the application goes to the
 * background, the launcher menu ({@link MenuScenes#start()}) that starts the mode chosen, or the gallery then the
 * launcher menu in a development build. The launcher menu changes the view, the filter and the scaling of the display
 * without a new start ({@link LauncherStart}); a filter is tried on the renderer before it is shown
 * ({@link DisplayFilters}). A development build started with the system property {@value #EXTRO} ({@code amulet} or
 * {@code plain}) shows that ending of the extro first, to check it without playing the story. The time a load of a
 * stage takes is not caught up ({@link LoadSteps}). The key F12 takes a screenshot of the frame drawn
 * ({@code debug.Screenshots}); the system cursor shows over the menus only ({@link FrameRender}). The dynamic effects
 * of the cinematics are registered on the renderer, and shown if the options ask for them, never on the original
 * display ({@link CinematicEffects}). With the debug view the frames are counted ({@link DebugStatistics}).
 */
final class Startup
{
    /** System property of a development build that starts on an ending of the extro. */
    static final String EXTRO = "lionheart.extro";
    /** Value of {@link #EXTRO} for the ending with the amulet. */
    private static final String AMULET = "amulet";

    /**
     * Wire the game on the platform, not started: the players with the bindings of the options, the devices of the
     * launcher to the first player, the audio at every start, then the launcher menu, or the gallery then the launcher
     * menu in a development build. The introduction and the extro are given to the {@link MenuScenes} here, before the
     * first scene, and again when the frame of the play changes with the view.
     * 
     * @param platform The platform owning the window.
     * @param renderer The renderer to attach and to present frames with.
     * @param launch What the launcher gives.
     * @param saves The options, read, and the saves of the player.
     * @param strings The texts of the player.
     * @return The game, to start then to close.
     */
    static GameRun create(Platform platform, RenderBackend renderer, Launch launch, Saves saves, StringTable strings)
    {
        EffectFilter.register(renderer);
        platform.attach(renderer);
        final ViewSize size = new ViewSize(platform.getLogicalWidth(), platform.getLogicalHeight());
        final CommandBuffer frame = new CommandBuffer(size.width(), size.height(), Game.COMMAND_CAPACITY);
        final SceneManager scenes = new SceneManager();
        final Log log = launch.log();
        final LoopConfig config = Game.loop(Scale.RATE, launch.maxFrameRate());
        final List<Player> players = Actions.createPlayers(Game.PLAYERS);
        final FrameRender render = FrameRender.create(platform,
                                                      renderer,
                                                      launch.screenshots(),
                                                      frame,
                                                      scenes,
                                                      log,
                                                      players.get(0).getState());
        final GameLoop loop = LoadSteps.createLoop(config, launch.clock(), log, scenes, render, render::step);
        final DeviceSet devices = launch.devices().apply(loop.getInbox());
        bind(players, saves, devices.devices());
        platform.addLifecycleListener(saves);
        final Resources resources = Game.createPlayerResources(launch.dataFolder());
        if (launch.developer().hasDebug())
        {
            render.setStatistics(DebugStatistics.create(resources, renderer.getTextureStore()));
        }
        final AudioBackend backend = launch.audio().apply(loop.getInbox());
        final AudioSetup audio = AudioSetup.create(backend, resources, log);
        BackgroundAudioPause.attach(platform, audio.getAudio());
        audio.applyVolumes(saves.getOptions().musicVolume(), saves.getOptions().effectsVolume());
        final PlayServices services = PlayServices.of(launch,
                                                       resources,
                                                       renderer.getTextureStore(),
                                                       strings,
                                                       audio,
                                                       loop::stop,
                                                       saves)
                                                   .withPointer(PlayPointer.of(platform))
                                                   .withWorkers(PassageWorkers.of(platform, log));
        final MenuScenes.Frame view = FrameSwitch.frame(platform, frame, size);
        final MenuScenes menus = new MenuScenes(services,
                                                scenes::switchTo,
                                                view,
                                                players,
                                                launch.original(),
                                                renderer::isSupported,
                                                launch.refreshRate());
        menus.setOverlay(scenes::push, scenes::pop);
        final CinematicEffects effects = new CinematicEffects(renderer,
                                                              () -> !launch.original()
                                                                    && menus.getServices().cinematicEffects());
        LauncherStart.wire(menus,
                           DisplayFilters.start(platform, renderer, log, loop.getInbox()),
                           launch,
                           frame,
                           players,
                           scenes::switchTo,
                           effects);
        open(scenes,
             menus,
             launch.developer().isDevelopment(),
             () -> new GalleryScene(frame,
                                    size,
                                    players.get(0).getState(),
                                    resources,
                                    renderer.getTextureStore(),
                                    log,
                                    () -> scenes.switchTo(menus.start()),
                                    new AudioJukebox(audio, resources)));
        return GameRun.of(platform, loop, scenes, () ->
        {
            menus.stopSounds();
            render.close();
        }, () -> close(backend, devices));
    }

    /**
     * Close what the launcher gave: the audio backend, then the input devices, even if the first fails.
     * 
     * @param backend The audio backend.
     * @param devices The input devices.
     */
    private static void close(AudioBackend backend, DeviceSet devices)
    {
        try
        {
            backend.close();
        }
        finally
        {
            devices.closer().run();
        }
    }

    /**
     * Open the first scene: the launcher menu, or in a development build the gallery or the ending asked.
     * 
     * @param scenes The scenes.
     * @param menus The menus.
     * @param development {@code true} for a development build.
     * @param gallery Creates the gallery.
     */
    private static void open(SceneManager scenes, MenuScenes menus, boolean development, Supplier<Scene> gallery)
    {
        if (development && System.getProperty(EXTRO) != null)
        {
            menus.end(AMULET.equals(System.getProperty(EXTRO)));
        }
        else if (development)
        {
            scenes.switchTo(gallery.get());
        }
        else
        {
            scenes.switchTo(menus.start());
        }
    }

    /**
     * Give each player the bindings of the options, and the first player the devices of the launcher.
     *
     * @param players The players of the game.
     * @param saves The options, read.
     * @param devices The input devices of the launcher.
     */
    private static void bind(List<Player> players, Saves saves, List<InputDevice> devices)
    {
        for (int i = 0; i < players.size(); i++)
        {
            players.get(i).getState().setBindings(saves.getOptions().getBindings(i));
        }
        for (final InputDevice device : devices)
        {
            players.get(0).assign(device);
        }
    }

    /**
     * Private constructor.
     */
    private Startup()
    {
        throw new UnsupportedOperationException();
    }
}
