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
package com.b3dgs.lionheart.actor.boss.weakpoint;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actors;

/**
 * The facts of the fight against the metal dragon shared by its head, its beam, its lantern and the scene
 * (docs/reference/specs/objects-castle-flight.md, "89 DracheHead", "101 Laterne"), one per play: what the scene tells
 * of the hero (he stands on the ground of the map, he hangs on a rope), the point 0 of the neck that places the beam,
 * and what the lantern asks of the scene: the forced scrolling of the retreat ({@code forceX}), the heroes without
 * ground ({@code noGround}) and the flash of the colours of the map.
 */
public final class DragonFight
{
    /** No colour written. */
    private static final int[] NONE = new int[0];

    /** The hero stands on the ground of the map, neither on an object nor jumping nor hanging. */
    private int grounded;
    /** The hero hangs on a rope. */
    private int onRope;
    /** Point 0 of the neck, x, pixels. */
    private int headX;
    /** Point 0 of the neck, y, pixels from the top of the map. */
    private int headY;
    /** {@code true} once the lantern gives the forced scrolling. */
    private boolean controlled;
    /** The forced scrolling asked by the lantern, 16.16 pixels by step. */
    private int forceX;
    /** The heroes have no ground. */
    private boolean noGround;
    /** The flash counter of the lantern: the colours of the map are those of the flash while it is odd. */
    private int flash;
    /** The colours of the flash, the registers from 0, 12-bit words {@code 0xRGB}, empty for none. */
    private int[] colours = NONE;
    /** The colours of the host of a network game, {@code null} in a play of this machine. */
    private int[] shown;
    /** The lantern, {@link World#NO_OBJECT} before it appears. */
    private long lantern = World.NO_OBJECT;

    /**
     * Get the facts of a play.
     *
     * @param actors The actors of the play.
     * @return The facts, one per play.
     */
    public static DragonFight get(Actors actors)
    {
        return actors.getShared(DragonFight.class, DragonFight::new);
    }

    /**
     * Create the facts.
     */
    private DragonFight()
    {
        super();
    }

    /**
     * Tell that the hero of a player neither stands on the ground of the map nor hangs, after his step.
     *
     * @param player The index of the player.
     */
    public void setLoose(int player)
    {
        grounded &= ~(1 << player);
        onRope &= ~(1 << player);
    }

    /**
     * Tell that the hero of a player stands on the ground of the map ({@code ground >= 0}), not on an object, not in
     * the air, not hanging.
     *
     * @param player The index of the player.
     */
    public void setGrounded(int player)
    {
        setLoose(player);
        grounded |= 1 << player;
    }

    /**
     * Tell that the hero of a player hangs on a rope or a ledge ({@code HANGING_ON_ROPE}).
     *
     * @param player The index of the player.
     */
    public void setOnRope(int player)
    {
        setLoose(player);
        onRope |= 1 << player;
    }

    /**
     * Tell if the hero of a player stands on the ground of the map.
     *
     * @param player The index of the player, {@link com.b3dgs.lionheart.core.Event#NONE} for none.
     * @return {@code true} if he does.
     */
    public boolean isGrounded(int player)
    {
        return player >= 0 && (grounded & 1 << player) != 0;
    }

    /**
     * Tell if the hero of a player hangs on a rope.
     *
     * @param player The index of the player, {@link com.b3dgs.lionheart.core.Event#NONE} for none.
     * @return {@code true} if he does.
     */
    public boolean isOnRope(int player)
    {
        return player >= 0 && (onRope & 1 << player) != 0;
    }

    /**
     * Set the point 0 of the neck.
     *
     * @param x The x, pixels.
     * @param y The y, pixels from the top of the map.
     */
    void setHead(int x, int y)
    {
        headX = x;
        headY = y;
    }

    /**
     * Get the x of the point 0 of the neck.
     *
     * @return The x, pixels.
     */
    public int getHeadX()
    {
        return headX;
    }

    /**
     * Get the y of the point 0 of the neck.
     *
     * @return The y, pixels from the top of the map.
     */
    public int getHeadY()
    {
        return headY;
    }

    /**
     * Ask for a forced scrolling and the ground of the heroes.
     *
     * @param forceX The speed, 16.16 pixels by step.
     * @param noGround {@code true} for no ground.
     */
    void setRetreat(int forceX, boolean noGround)
    {
        controlled = true;
        this.forceX = forceX;
        this.noGround = noGround;
    }

    /**
     * Tell if the lantern gives the forced scrolling: once it was first hit.
     *
     * @return {@code true} if it does.
     */
    public boolean isControlled()
    {
        return controlled;
    }

    /**
     * Get the forced scrolling asked by the lantern.
     *
     * @return The speed, 16.16 pixels by step.
     */
    public int getForceX()
    {
        return forceX;
    }

    /**
     * Tell if the heroes have no ground.
     *
     * @return {@code true} for no ground.
     */
    public boolean isNoGround()
    {
        return noGround;
    }

    /**
     * Restart the fight: the lantern gives neither the scrolling nor the ground until it is hit again, whatever it
     * asked when the last hero died.
     */
    public void restart()
    {
        controlled = false;
        forceX = 0;
        noGround = false;
    }

    /**
     * Start the lantern, without flash.
     *
     * @param lantern The lantern.
     * @param colours The colours it writes to the registers of the map during its flash, the registers from 0,
     *            12-bit words {@code 0xRGB}, empty for none.
     */
    void start(long lantern, int[] colours)
    {
        this.lantern = lantern;
        this.colours = colours.clone();
        flash = 0;
    }

    /**
     * Set the flash counter of the lantern.
     *
     * @param flash The counter.
     */
    void setFlash(int flash)
    {
        this.flash = flash;
    }

    /**
     * Tell if the colours of the map are those of the flash of the lantern in this step: its counter is odd.
     *
     * @return {@code true} for the colours of the flash.
     */
    public boolean isFlashColors()
    {
        return (flash & 1) != 0;
    }

    /**
     * Show the colours that the host of a network game writes, in a play that is never stepped.
     *
     * @param written The colours, as {@link #getFlashColours(Actors)} gives them.
     */
    public void show(int[] written)
    {
        shown = written.clone();
    }

    /**
     * Get the colours written to the registers of the map in this step. A lantern removed writes none.
     *
     * @param actors The actors of the play.
     * @return The colours of the flash, the registers from 0, 12-bit words {@code 0xRGB}, while
     *         {@link #isFlashColors()}; empty for the colours of the stage.
     */
    public int[] getFlashColours(Actors actors)
    {
        if (shown != null)
        {
            return shown.clone();
        }
        return isFlashColors() && actors.exists(lantern) ? colours.clone() : NONE;
    }
}
