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
package com.b3dgs.lionheart.desktop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.input.DeviceEvents;
import com.b3dgs.lionengine.input.GamepadAxis;
import com.b3dgs.lionengine.input.GamepadButton;
import com.b3dgs.lionengine.input.InputDevice;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.input.sdl.SdlGamepads;
import com.b3dgs.lionengine.input.sdl.VirtualGamepad;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.DeviceSet;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the gamepads of the desktop, opened as the launcher of the engine does and given to the players by
 * {@link DeviceSet}, on the SDL of the package with a gamepad without hardware ({@link VirtualGamepad}): read by the
 * first player with the bindings of a first start, plugged in and out while the game runs, and a start that goes on
 * without SDL.
 */
final class DesktopGamepadTest
{
    /** The longest wait for SDL, which reads its gamepads on its own thread, milliseconds. */
    private static final long TIMEOUT = 10_000L;
    /** The name of the gamepad. */
    private static final String NAME = "Lionheart virtual gamepad";

    /** The warnings of the log. */
    private final List<String> warnings = new ArrayList<>();
    /** The log. */
    private final Log log = new Log((level, message, error) ->
    {
        if (level == LogLevel.WARNING)
        {
            warnings.add(message.toString());
        }
    });
    /** The players. */
    private final List<Player> players = Actions.createPlayers(2);
    /** The first player. */
    private final Player player = players.get(0);
    /** The time of the clock, nanoseconds. */
    private long nanos;
    /** The loop, a step of the players per frame. */
    private final GameLoop loop = new GameLoop(Game.loop(Scale.RATE, LoopDriver.UNCAPPED),
                                               () -> nanos,
                                               log,
                                               step -> players.forEach(one -> one.getState().advance()),
                                               (alpha, delta) ->
                                               {
                                                   // Nothing to draw
                                               });
    /** The platform. */
    private final HeadlessPlatform platform = createPlatform();
    /** The keyboard. */
    private final DeviceEvents keyboard = new DeviceEvents(loop.getInbox());

    /**
     * Create the platform, its loop started.
     * 
     * @return The platform.
     */
    private HeadlessPlatform createPlatform()
    {
        final ViewSize size = Game.frameOriginal();
        final HeadlessPlatform created = new HeadlessPlatform(size.width(), size.height(), Game.display(), log.getSink());
        created.start(loop, loop.getInbox());
        return created;
    }

    /**
     * Open the devices as the launcher of the engine does, and give them to the players as the start of the game does.
     * 
     * @return The devices, SDL closed with them.
     */
    private DeviceSet open()
    {
        final SdlGamepads gamepads = SdlGamepads.openOrNone(platform, loop.getInbox(), log);
        final DeviceSet devices = DeviceSet.of(keyboard, gamepads, gamepads::close);
        devices.assign(players);
        return devices;
    }

    /**
     * Run a step of the game.
     */
    private void step()
    {
        nanos += TimeUnit.SECONDS.toNanos(1L) / Scale.RATE;
        platform.iterate();
    }

    /**
     * Run steps until a condition is met.
     * 
     * @param condition The condition.
     * @param message What is waited for.
     */
    private void await(BooleanSupplier condition, String message)
    {
        final long end = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(TIMEOUT);
        step();
        while (!condition.getAsBoolean() && System.nanoTime() < end)
        {
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(1L));
            step();
        }
        assertTrue(condition.getAsBoolean(), message);
    }

    /**
     * Test a gamepad plugged in while the game runs, played beside the keyboard, unplugged while a button is held, which
     * releases it, then plugged in again.
     */
    @Test
    void testPluggedInAndOut()
    {
        final InputState state = player.getState();
        final DeviceSet devices = open();
        try
        {
            assertEquals(List.of(), warnings);
            assertEquals(1 + SdlGamepads.DEFAULT_SLOTS, devices.devices().size());
            assertSame(keyboard, devices.devices().get(0));
            final InputDevice slot = devices.devices().get(1);
            step();
            assertFalse(slot.isConnected());
            assertFalse(player.isGamepadConnected());

            try (VirtualGamepad gamepad = new VirtualGamepad(NAME))
            {
                await(player::isGamepadConnected, "plugged in");
                gamepad.press(GamepadButton.X);
                await(() -> state.isDown(Actions.ATTACK), "X strikes");
                assertEquals(GamepadButton.X, state.getPressedCode());
                gamepad.axis(GamepadAxis.LEFT_X, -1.0);
                await(() -> state.isDown(Actions.LEFT), "the stick moves");
                assertFalse(state.isDown(Actions.RIGHT));
                keyboard.press(Key.SPACE);
                await(() -> state.isDown(Actions.JUMP), "the keyboard still plays");
                keyboard.release(Key.SPACE);
            }
            await(() -> !player.isGamepadConnected(), "unplugged");
            assertFalse(state.isDown(Actions.ATTACK), "released");
            assertFalse(state.isDown(Actions.LEFT));

            try (VirtualGamepad gamepad = new VirtualGamepad(NAME))
            {
                await(slot::isConnected, "plugged in again, in the same slot");
                gamepad.press(GamepadButton.START);
                await(() -> state.isDown(Actions.PAUSE), "start pauses");
            }
        }
        finally
        {
            devices.closer().run();
        }
    }

    /**
     * Test two gamepads: each plays its own player.
     */
    @Test
    void testTwoGamepads()
    {
        final DeviceSet devices = open();
        final Player second = players.get(1);
        try (VirtualGamepad one = new VirtualGamepad(NAME))
        {
            await(player::isGamepadConnected, "the first one");
            try (VirtualGamepad two = new VirtualGamepad(NAME + " 2"))
            {
                await(second::isGamepadConnected, "the second one");
                two.press(GamepadButton.A);
                await(() -> second.getState().isDown(Actions.JUMP), "the second player jumps");
                assertFalse(player.getState().isDown(Actions.JUMP));
                one.press(GamepadButton.X);
                await(() -> player.getState().isDown(Actions.ATTACK), "the first player strikes");
                assertFalse(second.getState().isDown(Actions.ATTACK));
            }
        }
        finally
        {
            devices.closer().run();
        }
    }

    /**
     * Test the start when SDL cannot give the gamepads, here since another adapter has it: the log is told, the
     * keyboard alone plays, and the devices are closed as with gamepads.
     */
    @Test
    void testWithoutSdl()
    {
        try (SdlGamepads other = new SdlGamepads(platform, loop.getInbox()))
        {
            assertEquals(SdlGamepads.DEFAULT_SLOTS, other.getGamepadCount());
            final DeviceSet devices = open();
            assertEquals(List.of(keyboard), devices.devices());
            assertEquals(1, warnings.size());

            keyboard.press(Key.SPACE);
            await(() -> player.getState().isDown(Actions.JUMP), "the keyboard plays");
            devices.closer().run();
        }
    }
}
