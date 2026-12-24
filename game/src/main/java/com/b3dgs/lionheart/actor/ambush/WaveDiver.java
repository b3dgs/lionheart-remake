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
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 107, a type of the remake alone: flies to and fro around its place in waves over its line, dives at the hero
 * who passes under it, then climbs back to its line (docs/remake/desert.md, "Wave diver"). Its contact hurts; a hit
 * takes the strength of the stroke without push; the last hit makes it fall, and it explodes on the ground or in the
 * water. It ignores the walls and the ground.
 *
 * <p>
 * Parameter 1: the half width of its flight around the middle of its record, pixels; 2: the speed, 16 for 1 pixel per
 * step, twice as fast in a dive; 3: the depth of a dive, the most pixels under its line its middle goes; 4: the hit
 * points. Its line is the middle of its picture at its record. The wave: {@value #WAVE} pixels up and down, a turn in
 * {@value #PERIOD} steps. It dives when the middle of the hero is at most {@value #DIVE_X} pixels aside and his body
 * under its middle, no deeper than the depth: to the middle of the hero, at most the depth under its line. Parts of
 * {@code move}: 0 to the right, 1 to the left.
 */
public final class WaveDiver implements ActorBehaviour
{
    /** Flying in waves. */
    public static final int FLYING = 0;
    /** Diving at the hero. */
    public static final int DIVING = 1;
    /** Climbing back to its line. */
    public static final int CLIMBING = 2;
    /** Height of the wave over and under its line, pixels. */
    public static final int WAVE = 16;
    /** Steps of a turn of the wave. */
    public static final int PERIOD = 128;
    /** Highest distance aside between its middle and the middle of the hero at which it dives, pixels. */
    public static final int DIVE_X = 48;
    /** Height of the middle of the hero over his feet, pixels. */
    private static final double HERO_MIDDLE = Scale.toMeters(24.0);
    /** Speed of a speed parameter of 1, pixels per step. */
    private static final double SIXTEENTH = 16.0;
    /** Parameter of the half width. */
    private static final int PARAM_WIDTH = 1;
    /** Parameter of the speed. */
    private static final int PARAM_SPEED = 2;
    /** Parameter of the depth. */
    private static final int PARAM_DEPTH = 3;
    /** Parameter of the hit points. */
    private static final int PARAM_HIT_POINTS = 4;
    /** Error of the sums of the positions, meters. */
    private static final double EPSILON = 1.0E-9;

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** The phase. */
    private int phase;
    /** Steps of the wave. */
    private int waveStep;
    /** Speed, meters per step. */
    private double speed;
    /** Middle of the record, meters. */
    private double home;
    /** Half width of the flight, meters. */
    private double width;
    /** Top of the picture at its line, meters. */
    private double line;
    /** Depth of a dive, meters. */
    private double depth;
    /** Left of the picture at the end of the dive, meters. */
    private double targetX;
    /** Top of the picture at the end of the dive, meters. */
    private double targetY;
    /** {@code true} when it goes right. */
    private boolean right;

    /**
     * Create the behaviour.
     */
    public WaveDiver()
    {
        super();
    }

    /**
     * Get the height of the wave at a step.
     *
     * @param step The step of the wave.
     * @return The height over its line, meters.
     */
    public static double getWave(int step)
    {
        return Scale.toMeters(WAVE * Math.sin(2.0 * Math.PI * step / PERIOD));
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        final Placed placed = actor.getRecord();
        final Transformable transformable = actors.getTransformable(id);
        speed = Scale.toMeters(placed.getParam(PARAM_SPEED) / SIXTEENTH);
        width = Scale.toMeters(placed.getParam(PARAM_WIDTH));
        depth = Scale.toMeters(placed.getParam(PARAM_DEPTH));
        home = transformable.getX() + actor.getKind().getSheet().cellWidth() / 2.0;
        line = transformable.getY();
        right = false;
        phase = FLYING;
        actor.setHitPoints(placed.getParam(PARAM_HIT_POINTS));
        actor.setBits(Actor.HITABLE | Actor.CHECKING | Actor.DAMAGING);
        actor.getAnimation().start(Chunks.MOVE, 1);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (hits.check(actors, id, actor, HitCheck.FALLS))
        {
            return;
        }
        actor.getAnimation().advance();
        waveStep = (waveStep + 1) % PERIOD;
        final Transformable transformable = actors.getTransformable(id);
        final boolean before = right;
        if (phase == DIVING)
        {
            dive(actor, transformable);
        }
        else if (phase == FLYING && isUnder(actors, id, actor))
        {
            phase = DIVING;
            dive(actor, transformable);
        }
        else
        {
            fly(actor, transformable);
        }
        if (right != before)
        {
            actor.getAnimation().start(Chunks.MOVE, right ? 0 : 1);
        }
    }

    /**
     * Tell if the hero is under it, in the reach of a dive; if so, aim at him.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @return {@code true} if it dives.
     */
    private boolean isUnder(Actors actors, long id, Actor actor)
    {
        final long hero = actors.findHero(id);
        boolean under = false;
        if (hero != World.NO_OBJECT)
        {
            final double half = actor.getKind().getSheet().cellHeight() / 2.0;
            final double middle = actors.getTransformable(id).getX() + actor.getKind().getSheet().cellWidth() / 2.0;
            final double heroX = actors.getSimulation().getTransformables().get(hero).getX();
            final double heroY = ActorUnits.feet(actors, hero) + HERO_MIDDLE;
            final double own = actors.getTransformable(id).getY() - half;
            final double lowest = line - half - depth;
            under = Math.abs(heroX - middle) <= Scale.toMeters(DIVE_X) && heroY < own && heroY >= lowest;
            if (under)
            {
                targetX = heroX - actor.getKind().getSheet().cellWidth() / 2.0;
                targetY = heroY + half;
            }
        }
        return under;
    }

    /**
     * Dive to the place aimed at, twice as fast, then climb.
     *
     * @param actor The trait.
     * @param transformable Its position.
     */
    private void dive(Actor actor, Transformable transformable)
    {
        final double dx = targetX - transformable.getX();
        final double dy = targetY - transformable.getY();
        final double distance = Math.sqrt(dx * dx + dy * dy);
        final double fast = 2.0 * speed;
        if (Math.abs(dx) > EPSILON)
        {
            right = dx > 0.0;
        }
        if (distance <= fast)
        {
            actor.setMotion(dx, dy);
            phase = CLIMBING;
        }
        else
        {
            actor.setMotion(dx * fast / distance, dy * fast / distance);
        }
    }

    /**
     * Fly to and fro, to the height of the wave on its line, at most its speed up or down.
     *
     * @param actor The trait.
     * @param transformable Its position.
     */
    private void fly(Actor actor, Transformable transformable)
    {
        final double middle = transformable.getX() + actor.getKind().getSheet().cellWidth() / 2.0;
        if (right && middle >= home + width - EPSILON)
        {
            right = false;
        }
        else if (!right && middle <= home - width + EPSILON)
        {
            right = true;
        }
        final double dy = line + getWave(waveStep) - transformable.getY();
        final double up = Math.clamp(dy, -speed, speed);
        if (phase == CLIMBING && Math.abs(dy - up) < EPSILON)
        {
            phase = FLYING;
        }
        actor.setMotion(right ? speed : -speed, up);
    }

    /**
     * Get the phase.
     *
     * @return {@link #FLYING}, {@link #DIVING} or {@link #CLIMBING}.
     */
    public int getPhase()
    {
        return phase;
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
}
