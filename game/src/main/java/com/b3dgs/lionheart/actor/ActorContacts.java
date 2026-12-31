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
package com.b3dgs.lionheart.actor;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.core.Event;

/**
 * What touched an actor (docs/reference/specs/objects.md, "From a stroke to the reaction"): the contact of a hero
 * ({@code COLLISION}), his head from below ({@code geg_headBang}), a hero standing on it and the stroke of a sword
 * ({@code GOT_HIT}). What happens in a step is seen by the behaviour in the next step: {@link #latch()} at the start of
 * each step makes it seen.
 */
public final class ActorContacts
{
    /** Player whose hero touched it at the last test, seen in this step, {@link Event#NONE} for none. */
    private int contact = Event.NONE;
    /** Player whose hero touches it in this step, seen in the next step. */
    private int contactNext = Event.NONE;
    /** {@code true} if the hero touching it hit it with his head. */
    private boolean headBang;
    /** {@code true} if the hero touching it hits it with his head, seen in the next step. */
    private boolean headBangNext;
    /** Players whose heroes stand on it, one bit by player. */
    private int standing;
    /** Top of its box at the start of the step, meters. */
    private double standTop;
    /** {@code true} if a stroke hit it at the last test ({@code GOT_HIT}). */
    private boolean gotHit;
    /** {@code true} if a stroke hits it in this step, seen in the next step. */
    private boolean gotHitNext;
    /** Strength of the stroke seen. */
    private int strength;
    /** Strength of the stroke of this step. */
    private int strengthNext;
    /** Way of the push of the stroke seen: {@link Actor#RIGHT} or {@link Actor#LEFT}. */
    private int way = Actor.RIGHT;
    /** Way of the push of the stroke of this step. */
    private int wayNext = Actor.RIGHT;
    /** Hero who gave the stroke seen, {@link World#NO_OBJECT} if unknown. */
    private long striker = World.NO_OBJECT;
    /** Hero who gives the stroke of this step. */
    private long strikerNext = World.NO_OBJECT;

    /**
     * Create the contacts in the reset state: none.
     */
    ActorContacts()
    {
        super();
    }

    /**
     * Get the player whose hero touched it at the last test ({@code COLLISION}).
     * 
     * @return The index of the player, {@link Event#NONE} for none.
     */
    public int getContact()
    {
        return contact;
    }

    /**
     * Tell if a hero touched it at the last test.
     * 
     * @return {@code true} on a contact.
     */
    public boolean isTouched()
    {
        return contact != Event.NONE;
    }

    /**
     * Tell if the hero touching it hit it with his head ({@code geg_headBang}), valid with a contact.
     * 
     * @return {@code true} if he came from below.
     */
    public boolean isHeadBang()
    {
        return headBang;
    }

    /**
     * Get the first player whose hero stands on it.
     * 
     * @return The index of the player, {@link Event#NONE} for none.
     */
    public int getStanding()
    {
        return standing == 0 ? Event.NONE : Integer.numberOfTrailingZeros(standing);
    }

    /**
     * Get the players whose heroes stand on it.
     * 
     * @return One bit by player.
     */
    int getStanders()
    {
        return standing;
    }

    /**
     * Tell if the hero of a player stands on it.
     * 
     * @param player The index of the player.
     * @return {@code true} if he stands on it.
     */
    public boolean isStoodOnBy(int player)
    {
        return (standing & 1 << player) != 0;
    }

    /**
     * Tell if a hero stands on it.
     * 
     * @return {@code true} if one stands on it.
     */
    public boolean isStoodOn()
    {
        return standing != 0;
    }

    /**
     * Tell if a stroke hit it at the last test ({@code GOT_HIT}).
     * 
     * @return {@code true} if it was hit.
     */
    public boolean isGotHit()
    {
        return gotHit;
    }

    /**
     * Get the strength of the stroke that hit it ({@code currHitStrength}).
     * 
     * @return The strength, valid with {@link #isGotHit()}.
     */
    public int getStrength()
    {
        return strength;
    }

    /**
     * Get the way of the push of the stroke that hit it.
     * 
     * @return {@link Actor#RIGHT} or {@link Actor#LEFT}, valid with {@link #isGotHit()}.
     */
    public int getWay()
    {
        return way;
    }

    /**
     * Get the hero who gave the stroke that hit it.
     * 
     * @return The object of the hero, valid with {@link #isGotHit()}, {@link World#NO_OBJECT} if unknown.
     */
    public long getStriker()
    {
        return striker;
    }

    /**
     * Record a stroke in this step: the behaviour sees it in the next step. {@link Actor#strike(int, int, long)} tells
     * whether the actor can be hit.
     * 
     * @param strength The strength of the stroke, positive.
     * @param way The way the hero pushes it: {@link Actor#RIGHT} or {@link Actor#LEFT}.
     * @param hero The hero who strikes, {@link World#NO_OBJECT} if unknown.
     */
    void strike(int strength, int way, long hero)
    {
        strikerNext = hero;
        gotHitNext = true;
        strengthNext = strength;
        wayNext = way;
    }

    /**
     * Record the contact of a hero in this step: the behaviour sees it in the next step.
     * 
     * @param player The index of the player.
     * @param head {@code true} if the hero hits it with his head, from below.
     */
    void touch(int player, boolean head)
    {
        if (contactNext == Event.NONE)
        {
            contactNext = player;
            headBangNext = head;
        }
    }

    /**
     * Keep the top of its box at the start of a step: a hero standing there stands on it while it sinks or moves.
     * 
     * @param top The top, meters.
     */
    void setStandTop(double top)
    {
        standTop = top;
    }

    /**
     * Get the top of its box at the start of the step.
     * 
     * @return The top, meters.
     */
    double getStandTop()
    {
        return standTop;
    }

    /**
     * Set the players whose heroes stand on it.
     * 
     * @param players One bit by player, 0 for none.
     */
    void setStanding(int players)
    {
        standing = players;
    }

    /**
     * Start a step: the contacts and strokes of the last step are seen.
     */
    void latch()
    {
        contact = contactNext;
        headBang = headBangNext;
        contactNext = Event.NONE;
        headBangNext = false;
        gotHit = gotHitNext;
        strength = strengthNext;
        way = wayNext;
        striker = strikerNext;
        gotHitNext = false;
    }

    /**
     * Put the contacts and the strokes back in their reset state.
     */
    void reset()
    {
        contact = Event.NONE;
        contactNext = Event.NONE;
        headBang = false;
        headBangNext = false;
        standing = 0;
        gotHit = false;
        gotHitNext = false;
        strength = 0;
        strengthNext = 0;
        way = Actor.RIGHT;
        wayNext = Actor.RIGHT;
        striker = World.NO_OBJECT;
        strikerNext = World.NO_OBJECT;
    }
}
