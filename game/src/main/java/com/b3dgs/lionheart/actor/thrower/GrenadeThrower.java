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
package com.b3dgs.lionheart.actor.thrower;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;

/**
 * Type 99, {@code GranatenSchmeissa}: a thrower of grenades on the deck of the metal dragon
 * (docs/reference/specs/objects-castle-flight.md, "99 GranatenSchmeissa"). Its contact hurts. Each step:
 * <ol>
 * <li>its animation advances;</li>
 * <li>while its flash counter is not 0 it loses 1 in the first step of a frame of world 6 (odd passes over the
 * actors); else a hit: the effect {@value HitCheck#SOUND_HIT}, a flash of {@value #FLASH}, the strength taken; at 0 or
 * less it falls, with its animation "jump" and no contact any more;</li>
 * <li>falling, it does not move; once right of the screen ({@code screenX + 304 <= x}, the screen at the right of the
 * window of the logic, docs/remake/views.md, "Decisions", 3) it comes back, with all its hit points;</li>
 * <li>else its counter, {@value #COUNTER} at the start, loses 1: at 0 a throw begins if {@code heroY - 80 > y}, else
 * it tries again in the next step; at -{@value #THROW} the grenade (its value {@value #GRENADE_ENEMY}) starts from
 * (x, y + 18) towards the height {@code heroY - 30} of this moment, and the counter is {@value #PAUSE}.</li>
 * </ol>
 * The record is not freed when it comes back: the thrower stands again in place (docs/game.md, "World 6, the rest").
 */
public final class GrenadeThrower implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a grenade. */
    public static final String GRENADE_ENEMY = "grenadeEnemy";
    /** Counter at the start. */
    static final int COUNTER = 100;
    /** Steps of a throw. */
    static final int THROW = 36;
    /** Counter after a throw. */
    static final int PAUSE = 50;
    /** Flash after a hit, steps of the counter. */
    static final int FLASH = 20;
    /** Lines the hero must be under it for a throw. */
    static final int LOW = 80;
    /** Height of the aim over the feet of the hero, pixels. */
    static final int AIM_HEIGHT = 30;
    /** Line of the grenade under the position, pixels (objects-castle-flight.md, "Shots and other objects created"). */
    static final int GRENADE_Y = 18;
    /** Column of the screen from which it comes back. */
    static final int BACK = 304;

    /** The counter of the throws. */
    private int counterSteps = COUNTER;
    /** {@code true} while it falls. */
    private boolean falling;

    /**
     * Create the behaviour.
     */
    public GrenadeThrower()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        stand(actor);
    }

    /**
     * Stand with all the hit points.
     *
     * @param actor Its trait.
     */
    private void stand(Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING);
        actor.setHitPoints(actor.getKind().getFile().hits());
        actor.setFlashSteps(0);
        actor.getAnimation().start(Chunks.MOVE);
        counterSteps = COUNTER;
        falling = false;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        if (falling)
        {
            final int screen = ActorUnits.x(actors.getGround().getScreenRight());
            if (screen + BACK <= ActorUnits.x(actors.getTransformable(id).getX()))
            {
                stand(actor);
            }
            return;
        }
        hit(actors, id, actor);
        if (!falling)
        {
            count(actors, id, actor);
        }
    }

    /**
     * Count the flash, or take a hit.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void hit(Actors actors, long id, Actor actor)
    {
        if (actor.getFlashSteps() != 0)
        {
            if ((actors.getSteps() & 1L) == 1L)
            {
                actor.setFlashSteps(actor.getFlashSteps() - 1);
            }
            if (actor.getFlashSteps() == 0)
            {
                actor.set(Actor.HITABLE);
            }
        }
        else if (actor.getContacts().isGotHit())
        {
            actors.sound(id, HitCheck.SOUND_HIT);
            actor.setFlashSteps(FLASH);
            actor.clear(Actor.HITABLE);
            final int left = actor.getHitPoints() - actor.getContacts().getStrength();
            actor.setHitPoints(Math.max(0, left));
            if (left <= 0)
            {
                falling = true;
                actor.setBits(0);
                actor.getAnimation().start(Chunks.JUMP);
            }
        }
    }

    /**
     * Count the throws.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void count(Actors actors, long id, Actor actor)
    {
        counterSteps--;
        final long hero = actors.findHero(id);
        final Transformable transformable = actors.getTransformable(id);
        final int y = ActorUnits.y(transformable.getY());
        if (counterSteps == 0)
        {
            if (hero != World.NO_OBJECT && ActorUnits.heroY(actors, hero) - LOW > y)
            {
                actor.getAnimation().start(Chunks.MOVE);
            }
            else
            {
                counterSteps = 1;
            }
        }
        else if (counterSteps == -THROW)
        {
            final ActorKind kind = ActorUnits.getKind(actors, actor, GRENADE_ENEMY);
            if (kind != null && hero != World.NO_OBJECT)
            {
                ActorUnits.launch(actors,
                             kind,
                             ActorUnits.x(transformable.getX()),
                             y + GRENADE_Y,
                             Placed.LARGE_WINDOW,
                             ActorUnits.heroY(actors, hero) - AIM_HEIGHT);
            }
            counterSteps = PAUSE;
        }
    }

    /**
     * Tell if it falls.
     *
     * @return {@code true} if falling.
     */
    public boolean isFalling()
    {
        return falling;
    }

    /**
     * Get the counter of the throws.
     *
     * @return The counter.
     */
    public int getCounter()
    {
        return counterSteps;
    }
}
