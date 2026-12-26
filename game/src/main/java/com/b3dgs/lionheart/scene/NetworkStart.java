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

import java.util.function.Supplier;

import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionheart.menu.LauncherModel;
import com.b3dgs.lionheart.menu.LauncherStories;
import com.b3dgs.lionheart.network.GameKind;
import com.b3dgs.lionheart.network.GuestSession;
import com.b3dgs.lionheart.network.HostSession;
import com.b3dgs.lionheart.network.Lobby;
import com.b3dgs.lionheart.network.NetworkAccess;
import com.b3dgs.lionheart.network.NetworkStories;
import com.b3dgs.lionheart.network.NetworkVersion;
import com.b3dgs.lionheart.save.Options;

/**
 * The start of a network game from the launcher menu, whose panels opened the session (docs/remake/network.md).
 */
final class NetworkStart
{
    /** The scenes of the menu. */
    private final MenuScenes menus;
    /** The sessions of the launcher menu. */
    private final Lobby lobby;
    /** The scenes of the network. */
    private final NetworkScenes scenes;
    /** {@code true} while the frame has the view of a network game. */
    private boolean applied;

    /**
     * Create the start. Nothing is opened before the player hosts or joins a game.
     * 
     * @param menus The scenes of the menu.
     * @param frame The frame to draw in.
     * @param player The player of this machine.
     * @param access The network.
     */
    NetworkStart(MenuScenes menus, CommandBuffer frame, Player player, NetworkAccess access)
    {
        super();

        this.menus = menus;
        lobby = new Lobby(access, () -> NetworkVersion.compute(menus.getServices().resources()));
        lobby.setDebug(menus.getServices().developer().hasDebug());
        scenes = new NetworkScenes(menus, frame, player, lobby::setEnd);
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
     * Give the frame the view of the options again after a network game.
     */
    void restoreView()
    {
        if (applied)
        {
            applied = false;
            menus.applyView();
        }
    }

    /**
     * Create the scene of the game that a panel started.
     * 
     * @param model What the panels chose.
     * @param launcher Creates the launcher menu, shown again when the other player has gone meanwhile.
     * @return The scene.
     */
    Scene create(LauncherModel model, Supplier<? extends Scene> launcher)
    {
        applied = true;
        menus.applyView(NetworkGame.VIEW);
        final HostSession host = lobby.takeHost();
        final GuestSession guest = lobby.takeGuest();
        final Scene created;
        if (host != null)
        {
            created = scenes.host(host, getGame(model), !model.getNetwork().isSaved());
        }
        else
        {
            created = guest == null ? launcher.get() : scenes.join(guest);
        }
        return created;
    }

    /**
     * Get what the host plays: the story and the difficulty chosen, those of the duel in the versus.
     * 
     * @param model What the panels chose.
     * @return The game.
     */
    private static NetworkGame getGame(LauncherModel model)
    {
        final NetworkGame game;
        if (model.getNetwork().getKind() == GameKind.VERSUS)
        {
            game = new NetworkGame(GameKind.VERSUS,
                                   NetworkStories.VERSUS,
                                   LauncherStories.getDifficultyFile(Options.DEFAULT_DIFFICULTY));
        }
        else
        {
            game = new NetworkGame(GameKind.COOP, model.getStoryFile(), model.getDifficultyFile());
        }
        return game;
    }
}
