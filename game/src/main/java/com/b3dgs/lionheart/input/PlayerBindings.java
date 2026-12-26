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
import java.util.OptionalInt;
import java.util.stream.IntStream;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.BindingsBuilder;
import com.b3dgs.lionengine.input.GamepadAxis;
import com.b3dgs.lionengine.input.InputCodes;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.Player;

/**
 * The keys of the players who share the keyboard ({@link DeviceSet#assign(List)}): no key plays for two of them
 * (docs/remake/versus.md, "Keys"). The first player has the actions of the play, the pause and the quit; the others
 * have those of the play only ({@link #PLAYED}), the pause and the quit of the first one serve all.
 */
public final class PlayerBindings
{
    /** The number of players who have keys on the keyboard, the first one included. */
    public static final int PLAYERS = 2;
    /** The actions that play a hero. */
    public static final List<Action> PLAYED = List.of(Actions.LEFT,
                                                      Actions.RIGHT,
                                                      Actions.UP,
                                                      Actions.DOWN,
                                                      Actions.JUMP,
                                                      Actions.ATTACK);
    /** The actions of the first player whose keys no other player has. */
    private static final List<Action> FIRST = List.of(Actions.LEFT,
                                                      Actions.RIGHT,
                                                      Actions.UP,
                                                      Actions.DOWN,
                                                      Actions.JUMP,
                                                      Actions.ATTACK,
                                                      Actions.PAUSE,
                                                      Actions.BACK);
    /** The keys bound to nothing, for an action whose key was given to another player. */
    private static final int[] SPARE =
    {
        Key.Q, Key.R, Key.J, Key.N, Key.U, Key.O, Key.Y, Key.Z, Key.X, Key.C, Key.A, Key.V, Key.G
    };

    /**
     * No instance.
     */
    private PlayerBindings()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Give the players their bindings.
     * 
     * @param players The players, by index.
     * @param bindings The bindings of each player, by index, at least as many.
     */
    public static void bind(List<Player> players, List<Bindings> bindings)
    {
        for (int player = 0; player < players.size(); player++)
        {
            players.get(player).getState().setBindings(bindings.get(player));
        }
    }

    /**
     * Get the actions whose keys a player has on the keyboard.
     * 
     * @param player The index of the player.
     * @return The actions of the play, with the pause and the quit for the first player.
     */
    public static List<Action> getActions(int player)
    {
        return player == 0 ? FIRST : PLAYED;
    }

    /**
     * Tell if a code is a key of the keyboard; the back key of an Android device is a button of the device.
     * 
     * @param code The code of a button.
     * @return {@code true} for a key, {@code false} for a button of the pad or of the pointer.
     */
    public static boolean isKey(int code)
    {
        return code != Key.BACK && InputCodes.isKey(code);
    }

    /**
     * Tell if a code is a button of a gamepad. A trigger is one; a stick is not: it moves, whatever is chosen.
     * 
     * @param code The code of a button.
     * @return {@code true} for a button or a trigger of a gamepad.
     */
    public static boolean isButton(int code)
    {
        return code == GamepadAxis.LEFT_TRIGGER || code == GamepadAxis.RIGHT_TRIGGER
               || InputCodes.isGamepad(code) && !InputCodes.isAxis(code);
    }

    /**
     * Get the buttons of a gamepad of an action.
     * 
     * @param bindings The bindings of a player.
     * @param action The action.
     * @return The codes of its buttons and triggers, the sticks left out.
     */
    public static int[] getButtons(Bindings bindings, Action action)
    {
        if (!bindings.contains(action))
        {
            return new int[0];
        }
        return IntStream.of(bindings.getCodes(action)).filter(PlayerBindings::isButton).toArray();
    }

    /**
     * Give a button of his gamepad to an action of a player: it replaces the buttons of the action, and is taken from
     * his other actions. The other players keep theirs, each has a gamepad of his own.
     * 
     * @param bindings The bindings of the player.
     * @param action The action, one of {@link #getActions(int)}.
     * @param button The code of the button.
     * @return The bindings with the button as the only one of the action, its keys and the sticks kept.
     * @throws IllegalArgumentException If the code is not a button.
     */
    public static Bindings giveButton(Bindings bindings, Action action, int button)
    {
        if (!isButton(button))
        {
            throw new IllegalArgumentException("Not a button of a gamepad: " + button);
        }
        final BindingsBuilder builder = new BindingsBuilder(bindings);
        for (final int code : getButtons(bindings, action))
        {
            builder.unbind(action, code);
        }
        for (final Action other : bindings.getActions(button))
        {
            if (FIRST.contains(other) && !other.equals(action))
            {
                builder.unbind(other, button);
            }
        }
        return builder.bind(action, button).build();
    }

    /**
     * Get the keys of an action.
     * 
     * @param bindings The bindings of a player.
     * @param action The action.
     * @return The codes of its keys, the buttons of a pad and of the pointer left out.
     */
    public static int[] getKeys(Bindings bindings, Action action)
    {
        if (!bindings.contains(action))
        {
            return new int[0];
        }
        return IntStream.of(bindings.getCodes(action)).filter(PlayerBindings::isKey).toArray();
    }

    /**
     * Take from a player the keys that the players before him have, as when the file of the options gives one key to
     * both: an action left without key takes one that is bound to nothing.
     * 
     * @param before The bindings of the players before him, by index, their keys apart.
     * @param own The bindings of the player.
     * @return The bindings, the same when no key is shared.
     */
    public static Bindings separate(List<Bindings> before, Bindings own)
    {
        Bindings separated = own;
        for (final Action action : getActions(before.size()))
        {
            final int[] keys = getKeys(own, action);
            final int[] taken = IntStream.of(keys).filter(key -> isPlayed(before, key)).toArray();
            if (taken.length > 0)
            {
                final BindingsBuilder builder = new BindingsBuilder(separated);
                for (final int key : taken)
                {
                    builder.unbind(action, key);
                }
                separated = builder.build();
                if (taken.length == keys.length)
                {
                    separated = bindSpare(before, separated, action);
                }
            }
        }
        return separated;
    }

    /**
     * Give an action without key a key bound to nothing. Without any such key left the action stays without key: the
     * player gives it one in the menu.
     * 
     * @param others The bindings of the other players, by index.
     * @param own The bindings of the player.
     * @param action The action.
     * @return The bindings.
     */
    private static Bindings bindSpare(List<Bindings> others, Bindings own, Action action)
    {
        final OptionalInt spare = IntStream.of(SPARE)
                                           .filter(key -> !isPlayed(others, key) && own.getActions(key).isEmpty())
                                           .findFirst();
        return spare.isEmpty() ? own : new BindingsBuilder(own).bind(action, spare.getAsInt()).build();
    }

    /**
     * Tell if a key plays for one of some players.
     * 
     * @param players The bindings of the players, by index from the first.
     * @param key The code of the key.
     * @return {@code true} if one of them has it for an action of {@link #getActions(int)}.
     */
    private static boolean isPlayed(List<Bindings> players, int key)
    {
        for (int player = 0; player < players.size(); player++)
        {
            for (final Action action : players.get(player).getActions(key))
            {
                if (getActions(player).contains(action))
                {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Give a key to an action of a player: it replaces the keys of the action. It is taken from the other actions of
     * the player, and an action of another player that had it gets the keys replaced in exchange, or a key bound to
     * nothing when there was none, so that nobody loses an action by the choice of another one. The buttons that are
     * not keys and the keys of the cheat mode are kept.
     * 
     * @param players The bindings of each player, by index, their keys apart.
     * @param player The index of the player.
     * @param action The action, one of {@link #getActions(int)}.
     * @param key The code of the key.
     * @return The bindings of each player, their keys apart.
     * @throws IllegalArgumentException If the code is not a key.
     */
    public static List<Bindings> give(List<Bindings> players, int player, Action action, int key)
    {
        if (!isKey(key))
        {
            throw new IllegalArgumentException("Not a key: " + key);
        }
        final List<Bindings> given = new ArrayList<>(players);
        final int[] replaced = getKeys(players.get(player), action);
        given.set(player, give(players.get(player), getActions(player), action, key));
        for (int other = 0; other < players.size(); other++)
        {
            if (other != player)
            {
                final List<Action> played = getActions(other);
                final List<Action> lost = players.get(other).getActions(key).stream().filter(played::contains).toList();
                for (final Action taken : lost)
                {
                    given.set(other, exchange(given, other, taken, key, replaced));
                }
            }
        }
        return given;
    }

    /**
     * Give a key to an action of a player, whatever the others have.
     * 
     * @param bindings The bindings of the player.
     * @param actions The actions the key is taken from.
     * @param action The action.
     * @param key The code of the key.
     * @return The bindings with the key as the only key of the action.
     */
    private static Bindings give(Bindings bindings, List<Action> actions, Action action, int key)
    {
        final BindingsBuilder builder = new BindingsBuilder(bindings);
        for (final int code : getKeys(bindings, action))
        {
            builder.unbind(action, code);
        }
        for (final Action other : bindings.getActions(key))
        {
            if (actions.contains(other))
            {
                builder.unbind(other, key);
            }
        }
        return builder.bind(action, key).build();
    }

    /**
     * Take a key given to another player from an action, against the keys it replaces.
     * 
     * @param players The bindings of each player, by index.
     * @param player The index of the player who loses the key.
     * @param action The action that loses it.
     * @param key The code of the key.
     * @param replaced The keys it replaces, none when the action of the other player had none.
     * @return The bindings of the player.
     */
    private static Bindings exchange(List<Bindings> players, int player, Action action, int key, int[] replaced)
    {
        final BindingsBuilder builder = new BindingsBuilder(players.get(player)).unbind(action, key);
        for (final int code : replaced)
        {
            if (code != key)
            {
                builder.bind(action, code);
            }
        }
        final Bindings exchanged = builder.build();
        if (getKeys(exchanged, action).length > 0)
        {
            return exchanged;
        }
        final List<Bindings> others = new ArrayList<>(players);
        others.set(player, exchanged);
        return bindSpare(others, exchanged, action);
    }
}
