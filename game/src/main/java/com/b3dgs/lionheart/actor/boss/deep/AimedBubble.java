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
package com.b3dgs.lionheart.actor.boss.deep;

import com.b3dgs.lionengine.Angles;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.physics.Box;
import com.b3dgs.lionengine.physics.SidedBox;
import com.b3dgs.lionengine.physics.TileShapes;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorGround;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 104: a bubble that grows and turns around its start, farther and farther, then flies straight to the place
 * where the hero is at that step, without following him (docs/remake/underworld.md, "Bubbles"). It bursts on a hero,
 * by any stroke, and in its flight in a floor, a slope, a wall or a ceiling, with a shake of the screen. The ground
 * where it leaves its circle does not count until it is out of it.
 * 
 * <p>
 * Value of the type file: {@value #AIM_SOUND}, the effect when it leaves its circle. Its feet are its base line. Its
 * chunk {@code star} is the growth, {@code move} what it shows then.
 */
public final class AimedBubble implements ActorBehaviour
{
    /** Name of the value of the effect when it leaves its circle. */
    public static final String AIM_SOUND = "aimSound";
    /** Turn around its start, degrees per step. */
    public static final double ANGLE = 2.0;
    /** Growth of the radius of its circle, pixels per step. */
    public static final double WIDENING = 0.5;
    /** Greatest radius of its circle, pixels: past it, it leaves. */
    public static final double RADIUS = 50.0;
    /** Speed on the longest axis of its way to the hero, pixels per step. */
    public static final double SPEED = 2.5;
    /** Size of the area that finds a wall at a point, meters. */
    private static final double POINT = 0.125;
    /** Least distance to the hero, meters. */
    private static final double NEAR = 1.0E-3;

    /** The area of the search of a wall. */
    private final Box area = new Box();
    /** The cell with walls found. */
    private final SidedBox[] sides =
    {
        new SidedBox()
    };
    /** Steps since it was made. */
    private int steps;
    /** Middle of its circle, the left of its picture, meters. */
    private double startX;
    /** Middle of its circle, the top of its picture, meters. */
    private double startY;
    /** Horizontal move of its flight, meters per step. */
    private double moveX;
    /** Vertical move of its flight, meters per step, upwards. */
    private double moveY;
    /** {@code true} once it left its circle. */
    private boolean aimed;
    /** {@code true} once it was out of the ground in its flight. */
    private boolean free;

    /**
     * Create the behaviour.
     */
    public AimedBubble()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.DAMAGING | Actor.DAMAGING_ONLY | Actor.HITABLE);
        final Transformable place = actors.getTransformable(id);
        startX = place.getX();
        startY = place.getY();
        actor.getAnimation().start(Chunks.STAR);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (actor.getAnimation().advance() == ActorAnimation.END)
        {
            actor.getAnimation().start(Chunks.MOVE);
        }
        if (actor.getContacts().isTouched() || actor.getContacts().isGotHit() || aimed && isInGround(actors, id))
        {
            BossPart.get(actors).shake();
            actors.explode(id);
        }
        else if (aimed)
        {
            actor.setMotion(moveX, moveY);
        }
        else
        {
            turn(actors, id, actor);
        }
    }

    /**
     * Turn around its start, then leave to the hero once its circle is the widest.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void turn(Actors actors, long id, Actor actor)
    {
        steps++;
        final double wanted = steps * WIDENING;
        final double radius = Scale.toMeters(Math.min(RADIUS, wanted));
        final double angle = steps * ANGLE;
        final double x = startX + Angles.cos(angle) * radius;
        final double y = startY + Angles.sin(angle) * radius;
        final Transformable place = actors.getTransformable(id);
        actor.setMotion(x - place.getX(), y - place.getY());
        if (wanted > RADIUS)
        {
            aim(actors, actors.findHero(id), x + place.getWidth() / 2.0, y - actor.getKind().getFile().baseLine());
            BossPart.get(actors).shake();
            ActorUnits.sound(actors, id, actor, AIM_SOUND);
        }
    }

    /**
     * Leave to the feet of the hero: the longest axis at the speed {@value #SPEED}, straight down without a hero.
     * 
     * @param actors The actors of the play.
     * @param hero The hero, {@link World#NO_OBJECT} for none.
     * @param x Its middle, meters.
     * @param feet Its feet, meters.
     */
    private void aim(Actors actors, long hero, double x, double feet)
    {
        double wayX = 0.0;
        double wayY = -1.0;
        if (hero != World.NO_OBJECT)
        {
            wayX = actors.getSimulation().getTransformables().get(hero).getX() - x;
            wayY = ActorUnits.feet(actors, hero) - feet;
        }
        final double longest = Math.max(NEAR, Math.max(Math.abs(wayX), Math.abs(wayY)));
        moveX = wayX / longest * Scale.toMeters(SPEED);
        moveY = wayY / longest * Scale.toMeters(SPEED);
        aimed = true;
    }

    /**
     * Tell if it flew into the ground: its middle is in a floor, a slope, or a cell with a wall or a ceiling, after it
     * was out of it.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @return {@code true} if it bursts there.
     */
    private boolean isInGround(Actors actors, long id)
    {
        final double x = actors.getCenterX(id);
        final double y = (actors.getTop(id) + actors.getBottom(id)) / 2.0;
        final ActorGround ground = actors.getGround();
        boolean inside = ground.find(x, y, 1) && ground.getHeight() >= y;
        if (!inside && actors.getSimulation().getCollision().getTiles() instanceof final TileShapes tiles)
        {
            area.set(x, y, POINT, POINT);
            inside = tiles.querySides(area, sides) > 0;
        }
        final boolean bursts = inside && free;
        free |= !inside;
        return bursts;
    }

    /**
     * Tell if it left its circle for the hero.
     * 
     * @return {@code true} in its flight.
     */
    public boolean isAimed()
    {
        return aimed;
    }
}
