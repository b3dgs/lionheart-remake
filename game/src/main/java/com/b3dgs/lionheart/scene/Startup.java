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
import java.util.function.Consumer;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.input.InputDevice;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionengine.runtime.LoopConfig;
import com.b3dgs.lionengine.runtime.SceneManager;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.gallery.AudioJukebox;
import com.b3dgs.lionheart.gallery.GalleryScene;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The wiring of a start: the frame of the logical size, switched for the menu in high resolution ({@link FrameSwitch}),
 * the scenes, the loop at {@link Scale#RATE} that updates them and presents each frame, the players with the bindings
 * of the options and their devices, the saves written when the application goes to the background, the launcher menu
 * ({@link MenuScenes#start()}) that starts the mode chosen, or the gallery then the launcher menu in a development
 * build. The launcher menu changes the view, the filter and the scaling of the display without a new start: the scenes
 * are given the frame of each view of the platform ({@link Game#frame(Platform, boolean, Options)}) and what applies
 * a display request to it ({@link Game#display(Platform, Options)}). A development build started with the system
 * property {@value #EXTRO} ({@code amulet} or {@code plain}) shows that ending of the extro first, to check it without
 * playing the story. The time a load of a stage takes is not caught up ({@link LoadSteps}). The key F12 takes a
 * screenshot of the frame drawn ({@code debug.Screenshots}); the system cursor shows over the menus only
 * ({@link FrameRender}).
 */
final class Startup
{
    /** System property of a development build that starts on an ending of the extro. */
    static final String EXTRO = "lionheart.extro";
    /** Value of {@link #EXTRO} for the ending with the amulet. */
    private static final String AMULET = "amulet";

    /**
     * Wire the game and start the platform: the players with the bindings of the options, the devices of the launcher
     * to the first player, the audio at every start, then the launcher menu, or the gallery then the launcher menu in
     * a development build. The introduction and the extro are given to the {@link MenuScenes} here, before the first
     * scene, and again when the frame of the play changes with the view.
     * 
     * @param platform The platform owning the window.
     * @param renderer The renderer to attach and to present frames with.
     * @param launch What the launcher gives.
     * @param saves The options, read, and the saves of the player.
     * @param strings The texts of the player.
     */
    static void run(Platform platform, RenderBackend renderer, Launch launch, Saves saves, StringTable strings)
    {
        platform.attach(renderer);
        final ViewSize size = new ViewSize(platform.getLogicalWidth(), platform.getLogicalHeight());
        final CommandBuffer frame = new CommandBuffer(size.width(), size.height(), Game.COMMAND_CAPACITY);
        final SceneManager scenes = new SceneManager();
        final Log log = new Log(platform.getLogSink());
        final LoopConfig config = Game.loop(Scale.RATE, launch.maxFrameRate());
        final List<Player> players = Actions.createPlayers(Game.PLAYERS);
        final FrameRender render = FrameRender.create(platform,
                                                      renderer,
                                                      launch.screenshots(),
                                                      frame,
                                                      scenes,
                                                      log,
                                                      players.get(0).getState());
        final GameLoop loop = LoadSteps.createLoop(platform, config, launch.clock(), log, scenes, render, render::step);
        for (int i = 0; i < players.size(); i++)
        {
            players.get(i).getState().setBindings(saves.getOptions().getBindings(i));
        }
        for (final InputDevice device : launch.devices().apply(loop.getInbox()))
        {
            players.get(0).assign(device);
        }
        platform.addLifecycleListener(saves);
        final Resources resources = Game.createResources();
        final AudioSetup audio = AudioSetup.create(launch.audio().apply(loop.getInbox()), resources, log);
        audio.applyVolumes(saves.getOptions().musicVolume(), saves.getOptions().effectsVolume());
        final PlayServices services = PlayServices.of(launch,
                                                       resources,
                                                       renderer.getTextureStore(),
                                                       strings,
                                                       audio,
                                                       loop::stop,
                                                       saves)
                                                   .withPointer(PlayPointer.of(platform));
        final MenuScenes.Frame view = FrameSwitch.frame(platform, frame, size);
        final MenuScenes menus = new MenuScenes(services,
                                                scenes::switchTo,
                                                view,
                                                players,
                                                launch.original(),
                                                renderer::isSupported,
                                                launch.maxFrameRate());
        final Consumer<ViewSize> cinematics = playSize ->
        {
            menus.setIntro(CinematicScene.intro(menus::getServices,
                                                frame,
                                                playSize,
                                                players.get(0).getState(),
                                                scenes::switchTo));
            menus.setExtro(CinematicScene.extro(menus, frame, playSize, players.get(0).getState(), scenes::switchTo));
        };
        cinematics.accept(size);
        menus.setView(options -> Game.frame(platform, launch.original(), options), cinematics);
        final LauncherFlow launcher = new LauncherFlow(menus, scenes::switchTo, frame, players, launch.original());
        launcher.setDisplay(options -> platform.apply(Game.display(platform, options)));
        menus.setLauncher(launcher::create);
        if (launch.development() && System.getProperty(EXTRO) != null)
        {
            menus.end(AMULET.equals(System.getProperty(EXTRO)));
        }
        else if (launch.development())
        {
            scenes.switchTo(new GalleryScene(frame,
                                             size,
                                             players.get(0).getState(),
                                             resources,
                                             renderer.getTextureStore(),
                                             log,
                                             () -> scenes.switchTo(menus.start()),
                                             AudioJukebox.create(audio, resources)));
        }
        else
        {
            scenes.switchTo(menus.start());
        }
        platform.start(loop, loop.getInbox());
    }

    /**
     * Private constructor.
     */
    private Startup()
    {
        throw new UnsupportedOperationException();
    }
}
