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
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Sine;

/**
 * Type 95, {@code FlyingMine}: a mine of 6_1 that stands still in the map and is lit by the hero
 * (docs/reference/specs/objects-castle-flight.md, "95 FlyingMine"). No parameter. Each step:
 * <ol>
 * <li>its animation advances, then hit rule C with {@value FlashHits#FLASH_LONG} ({@link FlashHits}); killed, it
 * explodes as when its fuse burns out;</li>
 * <li>not lit, in the second step of a frame only: when {@code |heroX - x| + |heroY - 22 - y| <= 70} it is lit, with
 * its last picture, a fuse of {@value #FUSE} and a flash counter of {@value FlashHits#FLASH};</li>
 * <li>lit: the fuse loses 1; below 0 five delayed explosions (its value {@value #EXPLOSION_ENEMY}, {@link #EXPLOSIONS})
 * and the end;</li>
 * <li>its angle grows by {@value #ANGLE_STEP}: it is drawn and tested at {@code y + (sin >> 12)}, +-4 pixels.</li>
 * </ol>
 */
public final class DriftingMine implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a delayed explosion. */
    public static final String EXPLOSION_ENEMY = "explosionEnemy";
    /** Steps of the fuse. */
    static final int FUSE = 20;
    /** Distance to the hero that lights it, pixels. */
    static final int DISTANCE = 70;
    /** Height of the hero looked at over his feet, pixels. */
    static final int HERO_HEIGHT = 22;
    /** Angle added by step. */
    static final int ANGLE_STEP = 8;
    /** Explosions: x, y from the position and the bob, pixels; delay, steps. */
    static final int[][] EXPLOSIONS =
    {
        {
            -8, -8, 1
        },
        {
            -26, -26, 8
        },
        {
            10, -26, 16
        },
        {
            10, 10, 24
        },
        {
            -26, 10, 32
        }
    };
    /** Shift of the sine into the bob ({@code sin >> 12}). */
    private static final int BOB_SHIFT = 12;

    /** {@code true} once lit. */
    private boolean lit;
    /** The fuse left. */
    private int fuseSteps;
    /** The angle, entry of the sine. */
    private int angle;
    /** The bob of the step, pixels, downwards. */
    private int bob;

    /**
     * Create the behaviour.
     */
    public DriftingMine()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING);
        actor.getAnimation().start(Chunks.MOVE);
        lit = false;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        final boolean killed = FlashHits.isKilled(actors, actor, FlashHits.FLASH_LONG);
        if (lit && !killed)
        {
            fuseSteps--;
        }
        if (killed || lit && fuseSteps < 0)
        {
            blow(actors, id, actor);
        }
        else
        {
            light(actors, id, actor);
        }
    }

    /**
     * Light it when the hero is near, in the second step of a frame; then bob.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void light(Actors actors, long id, Actor actor)
    {
        if (!lit && !ScreenUnits.isFirstStep(actors) && isNear(actors, id))
        {
            lit = true;
            fuseSteps = FUSE;
            actor.setFlashSteps(FlashHits.FLASH);
            actor.getAnimation().start(Chunks.MOVE, 1);
        }
        angle += ANGLE_STEP;
        bob = Sine.get(angle) >> BOB_SHIFT;
        actor.setOffset(0.0, -Scale.toMeters(bob));
    }

    /**
     * Tell if the hero is near: {@code |heroX - x| + |heroY - 22 - y| <= 70}.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @return {@code true} if near.
     */
    private static boolean isNear(Actors actors, long id)
    {
        final long hero = actors.findHero(id);
        if (hero == World.NO_OBJECT)
        {
            return false;
        }
        final Transformable transformable = actors.getTransformable(id);
        final int dx = ActorUnits.heroX(actors, hero) - ActorUnits.x(transformable.getX());
        final int dy = ActorUnits.heroY(actors, hero) - HERO_HEIGHT - ActorUnits.y(transformable.getY());
        return Math.abs(dx) + Math.abs(dy) <= DISTANCE;
    }

    /**
     * Blow up: five delayed explosions around it, then the end.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void blow(Actors actors, long id, Actor actor)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, EXPLOSION_ENEMY);
        if (kind != null)
        {
            final Transformable transformable = actors.getTransformable(id);
            final int x = ActorUnits.x(transformable.getX());
            final int y = ActorUnits.y(transformable.getY()) + bob;
            for (final int[] explosion : EXPLOSIONS)
            {
                ActorUnits.launch(actors, kind, x + explosion[0], y + explosion[1], Placed.LARGE_WINDOW, explosion[2]);
            }
        }
        actors.erase(id);
    }

    /**
     * Tell if it is lit.
     *
     * @return {@code true} if lit.
     */
    public boolean isLit()
    {
        return lit;
    }
}
