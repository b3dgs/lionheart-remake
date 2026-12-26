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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.BindingsBuilder;
import com.b3dgs.lionengine.input.DeviceEvents;
import com.b3dgs.lionengine.input.GamepadButton;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.scene.Game;

/**
 * Tests of the keyboard that several players share: {@link DeviceSet#assign(List)} and
 * {@link PlayerBindings}.
 */
final class KeyboardPlayersTest
{
    /** The players. */
    private final List<Player> players = Actions.createPlayers(PlayerBindings.PLAYERS);
    /** The actions of a player. */
    private final ActionFrame frame = new ActionFrame(Actions.LIST);
    /** What the devices post, given by {@link #step()}. */
    private final Inbox inbox = new GameLoop(Game.loop(Scale.RATE, LoopDriver.UNCAPPED), new Log(), step ->
    {
        // Nothing to update
    }, (alpha, delta) ->
    {
        // Nothing to draw
    }).getInbox();
    /** The keyboard. */
    private final DeviceEvents keyboard = new DeviceEvents(inbox);
    /** The gamepad of the second player. */
    private final DeviceEvents gamepad = new DeviceEvents(inbox, 2, true);

    /**
     * Create the test.
     */
    KeyboardPlayersTest()
    {
        super();
    }

    /**
     * Give the devices to the players.
     */
    @BeforeEach
    void assign()
    {
        DeviceSet.of(keyboard, new DeviceEvents(inbox, 1, false), gamepad).assign(players);
    }

    /**
     * Run a step of the players.
     */
    private void step()
    {
        inbox.deliverAll();
        players.forEach(player -> player.getState().advance());
    }

    /**
     * Get the default bindings of the players.
     * 
     * @return The bindings of each player, by index.
     */
    private static List<Bindings> defaults()
    {
        final List<Bindings> bindings = new ArrayList<>();
        for (int player = 0; player < PlayerBindings.PLAYERS; player++)
        {
            bindings.add(Actions.createDefaultBindings(player));
        }
        return bindings;
    }

    /**
     * Read the actions of a player in a step.
     * 
     * @param player The index of the player.
     * @return The actions.
     */
    private ActionFrame read(int player)
    {
        players.get(player).getState().capture(frame);
        return frame;
    }

    /**
     * Test the default keys: those of the second player are bound to nothing else, neither the pause, the cheat mode
     * nor the debug view, and he has every action of the play.
     */
    @Test
    void testDefaultKeys()
    {
        final Bindings first = Actions.createDefaultBindings(0);
        final Bindings second = Actions.createDefaultBindings(1);
        final Set<Integer> keys = new HashSet<>();
        for (final Action action : Actions.LIST)
        {
            assertTrue(second.contains(action), action.name());
            final int[] own = PlayerBindings.getKeys(second, action);
            assertEquals(PlayerBindings.PLAYED.contains(action) ? 1 : 0, own.length, action.name());
            for (final int key : own)
            {
                assertTrue(first.getActions(key).isEmpty(), "a key of the first player: " + action.name());
                assertTrue(keys.add(Integer.valueOf(key)), "twice: " + action.name());
            }
        }
        assertSame(second, PlayerBindings.separate(List.of(first), second));
    }

    /**
     * Test the keyboard: each key plays its player only, with its edges.
     */
    @Test
    void testPlayers()
    {
        PlayerBindings.bind(players, defaults());
        keyboard.press(Key.LEFT);
        keyboard.press(Key.G);
        step();

        assertTrue(read(0).wasPressed(Actions.LEFT));
        assertFalse(read(0).isDown(Actions.ATTACK));
        assertTrue(read(1).wasPressed(Actions.ATTACK));
        assertTrue(read(1).isDown(Actions.ATTACK));
        assertFalse(read(1).isDown(Actions.LEFT));

        step();
        assertTrue(read(1).isDown(Actions.ATTACK));
        assertFalse(read(1).wasPressed(Actions.ATTACK));

        keyboard.release(Key.G);
        step();
        assertFalse(read(1).isDown(Actions.ATTACK));
        assertTrue(read(1).wasReleased(Actions.ATTACK));
        assertTrue(read(0).isDown(Actions.LEFT));
    }

    /**
     * Test a player with a device of his own and keys: an action held by both has one press and one release.
     */
    @Test
    void testOwnDevice()
    {
        PlayerBindings.bind(players, defaults());
        gamepad.press(GamepadButton.A);
        step();
        assertTrue(read(1).wasPressed(Actions.JUMP));
        assertFalse(read(0).isDown(Actions.JUMP), "the pad is his");

        keyboard.press(Key.V);
        step();
        assertTrue(read(1).isDown(Actions.JUMP));
        assertFalse(read(1).wasPressed(Actions.JUMP), "held already");

        gamepad.release(GamepadButton.A);
        step();
        assertTrue(read(1).isDown(Actions.JUMP));
        assertFalse(read(1).wasReleased(Actions.JUMP), "held still");

        keyboard.release(Key.V);
        step();
        assertTrue(read(1).wasReleased(Actions.JUMP));
    }

    /**
     * Test a key given to a player that another one has: the two actions exchange their keys.
     */
    @Test
    void testExchange()
    {
        final List<Bindings> given = PlayerBindings.give(defaults(), 1, Actions.ATTACK, Key.P);

        assertArrayEquals(new int[]
        {
            Key.P
        }, PlayerBindings.getKeys(given.get(1), Actions.ATTACK));
        assertArrayEquals(new int[]
        {
            GamepadButton.START, Key.G
        }, given.get(0).getCodes(Actions.PAUSE), "the pad keeps its button");

        final List<Bindings> back = PlayerBindings.give(given, 0, Actions.PAUSE, Key.P);
        assertArrayEquals(new int[]
        {
            Key.G
        }, PlayerBindings.getKeys(back.get(1), Actions.ATTACK));
        assertThrows(IllegalArgumentException.class, () -> PlayerBindings.give(back, 0, Actions.JUMP, Key.BACK));
    }

    /**
     * Test a key given to an action without key that another player has: his action gets a key bound to nothing.
     */
    @Test
    void testExchangeWithoutKey()
    {
        final List<Bindings> bindings = defaults();
        bindings.set(0, new BindingsBuilder(bindings.get(0)).unbind(Actions.JUMP, Key.SPACE).build());
        final List<Bindings> given = PlayerBindings.give(bindings, 0, Actions.JUMP, Key.V);

        assertArrayEquals(new int[]
        {
            Key.V
        }, PlayerBindings.getKeys(given.get(0), Actions.JUMP));
        assertArrayEquals(new int[]
        {
            Key.Q
        }, PlayerBindings.getKeys(given.get(1), Actions.JUMP));
    }

    /**
     * Test options that give a key of the first player to the second: the second loses it and takes a key bound to
     * nothing, his other keys stay.
     */
    @Test
    void testSeparate()
    {
        final Bindings first = PlayerBindings.give(List.of(Actions.createDefaultBindings()), 0, Actions.JUMP, Key.Z)
                                             .get(0);
        final Bindings second = PlayerBindings.separate(List.of(first), Actions.createDefaultBindings(1));

        assertArrayEquals(new int[]
        {
            Key.Q
        }, PlayerBindings.getKeys(second, Actions.LEFT));
        assertArrayEquals(new int[]
        {
            Key.C
        }, PlayerBindings.getKeys(second, Actions.RIGHT));
    }

    /**
     * Test options whose first player has all the keys bound to nothing: the game starts, and an action of the second
     * player that finds none is without key.
     */
    @Test
    void testNoSpareKey()
    {
        final int[] letters =
        {
            Key.Q, Key.R, Key.J, Key.N, Key.U, Key.O, Key.Y, Key.Z, Key.X, Key.C, Key.A, Key.V, Key.G, Key.W, Key.D,
            Key.S, Key.E, Key.F
        };
        final BindingsBuilder all = new BindingsBuilder(Actions.createDefaultBindings());
        for (final int letter : letters)
        {
            all.bind(Actions.JUMP, letter);
        }
        final Options options = Options.DEFAULT.change().bindings(List.of(all.build())).build();

        final Bindings second = options.getBindingsOf(PlayerBindings.PLAYERS).get(1);
        assertEquals(0, PlayerBindings.getKeys(second, Actions.LEFT).length);
        assertTrue(PlayerBindings.getKeys(options.getBindingsOf(1).get(0), Actions.JUMP).length > letters.length);
        PlayerBindings.bind(players, options.getBindingsOf(PlayerBindings.PLAYERS));
        assertFalse(read(1).isDown(Actions.LEFT));
    }
}
