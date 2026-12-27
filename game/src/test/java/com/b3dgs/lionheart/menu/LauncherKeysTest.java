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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.BindingsBuilder;
import com.b3dgs.lionengine.input.GamepadAxis;
import com.b3dgs.lionengine.input.GamepadButton;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.PlayerBindings;

/**
 * Test {@link LauncherKeys}.
 */
final class LauncherKeysTest
{
    /**
     * Test the keys shown: the names of the keys of an action, without the buttons of the pad.
     */
    @Test
    void testNames()
    {
        final Bindings defaults = Actions.createDefaultBindings();

        assertEquals("LEFT", LauncherKeys.getText(defaults, Actions.LEFT));
        assertEquals("CTRL RIGHT", LauncherKeys.getText(defaults, Actions.ATTACK), "one side keeps its name");
        assertEquals("CTRL LEFT", LauncherKeys.getText(defaults, Actions.CONTROL));
        assertEquals("CTRL",
                     LauncherKeys.getText(new BindingsBuilder(defaults).bind(Actions.ATTACK, Key.CONTROL_LEFT).build(),
                                          Actions.ATTACK),
                     "its two sides in one name");
        assertEquals("ESCAPE", LauncherKeys.getText(defaults, Actions.BACK));
        assertEquals("PAGE DOWN", LauncherKeys.getName(Key.PAGE_DOWN));
        assertEquals("MINUS", LauncherKeys.getName(Key.MINUS), "a word, not a sign");
        assertEquals("EQUAL", LauncherKeys.getName(Key.EQUAL));
        assertEquals("NUM ADD", LauncherKeys.getName(Key.NUMPAD_ADD));
        assertEquals("NUM SUBTRACT", LauncherKeys.getName(Key.NUMPAD_SUBTRACT));
        assertEquals("LB", LauncherKeys.getName(GamepadButton.LEFT_SHOULDER));
        assertEquals("RB", LauncherKeys.getName(GamepadButton.RIGHT_SHOULDER));
        assertEquals("LS", LauncherKeys.getName(GamepadButton.LEFT_STICK));
        assertEquals("RS", LauncherKeys.getName(GamepadButton.RIGHT_STICK));
        assertEquals("LT", LauncherKeys.getName(GamepadAxis.LEFT_TRIGGER));
        assertEquals("RT", LauncherKeys.getName(GamepadAxis.RIGHT_TRIGGER));
        assertTrue(LauncherKeys.isKey(Key.A));
        assertFalse(LauncherKeys.isKey(GamepadButton.A));
        assertFalse(LauncherKeys.isKey(PointerButton.LEFT));
        assertFalse(LauncherKeys.isKey(InputState.NO_CODE));
        assertEquals(8, LauncherKeys.ACTIONS.size());
    }

    /**
     * Test a key given to an action: it replaces the keys of the action, the button of the pad stays, and every other
     * action keeps its buttons.
     */
    @Test
    void testBind()
    {
        final Bindings defaults = Actions.createDefaultBindings();
        final Bindings bound = LauncherKeys.bind(defaults, Actions.JUMP, Key.W);

        assertArrayEquals(new int[]
        {
            GamepadButton.A, Key.W
        }, bound.getCodes(Actions.JUMP));
        assertEquals("W", LauncherKeys.getText(bound, Actions.JUMP));
        for (final Action action : Actions.LIST)
        {
            if (!action.equals(Actions.JUMP))
            {
                assertEquals(defaults.contains(action), bound.contains(action), action.name());
                if (defaults.contains(action))
                {
                    assertArrayEquals(defaults.getCodes(action), bound.getCodes(action), action.name());
                }
            }
        }
        assertThrows(IllegalArgumentException.class,
                     () -> LauncherKeys.bind(defaults, Actions.JUMP, PointerButton.LEFT));
        assertThrows(IllegalArgumentException.class,
                     () -> LauncherKeys.bind(defaults, Actions.LEFT, GamepadAxis.LEFT_X));
    }

    /**
     * Test a button of the gamepad given to an action: it replaces the buttons of the action and is taken from the
     * action that had it; the keys and the stick that moves stay; a trigger is a button.
     */
    @Test
    void testButtons()
    {
        final Bindings defaults = Actions.createDefaultBindings();
        assertEquals("LEFT / PAD LEFT", LauncherKeys.getFullText(defaults, Actions.LEFT));
        assertEquals("CTRL RIGHT / X", LauncherKeys.getFullText(defaults, Actions.ATTACK));
        assertEquals("PAGE DOWN / -", LauncherKeys.getFullText(defaults, Actions.HELP));

        final Bindings bound = LauncherKeys.bind(defaults, Actions.JUMP, GamepadButton.X);
        assertEquals("SPACE / X", LauncherKeys.getFullText(bound, Actions.JUMP));
        assertEquals("CTRL RIGHT / -", LauncherKeys.getFullText(bound, Actions.ATTACK));
        assertEquals("SPACE / A",
                     LauncherKeys.getFullText(LauncherKeys.bind(defaults, Actions.JUMP, GamepadButton.A),
                                              Actions.JUMP),
                     "the button it had");

        final Bindings trigger = LauncherKeys.bind(defaults, Actions.ATTACK, GamepadAxis.RIGHT_TRIGGER);
        assertEquals("CTRL RIGHT / RT", LauncherKeys.getFullText(trigger, Actions.ATTACK));

        final Bindings left = LauncherKeys.bind(defaults, Actions.LEFT, GamepadButton.LEFT_SHOULDER);
        assertEquals("LEFT / LB", LauncherKeys.getFullText(left, Actions.LEFT));
        assertEquals(-1, left.getSign(Actions.LEFT, GamepadAxis.LEFT_X), "the stick still moves");
        assertTrue(PlayerBindings.isButton(GamepadButton.START));
        assertFalse(PlayerBindings.isButton(GamepadAxis.LEFT_Y));
        assertFalse(PlayerBindings.isButton(Key.A));
        assertFalse(PlayerBindings.isButton(InputState.NO_CODE));
    }

    /**
     * Test a key that another action of the play has: it is taken from it, which shows no key; a key of the cheat mode
     * stays to its action too, as the original has it.
     */
    @Test
    void testTaken()
    {
        final Bindings defaults = Actions.createDefaultBindings();
        final Bindings bound = LauncherKeys.bind(defaults, Actions.JUMP, Key.LEFT);

        assertEquals("LEFT", LauncherKeys.getText(bound, Actions.JUMP));
        assertEquals(LauncherKeys.NONE, LauncherKeys.getText(bound, Actions.LEFT));
        assertArrayEquals(new int[]
        {
            GamepadButton.DPAD_LEFT, GamepadAxis.LEFT_X
        }, bound.getCodes(Actions.LEFT), "its button and its stick of the gamepad stay");

        final Bindings cheat = LauncherKeys.bind(defaults, Actions.JUMP, Key.S);
        assertArrayEquals(defaults.getCodes(Actions.SOUND_TEST), cheat.getCodes(Actions.SOUND_TEST));
        assertEquals("S", LauncherKeys.getText(cheat, Actions.JUMP));

        final Bindings same = LauncherKeys.bind(defaults, Actions.JUMP, Key.SPACE);
        assertEquals("SPACE", LauncherKeys.getText(same, Actions.JUMP));
    }

    /**
     * Test the back key of an Android device: it is not shown, stays to the back action when a key is given to it, and
     * cannot be given to another action: bound to no action it closes the game.
     */
    @Test
    void testBackKey()
    {
        final Bindings defaults = Actions.createDefaultBindings();
        assertFalse(LauncherKeys.isKey(Key.BACK));
        assertEquals("ESCAPE", LauncherKeys.getText(defaults, Actions.BACK));

        final Bindings bound = LauncherKeys.bind(defaults, Actions.BACK, Key.B);
        assertEquals("B", LauncherKeys.getText(bound, Actions.BACK));
        assertArrayEquals(new int[]
        {
            Key.BACK, GamepadButton.BACK, Key.B
        }, bound.getCodes(Actions.BACK));
        assertThrows(IllegalArgumentException.class, () -> LauncherKeys.bind(defaults, Actions.JUMP, Key.BACK));
    }
}
