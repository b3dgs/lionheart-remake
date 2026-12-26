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
package com.b3dgs.lionheart.input;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.input.DeviceEvents;
import com.b3dgs.lionengine.input.Gamepads;
import com.b3dgs.lionengine.input.InputDevice;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.scene.Game;

/**
 * Tests of the devices given to the players ({@link DeviceSet}).
 */
final class DeviceSetTest
{
    /** The number of slots of the gamepads. */
    private static final int SLOTS = 4;

    /** The devices, the keyboard first, then the slots of the gamepads. */
    private final List<DeviceEvents> devices = createDevices();

    /**
     * Create the devices.
     * 
     * @return The devices.
     */
    private static List<DeviceEvents> createDevices()
    {
        final GameLoop loop = new GameLoop(Game.loop(Scale.RATE, LoopDriver.UNCAPPED), new Log(), step ->
        {
            // Nothing to update
        }, (alpha, delta) ->
        {
            // Nothing to draw
        });
        final List<DeviceEvents> created = new ArrayList<>();
        for (int index = 0; index <= SLOTS; index++)
        {
            created.add(new DeviceEvents(loop.getInbox(), index, index == 0));
        }
        return created;
    }

    /**
     * Assign the devices to new players.
     * 
     * @param count The number of players.
     * @return The players.
     */
    private List<Player> assign(int count)
    {
        final Gamepads gamepads = new Gamepads()
        {
            @Override
            public int getGamepadCount()
            {
                return SLOTS;
            }

            @Override
            public InputDevice getGamepad(int slot)
            {
                return devices.get(slot + 1);
            }
        };
        final List<Player> players = Actions.createPlayers(count);
        DeviceSet.of(devices.get(0), gamepads, () ->
        {
            // Nothing to release
        }).assign(players);
        return players;
    }

    /**
     * Test two players: the keyboard to both, the first gamepad to the first one, the second gamepad to the second one,
     * the gamepads left to the first one.
     */
    @Test
    void testTwoPlayers()
    {
        final List<Player> players = assign(2);
        for (final int index : new int[]
        {
            0, 1, 3, 4
        })
        {
            assertTrue(devices.get(index).isAttachedTo(players.get(0).getState()), "device " + index);
        }
        assertTrue(devices.get(0).isAttachedTo(players.get(1).getState()));
        assertTrue(devices.get(2).isAttachedTo(players.get(1).getState()));
        assertFalse(devices.get(2).isAttachedTo(players.get(0).getState()));
        assertFalse(devices.get(3).isAttachedTo(players.get(1).getState()));
    }

    /**
     * Test one player alone, who has every device.
     */
    @Test
    void testOnePlayer()
    {
        final Player player = assign(1).get(0);
        assertTrue(devices.stream().allMatch(device -> device.isAttachedTo(player.getState())));
    }
}
