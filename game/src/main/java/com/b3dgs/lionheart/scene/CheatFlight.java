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

import java.util.Arrays;

import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.panel.Prompt;

/**
 * The flight by the mouse of the cheat mode (game-loop.md, "Keys"): the heroes that fly, the move of the mouse of each
 * player and the place of each flying hero for the drawing between steps.
 */
final class CheatFlight
{
    /** Largest move of the mouse in a step, pixels (the counters are signed bytes). */
    static final int POINTER_MAX = 127;
    /** Smallest move of the mouse in a step, pixels. */
    static final int POINTER_MIN = -128;

    /** Move of a flying hero in a step by the pad of a touch screen, pixels on each axis. */
    static final int PAD_SPEED = 6;

    /** Flying by the mouse, by player. */
    private final boolean[] flying;
    /** Last place of the mouse, by player, pixels, {@link Double#NaN} for none. */
    private final double[] pointerX;
    /** Last place of the mouse, by player, pixels, y down, {@link Double#NaN} for none. */
    private final double[] pointerY;
    /** Part of a pixel of the motions of the mouse held not moved yet, by player, pixels. */
    private final double[] restX;
    /** Part of a pixel of the motions of the mouse held not moved yet, by player, pixels, y down. */
    private final double[] restY;
    /** Move of the mouse in the last step, by player, pixels. */
    private final int[] moveX;
    /** Move of the mouse in the last step, by player, pixels, y down. */
    private final int[] moveY;
    /** Place of a flying hero before the move of this step, by player, m: the start of his drawing between steps. */
    private final double[] fromX;
    /** Place of a flying hero before the move of this step, by player, m, y up. */
    private final double[] fromY;

    /**
     * Create the flight, nobody flying.
     * 
     * @param players The number of players.
     */
    CheatFlight(int players)
    {
        super();

        flying = new boolean[players];
        pointerX = new double[players];
        pointerY = new double[players];
        restX = new double[players];
        restY = new double[players];
        moveX = new int[players];
        moveY = new int[players];
        fromX = new double[players];
        fromY = new double[players];
        Arrays.fill(fromX, Double.NaN);
        Arrays.fill(fromY, Double.NaN);
        Arrays.fill(pointerX, Double.NaN);
        Arrays.fill(pointerY, Double.NaN);
    }

    /**
     * Forget who flies, at the start of the play of a new stage.
     */
    void land()
    {
        Arrays.fill(flying, false);
    }

    /**
     * End the flight of each hero.
     * 
     * @param play The play.
     */
    void end(StagePlay play)
    {
        for (int player = 0; player < flying.length; player++)
        {
            fly(play, player, false);
        }
    }

    /**
     * Start or end the flight of the hero of a player.
     *
     * @param play The play.
     * @param player The index of the player.
     * @param flight {@code true} to fly by the mouse.
     */
    void fly(StagePlay play, int player, boolean flight)
    {
        flying[player] = flight;
        moveX[player] = 0;
        moveY[player] = 0;
        final Hero hero = PlayCheats.getHero(play, player);
        if (hero != null)
        {
            hero.getSteed().setCheatFlight(flight);
        }
    }

    /**
     * Move a flying hero by the move of the mouse.
     *
     * @param play The play.
     * @param player The index of the player.
     */
    void move(StagePlay play, int player)
    {
        if (flying[player])
        {
            final Transformable place = play.getPlace(player);
            fromX[player] = place.getX();
            fromY[player] = place.getY();
            final double x = fromX[player] + Scale.toMeters(moveX[player]);
            final double y = fromY[player] - Scale.toMeters(moveY[player]);
            place.setPosition(x, y);
            place.setPreviousPosition(x, y);
        }
        moveX[player] = 0;
        moveY[player] = 0;
    }

    /**
     * Give each flying hero, after the step of the simulation, his place before the move of the mouse as his previous
     * place: the step starts from the place moved to, so that the collision sees no move, then the drawing between two
     * steps goes from the old place to the new one, as the camera does, instead of showing the hero ahead of the
     * scenery by the move of the step.
     *
     * @param play The play.
     */
    void moved(StagePlay play)
    {
        for (int player = 0; player < flying.length; player++)
        {
            if (flying[player] && !Double.isNaN(fromX[player]))
            {
                play.getPlace(player).setPreviousPosition(fromX[player], fromY[player]);
            }
            fromX[player] = Double.NaN;
            fromY[player] = Double.NaN;
        }
    }

    /**
     * Set the place of the mouse of a player in this step: its move since the last step, signed bytes, moves a flying
     * hero.
     *
     * @param player The index of the player.
     * @param x The horizontal place, pixels of the frame.
     * @param y The vertical place, pixels of the frame, y down.
     */
    void setPointer(int player, double x, double y)
    {
        restX[player] = 0.0;
        restY[player] = 0.0;
        if (!Double.isNaN(pointerX[player]))
        {
            moveX[player] = clamp(Math.round(x - pointerX[player]));
            moveY[player] = clamp(Math.round(y - pointerY[player]));
        }
        pointerX[player] = x;
        pointerY[player] = y;
    }

    /**
     * Set the motion of the mouse held in the window of a player in this step ({@link PlayPointer}): it moves a flying
     * hero by whole pixels, signed bytes, the parts of a pixel kept for the next step. The place of the mouse is
     * forgotten: the next {@link #setPointer(int, double, double)} moves nothing.
     *
     * @param player The index of the player.
     * @param x The horizontal motion, pixels of the frame.
     * @param y The vertical motion, pixels of the frame, y down.
     */
    void setMotion(int player, double x, double y)
    {
        final long whole = Math.round(restX[player] + x);
        final long wholeY = Math.round(restY[player] + y);
        restX[player] += x - whole;
        restY[player] += y - wholeY;
        moveX[player] = clamp(whole);
        moveY[player] = clamp(wholeY);
        pointerX[player] = Double.NaN;
        pointerY[player] = Double.NaN;
    }

    /**
     * Keep a move of the mouse in a signed byte.
     *
     * @param move The move, pixels.
     * @return The move kept, pixels.
     */
    private static int clamp(long move)
    {
        return Math.clamp(move, POINTER_MIN, POINTER_MAX);
    }

    /**
     * Read the mouse of the first player, the other ones have none: on a desktop it is held in the window while his
     * hero flies by it and no prompt is shown ({@link PlayPointer}; the pause and the quit dialogue free it), and its
     * motion moves the hero; else its place.
     *
     * @param play The play.
     * @param player The index of the player.
     * @param state The input of the player, advanced.
     * @param pointer The mouse held of the desktop, {@code null} for none.
     */
    void readPointer(StagePlay play, int player, InputState state, PlayPointer pointer)
    {
        final boolean holder = player == 0 && pointer != null;
        if (holder)
        {
            pointer.hold(flying[0] && play.getPrompt() == Prompt.NONE);
        }
        if (holder && pointer.isHeld())
        {
            final int density = play.getView(player).getDensity();
            setMotion(player, pointer.takeX() / density, pointer.takeY() / density);
        }
        else if (player == 0)
        {
            final double density = play.getView(player).getDensity();
            setPointer(player, state.getPointerX(0) / density, state.getPointerY(0) / density);
        }
    }

    /**
     * Read the directions of the first player in place of a mouse, for a touch screen: a flying hero moves by them.
     *
     * @param input The actions of the player in this step.
     */
    void readPad(ActionFrame input)
    {
        final double x = toNumber(input.isDown(Actions.RIGHT)) - toNumber(input.isDown(Actions.LEFT));
        final double y = toNumber(input.isDown(Actions.DOWN)) - toNumber(input.isDown(Actions.UP));
        setMotion(0, x * PAD_SPEED, y * PAD_SPEED);
    }

    /**
     * Get a direction as a number.
     *
     * @param held {@code true} if held.
     * @return 1 if held, else 0.
     */
    private static double toNumber(boolean held)
    {
        return held ? 1.0 : 0.0;
    }

    /**
     * Tell whether the hero of a player flies by the mouse.
     *
     * @param player The index of the player.
     * @return {@code true} while flying.
     */
    boolean isFlying(int player)
    {
        return flying[player];
    }
}
