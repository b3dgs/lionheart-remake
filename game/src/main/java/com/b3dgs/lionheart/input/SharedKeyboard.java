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

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.ActionKind;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.BindingsBuilder;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Player;

/**
 * The keyboard that several players share (docs/remake/versus.md, "Keys"). A device of the engine feeds the state of
 * one player only, so the keyboard stays with the first one, and his state has one more action for each action of the
 * other players ({@link PlayerBindings#PLAYED}), bound to their keys. {@link #read(List, int, ActionFrame)} gives each
 * player his actions of the step, from his own devices and from the shared keyboard: the rules see an
 * {@link ActionFrame} for each player and never know where it comes from.
 */
public final class SharedKeyboard
{
    /** The number of players who have keys on the keyboard, the first one included. */
    public static final int PLAYERS = 2;

    /** The actions of the other players in the state of the first one, by player from the second, then by action. */
    private static final List<List<Action>> SEATS = createSeats();

    /**
     * No instance.
     */
    private SharedKeyboard()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Create the actions of the other players in the state of the first one, numbered after those of the game.
     * 
     * @return The actions.
     */
    private static List<List<Action>> createSeats()
    {
        final List<List<Action>> seats = new ArrayList<>();
        int id = Actions.LIST.size();
        for (int player = 1; player < PLAYERS; player++)
        {
            final List<Action> seat = new ArrayList<>();
            for (final Action action : PlayerBindings.PLAYED)
            {
                seat.add(new Action(id, "player-" + (player + 1) + "-" + action.name(), ActionKind.DIGITAL));
                id++;
            }
            seats.add(List.copyOf(seat));
        }
        return List.copyOf(seats);
    }

    /**
     * Give the players their bindings, and the first one the keys of the others on his keyboard.
     * 
     * @param players The players, by index, at least one.
     * @param bindings The bindings of each player, by index, at least as many.
     */
    public static void bind(List<Player> players, List<Bindings> bindings)
    {
        for (int player = 1; player < players.size(); player++)
        {
            players.get(player).getState().setBindings(bindings.get(player));
        }
        players.get(0).getState().setBindings(join(bindings.subList(0, Math.min(players.size(), PLAYERS))));
    }

    /**
     * Join the keys of the players who share a keyboard.
     * 
     * @param bindings The bindings of each player, by index, at most {@value #PLAYERS}.
     * @return The bindings of the first player, with the actions of the others on their keys.
     */
    static Bindings join(List<Bindings> bindings)
    {
        final BindingsBuilder builder = new BindingsBuilder(bindings.get(0));
        for (int player = 1; player < bindings.size(); player++)
        {
            for (int i = 0; i < PlayerBindings.PLAYED.size(); i++)
            {
                final Action seat = SEATS.get(player - 1).get(i);
                builder.declare(seat);
                builder.bind(seat, PlayerBindings.getKeys(bindings.get(player), PlayerBindings.PLAYED.get(i)));
            }
        }
        return builder.build();
    }

    /**
     * Read the actions of a player in this step: those of his own devices, then those of his keys on the keyboard of
     * the first player.
     * 
     * @param players The players, by index, the state of the first one advanced and the one of the player too.
     * @param player The index of the player.
     * @param frame The actions of the player, replaced.
     */
    public static void read(List<Player> players, int player, ActionFrame frame)
    {
        final InputState own = players.get(player).getState();
        for (final Action action : Actions.LIST)
        {
            frame.setDigital(action, own.isDown(action), own.wasPressed(action), own.wasReleased(action));
        }
        final InputState keyboard = players.get(0).getState();
        if (player > 0 && player < PLAYERS)
        {
            for (int i = 0; i < PlayerBindings.PLAYED.size(); i++)
            {
                final Action seat = SEATS.get(player - 1).get(i);
                if (keyboard.getBindings().contains(seat))
                {
                    merge(frame, PlayerBindings.PLAYED.get(i), keyboard, seat);
                }
            }
        }
    }

    /**
     * Add an action of the shared keyboard to the one of the devices of a player. An edge that the devices hide, the
     * action held by them already or still, is not one.
     * 
     * @param frame The actions of the player.
     * @param action The action.
     * @param keyboard The state that has the keyboard.
     * @param seat The action of the player in this state.
     */
    private static void merge(ActionFrame frame, Action action, InputState keyboard, Action seat)
    {
        final boolean down = frame.isDown(action);
        final boolean held = down && !frame.wasPressed(action);
        final boolean pressed = frame.wasPressed(action) || keyboard.wasPressed(seat) && !held;
        final boolean releasedLast = frame.wasReleased(action) && !keyboard.isDown(seat);
        final boolean seatReleasedLast = keyboard.wasReleased(seat) && !down;
        frame.setDigital(action, down || keyboard.isDown(seat), pressed, releasedLast || seatReleasedLast);
    }
}
