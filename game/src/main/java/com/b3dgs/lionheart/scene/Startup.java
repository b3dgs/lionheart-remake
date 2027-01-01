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
import com.b3dgs.lionengine.composition.GameWiring;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionengine.runtime.SceneManager;
import com.b3dgs.lionheart.cinematic.effect.EffectFilter;
import com.b3dgs.lionheart.debug.DebugStatistics;
import com.b3dgs.lionheart.gallery.AudioJukebox;
import com.b3dgs.lionheart.gallery.GalleryScene;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.PlayerBindings;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The wiring of a start: the frame of the logical size, switched for the menu in high resolution ({@link FrameSwitch}),
 * the scenes on the wiring of the engine ({@link FrontEnd}), whose loop at {@link com.b3dgs.lionheart.core.Scale#RATE}
 * updates them and presents each frame, the players with the bindings of the options and their devices, the saves
 * written and the sound paused when the application goes to the background, the launcher menu
 * ({@link MenuScenes#start()}) that starts the mode chosen, or the gallery then the launcher menu in a development
 * build. The launcher menu changes the view, the filter and the scaling of the display
 * without a new start ({@link LauncherStart}); a filter is tried on the renderer before it is shown
 * ({@link DisplayFilters}). A development build started with the system property {@value #EXTRO} ({@code amulet} or
 * {@code plain}) shows that ending of the extro first, to check it without playing the story. The time a load of a
 * stage takes is not caught up ({@link FrameRender}). The key F12 takes a screenshot of the frame drawn
 * ({@code debug.Screenshots}); the system cursor shows over the menus only ({@link FrameRender}). The dynamic effects
 * of the cinematics are registered on the renderer, and shown if the options ask for them, never on the original
 * display ({@link CinematicEffects}). With the debug view the frames are counted ({@link DebugStatistics})
 * and a key accelerates the play ({@link FastForward}).
 */
final class Startup
{
    /** System property of a development build that starts on an ending of the extro. */
    static final String EXTRO = "lionheart.extro";
    /** Value of {@link #EXTRO} for the ending with the amulet. */
    private static final String AMULET = "amulet";

    /**
     * Wire the game, not started: the players with the bindings of the options, the devices of the launcher
     * ({@link com.b3dgs.lionheart.input.DeviceSet#assign}), the audio at every start, then the launcher menu, or the
     * gallery then the launcher menu in a development build, given to the scene manager. The introduction and the extro
     * are given to the {@link MenuScenes} here, before the first scene, and again when the frame of the play changes
     * with the view.
     * 
     * @param frontEnd What the game is wired on: the loop, the scenes and the frame, the devices and the sound.
     * @param setup What only the game knows of its start.
     * @param saves The options, read, and the saves of the player.
     * @param strings The texts of the player.
     * @return The end of the game, to run once, when its scenes are left and before its sound is closed.
     */
    static Runnable create(FrontEnd frontEnd, GameSetup setup, Saves saves, StringTable strings)
    {
        final RenderBackend renderer = frontEnd.renderer();
        EffectFilter.register(renderer);
        final GameWiring wiring = frontEnd.wiring();
        final Platform platform = frontEnd.platform();
        final ViewSize size = new ViewSize(platform.getLogicalWidth(), platform.getLogicalHeight());
        final CommandBuffer frame = wiring.getCommands();
        final SceneManager scenes = wiring.getScenes();
        final Log log = frontEnd.log();
        final List<Player> players = Actions.createPlayers(Game.LOCAL_PLAYERS);
        final FrameRender render = new FrameRender(frontEnd, setup.screenshots(), players.get(0).getState());
        wiring.setLoopHook(render);
        PlayerBindings.bind(players, saves.getOptions().getBindingsOf(players.size()));
        frontEnd.devices().assign(players);
        platform.addLifecycleListener(saves);
        final Resources resources = setup.edition().files().createResources();
        if (setup.developer().hasDebug())
        {
            render.setStatistics(DebugStatistics.create(resources, renderer.getTextureStore()));
            render.setFastForward(FastForward.create(wiring.getLoop(), players.get(0).getState()));
        }
        final AudioSetup audio = new AudioSetup(frontEnd.audio(),
                                                setup.edition().music().apply(resources, log),
                                                resources);
        wiring.attachAudio(audio.getAudio());
        audio.applyVolumes(saves.getOptions().musicVolume(), saves.getOptions().effectsVolume());
        final PlayServices services = PlayServices.of(setup,
                                                       resources,
                                                       renderer.getTextureStore(),
                                                       strings,
                                                       audio,
                                                       wiring::stop,
                                                       saves)
                                                   .withPointer(PlayPointer.of(platform))
                                                   .withSafeArea(TouchSafeArea.of(platform))
                                                   .withWorkers(PassageWorkers.of(platform, log));
        final MenuScenes.Frame view = FrameSwitch.frame(platform, frame, size);
        final MenuScenes menus = new MenuScenes(services,
                                                scenes::switchTo,
                                                view,
                                                players,
                                                setup.original(),
                                                renderer::isSupported,
                                                setup.refreshRate());
        menus.setBrowser(setup.edition().browser());
        menus.setOverlay(scenes::push, scenes::pop);
        final CinematicEffects effects = new CinematicEffects(renderer,
                                                              () -> !setup.original()
                                                                    && menus.getServices().dynamicEffects());
        LauncherStart.wire(menus,
                           DisplayFilters.start(platform, renderer, log, wiring.getInbox()),
                           frontEnd,
                           setup,
                           players,
                           effects);
        open(scenes,
             menus,
             setup.developer().isDevelopment(),
             () -> new GalleryScene(frame,
                                    size,
                                    players.get(0).getState(),
                                    resources,
                                    renderer.getTextureStore(),
                                    log,
                                    () -> scenes.switchTo(menus.start()),
                                    new AudioJukebox(audio, resources)));
        return () -> end(saves, menus, render);
    }

    /**
     * End the game: write the saves, since a window closed by the system tells no background before, then stop the
     * sound of the menus and close the frame render.
     * 
     * @param saves The options and the saves of the player.
     * @param menus The menu scenes.
     * @param render The frame render.
     */
    private static void end(Saves saves, MenuScenes menus, FrameRender render)
    {
        saves.write();
        menus.sound().stop();
        render.close();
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
     * Private constructor.
     */
    private Startup()
    {
        throw new UnsupportedOperationException();
    }
}
