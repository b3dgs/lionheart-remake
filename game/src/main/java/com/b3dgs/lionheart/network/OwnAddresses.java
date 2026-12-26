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

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

/**
 * Addresses of this machine on its local networks, which the host gives to the other player. Read from the system:
 * nothing is sent.
 */
final class OwnAddresses
{
    /**
     * Find the addresses.
     * 
     * @return The IPv4 addresses, those of a private network first, empty without any.
     */
    static List<String> find()
    {
        final List<String> own = new ArrayList<>();
        final List<String> others = new ArrayList<>();
        try
        {
            final Enumeration<NetworkInterface> cards = NetworkInterface.getNetworkInterfaces();
            while (cards != null && cards.hasMoreElements())
            {
                final NetworkInterface card = cards.nextElement();
                if (card.isUp() && !card.isLoopback())
                {
                    add(card, own, others);
                }
            }
        }
        catch (final SocketException exception)
        {
            // The system does not tell its interfaces: no address to show.
            return List.of();
        }
        own.addAll(others);
        return own;
    }

    /**
     * Add the addresses of an interface.
     * 
     * @param card The interface.
     * @param own The addresses of a private network.
     * @param others The other addresses.
     */
    private static void add(NetworkInterface card, List<String> own, List<String> others)
    {
        for (final InetAddress address : Collections.list(card.getInetAddresses()))
        {
            if (address instanceof Inet4Address)
            {
                (address.isSiteLocalAddress() ? own : others).add(address.getHostAddress());
            }
        }
    }

    /**
     * Private constructor.
     */
    private OwnAddresses()
    {
        throw new UnsupportedOperationException();
    }
}
