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
package com.b3dgs.lionheart.actor.scroller;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.part.PassivePart;

/**
 * The facts of the flight of one rider, shared by his dragon, its parts and its fire balls
 * (docs/reference/specs/objects-castle-flight.md, "State", "82 Flugdrache", "86 FireBall"): the orders of his joystick
 * ({@code flying_up}, {@code flying_down}) the scene gives after each step, so the dragon obeys them one step later;
 * the fire ball tested in this step ({@code whatFireball}); whether the saddle carries the hero and its
 * {@code dracheOffset}, which the scene gives to the hero and to the camera.
 * 
 * <p>
 * The dragon steps before its parts, so what it tells of its saddle is the one of the step before; the scene reads the
 * {@code dracheOffset} of the saddle again after the actors moved ({@link #readSaddle(Actors)}): in the original the
 * saddle sets it in the step of the objects, before the hero and the camera of the same step (camera-display.md,
 * "Order"), so the vertical camera of a hero carried by the bobbing saddle does not move.
 */
public final class FlightRider
{
    /** Order up of the joystick. */
    private boolean up;
    /** Order down of the joystick. */
    private boolean down;
    /** The fire ball tested in this step, 0 to 2. */
    private int tested;
    /** The saddle carries the hero. */
    private boolean carried;
    /** The {@code dracheOffset} of the saddle, pixels. */
    private int drop;
    /** {@code true} if the dragon stops its rider at the metal dragon, for his next step. */
    private boolean halting;
    /** Top of the screen ({@code screenY}) the rider is shown in, m, y upwards. */
    private double screenTop;
    /** The saddle, {@link World#NO_OBJECT} for none. */
    private long saddle = World.NO_OBJECT;

    /**
     * Create the facts of a rider: no order, the fire ball 0, not carried.
     */
    FlightRider()
    {
        super();
    }

    /**
     * Set the orders of the joystick for the next step of the dragon (hero.md, "8. Flight").
     * 
     * @param up {@code true} for up.
     * @param down {@code true} for down, which wins.
     */
    public void setOrders(boolean up, boolean down)
    {
        this.up = up;
        this.down = down;
    }

    /**
     * Set whether the dragon stops its rider at the metal dragon, for his next step (objects-castle-flight.md, "82
     * Flugdrache", 2).
     * 
     * @param halting {@code true} if it stops him.
     */
    void setHalting(boolean halting)
    {
        this.halting = halting;
    }

    /**
     * Tell whether the dragon stops its rider at the metal dragon: his {@code speedX} is 0 at his next step unless his
     * joystick is to the left.
     * 
     * @return {@code true} if it stops him.
     */
    public boolean isHalting()
    {
        return halting;
    }

    /**
     * Set the top of the screen ({@code screenY}) of the camera that shows him, after the cameras moved.
     * 
     * @param screenTop The top, m, y upwards.
     */
    public void setScreenTop(double screenTop)
    {
        this.screenTop = screenTop;
    }

    /**
     * Get the top of the screen ({@code screenY}) of the camera that shows him.
     * 
     * @return The top, m, y upwards.
     */
    double getScreenTop()
    {
        return screenTop;
    }

    /**
     * Tell the order up.
     * 
     * @return {@code true} for up.
     */
    public boolean isUp()
    {
        return up;
    }

    /**
     * Tell the order down.
     * 
     * @return {@code true} for down.
     */
    public boolean isDown()
    {
        return down;
    }

    /**
     * Go to the next fire ball tested ({@code whatFireball}: 0, 1, 2, 0...).
     */
    void nextTested()
    {
        tested = (tested + 1) % Flight.FIRE_BALLS;
    }

    /**
     * Get the fire ball tested against the enemies in this step.
     * 
     * @return Its number, 0 to 2.
     */
    public int getTested()
    {
        return tested;
    }

    /**
     * Set what the saddle tells.
     * 
     * @param saddle The saddle.
     * @param carried {@code true} if the hero stood on it at its last picture.
     * @param drop Its {@code dracheOffset}, pixels.
     */
    void setSaddle(long saddle, boolean carried, int drop)
    {
        this.saddle = saddle;
        this.carried = carried;
        this.drop = drop;
    }

    /**
     * Read the {@code dracheOffset} of the saddle after the actors moved in this step, kept as it is without a saddle.
     * Whether it carries the hero stays the one the dragon told, one step later.
     * 
     * @param actors The actors of the play.
     */
    public void readSaddle(Actors actors)
    {
        if (saddle != World.NO_OBJECT
            && actors.exists(saddle)
            && actors.get(saddle).getBehaviour() instanceof final PassivePart part)
        {
            drop = part.getDracheOffset();
        }
    }

    /**
     * Tell whether the saddle carries the hero: he flies, in a boss part ({@code flying}).
     * 
     * @return {@code true} if carried.
     */
    public boolean isCarried()
    {
        return carried;
    }

    /**
     * Get the {@code dracheOffset} of the saddle: the drop of the vertical camera of the flight.
     * 
     * @return The offset, pixels.
     */
    public int getDrop()
    {
        return drop;
    }
}
