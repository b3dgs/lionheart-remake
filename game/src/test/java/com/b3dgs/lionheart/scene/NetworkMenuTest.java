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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.menu.LauncherScene;
import com.b3dgs.lionheart.network.SessionEnd;
import com.b3dgs.lionheart.network.TestNetwork;

/**
 * Test the way of two machines from their launcher menu to the same play and back, with the buttons only.
 */
final class NetworkMenuTest
{
    /** The most steps awaited. */
    private static final int MOST = 3000;

    /** The network. */
    private final TestNetwork network = new TestNetwork();
    /** The machine of the host. */
    private final NetworkMachine host = new NetworkMachine(network.access(), true);
    /** The machine of the guest. */
    private final NetworkMachine guest = new NetworkMachine(network.access(), true);

    /**
     * Create the test.
     */
    NetworkMenuTest()
    {
        super();
    }

    /**
     * Close the machines: no transport is left open.
     */
    @AfterEach
    void close()
    {
        host.close();
        guest.close();
        assertEquals(0, network.getOpened());
    }

    /**
     * Run steps of both machines until something is met.
     * 
     * @param met What is awaited.
     */
    private void await(BooleanSupplier met)
    {
        int steps = 0;
        while (!met.getAsBoolean())
        {
            step(1);
            steps++;
            assertTrue(steps < MOST, "never met");
        }
    }

    /**
     * Run steps of both machines.
     * 
     * @param steps The steps.
     */
    private void step(int steps)
    {
        for (int i = 0; i < steps; i++)
        {
            network.step();
            host.update();
            guest.update();
        }
    }

    /**
     * Press buttons of a machine, one after the other.
     * 
     * @param machine The machine.
     * @param actions The buttons.
     */
    private void tap(NetworkMachine machine, Action... actions)
    {
        for (final Action action : actions)
        {
            machine.hold(action, true);
            step(2);
            machine.hold(action, false);
            step(2);
        }
    }

    /**
     * Open the panel of the network mode of a machine from its first panel.
     * 
     * @param machine The machine.
     */
    private void openNetwork(NetworkMachine machine)
    {
        step(60);
        final LauncherScene scene = (LauncherScene) machine.getScene();
        while (!scene.getModel().getMode().isNetwork())
        {
            tap(machine, Actions.RIGHT);
        }
        tap(machine, Actions.DOWN, Actions.JUMP);
    }

    /**
     * Test a duel hosted by one and joined by the other, whose host quits in the play.
     */
    @Test
    void testDuel()
    {
        openNetwork(host);
        openNetwork(guest);
        assertEquals(0, network.getSent());
        tap(host, Actions.JUMP);
        tap(host, Actions.RIGHT);
        tap(guest, Actions.DOWN, Actions.JUMP);
        step(50);
        tap(guest, Actions.UP, Actions.JUMP);
        await(() -> host.getLobby().getHost().isGuestHere());
        tap(host, Actions.UP, Actions.DOWN, Actions.DOWN, Actions.JUMP);
        await(() -> host.getScene() instanceof PlayScene);
        await(() -> guest.getScene() instanceof GuestScene);
        await(() -> guest.getPlay() != null && host.getPlay() != null);
        assertEquals(NetworkGame.VIEW, host.getSize());
        assertEquals(NetworkGame.VIEW, guest.getSize());
        assertEquals(1, guest.getPlay().getViews().getViewCount());
        step(100);
        tap(host, Actions.BACK, Actions.ATTACK);
        await(host::isHome);
        await(guest::isHome);
        assertEquals(SessionEnd.LEFT, guest.getLobby().getEnd());
        assertEquals(0, network.getOpened());
        assertEquals(NetworkMachine.CHOSEN, guest.getSize());
        assertEquals(NetworkMachine.CHOSEN, host.getSize());
        step(60);
        assertEquals("The other player left the game",
                     ((LauncherScene) guest.getScene()).getPage().getCursorRow().getHint());
        assertInstanceOf(LauncherScene.class, host.getScene());
    }

    /**
     * Test the guest who leaves while the menu of the host fades to the play: the host plays alone.
     */
    @Test
    void testGoneAtStart()
    {
        openNetwork(host);
        openNetwork(guest);
        tap(host, Actions.JUMP);
        tap(guest, Actions.DOWN, Actions.JUMP);
        step(50);
        tap(guest, Actions.UP, Actions.JUMP);
        await(() -> host.getLobby().getHost().isGuestHere());
        guest.getLobby().leave();
        final LauncherScene scene = (LauncherScene) host.getScene();
        scene.getModel().start();
        await(() -> host.getScene() instanceof PlayScene);
        await(((PlayScene) host.getScene())::isLoading);
        step(100);
        tap(host, Actions.JUMP);
        await(() -> host.getPlay() != null);
        step(300);
        assertEquals(0, network.getOpened());
        assertTrue(host.getPlay().getSteps() > 100);
    }
}
