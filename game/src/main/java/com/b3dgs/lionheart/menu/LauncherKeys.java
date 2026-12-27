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

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.InputCodes;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.PlayerBindings;

/**
 * The keys of the keyboard and the buttons of the gamepad the player gives to the actions of the play (requirement
 * P5): the actions offered, the names of their keys and buttons, and the bindings with one given to an action. The key
 * given replaces the keys of the action and is taken from the other actions offered, those of the other players of the
 * keyboard too, so that a key does one thing in the play ({@link PlayerBindings}). The button given replaces the
 * buttons of the action, and is taken from the other actions of the same player only. The buttons of the pointer and
 * the stick that moves stay, and so do the keys of the cheat mode, which are those of the original.
 */
public final class LauncherKeys
{
    /** The actions whose keys the first player chooses, in the order of the panel. */
    public static final List<Action> ACTIONS = List.copyOf(PlayerBindings.getActions(0));
    /** What is shown for an action without key. */
    public static final String NONE = "-";
    /** Between two keys of an action. */
    private static final String SEPARATOR = ", ";
    /** Between the keys of an action and its buttons. */
    private static final String DEVICES = " / ";
    /** Name of the numeric keypad in the names of its keys. */
    private static final String NUMPAD = "NUMPAD";
    /** Name of the numeric keypad as shown. */
    private static final String NUM = "NUM";
    /** Name of the control keys in their names. */
    private static final String CONTROL = "CONTROL";
    /** Name of the control keys as shown, short enough for a hint of the training with its side. */
    private static final String CTRL = "CTRL";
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
     * @return {@code true} for a key, {@code false} for a button of the pad or of the pointer.
     */
    public static boolean isKey(int code)
    {
        return PlayerBindings.isKey(code);
    }

    /**
     * Get the name of a key or of a button as the panel shows it: the name of its code without its prefix, its words
     * apart, shorter for the control keys ("CTRL RIGHT"), the numeric keypad ("NUM 4"), the direction pad ("PAD LEFT"),
     * and the shoulders, the triggers and the sticks pressed ("LB", "LT", "LS").
     * 
     * @param code The code of the key or of the button.
     * @return The name, in capitals.
     */
    public static String getName(int code)
    {
        final String name = InputCodes.getShortName(code).replace('_', ' ');
        if (PlayerBindings.isButton(code))
        {
            return BUTTONS.getOrDefault(name, name.replace(DPAD, PAD));
        }
        return name.replace(NUMPAD, NUM).replace(CONTROL, CTRL);
    }

    /**
     * Get the keys of an action; the left and the right key of a name, both given, as this name alone ("CTRL").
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
        final List<String> buttons = new ArrayList<>();
        for (final int code : PlayerBindings.getButtons(bindings, action))
        {
            buttons.add(getName(code));
        }
        return getText(bindings, action) + DEVICES + join(buttons);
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
     * Give a key or a button of the gamepad to an action of a player of a model, who has it at once
     * ({@link PlayerBindings#give}, {@link PlayerBindings#giveButton}); a code that is neither changes nothing.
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
            final List<Bindings> players = model.getOptions().getBindingsOf(PlayerBindings.PLAYERS);
            model.getControls().setKeys(PlayerBindings.give(players, player, action, code));
        }
        else if (PlayerBindings.isButton(code))
        {
            final List<Bindings> players = model.getOptions().getBindingsOf(PlayerBindings.PLAYERS);
            players.set(player, PlayerBindings.giveButton(players.get(player), action, code));
            model.getControls().setKeys(players);
        }
    }

    /**
     * Give a player of a model the keys and the buttons of a first start; a later player who has one of these keys gets
     * another one.
     * 
     * @param model The model of the launcher menu.
     * @param player The index of the player.
     */
    public static void reset(LauncherModel model, int player)
    {
        final List<Bindings> players = model.getOptions().getBindingsOf(PlayerBindings.PLAYERS);
        players.set(player, Actions.createDefaultBindings(player));
        model.getControls().setKeys(players);
    }

    /**
     * Give a key or a button of the gamepad to an action of the first player alone.
     * 
     * @param bindings The bindings of the player.
     * @param action The action, one of {@link #ACTIONS}.
     * @param code The code of the key or of the button.
     * @return The bindings with the key as the only key of the action, or the button as its only button, taken from the
     *         other actions of {@link #ACTIONS}; the codes of the other kind and the other actions are kept.
     * @throws IllegalArgumentException If the code is neither a key nor a button of the gamepad.
     */
    public static Bindings bind(Bindings bindings, Action action, int code)
    {
        if (isKey(code))
        {
            return PlayerBindings.give(List.of(bindings), 0, action, code).get(0);
        }
        return PlayerBindings.giveButton(bindings, action, code);
    }
}
