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
import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.function.Consumer;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;

/**
 * Addresses of this machine on its local networks, which the host gives to the other player. Read from the system:
 * nothing is sent.
 */
final class OwnAddresses
{
    /**
     * Find the addresses.
     * 
     * @param log The log.
     * @return The IPv4 addresses, those of a private network first, empty without any.
     */
    static List<String> find(Log log)
    {
        final List<String> own = new ArrayList<>();
        final List<String> others = new ArrayList<>();
        forEach(log, card -> add(card, own, others));
        own.addAll(others);
        return own;
    }

    /**
     * Find the addresses that reach every machine of a private network of this one: a search over the general broadcast
     * address goes out through one interface only.
     * 
     * @param log The log.
     * @return The IPv4 broadcast addresses, empty without any.
     */
    static List<String> findBroadcasts(Log log)
    {
        final List<String> found = new ArrayList<>();
        forEach(log, card ->
        {
            for (final InterfaceAddress address : card.getInterfaceAddresses())
            {
                if (address.getBroadcast() != null && address.getAddress().isSiteLocalAddress())
                {
                    found.add(address.getBroadcast().getHostAddress());
                }
            }
        });
        return found;
    }

    /**
     * Visit the interfaces that run, except the one of the machine to itself.
     * 
     * @param log The log.
     * @param visitor The visitor, not called when the system does not tell its interfaces.
     */
    private static void forEach(Log log, Consumer<NetworkInterface> visitor)
    {
        try
        {
            final Enumeration<NetworkInterface> cards = NetworkInterface.getNetworkInterfaces();
            while (cards != null && cards.hasMoreElements())
            {
                final NetworkInterface card = cards.nextElement();
                if (card.isUp() && !card.isLoopback())
                {
                    visitor.accept(card);
                }
            }
        }
        catch (final SocketException exception)
        {
            log.log(LogLevel.WARNING, "No address to show, and the general broadcast only", exception);
        }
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
