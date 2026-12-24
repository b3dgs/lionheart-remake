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
package com.b3dgs.lionheart.actor.ambush;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorBox;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 105, a type of the remake alone: walks to and fro between the two ends of its walk, and strikes when the hero
 * is in front of it (docs/remake/desert.md, "Striker"). Its contact hurts; its sting, an object of its
 * set, hurts on one picture of the strike only. A hit takes the strength of the stroke and does not push it, so that
 * it never leaves its walk; the last hit kills it after 5 steps of flash, then it explodes. It keeps the height of its
 * record: its walk is flat ground.
 *
 * <p>
 * Parameter 1: the speed, 100 for 1 pixel per step; 2 and 3: the left and the right ends of its walk, the x of its
 * middle in pixels from the left of the map; it goes to the left first; 4: the reach, the pixels from its middle to the
 * middle of the hero in front of it at which it strikes; 5: the hit points. Values of the type file:
 * {@value #STING_ENEMY}, the object of the set of the sting (type 25, no picture), put at its place, its box the place
 * of the sting looking left, mirrored looking right; {@value #STING_PICTURE}, the picture of the strike, from 0, on
 * which the sting hurts. Parts of {@code move} and of
 * {@code atck}: 0 to the right, 1 to the left.
 */
public final class Striker implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of the sting. */
    public static final String STING_ENEMY = "stingEnemy";
    /** Name of the value of the type file: the picture of the strike on which the sting hurts. */
    public static final String STING_PICTURE = "stingPicture";
    /** Highest distance between the feet of the hero and its feet at which it strikes, pixels. */
    public static final double REACH_Y = Scale.toMeters(32.0);
    /** Speed factor: a parameter of 100 gives 65,600 / 65,536 pixels per step, as the walkers of the original. */
    private static final int SPEED_FACTOR = 656;
    /** One pixel in 16.16. */
    private static final double ONE = 0x10000;
    /** Parameter of the speed. */
    private static final int PARAM_SPEED = 1;
    /** Parameter of the left end. */
    private static final int PARAM_FROM = 2;
    /** Parameter of the right end. */
    private static final int PARAM_TO = 3;
    /** Parameter of the reach. */
    private static final int PARAM_REACH = 4;
    /** Parameter of the hit points. */
    private static final int PARAM_HIT_POINTS = 5;
    /** Bits of the sting while it hurts. */
    private static final int STING_BITS = Actor.CHAIN | Actor.CHECKING | Actor.DAMAGING;

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** Speed, meters per step. */
    private double speed;
    /** Middle at the left end, whole pixels. */
    private int start;
    /** Middle at the right end, whole pixels. */
    private int end;
    /** Middle it walks to, whole pixels. */
    private int destination;
    /** {@code true} when it goes right. */
    private boolean right;
    /** The sting, {@link World#NO_OBJECT} before the first step or without one. */
    private long sting = World.NO_OBJECT;
    /** {@code true} once the sting is created. */
    private boolean created;

    /**
     * Create the behaviour.
     */
    public Striker()
    {
        super();
    }

    /**
     * Get the middle of its picture.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @return The middle, meters.
     */
    private static double getMiddle(Actors actors, long id, Actor actor)
    {
        return actors.getTransformable(id).getX() + actor.getKind().getSheet().cellWidth() / 2.0;
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        final Placed placed = actor.getRecord();
        speed = Scale.toMeters(placed.getParam(PARAM_SPEED) * SPEED_FACTOR / ONE);
        start = placed.getParam(PARAM_FROM);
        end = placed.getParam(PARAM_TO);
        destination = start;
        right = false;
        actor.setHitPoints(placed.getParam(PARAM_HIT_POINTS));
        actor.setBits(Actor.HITABLE | Actor.CHECKING | Actor.DAMAGING);
        actor.getAnimation().start(Chunks.MOVE, getPart());
    }

    /**
     * Get the part of its direction.
     *
     * @return 0 to the right, 1 to the left.
     */
    private int getPart()
    {
        return right ? 0 : 1;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (!created)
        {
            created = true;
            createSting(actors, id, actor);
        }
        if (hits.check(actors, id, actor, HitCheck.NO_PUSH))
        {
            setSting(actors, false);
            if (actor.isDead() && actors.exists(sting))
            {
                actors.erase(sting);
            }
            return;
        }
        final ActorAnimation animation = actor.getAnimation();
        final int code = animation.advance();
        if (animation.is(Chunks.ATCK))
        {
            if (code == ActorAnimation.END)
            {
                animation.start(Chunks.MOVE, getPart());
                walk(actors, id, actor);
            }
        }
        else if (isInFront(actors, id, actor))
        {
            animation.start(Chunks.ATCK, getPart());
        }
        else
        {
            walk(actors, id, actor);
        }
        final int picture = actor.getKind().getInt(STING_PICTURE, -1);
        setSting(actors, animation.is(Chunks.ATCK) && animation.getIndex() == picture);
        placeSting(actors, id, actor);
    }

    /**
     * Tell if the hero is in front of it, in its reach, near the height of its feet.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @return {@code true} if it must strike.
     */
    private boolean isInFront(Actors actors, long id, Actor actor)
    {
        final long hero = actors.findHero(id);
        if (hero == World.NO_OBJECT)
        {
            return false;
        }
        final double middle = getMiddle(actors, id, actor);
        final double heroX = actors.getSimulation().getTransformables().get(hero).getX();
        final double ahead = right ? heroX - middle : middle - heroX;
        final double reach = Scale.toMeters(actor.getRecord().getParam(PARAM_REACH));
        final double feet = actors.getTransformable(id).getY() - actor.getKind().getFile().baseLine();
        return ahead >= 0.0 && ahead <= reach && Math.abs(ActorUnits.feet(actors, hero) - feet) <= REACH_Y;
    }

    /**
     * Walk to its destination, and turn there.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void walk(Actors actors, long id, Actor actor)
    {
        final int middle = ActorUnits.x(getMiddle(actors, id, actor));
        if (right && middle >= destination || !right && middle <= destination)
        {
            destination = destination == end ? start : end;
            right = destination > middle;
            actor.getAnimation().start(Chunks.MOVE, getPart());
        }
        else
        {
            final int left = Math.abs(destination - middle);
            final double move = Math.min(speed, Scale.toMeters(left));
            actor.setMotion(right ? move : -move, 0.0);
        }
    }

    /**
     * Create the sting, a part of its chain, without picture.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void createSting(Actors actors, long id, Actor actor)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, STING_ENEMY);
        if (kind == null)
        {
            return;
        }
        final Transformable transformable = actors.getTransformable(id);
        sting = ActorUnits.create(actors, kind, transformable.getX(), transformable.getY(), 0);
        actors.get(sting).setBits(Actor.CHAIN);
        actor.setChainNext(sting);
    }

    /**
     * Make the sting hurt or not.
     *
     * @param actors The actors of the play.
     * @param hurts {@code true} if it hurts.
     */
    private void setSting(Actors actors, boolean hurts)
    {
        if (actors.exists(sting))
        {
            actors.get(sting).setBits(hurts ? STING_BITS : Actor.CHAIN);
        }
    }

    /**
     * Put the sting at its place for the next step: its box mirrored looking right.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void placeSting(Actors actors, long id, Actor actor)
    {
        if (!actors.exists(sting))
        {
            return;
        }
        final Transformable transformable = actors.getTransformable(id);
        double shift = 0.0;
        final ActorBox box = actors.get(sting).getKind().getFile().box();
        if (right && box != null)
        {
            shift = actor.getKind().getSheet().cellWidth() - 2.0 * box.x() - box.width();
        }
        actors.getTransformable(sting)
              .setPosition(transformable.getX() + actor.getMotionX() + shift,
                           transformable.getY() + actor.getMotionY());
    }

    /**
     * Tell if it goes right.
     *
     * @return {@code true} to the right.
     */
    public boolean isRight()
    {
        return right;
    }

    /**
     * Get its sting.
     *
     * @return The sting, {@link World#NO_OBJECT} before the first step or without one.
     */
    public long getSting()
    {
        return sting;
    }
}
