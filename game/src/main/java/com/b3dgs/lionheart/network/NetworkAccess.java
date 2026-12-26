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
package com.b3dgs.lionheart.network;

import java.util.List;
import java.util.function.IntFunction;
import java.util.function.Supplier;

import com.b3dgs.lionengine.Clock;
import com.b3dgs.lionengine.network.Transport;
import com.b3dgs.lionengine.network.UdpTransport;
import com.b3dgs.lionengine.platform.Platform;

/**
 * Way to the network of the machine: nothing is opened by creating it, each transport is opened when asked. The tests
 * give a network in the memory and a clock of their own.
 * 
 * @param opener The transport of a port, {@link UdpTransport#EPHEMERAL_PORT} for any port.
 * @param searcher The transport of a search.
 * @param clock The clock.
 * @param platform The platform.
 * @param addresses The addresses of this machine on its local network.
 * @param broadcasts The addresses that reach every machine of each of these networks.
 * @param permission Asks the player for the local network where the system wants it, before the first use.
 */
public record NetworkAccess(IntFunction<Transport> opener, Supplier<Transport> searcher, Clock clock, Platform platform,
                            Supplier<List<String>> addresses, Supplier<List<String>> broadcasts, Runnable permission)
{
    /**
     * Get the way to the network over UDP.
     * 
     * @param platform The platform.
     * @param clock The clock.
     * @param permission Asks the player for the local network, <code>null</code> when the system does not want it.
     * @return The way to the network.
     */
    public static NetworkAccess of(Platform platform, Clock clock, Runnable permission)
    {
        final Runnable none = () ->
        {
            // Nothing to ask.
        };
        return new NetworkAccess(UdpTransport::open,
                                 UdpTransport::openBroadcast,
                                 clock,
                                 platform,
                                 OwnAddresses::find,
                                 OwnAddresses::findBroadcasts,
                                 permission == null ? none : permission);
    }
}
