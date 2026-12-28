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

import com.b3dgs.lionengine.composition.GameWiring;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionheart.network.NetworkAccess;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The wiring of the launcher menu at a start: the menu scenes are given the launcher menu ({@link LauncherFlow}) as
 * their first scene, and what lets it change the display without a new start: the frame of the play of each view on
 * the platform ({@link Game#frame(Platform, com.b3dgs.lionheart.save.Options)}), the introduction and the
 * extro created again for the frame of a new view, and the display request of a new filter, scaling or
 * vertical synchronization ({@link DisplayFilters}).
 */
final class LauncherStart
{
    /**
     * Create the helper, never used.
     */
    private LauncherStart()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Give the menu scenes the introduction and the extro for the frame of the play, the frame of each view, and the
     * launcher menu.
     * 
     * @param menus The menu scenes.
     * @param display The display, whose platform owns the window.
     * @param frontEnd What the game is wired on, with the scenes and the frame they draw in.
     * @param setup What only the game knows of its start.
     * @param players The players, by index.
     * @param effects The dynamic effects of the cinematics.
     */
    static void wire(MenuScenes menus,
                     DisplayFilters display,
                     FrontEnd frontEnd,
                     GameSetup setup,
                     List<Player> players,
                     CinematicEffects effects)
    {
        final GameWiring wiring = frontEnd.wiring();
        final CommandBuffer frame = wiring.getCommands();
        final Consumer<Scene> switcher = wiring.getScenes()::switchTo;
        final InputState input = players.get(0).getState();
        final Consumer<ViewSize> cinematics = playSize ->
        {
            final ViewSize size = MenuScenes.getSceneSize(playSize);
            menus.setIntro(CinematicScene.intro(menus::getServices, frame, size, input, switcher, effects));
            menus.setExtro(CinematicScene.extro(menus, frame, size, input, switcher, effects));
        };
        cinematics.accept(menus.getSize());
        final ViewSize fixed = Game.frameOriginal();
        menus.setView(options -> setup.original() ? fixed : Game.frame(display.platform(), options), cinematics);
        final LauncherFlow launcher = new LauncherFlow(menus, switcher, frame, players, setup.original());
        launcher.setDisplay(display::apply, Game.isVerticalSyncOffered(display.platform()));
        launcher.setFiles(setup.edition().files());
        final Edition.Network network = setup.edition().network();
        if (!setup.original() && network != null)
        {
            final NetworkAccess access = network.open(display.platform(),
                                                      frontEnd.clock(),
                                                      setup.localNetwork(),
                                                      frontEnd.log());
            launcher.setNetwork(new NetworkStart(menus, frame, players.get(0), access));
        }
        menus.setLauncher(launcher::create);
    }
}
