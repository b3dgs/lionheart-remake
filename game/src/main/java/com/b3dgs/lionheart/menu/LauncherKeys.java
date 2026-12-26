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
import java.util.Map;
import java.util.function.IntPredicate;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.BindingsBuilder;
import com.b3dgs.lionengine.input.GamepadAxis;
import com.b3dgs.lionengine.input.InputCodes;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionheart.input.Actions;

/**
 * The keys of the keyboard and the buttons of the gamepad a player gives to the actions of the play (requirement P5):
 * the actions offered, the names of their keys and buttons, and the bindings with a key or a button given to an
 * action. The key given replaces the keys of the action, the button given its buttons, and is taken from the other
 * actions offered, so that a key or a button does one thing in the play. A key is taken from the other players too, who
 * share the keyboard; a button is not, as each player has his own gamepad. The buttons of the pointer, the stick that
 * moves and the keys of the cheat mode, which are those of the original, stay.
 */
public final class LauncherKeys
{
    /** The actions whose keys and buttons the player chooses, in the order of the panel. */
    public static final List<Action> ACTIONS = List.of(Actions.LEFT,
                                                       Actions.RIGHT,
                                                       Actions.UP,
                                                       Actions.DOWN,
                                                       Actions.JUMP,
                                                       Actions.ATTACK,
                                                       Actions.PAUSE,
                                                       Actions.BACK);
    /** What is shown for an action without key or without button. */
    public static final String NONE = "-";
    /** Between two keys of an action. */
    private static final String SEPARATOR = ", ";
    /** Between the keys of an action and its buttons. */
    private static final String DEVICES = " / ";
    /** Name of the numeric keypad in the names of its keys. */
    private static final String NUMPAD = "NUMPAD";
    /** Name of the numeric keypad as shown. */
    private static final String NUM = "NUM";
    /** Name of the direction pad in the names of its buttons. */
    private static final String DPAD = "DPAD";
    /** Name of the direction pad as shown. */
    private static final String PAD = "PAD";
    /** Short names of the buttons of the gamepad, those most gamepads have written on them. */
    private static final Map<String, String> BUTTONS = Map.of("LEFT SHOULDER",
                                                              "LB",
                                                              "RIGHT SHOULDER",
                                                              "RB",
                                                              "LEFT TRIGGER",
                                                              "LT",
                                                              "RIGHT TRIGGER",
                                                              "RT",
                                                              "LEFT STICK",
                                                              "LS",
                                                              "RIGHT STICK",
                                                              "RS");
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
     * @return {@code true} for a key, {@code false} for a button of the gamepad or of the pointer.
     */
    public static boolean isKey(int code)
    {
        return code != Key.BACK && InputCodes.isKey(code);
    }

    /**
     * Tell if a code is a button of the gamepad. A trigger is one; a stick is not: it is neither shown nor given.
     * 
     * @param code The code of a button.
     * @return {@code true} for a button or a trigger of the gamepad.
     */
    public static boolean isButton(int code)
    {
        return code == GamepadAxis.LEFT_TRIGGER || code == GamepadAxis.RIGHT_TRIGGER
               || InputCodes.isGamepad(code) && !InputCodes.isAxis(code);
    }

    /**
     * Get the name of a key or of a button as the panel shows it: the name of its code without its prefix, its words
     * apart, shorter for the numeric keypad ("NUM 4"), the direction pad ("PAD LEFT"), and the shoulders, the triggers
     * and the sticks pressed ("LB", "LT", "LS").
     * 
     * @param code The code of the key or of the button.
     * @return The name, in capitals.
     */
    public static String getName(int code)
    {
        final String name = InputCodes.getShortName(code).replace('_', ' ');
        return isButton(code) ? BUTTONS.getOrDefault(name, name.replace(DPAD, PAD)) : name.replace(NUMPAD, NUM);
    }

    /**
     * Get the keys of an action; the left and the right key of a name, both given, as this name alone ("CONTROL").
     * 
     * @param bindings The bindings of the player.
     * @param action The action.
     * @return The names of its keys, {@link #NONE} when it has none.
     */
    public static String getText(Bindings bindings, Action action)
    {
        final List<String> names = getNames(bindings, action, LauncherKeys::isKey);
        joinSides(names);
        return join(names);
    }

    /**
     * Get the keys and the buttons of an action as the panel shows them, the keys first.
     * 
     * @param bindings The bindings of the player.
     * @param action The action.
     * @return The names of its keys then those of its buttons, {@link #NONE} in the place of those it has none of.
     */
    public static String getFullText(Bindings bindings, Action action)
    {
        return getText(bindings, action) + DEVICES + join(getNames(bindings, action, LauncherKeys::isButton));
    }

    /**
     * Get the names of the codes of an action.
     * 
     * @param bindings The bindings of the player.
     * @param action The action.
     * @param kind Tells the codes to name.
     * @return The names.
     */
    private static List<String> getNames(Bindings bindings, Action action, IntPredicate kind)
    {
        final List<String> names = new ArrayList<>();
        if (bindings.contains(action))
        {
            for (final int code : bindings.getCodes(action))
            {
                if (kind.test(code))
                {
                    names.add(getName(code));
                }
            }
        }
        return names;
    }

    /**
     * Join names.
     * 
     * @param names The names.
     * @return The text, {@link #NONE} without name.
     */
    private static String join(List<String> names)
    {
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
     * Give a key or a button to an action of a player of a model, who has it at once; a code that is neither changes
     * nothing.
     * 
     * @param model The model of the launcher menu.
     * @param player The index of the player, below {@link Actions#PLAYERS}.
     * @param action The action, one of {@link #ACTIONS}.
     * @param code The code of the button pressed.
     */
    public static void give(LauncherModel model, int player, Action action, int code)
    {
        if (isKey(code) || isButton(code))
        {
            final List<Bindings> bindings = model.getControls().getBindings();
            keep(model, bindings, player, bind(bindings.get(player), action, code));
        }
    }

    /**
     * Give a player of a model the keys and the buttons of a first start.
     * 
     * @param model The model of the launcher menu.
     * @param player The index of the player, below {@link Actions#PLAYERS}.
     */
    public static void reset(LauncherModel model, int player)
    {
        keep(model, model.getControls().getBindings(), player, Actions.createDefaultBindings(player));
    }

    /**
     * Keep the bindings of a player in a model, the keys of his actions taken from the other players.
     * 
     * @param model The model of the launcher menu.
     * @param bindings The bindings by player, changed.
     * @param player The index of the player.
     * @param own The new bindings of the player.
     */
    private static void keep(LauncherModel model, List<Bindings> bindings, int player, Bindings own)
    {
        for (int other = 0; other < bindings.size(); other++)
        {
            if (other != player)
            {
                bindings.set(other, takeKeys(bindings.get(other), own));
            }
        }
        bindings.set(player, own);
        model.getControls().setBindings(bindings);
    }

    /**
     * Take from a player the keys that the actions of another one have.
     * 
     * @param bindings The bindings of the player.
     * @param taker The bindings of the other player.
     * @return The bindings without these keys on {@link #ACTIONS}.
     */
    private static Bindings takeKeys(Bindings bindings, Bindings taker)
    {
        final BindingsBuilder builder = new BindingsBuilder(bindings);
        for (final Action action : ACTIONS)
        {
            for (final int code : taker.getCodes(action))
            {
                if (isKey(code))
                {
                    take(builder, bindings, code);
                }
            }
        }
        return builder.build();
    }

    /**
     * Take a key or a button from the actions the player chooses.
     * 
     * @param builder The builder of the bindings.
     * @param bindings The bindings it started from.
     * @param code The code of the key or of the button.
     */
    private static void take(BindingsBuilder builder, Bindings bindings, int code)
    {
        for (final Action other : bindings.getActions(code))
        {
            if (ACTIONS.contains(other))
            {
                builder.unbind(other, code);
            }
        }
    }

    /**
     * Give a key or a button to an action.
     * 
     * @param bindings The bindings of the player.
     * @param action The action, one of {@link #ACTIONS}.
     * @param code The code of the key or of the button.
     * @return The bindings with the key as the only key of the action, or the button as its only button, taken from
     *         the other actions of {@link #ACTIONS}; the codes of the other kind and the other actions are kept.
     * @throws IllegalArgumentException If the code is neither a key nor a button of the gamepad.
     */
    public static Bindings bind(Bindings bindings, Action action, int code)
    {
        if (!isKey(code) && !isButton(code))
        {
            throw new IllegalArgumentException("Not a key nor a button of the gamepad: " + code);
        }
        final IntPredicate kind = isKey(code) ? LauncherKeys::isKey : LauncherKeys::isButton;
        final BindingsBuilder builder = new BindingsBuilder(bindings);
        take(builder, bindings, code);
        for (final int old : bindings.getCodes(action))
        {
            if (kind.test(old) && old != code)
            {
                builder.unbind(action, old);
            }
        }
        return builder.bind(action, code).build();
    }
}
