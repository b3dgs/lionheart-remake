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
import java.util.function.Supplier;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.BindingsBuilder;
import com.b3dgs.lionengine.input.InputCodes;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.save.Options;

/**
 * The page of the controls: the key or button of each action of the first player, bound to the next button pressed,
 * the bindings of the default of the game back, and the keys of the touch controls on a device that has them.
 */
final class ControlsPage
{
    /** The actions the player binds, in the order of the page. */
    static final List<Action> BOUND = List.of(Actions.LEFT,
                                              Actions.RIGHT,
                                              Actions.UP,
                                              Actions.DOWN,
                                              Actions.JUMP,
                                              Actions.ATTACK,
                                              Actions.PAUSE);
    /** The keys of the texts of the actions, in the order of {@link #BOUND}. */
    private static final List<String> NAMES = List.of("menu.key-left",
                                                      "menu.key-right",
                                                      "menu.key-up",
                                                      "menu.key-down",
                                                      "menu.key-jump",
                                                      "menu.key-attack",
                                                      "menu.key-pause");
    /** The prefix of the names of the keys. */
    private static final String KEY = "KEY_";
    /** The prefix of the names of the buttons of a gamepad. */
    private static final String GAMEPAD = "GAMEPAD_";
    /** Separator of the names of the codes of an action. */
    private static final String SEPARATOR = " ";

    /**
     * Create the helper, never used.
     */
    private ControlsPage()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Get the name of a key or of a button.
     * 
     * @param code The code.
     * @return The name without its prefix, as the engine names it.
     */
    static String name(int code)
    {
        final String name = InputCodes.getName(code);
        if (name.startsWith(KEY))
        {
            return name.substring(KEY.length());
        }
        return name.startsWith(GAMEPAD) ? name.substring(GAMEPAD.length()) : name;
    }

    /**
     * Get the name of the key or button of an action that the page shows: the first, as the font of the original has
     * no underscore, the signs of the names written with a hyphen.
     * 
     * @param bindings The bindings.
     * @param action The action.
     * @return The name, empty if the action has no code.
     */
    static String display(Bindings bindings, Action action)
    {
        final String names = names(bindings, action);
        final int end = names.indexOf(SEPARATOR);
        return (end < 0 ? names : names.substring(0, end)).replace('_', '-');
    }

    /**
     * Get the names of the codes of an action.
     * 
     * @param bindings The bindings.
     * @param action The action.
     * @return The names, separated by a blank.
     */
    static String names(Bindings bindings, Action action)
    {
        final List<String> names = new ArrayList<>();
        if (bindings.contains(action))
        {
            for (final int code : bindings.getCodes(action))
            {
                names.add(name(code));
            }
        }
        return String.join(SEPARATOR, names);
    }

    /**
     * Tell if two codes come from the same kind of device, a keyboard or a gamepad.
     * 
     * @param a A code.
     * @param b Another code.
     * @return {@code true} if both are keys, or both are not.
     */
    private static boolean sameDevice(int a, int b)
    {
        return InputCodes.getName(a).startsWith(KEY) == InputCodes.getName(b).startsWith(KEY);
    }

    /**
     * Bind an action to a code: the codes of the action from the same kind of device are replaced (the key by a key,
     * the button by a button), and the other actions lose that code.
     * 
     * @param bindings The bindings now.
     * @param action The action to bind.
     * @param code The code pressed.
     * @return The new bindings.
     */
    static Bindings rebind(Bindings bindings, Action action, int code)
    {
        final BindingsBuilder builder = new BindingsBuilder();
        builder.declare(action).bind(action, code);
        for (final Action other : Actions.LIST)
        {
            builder.declare(other);
            if (!bindings.contains(other))
            {
                continue;
            }
            for (final int existing : bindings.getCodes(other))
            {
                final boolean replaced = other.equals(action) && sameDevice(existing, code);
                if (!replaced && existing != code)
                {
                    builder.bind(other, existing);
                }
            }
        }
        return builder.build();
    }

    /**
     * Create the page.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The page.
     */
    static MenuPage create(MenuModel model, MenuNavigator navigator)
    {
        final int count = BOUND.size() + 2;
        final List<MenuRow> rows = new ArrayList<>();
        final MenuPage[] holder = new MenuPage[1];
        for (int i = 0; i < BOUND.size(); i++)
        {
            rows.add(bindRow(model, holder, i, MenuModel.rowY(i, count)));
        }
        final MenuRow reset = new MenuRow(() -> model.text("menu.reset-keys"), MenuModel.rowY(BOUND.size(), count));
        rows.add(reset.onActivate(() -> reset(model)));
        rows.add(MenuPages.done(model, navigator, MenuModel.rowY(BOUND.size() + 1, count)));
        holder[0] = MenuPages.settings(model, navigator, "menu.controls", rows);
        return holder[0];
    }

    /**
     * Create the row of an action.
     * 
     * @param model The model.
     * @param holder Holds the page, known when its rows are created.
     * @param index The index of the action in {@link #BOUND}.
     * @param y The vertical place, bitmap pixels.
     * @return The row.
     */
    private static MenuRow bindRow(MenuModel model, MenuPage[] holder, int index, int y)
    {
        final Action action = BOUND.get(index);
        final Supplier<String> value = () -> holder[0].isCapturing() && holder[0].getCursor() == index
                                             ? model.text("menu.press-key")
                                             : display(model.getOptions().getBindings(0), action);
        final MenuRow row = new MenuRow(() -> model.text(NAMES.get(index)), y).value(value);
        return row.onActivate(() -> holder[0].setCapture(code -> bind(model, action, code)));
    }

    /**
     * Bind an action to a button pressed, and tell the players.
     * 
     * @param model The model.
     * @param action The action.
     * @param code The code pressed.
     */
    private static void bind(MenuModel model, Action action, int code)
    {
        final Options options = model.getOptions();
        final List<Bindings> bindings = new ArrayList<>(options.bindings());
        if (bindings.isEmpty())
        {
            bindings.add(options.getBindings(0));
        }
        bindings.set(0, rebind(bindings.get(0), action, code));
        model.setBindings(bindings);
    }

    /**
     * Give the first player the bindings of the game back.
     * 
     * @param model The model.
     */
    private static void reset(MenuModel model)
    {
        final List<Bindings> bindings = new ArrayList<>(model.getOptions().bindings());
        if (bindings.isEmpty())
        {
            bindings.add(Actions.createDefaultBindings());
        }
        bindings.set(0, Actions.createDefaultBindings());
        model.setBindings(bindings);
    }
}
