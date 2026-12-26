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
package com.b3dgs.lionheart.menu;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Consumer;

import com.b3dgs.lionheart.network.GameKind;
import com.b3dgs.lionheart.network.Lobby;
import com.b3dgs.lionheart.network.TestNetwork;

/**
 * The panels of the network games with their longest content, for the tests of what they draw.
 */
final class ShownNetwork
{
    /** Steps for a search or a connection. */
    private static final int STEPS = 50;

    /**
     * Create the panels.
     * 
     * @return The panels, by the name of their picture.
     */
    static Map<String, BiFunction<LauncherModel, LauncherNavigator, LauncherPanel>> createPanels()
    {
        final Map<String, BiFunction<LauncherModel, LauncherNavigator, LauncherPanel>> panels = new LinkedHashMap<>();
        panels.put("network", show(LauncherNetwork::leave, LauncherNetworkPanels::choice));
        panels.put("network-host", show(LauncherNetwork::host, LauncherNetworkPanels::host));
        panels.put("network-join", show(LauncherNetwork::search, LauncherNetworkPanels::join));
        panels.put("network-address", show(LauncherNetwork::prepareAddress, LauncherNetworkPanels::address));
        panels.put("network-wait", show(network -> network.join(TestNetwork.OWN), LauncherNetworkPanels::wait));
        return panels;
    }

    /**
     * Create a panel on a network where another machine hosts a game.
     * 
     * @param opener What opens the panel.
     * @param panel The panel.
     * @return The panel in its state.
     */
    private static BiFunction<LauncherModel, LauncherNavigator, LauncherPanel>
            show(Consumer<LauncherNetwork> opener, BiFunction<LauncherModel, LauncherNavigator, LauncherPanel> panel)
    {
        return (model, navigator) ->
        {
            final TestNetwork wire = new TestNetwork();
            final Lobby other = new Lobby(wire.access(), () -> 1);
            other.host(GameKind.COOP);
            final LauncherNetwork network = model.getNetwork();
            network.setLobby(new Lobby(wire.access(), () -> 1));
            opener.accept(network);
            for (int i = 0; i < STEPS; i++)
            {
                wire.step();
                other.update();
                network.update(false);
            }
            return panel.apply(model, navigator);
        };
    }

    /**
     * Private constructor.
     */
    private ShownNetwork()
    {
        throw new UnsupportedOperationException();
    }
}
