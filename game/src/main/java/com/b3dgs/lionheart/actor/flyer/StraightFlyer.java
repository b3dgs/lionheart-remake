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
package com.b3dgs.lionheart.actor.flyer;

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
 * Type 23: flies in a straight line, back and forth between its start and its target, or once towards its target when
 * the hero comes near (docs/reference/specs/objects-swamp-tower.md, "Type 23: straight flyer"). Any hit makes it fall.
 * 
 * <p>
 * Parameters 1 and 2: the target, tiles from the top left of the map; 3: the speed, 16 for 1 pixel per step; 4: 0 to
 * go back and forth, else the distance to the hero at which it starts, pixels, and then it never turns. It bobs while
 * it waits. Parts: {@code move} 0 to the right, 1 to the left.
 */
public final class StraightFlyer implements ActorBehaviour
{
    /** Bobbing of the picture, pixels, by quarter of the wave ({@code w}). */
    static final int[] WAVE =
    {
        0, 1, 2, 1, 0, -1, -2, -1
    };
    /** Mask of the wave. */
    private static final int WAVE_MASK = 31;
    /** Shift of the wave to its quarter. */
    private static final int WAVE_SHIFT = 2;
    /** Parameter of the distance of the start. */
    private static final int PARAM_START = 4;

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** The line. */
    private final Line line = new Line();
    /** Count of the wave. */
    private int waveCount;
    /** {@code true} once started, with a distance of the start. */
    private boolean started;

    /**
     * Create the behaviour.
     */
    public StraightFlyer()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING);
        line.start(actors, actor.getRecord());
        actor.getAnimation().start(Chunks.MOVE, line.getSpeedX() < 0 ? 0 : 1);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        if (hits.check(actors, id, actor, HitCheck.FALLS))
        {
            return;
        }
        final Placed placed = actor.getRecord();
        final int distance = placed.getParam(PARAM_START);
        final Transformable transformable = actors.getTransformable(id);
        final int x = ActorUnits.x(transformable.getX());
        final int y = ActorUnits.y(transformable.getY());
        boolean moves = true;
        if (distance != 0 && !started)
        {
            waveCount = waveCount + 1 & WAVE_MASK;
            final long hero = actors.findHero(id);
            started = hero != World.NO_OBJECT && isNear(actors, hero, x, y, distance);
            moves = started;
        }
        else if (distance == 0 && line.turn(x, y))
        {
            actor.getAnimation().start(Chunks.MOVE, line.getSpeedX() < 0 ? 0 : 1);
        }
        if (moves)
        {
            actor.setMotion(ActorUnits.down(line.getSpeedX()), ActorUnits.right(line.getSpeedY()));
        }
        actor.setOffset(0.0, -Scale.toMeters(WAVE[waveCount >> WAVE_SHIFT]));
    }

    /**
     * Tell if the hero is near enough to start: half of the sum of the distances on both axes (point 2).
     * 
     * @param actors The actors of the play.
     * @param hero The hero.
     * @param x The left, whole pixels.
     * @param y The top, whole pixels, downwards.
     * @param distance The distance of the start, pixels.
     * @return {@code true} if near.
     */
    private static boolean isNear(Actors actors, long hero, int x, int y, int distance)
    {
        final int sum = Math.abs(ActorUnits.heroX(actors, hero) - x) + Math.abs(ActorUnits.heroY(actors, hero) - y);
        return sum >> 1 <= distance;
    }

    /**
     * Tell if it started.
     * 
     * @return {@code true} once started with a distance of the start.
     */
    public boolean isStarted()
    {
        return started;
    }

    /**
     * Get the stored speed x.
     * 
     * @return The speed, 16.16, positive to the left.
     */
    public int getSpeedX()
    {
        return line.getSpeedX();
    }

    /**
     * Get the stored speed y.
     * 
     * @return The speed, 16.16, positive upwards.
     */
    public int getSpeedY()
    {
        return line.getSpeedY();
    }
}
