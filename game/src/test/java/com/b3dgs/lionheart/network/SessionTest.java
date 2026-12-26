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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.network.NetAddress;
import com.b3dgs.lionengine.network.NetworkConditions;
import com.b3dgs.lionengine.network.NetworkException;
import com.b3dgs.lionengine.network.UdpTransport;
import com.b3dgs.lionheart.input.Actions;

/**
 * Test the sessions of a host and of a guest over a network in the memory.
 */
final class SessionTest
{
    /** Address of the network in the memory. */
    private static final NetAddress HOST = NetAddress.parse("100::", UdpTransport.DEFAULT_PORT);
    /** Version played. */
    private static final int VERSION = 1234;

    /** The network. */
    private final TestNetwork network = new TestNetwork();
    /** The buttons of the guest as the host reads them. */
    private final ActionFrame read = new ActionFrame(Actions.LIST);
    /** The host. */
    private HostSession host;
    /** The guest. */
    private GuestSession guest;
    /** What the host shows. */
    private Shown written;

    /**
     * Create the test.
     */
    SessionTest()
    {
        super();
    }

    /**
     * Close the sessions.
     */
    @AfterEach
    void close()
    {
        if (guest != null)
        {
            guest.close();
        }
        if (host != null)
        {
            host.close();
        }
        assertEquals(0, network.getOpened(), "every transport is closed");
    }

    /**
     * Make a stage order.
     * 
     * @param epoch The number of the stage.
     * @return The order.
     */
    static StageOrder order(int epoch)
    {
        return new StageOrder(epoch, GameKind.COOP, 1, 2, 3, -1, true, 1);
    }

    /**
     * Step both machines.
     * 
     * @param steps The steps.
     * @param buttons The buttons of the guest.
     */
    private void step(int steps, ActionFrame buttons)
    {
        for (int i = 0; i < steps; i++)
        {
            network.step();
            host.update(() -> host.readGuest(read));
            if (guest != null)
            {
                guest.update(buttons);
            }
        }
    }

    /**
     * Join and open the first stage.
     */
    private void join()
    {
        host = new HostSession(network.access(), GameKind.COOP, VERSION);
        guest = new GuestSession(network.access(), HOST, VERSION);
        for (int i = 0; i < 500 && !host.isGuestHere(); i++)
        {
            step(1, null);
        }
        assertTrue(host.isGuestHere());
        open(0);
    }

    /**
     * Open a stage on both machines.
     * 
     * @param epoch The number of the stage.
     */
    private void open(int epoch)
    {
        assertEquals(epoch, host.getNextEpoch());
        final ShownWorld world = host.open(order(epoch));
        written = world.add(world.create(ShownPlay.OBJECT), ShownPlay.PLAY);
        written.set(ShownPlay.WINNER, epoch);
        for (int i = 0; i < 500 && !guest.hasOrder(); i++)
        {
            step(1, null);
        }
        assertFalse(host.isGuestReady(), "not loaded yet");
        final StageOrder told = guest.takeOrder();
        assertEquals(order(epoch), told);
        assertNull(guest.takeOrder(), "told once");
        final ShownWorld shown = guest.open(told);
        for (int i = 0; i < 500 && !(guest.isShown() && host.isGuestReady()); i++)
        {
            step(1, null);
        }
        assertEquals(epoch, shown.getFirst(ShownPlay.PLAY).get(ShownPlay.WINNER));
    }

    /**
     * Test a join, two stages, the states and the buttons.
     */
    @Test
    void testPlay()
    {
        join();
        open(1);
        final ActionFrame buttons = new ActionFrame(Actions.LIST);
        buttons.setDigital(Actions.RIGHT, true, true, false);
        buttons.setDigital(Actions.PAUSE, true, true, false);
        step(1, buttons);
        buttons.setDigital(Actions.RIGHT, true, false, false);
        step(30, buttons);
        assertTrue(read.isDown(Actions.RIGHT));
        assertFalse(read.isDown(Actions.PAUSE), "only the buttons of the play");
        written.set(ShownPlay.STATE, ShownPlay.PAUSED);
        step(30, null);
        assertFalse(read.isDown(Actions.RIGHT));
        assertEquals(0, host.getWait());
        assertEquals(0, guest.getWait());
        assertTrue(host.getSentBytes() > 0.0);
        assertTrue(guest.getSentBytes() > 0.0);
    }

    /**
     * Test that a press is read once whatever the network loses.
     */
    @Test
    void testBadNetwork()
    {
        network.setConditions(NetworkConditions.PERFECT.withLatency(0.06, 0.03)
                                                       .withLoss(0.15)
                                                       .withDuplication(0.05)
                                                       .withReordering(0.05)
                                                       .withSeed(7L));
        join();
        guest.setOptions(false, true);
        int pressed = 0;
        for (int i = 0; i < 1000; i++)
        {
            final ActionFrame buttons = new ActionFrame(Actions.LIST);
            buttons.setDigital(Actions.JUMP, i % 50 < 10, i % 50 == 0, i % 50 == 10);
            step(1, buttons);
            pressed += read.wasPressed(Actions.JUMP) ? 1 : 0;
        }
        assertEquals(20, pressed, 1.0);
        assertEquals(new GuestBeat(0, false, true), host.getBeat());
        assertNull(guest.getEnd());
        assertTrue(guest.getRoundTrip() > 0.1);
    }

    /**
     * Test the ends the host tells.
     */
    @Test
    void testTold()
    {
        for (final SessionEnd end : List.of(SessionEnd.FINISHED,
                                            SessionEnd.FINISHED_AMULET,
                                            SessionEnd.GAME_OVER,
                                            SessionEnd.LEFT))
        {
            join();
            host.end(end);
            network.step();
            guest.update(null);
            assertEquals(end, guest.getEnd());
            guest.close();
            guest = null;
            host = null;
        }
    }

    /**
     * Test a guest that leaves, then one that is not heard any more.
     */
    @Test
    void testDeparture()
    {
        join();
        assertFalse(host.isGuestLeft());
        guest.close();
        guest = null;
        step(2, null);
        assertTrue(host.isGuestLeft());
        assertFalse(host.isGuestHere());
        host.close();
        join();
        final GuestSession silent = guest;
        guest = null;
        step(40, null);
        assertEquals(0, host.getWait(), "too short to tell");
        step(30, null);
        assertEquals(9, host.getWait());
        assertTrue(host.isGuestHere());
        step(420, null);
        assertEquals(1, host.getWait());
        step(60, null);
        assertEquals(0, host.getWait());
        assertTrue(host.isGuestLeft());
        read.setDigital(Actions.LEFT, true, true, false);
        step(1, null);
        assertFalse(read.isDown(Actions.LEFT), "no button without a guest");
        assertFalse(host.isGuestReady());
        silent.close();
    }

    /**
     * Test a host that is not heard any more.
     */
    @Test
    void testLost()
    {
        join();
        for (int i = 0; i < 100; i++)
        {
            network.step();
            guest.update(null);
        }
        assertEquals(8, guest.getWait(), 1.0);
        assertNull(guest.getEnd());
        for (int i = 0; i < 500; i++)
        {
            network.step();
            guest.update(null);
        }
        assertEquals(SessionEnd.LOST, guest.getEnd());
        assertEquals(0, guest.getWait());
    }

    /**
     * Test the joins that are refused.
     */
    @Test
    void testRefused()
    {
        host = new HostSession(network.access(), GameKind.VERSUS, VERSION);
        assertEquals(SessionEnd.VERSION, tryJoin(VERSION + 1));
        join(VERSION);
        final GuestSession first = guest;
        assertEquals(SessionEnd.FULL, tryJoin(VERSION));
        first.close();
        guest = null;
        step(2, null);
        host.open(order(0));
        assertEquals(SessionEnd.FULL, tryJoin(VERSION), "the game has begun");
        host.close();
        assertEquals(SessionEnd.NO_ANSWER, tryJoin(VERSION));
        network.refuse();
        final NetworkAccess access = network.access();
        assertThrows(NetworkException.class, () -> new HostSession(access, GameKind.COOP, VERSION));
    }

    /**
     * Join a host.
     * 
     * @param version The version of the guest.
     */
    private void join(int version)
    {
        guest = new GuestSession(network.access(), HOST, version);
        for (int i = 0; i < 100 && !guest.isJoined(); i++)
        {
            step(1, null);
        }
        assertTrue(guest.isJoined());
    }

    /**
     * Try to join.
     * 
     * @param version The version of the guest.
     * @return The end.
     */
    private SessionEnd tryJoin(int version)
    {
        final GuestSession tried = new GuestSession(network.access(), HOST, version);
        for (int i = 0; i < 600 && tried.getEnd() == null; i++)
        {
            network.step();
            if (network.getOpened() > 1)
            {
                host.update(null);
            }
            tried.update(null);
        }
        assertFalse(tried.isJoined());
        tried.close();
        assertNotNull(tried.getEnd());
        return tried.getEnd();
    }

    /**
     * Test a guest who answers and never loads the next stage: he cannot hold the host without end.
     */
    @Test
    void testNeverLoaded()
    {
        join();
        host.open(order(1));
        step(HostSession.LOADING - 10, null);
        assertTrue(host.isGuestHere());
        assertEquals(0, host.getWait(), "he answers");
        step(20, null);
        assertFalse(host.isGuestHere());
        assertTrue(host.isGuestLeft());
        assertEquals(SessionEnd.LEFT, guest.getEnd());
    }
}
