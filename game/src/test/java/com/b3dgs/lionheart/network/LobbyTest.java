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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.network.NetAddress;
import com.b3dgs.lionengine.network.Transport;
import com.b3dgs.lionengine.network.UdpTransport;

/**
 * Test the lobby: nothing is open before the player asks, nothing after he leaves.
 */
final class LobbyTest
{
    /** Address of the network in the memory. */
    private static final String HOST = "100::";

    /** The network. */
    private final TestNetwork network = new TestNetwork();
    /** Computations of the version. */
    private final AtomicInteger computed = new AtomicInteger();

    /**
     * Create the test.
     */
    LobbyTest()
    {
        super();
    }

    /**
     * Create a lobby.
     * 
     * @param version The version.
     * @return The lobby.
     */
    private Lobby create(int version)
    {
        return new Lobby(network.access(), () ->
        {
            computed.incrementAndGet();
            return version;
        });
    }

    /**
     * Update both machines.
     * 
     * @param one A lobby.
     * @param two The other one.
     * @param steps The steps.
     */
    private void update(Lobby one, Lobby two, int steps)
    {
        for (int i = 0; i < steps; i++)
        {
            network.step();
            one.update();
            two.update();
        }
    }

    /**
     * Test that a lobby is silent until it is asked, and closed after.
     */
    @Test
    void testSilent()
    {
        final Lobby lobby = create(1);
        update(lobby, lobby, 100);
        assertEquals(0, network.getOpened());
        assertEquals(0, network.getSent());
        assertEquals(0, network.getAsked());
        assertEquals(0, computed.get());
        assertNull(lobby.getHost());
        assertNull(lobby.getGuest());
        assertNull(lobby.getSearch());
        assertEquals("192.168.1.20", lobby.getAddresses().get(0));
        lobby.host(GameKind.COOP);
        update(lobby, lobby, 1);
        assertNotNull(lobby.getHost());
        assertEquals(1, network.getOpened());
        lobby.search();
        assertNull(lobby.getHost(), "one at most");
        assertEquals(1, network.getOpened());
        lobby.join(HOST);
        assertNull(lobby.getSearch());
        assertEquals(1, network.getOpened());
        lobby.close();
        assertEquals(0, network.getOpened());
        final int sent = network.getSent();
        update(lobby, lobby, 100);
        assertEquals(sent, network.getSent());
        assertEquals(1, computed.get());
        assertEquals(3, network.getAsked());
    }

    /**
     * Test a search, what it tells of each game, then a join.
     */
    @Test
    void testSearch()
    {
        final Lobby host = create(1);
        final Lobby guest = create(1);
        host.host(GameKind.VERSUS);
        guest.search();
        update(host, guest, 1);
        host.setKind(GameKind.COOP);
        assertTrue(guest.getSearch().isSearching());
        update(host, guest, 60);
        assertFalse(guest.getSearch().isSearching());
        assertEquals(1, guest.getSearch().getGames().size());
        assertEquals(new FoundGame(HOST, GameKind.COOP, null),
                     guest.getSearch().getGames().get(0));
        final Lobby old = create(2);
        old.search();
        update(host, old, 40);
        assertEquals(SessionEnd.VERSION, old.getSearch().getGames().get(0).end());
        old.leave();
        guest.search();
        guest.join(HOST);
        update(host, guest, 60);
        assertTrue(host.getHost().isGuestHere());
        assertTrue(guest.getGuest().isJoined());
        final Lobby third = create(1);
        third.search();
        update(host, third, 40);
        assertEquals(SessionEnd.FULL, third.getSearch().getGames().get(0).end());
        third.leave();
        final HostSession hosted = host.takeHost();
        assertNull(host.getHost());
        hosted.close();
        update(host, guest, 5);
        assertEquals(SessionEnd.LEFT, guest.getEnd());
        assertNull(guest.getGuest());
        guest.setEnd(null);
        assertNull(guest.getEnd());
        assertNull(guest.takeGuest());
        assertEquals(0, network.getOpened());
    }

    /**
     * Test a machine whose network is refused.
     */
    @Test
    void testRefused()
    {
        network.refuse();
        final Lobby lobby = create(1);
        lobby.host(GameKind.COOP);
        update(lobby, lobby, 1);
        assertEquals(SessionEnd.UNAVAILABLE, lobby.getEnd());
        lobby.setEnd(null);
        lobby.search();
        assertEquals(SessionEnd.UNAVAILABLE, lobby.getEnd());
        lobby.setEnd(null);
        lobby.join(HOST);
        assertEquals(SessionEnd.UNAVAILABLE, lobby.getEnd());
        lobby.leave();
        assertNull(GameKind.of("another game"));
    }

    /**
     * Test the version, computed by a worker at the first use while the menu goes on.
     */
    @Test
    void testVersionComputed()
    {
        final Lobby lobby = create(1);
        assertFalse(lobby.isPreparing());
        lobby.host(GameKind.COOP);
        lobby.setKind(GameKind.VERSUS);
        lobby.update();
        assertEquals(0, computed.get(), "not in the step of the menu");
        assertTrue(lobby.isPreparing());
        assertNull(lobby.getHost());
        network.step();
        lobby.update();
        assertEquals(1, computed.get());
        assertFalse(lobby.isPreparing());
        assertNotNull(lobby.getHost());
        lobby.search();
        assertNotNull(lobby.getSearch(), "at once from then on");
        final Lobby other = create(1);
        other.host(GameKind.COOP);
        other.leave();
        update(lobby, other, 5);
        assertNull(other.getHost(), "left before");
        lobby.leave();
        assertEquals(0, network.getOpened());
    }

    /**
     * Test a version that cannot be computed, a broken file in the data folder of the player: the network cannot be used,
     * the menu goes on, and the version is computed again at the next use.
     */
    @Test
    void testVersionFailed()
    {
        final Lobby lobby = new Lobby(network.access(), () ->
        {
            if (computed.incrementAndGet() == 1)
            {
                throw new DefinitionException("Refused", "stories/story.json", "stages");
            }
            return 1;
        });
        lobby.host(GameKind.COOP);
        update(lobby, lobby, 1);
        assertEquals(SessionEnd.UNAVAILABLE, lobby.getEnd());
        assertFalse(lobby.isPreparing());
        assertNull(lobby.getHost());
        assertEquals(0, network.getOpened());

        lobby.host(GameKind.COOP);
        assertNull(lobby.getEnd());
        update(lobby, lobby, 1);
        assertEquals(2, computed.get(), "computed again");
        assertNull(lobby.getEnd());
        assertNotNull(lobby.getHost());
        lobby.close();
    }

    /**
     * Test the player who answers the system later: nothing is opened before his permission, what he asked for is
     * opened then, and a refusal is told.
     */
    @Test
    void testPermission()
    {
        final Lobby host = create(1);
        final Lobby lobby = create(1);
        host.host(GameKind.COOP);
        update(host, lobby, 1);
        network.setAnswer(NetworkPermission.Answer.AWAITED);
        lobby.search();
        update(host, lobby, 500);
        assertTrue(lobby.isPreparing());
        assertEquals(1, network.getOpened());
        network.setAnswer(NetworkPermission.Answer.GRANTED);
        update(host, lobby, 60);
        assertEquals(1, lobby.getSearch().getGames().size(), "found by the first search");

        network.setAnswer(NetworkPermission.Answer.AWAITED);
        lobby.join(HOST);
        update(host, lobby, 5);
        assertNull(lobby.getEnd());
        network.setAnswer(NetworkPermission.Answer.REFUSED);
        update(host, lobby, 1);
        assertEquals(SessionEnd.DENIED, lobby.getEnd());
        assertFalse(lobby.isPreparing());
        assertNull(lobby.getGuest());
        lobby.search();
        assertEquals(4, network.getAsked(), "asked again");
        host.leave();
    }

    /**
     * Test the transports of the machine: a game over the loopback of the system, on a port of its choice.
     */
    @Test
    void testUdp()
    {
        final NetworkAccess access = NetworkAccess.of(network.access().platform(), System::nanoTime, null, new Log());
        access.permission().ask();
        assertEquals(NetworkPermission.Answer.GRANTED, access.permission().getAnswer());
        for (final String address : access.addresses().get())
        {
            assertNotNull(NetAddress.parse(address, UdpTransport.DEFAULT_PORT));
        }
        for (final String address : access.broadcasts().get())
        {
            assertNotNull(NetAddress.parse(address, UdpTransport.DEFAULT_PORT));
        }
        final Transport server = UdpTransport.open(NetAddress.parse("127.0.0.1", UdpTransport.EPHEMERAL_PORT),
                                                   UdpTransport.DEFAULT_MAX_PAYLOAD);
        final NetworkAccess local = new NetworkAccess(port -> port == UdpTransport.DEFAULT_PORT ? server
                                                                                                : access.opener()
                                                                                                        .apply(port),
                                                      access.searcher(),
                                                      access.clock(),
                                                      access.platform(),
                                                      access.addresses(),
                                                      access.broadcasts(),
                                                      access.permission(),
                                                      access.log());
        try (HostSession host = new HostSession(local, GameKind.COOP, 1);
             GuestSession guest = new GuestSession(local,
                                                   NetAddress.parse("127.0.0.1", server.getLocalAddress().getPort()),
                                                   1))
        {
            final long limit = System.nanoTime() + 9_000_000_000L;
            while (!(host.isGuestHere() && guest.isJoined()) && System.nanoTime() < limit)
            {
                host.update(null);
                guest.update(null);
                Thread.onSpinWait();
            }
            assertTrue(host.isGuestHere());
            assertTrue(guest.isJoined());
        }
    }
}
