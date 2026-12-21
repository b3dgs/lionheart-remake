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
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 51: a flutterer sent by the boss lying on the ground (docs/reference/specs/bosses.md, "Objects of boss 1",
 * 16162-16259). It hurts and can be hit. Its speed is fixed at its creation: {@value #SPEED_X} pixel per step to the
 * left whatever the side of the hero (the owner's recording of 1_e: left with the hero on its left, frames 962-996, and
 * on its right, frames 1120-1190 and 2288-2352), (hero y - {@value #ABOVE} - y) / {@value #DIVISOR} in y. With it an
 * overlay ({@code overlayEnemy}, in front) at the same place, with its flash: its tuft stands still from the creation
 * (frame 962), shrinks away from the hit (997-1017) and grows back at the leave (1197-1205). Hit: the effect
 * {@value HitCheck#SOUND_HIT}, a flash of {@value #FLASH} steps, it can no longer be hit nor hurt, the hero can
 * stand on it (1036-1084), and it stops for {@value #STOP} steps (997-1196); then it hurts again, cannot be stood on
 * nor hit, and leaves upwards at {@value #LEAVE} pixels per step with the same x speed (1197-1244).
 */
public final class Flutterer implements ActorBehaviour
{
    /** Name of the value of the type file: the enemy of the overlay. */
    public static final String OVERLAY = "overlayEnemy";
    /** Horizontal speed, pixels per step. */
    public static final int SPEED_X = 1;
    /** Height of the aim above the hero, pixels. */
    public static final int ABOVE = 50;
    /** Divisor of the vertical distance into a speed. */
    public static final int DIVISOR = 100;
    /** Flash of a hit, steps. */
    public static final int FLASH = 20;
    /** Stop after a hit, steps. */
    public static final int STOP = 200;
    /** Speed of the leave, pixels per step, upwards. */
    public static final int LEAVE = 2;
    /** Part of the chunk {@code move} of the overlay from the hit: the tuft shrinks away. */
    public static final int OVERLAY_HIT = 1;
    /** Part of the chunk {@code move} of the overlay from the leave: the tuft grows back. */
    public static final int OVERLAY_LEAVE = 2;

    /** Horizontal speed, pixels per step. */
    private double speedX;
    /** Vertical speed, pixels per step, downwards. */
    private double speedY;
    /** Steps of the stop left after the hit, -1 before it. */
    private int stopLeft = -1;
    /** The overlay, {@link World#NO_OBJECT} for none. */
    private long overlayId = World.NO_OBJECT;
    /** First step done: the speed is fixed. */
    private boolean started;

    /**
     * Create the behaviour.
     */
    public Flutterer()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE);
        actor.getAnimation().start(Chunks.MOVE);
    }

    /**
     * Fix the speed, to the left and towards the height of the hero, and create the overlay with its tuft standing.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void start(Actors actors, long id, Actor actor)
    {
        final int[] place = Brood.place(actors, id);
        speedX = -SPEED_X;
        final int heroY = Brood.heroY(actors, id, place[1] + ABOVE);
        speedY = (heroY - ABOVE - place[1]) / (double) DIVISOR;
        overlayId = Brood.create(actors, BossPart.get(actors).getKind(actor, OVERLAY), place[0], place[1], true);
        if (overlayId != World.NO_OBJECT)
        {
            actors.get(overlayId).getAnimation().start(Chunks.MOVE);
        }
        started = true;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (!started)
        {
            start(actors, id, actor);
        }
        actor.getAnimation().advance();
        if (actor.getFlashSteps() > 0)
        {
            actor.setFlashSteps(actor.getFlashSteps() - 1);
        }
        if (stopLeft < 0 && actor.getContacts().isGotHit())
        {
            actors.sound(id, HitCheck.SOUND_HIT);
            actor.setFlashSteps(FLASH);
            actor.setBits(Actor.WALKABLE);
            stopLeft = STOP;
            startOverlay(actors, OVERLAY_HIT);
        }
        double moveX = Scale.toMeters(speedX);
        double moveY = -Scale.toMeters(speedY);
        if (stopLeft > 0)
        {
            stopLeft--;
            moveX = 0.0;
            moveY = 0.0;
            if (stopLeft == 0)
            {
                actor.setBits(Actor.CHECKING | Actor.DAMAGING);
                speedY = -LEAVE;
                startOverlay(actors, OVERLAY_LEAVE);
            }
        }
        actor.setMotion(moveX, moveY);
        moveOverlay(actors, id, actor);
    }

    /**
     * Start a part of the chunk {@code move} of the overlay.
     * 
     * @param actors The actors of the play.
     * @param part The part.
     */
    private void startOverlay(Actors actors, int part)
    {
        if (overlayId != World.NO_OBJECT && actors.exists(overlayId))
        {
            actors.get(overlayId).getAnimation().start(Chunks.MOVE, part);
        }
    }

    /**
     * Keep the overlay at the place of the flutterer after this step, with its flash: the overlay gets the same flash
     * and lowers it in its own step, as the shell of the flying shell does (objects-swamp-tower.md, "Type 26: flying
     * shell", 6; bosses.md says nothing of the flash of the overlay), so it is not drawn whole over the silhouette of
     * the flutterer (owner's playtest of 2026-12-21).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void moveOverlay(Actors actors, long id, Actor actor)
    {
        if (overlayId != World.NO_OBJECT && actors.exists(overlayId))
        {
            final Transformable self = actors.getTransformable(id);
            actors.getTransformable(overlayId)
                  .setPosition(self.getX() + actor.getMotionX(), self.getY() + actor.getMotionY());
            actors.get(overlayId).setFlashSteps(actor.getFlashSteps());
        }
    }

    /**
     * Get the overlay.
     * 
     * @return The overlay, {@link World#NO_OBJECT} before the first step or for none.
     */
    public long getOverlay()
    {
        return overlayId;
    }

    /**
     * Tell if it was hit.
     * 
     * @return {@code true} from its hit on.
     */
    public boolean isHit()
    {
        return stopLeft >= 0;
    }

    /**
     * Get the vertical speed.
     * 
     * @return The speed, pixels per step, downwards.
     */
    public double getSpeedY()
    {
        return speedY;
    }
}
