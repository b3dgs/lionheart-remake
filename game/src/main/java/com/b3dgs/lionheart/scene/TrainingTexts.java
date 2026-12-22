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
package com.b3dgs.lionheart.scene;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.menu.LauncherKeys;
import com.b3dgs.lionheart.stage.StageHint;

/**
 * The texts of the hints of a stage, with the buttons the player chose in place of their placeholders: the keys of the
 * action for the first player, named as the panel of the keys of the launcher menu names them; the name of the action
 * itself on a touch device, and for an action without a key. With the option "1 button", the jump names up as well.
 */
final class TrainingTexts
{
    /** Start of the key of the name of an action in the strings files. */
    private static final String ACTION = "launcher.key.";
    /** Between the button of the jump and up. */
    private static final String OR = " / ";

    /** The texts of the game. */
    private final StringTable strings;
    /** The bindings of the first player. */
    private final Bindings bindings;
    /** {@code true} if up jumps too. */
    private final boolean jumpWithUp;
    /** {@code true} if the play has touch controls. */
    private final boolean touch;
    /** The texts already made. */
    private final Map<StageHint, String> texts = new HashMap<>();

    /**
     * Create the texts.
     * 
     * @param strings The texts of the game.
     * @param bindings The bindings of the first player.
     * @param jumpWithUp {@code true} if up jumps too (the option "1 button").
     * @param touch {@code true} on a device with touch controls.
     */
    TrainingTexts(StringTable strings, Bindings bindings, boolean jumpWithUp, boolean touch)
    {
        super();

        this.strings = strings;
        this.bindings = bindings;
        this.jumpWithUp = jumpWithUp;
        this.touch = touch;
    }

    /**
     * Create the texts from the services of a play, with the options of the player.
     * 
     * @param services The services.
     * @return The texts.
     */
    static TrainingTexts of(PlayServices services)
    {
        final Bindings bindings = services.saves() == null ? Actions.createDefaultBindings()
                                                           : services.saves().getOptions().getBindings(0);
        return new TrainingTexts(services.strings(), bindings, services.jumpWithUp(), services.touch() != null);
    }

    /**
     * Get the text of a hint.
     * 
     * @param hint The hint.
     * @return The text, its lines separated by a line feed.
     */
    String get(StageHint hint)
    {
        return texts.computeIfAbsent(hint, this::create);
    }

    /**
     * Create the text of a hint.
     * 
     * @param hint The hint.
     * @return The text.
     */
    private String create(StageHint hint)
    {
        final List<Action> actions = hint.actions();
        return strings.append(new StringBuilder(),
                              hint.text(),
                              actions.stream().map(this::getButton).toArray(CharSequence[]::new))
                      .toString();
    }

    /**
     * Get the name of the button of an action.
     * 
     * @param action The action.
     * @return The name, with the one of up for a jump that up starts too.
     */
    private String getButton(Action action)
    {
        final String name = getName(action);
        return jumpWithUp && action.equals(Actions.JUMP) ? name + OR + getName(Actions.UP) : name;
    }

    /**
     * Get the name of the keys of an action.
     * 
     * @param action The action.
     * @return The names of its keys, or the name of the action on a touch device and without a key.
     */
    private String getName(Action action)
    {
        final String keys = LauncherKeys.getText(bindings, action);
        return touch || LauncherKeys.NONE.equals(keys) ? strings.get(ACTION + action.name()) : keys;
    }
}
