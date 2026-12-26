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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionKind;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.GamepadAxis;
import com.b3dgs.lionengine.input.GamepadButton;
import com.b3dgs.lionengine.input.InputCodes;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.Player;

/**
 * Test {@link Actions}: inputs by player, read as actions.
 */
final class ActionsTest
{
    /**
     * Test the constructor.
     * 
     * @throws ReflectiveOperationException If the constructor is not found.
     */
    @Test
    void testConstructorPrivate() throws ReflectiveOperationException
    {
        final Constructor<Actions> constructor = Actions.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        final InvocationTargetException exception = assertThrows(InvocationTargetException.class,
                                                                 constructor::newInstance);
        assertInstanceOf(UnsupportedOperationException.class, exception.getCause());
    }

    /**
     * Test that the actions have dense ids from 0, unique names, and are digital.
     */
    @Test
    void testActions()
    {
        final Set<String> names = new HashSet<>();
        for (int i = 0; i < Actions.LIST.size(); i++)
        {
            final Action action = Actions.LIST.get(i);
            assertEquals(i, action.id());
            assertEquals(ActionKind.DIGITAL, action.kind());
            assertTrue(names.add(action.name()), action.name());
        }
    }

    /**
     * Test that the default bindings give each action of the play a key and a button, the stick to the directions, two
     * keys to the back action, each
     * key of the cheat mode its key of the original, four keys for the keys of no stage.
     */
    @Test
    void testDefaultBindings()
    {
        final Bindings bindings = Actions.createDefaultBindings();

        assertEquals(Actions.LIST, bindings.getActions());
        for (final Action action : Actions.LIST)
        {
            final int codes;
            if (action == Actions.BACK || action == Actions.ATTACK || action.id() <= Actions.DOWN.id())
            {
                codes = 3;
            }
            else if (action.id() < Actions.BACK.id() || action == Actions.CONTROL)
            {
                codes = 2;
            }
            else
            {
                codes = action == Actions.NO_STAGE ? 4 : 1;
            }
            assertEquals(codes, bindings.getCodes(action).length, action.name());
        }
        assertEquals(Key.SPACE, bindings.getCodes(Actions.JUMP)[0]);
        assertArrayEquals(new int[]
        {
            Key.CONTROL_LEFT, Key.CONTROL_RIGHT, GamepadButton.X
        }, bindings.getCodes(Actions.ATTACK));
        assertEquals(Key.I, bindings.getCodes(Actions.SKY)[0]);
    }

    /**
     * Test the back key of an Android device: it is the back action, as Escape and the back button of a pad. Bound to no
     * action it closes the game.
     */
    @Test
    void testBackKey()
    {
        assertArrayEquals(new int[]
        {
            Key.ESCAPE, Key.BACK, GamepadButton.BACK
        }, Actions.createDefaultBindings().getCodes(Actions.BACK));

        final Player player = Actions.createPlayers(1).get(0);
        player.getState().press(Key.BACK);
        player.getState().advance();
        assertTrue(player.getState().wasPressed(Actions.BACK));
    }

    /**
     * Test the default bindings of the second player: every action declared, those of the play on keys that no action of
     * the first player has and on the same buttons, the others without key.
     */
    @Test
    void testSecondPlayer()
    {
        final Bindings first = Actions.createDefaultBindings(0);
        final Bindings second = Actions.createDefaultBindings(1);

        assertEquals(Actions.LIST, second.getActions());
        for (final Action action : Actions.LIST)
        {
            final int[] codes = second.getCodes(action);
            if (action.id() > Actions.BACK.id())
            {
                assertEquals(0, codes.length, action.name());
                continue;
            }
            final int[] keys = IntStream.of(codes).filter(InputCodes::isKey).toArray();
            assertEquals(action == Actions.PAUSE || action == Actions.BACK ? 0 : 1, keys.length, action.name());
            for (final int key : keys)
            {
                assertTrue(first.getActions(key).stream().allMatch(other -> other.id() > Actions.BACK.id()),
                           action.name());
            }
            assertArrayEquals(IntStream.of(first.getCodes(action)).filter(InputCodes::isGamepad).toArray(),
                              IntStream.of(codes).filter(InputCodes::isGamepad).toArray(),
                              action.name());
        }
        assertEquals(-1, second.getSign(Actions.UP, GamepadAxis.LEFT_Y));
        assertEquals(1, second.getSign(Actions.DOWN, GamepadAxis.LEFT_Y));
        assertArrayEquals(second.getCodes(Actions.JUMP),
                          Actions.createPlayers(2).get(1).getState().getBindings().getCodes(Actions.JUMP));
    }

    /**
     * Test that each player has his own inputs: a key pressed for one is not seen by the other.
     */
    @Test
    void testPlayers()
    {
        final List<Player> players = Actions.createPlayers(2);
        assertNotSame(players.get(0).getState(), players.get(1).getState());

        players.get(0).getState().press(Key.LEFT);
        players.get(0).getState().advance();
        players.get(1).getState().advance();

        assertTrue(players.get(0).getState().wasPressed(Actions.LEFT));
        assertFalse(players.get(1).getState().isDown(Actions.LEFT));
        assertThrows(IllegalArgumentException.class, () -> Actions.createPlayers(0));
    }
}
