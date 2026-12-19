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
package com.b3dgs.lionheart.actor.boss.brood;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossPart;

/**
 * The two boxes that follow the boss of the swamp: the platform on its back, that can be stood on, and the hit box
 * under it, that hurts.
 */
final class BroodBoxes
{
    /** Hits that close the platform after the lift. */
    private static final int LIFT_HITS = 2;

    /** The platform. */
    private long platform = World.NO_OBJECT;
    /** The hit box under it. */
    private long hitBox = World.NO_OBJECT;
    /** The platform can be stood on. */
    private boolean open;
    /** The hit box hurts. */
    private boolean hurts;
    /** The hero stood on the platform during the lift. */
    private boolean stood;
    /** Hits before the platform closes after the lift. */
    private int hits;

    /**
     * Create the boxes, none.
     */
    BroodBoxes()
    {
        super();
    }

    /**
     * Create the platform and the hit box.
     * 
     * @param actors The actors of the play.
     * @param id The boss.
     * @param actor Its trait.
     * @param x The x of the boss, pixels.
     * @param y The y of the boss, pixels.
     */
    void create(Actors actors, long id, Actor actor, int x, int y)
    {
        final BossPart part = BossPart.get(actors);
        platform = createBox(actors, id, part.getKind(actor, BroodBoss.PLATFORM), x, y);
        hitBox = createBox(actors, id, part.getKind(actor, BroodBoss.HIT_BOX), x, y);
    }

    /**
     * Create a box that follows the boss, at its offset.
     * 
     * @param actors The actors of the play.
     * @param id The boss.
     * @param kind The kind of the box, its value {@code offset} its place from the boss.
     * @param x The x of the boss, pixels.
     * @param y The y of the boss, pixels.
     * @return The box, {@link World#NO_OBJECT} without kind.
     */
    private static long createBox(Actors actors, long id, ActorKind kind, int x, int y)
    {
        if (kind == null)
        {
            return World.NO_OBJECT;
        }
        final int[] offset = kind.getInts("offset");
        final int dx = offset.length == 2 ? offset[0] : 0;
        final int dy = offset.length == 2 ? offset[1] : 0;
        final long box = Brood.create(actors, kind, (double) x + dx, (double) y + dy, false);
        if (box != World.NO_OBJECT && actors.get(box).getBehaviour() instanceof final FollowingBox following)
        {
            following.follow(actors, box, id);
        }
        return box;
    }

    /**
     * Give the bits of the boxes: walkable while the platform is open, hurting while the hit box hurts.
     * 
     * @param actors The actors of the play.
     */
    void drive(Actors actors)
    {
        if (platform != World.NO_OBJECT && actors.exists(platform))
        {
            actors.get(platform).setBits(open ? Actor.WALKABLE : 0);
        }
        if (hitBox != World.NO_OBJECT && actors.exists(hitBox))
        {
            actors.get(hitBox).setBits(hurts ? Actor.CHECKING | Actor.DAMAGING : 0);
        }
    }

    /**
     * Start the lift: the hero has not stood on the platform, {@value #LIFT_HITS} hits close it.
     */
    void startLift()
    {
        stood = false;
        hits = LIFT_HITS;
    }

    /**
     * Take a hit of the boss: the platform closes after the hits of the lift.
     */
    void hit()
    {
        hits--;
        if (hits <= 0)
        {
            open = false;
        }
    }

    /**
     * Tell if the hero stands on the platform, and remember it.
     * 
     * @param actors The actors of the play.
     * @return {@code true} if he stands on it.
     */
    boolean checkStanding(Actors actors)
    {
        final boolean standing = platform != World.NO_OBJECT
                                 && actors.exists(platform)
                                 && actors.get(platform).getContacts().isStoodOn();
        if (standing)
        {
            stood = true;
        }
        return standing;
    }

    /**
     * Tell if the hero stood on the platform during the lift.
     * 
     * @return {@code true} if he did.
     */
    boolean hasStood()
    {
        return stood;
    }

    /**
     * Open or close the platform.
     * 
     * @param value {@code true} to open it.
     */
    void setOpen(boolean value)
    {
        open = value;
    }

    /**
     * Make the hit box hurt or not.
     * 
     * @param value {@code true} to hurt.
     */
    void setHurts(boolean value)
    {
        hurts = value;
    }

    /**
     * Tell if the platform can be stood on.
     * 
     * @return {@code true} if open.
     */
    boolean isOpen()
    {
        return open;
    }

    /**
     * Tell if the hit box hurts.
     * 
     * @return {@code true} if it hurts.
     */
    boolean isHurting()
    {
        return hurts;
    }

    /**
     * Get the platform.
     * 
     * @return The object, {@link World#NO_OBJECT} for none.
     */
    long getPlatform()
    {
        return platform;
    }
}
