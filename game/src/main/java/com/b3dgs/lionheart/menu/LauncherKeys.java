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
package com.b3dgs.lionheart.menu;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.InputCodes;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.PlayerBindings;
import com.b3dgs.lionheart.input.SharedKeyboard;

/**
 * The keys of the keyboard the player gives to the actions of the play (requirement P5): the actions offered, the
 * names of their keys, and the bindings with a key given to an action. The key given replaces the keys of the action
 * and is taken from the other actions offered, those of the other players of the keyboard too, so that a key does one
 * thing in the play ({@link PlayerBindings}); the buttons of the pad and
 * of the pointer of the action stay, and so do the keys of the cheat mode, which are those of the original.
 */
public final class LauncherKeys
{
    /** The actions whose keys the first player chooses, in the order of the panel. */
    public static final List<Action> ACTIONS = List.copyOf(PlayerBindings.getActions(0));
    /** What is shown for an action without key. */
    public static final String NONE = "-";
    /** Between two keys of an action. */
    private static final String SEPARATOR = ", ";
    /** End of the name of a key that has a twin on the right. */
    private static final String LEFT = " LEFT";
    /** End of the name of its twin. */
    private static final String RIGHT = " RIGHT";

    /**
     * Create the helper, never used.
     */
    private LauncherKeys()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Tell if a code is a key of the keyboard. The back key of an Android device is a button of the device: it is
     * neither shown nor given, and stays on its action, since unbound it closes the game.
     * 
     * @param code The code of a button.
     * @return {@code true} for a key, {@code false} for a button of the pad or of the pointer.
     */
    public static boolean isKey(int code)
    {
        return PlayerBindings.isKey(code);
    }

    /**
     * Get the name of a key as the panel shows it: the name of its code without its prefix, its words apart.
     * 
     * @param code The code of the key.
     * @return The name, in capitals.
     */
    public static String getName(int code)
    {
        return InputCodes.getShortName(code).replace('_', ' ');
    }

    /**
     * Get the keys of an action as the panel shows them; the left and the right key of a name, both given, as this name
     * alone ("CONTROL").
     * 
     * @param bindings The bindings of the player.
     * @param action The action.
     * @return The names of its keys, {@link #NONE} when it has none.
     */
    public static String getText(Bindings bindings, Action action)
    {
        final List<String> names = new ArrayList<>();
        for (final int code : PlayerBindings.getKeys(bindings, action))
        {
            names.add(getName(code));
        }
        joinSides(names);
        return names.isEmpty() ? NONE : String.join(SEPARATOR, names);
    }

    /**
     * Replace the names of the left and the right key of one name by this name, at the place of the first.
     * 
     * @param names The names, changed.
     */
    private static void joinSides(List<String> names)
    {
        for (int i = 0; i < names.size(); i++)
        {
            final String name = names.get(i);
            final boolean left = name.endsWith(LEFT);
            if (left || name.endsWith(RIGHT))
            {
                final String stem = name.substring(0, name.length() - (left ? LEFT : RIGHT).length());
                if (names.remove(stem + (left ? RIGHT : LEFT)))
                {
                    names.set(i, stem);
                }
            }
        }
    }

    /**
     * Give a key to an action of a player of a model, who has it at once ({@link PlayerBindings#give}); a button that
     * is not a key of the keyboard changes nothing.
     * 
     * @param model The model of the launcher menu.
     * @param player The index of the player.
     * @param action The action, one of {@link PlayerBindings#getActions(int)}.
     * @param code The code of the button pressed.
     */
    public static void give(LauncherModel model, int player, Action action, int code)
    {
        if (isKey(code))
        {
            final List<Bindings> players = model.getOptions().getBindingsOf(SharedKeyboard.PLAYERS);
            model.getControls().setKeys(PlayerBindings.give(players, player, action, code));
        }
    }

    /**
     * Give a player of a model the keys of a first start; a later player who has one of them gets another one.
     * 
     * @param model The model of the launcher menu.
     * @param player The index of the player.
     */
    public static void reset(LauncherModel model, int player)
    {
        final List<Bindings> players = model.getOptions().getBindingsOf(SharedKeyboard.PLAYERS);
        players.set(player, Actions.createDefaultBindings(player));
        model.getControls().setKeys(players);
    }

    /**
     * Give a key to an action of the first player alone.
     * 
     * @param bindings The bindings of the player.
     * @param action The action, one of {@link #ACTIONS}.
     * @param key The code of the key.
     * @return The bindings with the key as the only key of the action, taken from the other actions of
     *         {@link #ACTIONS}; the buttons that are not keys and the other actions are kept.
     * @throws IllegalArgumentException If the code is not a key.
     */
    public static Bindings bind(Bindings bindings, Action action, int key)
    {
        return PlayerBindings.give(List.of(bindings), 0, action, key).get(0);
    }
}
