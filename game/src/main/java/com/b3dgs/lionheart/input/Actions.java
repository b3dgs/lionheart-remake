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

import java.util.List;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionKind;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.BindingsBuilder;
import com.b3dgs.lionengine.input.GamepadButton;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.Player;

/**
 * The actions of a player: the only input the rules of the game read, never a key or a button. Each player has his own
 * bindings over these actions, his own devices and his own {@link com.b3dgs.lionengine.input.InputState}, advanced
 * once per step by the scene that runs ({@link com.b3dgs.lionheart.core.Simulation} during a play).
 * 
 * <p>
 * The menus use the same actions: the directions to move, {@link #ATTACK} to confirm, {@link #BACK} to leave. The jump
 * is its own action, so that the options can give it to up or to a button (requirement P5).
 */
public final class Actions
{
    /** Move left. */
    public static final Action LEFT = new Action(0, "left", ActionKind.DIGITAL);
    /** Move right. */
    public static final Action RIGHT = new Action(1, "right", ActionKind.DIGITAL);
    /** Look up, climb, jump when the options say so. */
    public static final Action UP = new Action(2, "up", ActionKind.DIGITAL);
    /** Crouch, go down. */
    public static final Action DOWN = new Action(3, "down", ActionKind.DIGITAL);
    /** Jump. */
    public static final Action JUMP = new Action(4, "jump", ActionKind.DIGITAL);
    /** Strike with the sword, confirm in a menu: the fire button of the original. */
    public static final Action ATTACK = new Action(5, "attack", ActionKind.DIGITAL);
    /** Pause and resume. */
    public static final Action PAUSE = new Action(6, "pause", ActionKind.DIGITAL);
    /** Leave a menu, ask to quit. */
    public static final Action BACK = new Action(7, "back", ActionKind.DIGITAL);
    /** Every action, by id. */
    public static final List<Action> LIST = List.of(LEFT, RIGHT, UP, DOWN, JUMP, ATTACK, PAUSE, BACK);

    /**
     * Create the bindings of a player before the options give his own: the arrows and the pad, space and A to jump,
     * control and X to strike, P and start to pause, escape and back to leave.
     * 
     * @return The default bindings.
     */
    public static Bindings createDefaultBindings()
    {
        return new BindingsBuilder().bind(LEFT, Key.LEFT)
                                    .bind(LEFT, GamepadButton.DPAD_LEFT)
                                    .bind(RIGHT, Key.RIGHT)
                                    .bind(RIGHT, GamepadButton.DPAD_RIGHT)
                                    .bind(UP, Key.UP)
                                    .bind(UP, GamepadButton.DPAD_UP)
                                    .bind(DOWN, Key.DOWN)
                                    .bind(DOWN, GamepadButton.DPAD_DOWN)
                                    .bind(JUMP, Key.SPACE)
                                    .bind(JUMP, GamepadButton.A)
                                    .bind(ATTACK, Key.CONTROL_LEFT)
                                    .bind(ATTACK, GamepadButton.X)
                                    .bind(PAUSE, Key.P)
                                    .bind(PAUSE, GamepadButton.START)
                                    .bind(BACK, Key.ESCAPE)
                                    .bind(BACK, GamepadButton.BACK)
                                    .build();
    }

    /**
     * Create the players of a game, each with the default bindings and no device yet.
     * 
     * @param count The number of players.
     * @return The players, by index.
     * @throws IllegalArgumentException If the count is not positive.
     */
    public static List<Player> createPlayers(int count)
    {
        if (count < 1)
        {
            throw new IllegalArgumentException("At least one player: " + count);
        }
        final Player[] players = new Player[count];
        for (int i = 0; i < count; i++)
        {
            players[i] = new Player(createDefaultBindings());
        }
        return List.of(players);
    }

    /**
     * Private constructor.
     */
    private Actions()
    {
        throw new UnsupportedOperationException();
    }
}
