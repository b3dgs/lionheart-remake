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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.input.Gamepads;
import com.b3dgs.lionengine.input.InputDevice;
import com.b3dgs.lionengine.input.Player;

/**
 * The input devices a launcher gives the game, and how they are released at its end.
 * 
 * @param devices The devices, connected or not: the keyboard and the mouse or the touch screen, then each slot of a
 *            gamepad, which waits for one to be plugged in.
 * @param closer Releases the devices, once the loop has stopped.
 */
public record DeviceSet(List<InputDevice> devices, Runnable closer)
{
    /**
     * Keep the devices.
     * 
     * @param devices The devices.
     * @param closer Releases the devices.
     */
    public DeviceSet
    {
        devices = List.copyOf(devices);
    }

    /**
     * Create a set of devices with nothing to release.
     * 
     * @param devices The devices, none for a game without input.
     * @return The set.
     */
    public static DeviceSet of(InputDevice... devices)
    {
        return new DeviceSet(List.of(devices), () ->
        {
            // Nothing to release
        });
    }

    /**
     * Create the set of a device and of every slot of the gamepads, released by the one who opened them.
     * 
     * @param device The device of the platform: the keyboard and the mouse, or the touch screen.
     * @param gamepads The slots of the gamepads.
     * @return The set, the device first.
     */
    public static DeviceSet of(InputDevice device, Gamepads gamepads)
    {
        return of(device, gamepads, () ->
        {
            // Nothing to release
        });
    }

    /**
     * Create the set of a device and of every slot of the gamepads.
     * 
     * @param device The device of the platform: the keyboard and the mouse, or the touch screen.
     * @param gamepads The slots of the gamepads.
     * @param closer Releases the devices.
     * @return The set, the device first.
     */
    public static DeviceSet of(InputDevice device, Gamepads gamepads, Runnable closer)
    {
        final List<InputDevice> devices = new ArrayList<>();
        devices.add(device);
        for (int slot = 0; slot < gamepads.getGamepadCount(); slot++)
        {
            devices.add(gamepads.getGamepad(slot));
        }
        return new DeviceSet(devices, closer);
    }

    /**
     * Give the devices to the players: the first device, the keyboard, to those who have keys on it, each gamepad to
     * the player of its slot, the gamepads that have no such player to the first one (docs/remake/versus.md, "Keys").
     * 
     * @param players The players on this machine, by index, at least one.
     */
    public void assign(List<Player> players)
    {
        if (!devices.isEmpty())
        {
            players.stream().limit(PlayerBindings.PLAYERS).forEach(player -> player.share(devices.get(0)));
        }
        for (int index = 1; index < devices.size(); index++)
        {
            final int slot = index - 1;
            players.get(slot < players.size() ? slot : 0).assign(devices.get(index));
        }
    }
}
