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
package com.b3dgs.lionheart.actor.platform;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.core.CollisionLayers;

/**
 * Type 2: a hit-me platform, a turning stone that the sword freezes for a time; only then the hero can walk on it
 * (docs/reference/specs/objects-common.md, "Type 2: hit-me platform"). It neither hurts nor blocks and cannot be
 * destroyed. Hit, it finishes its turn, stops walkable for parameter 1 steps of its timer, warns, then turns again.
 * 
 * <p>
 * Parameter 1: the freezing time, steps. Only the end of {@code WARN} turns it again (step 2: "only WARN has one"): the
 * frozen {@code STAR} of the converted sheet is played once, its end holds the freeze.
 */
public final class FreezablePlatform implements ActorBehaviour
{
    /** Steps of flash after a hit. */
    public static final int FLASH = 15;
    /** Effect of a warning. */
    public static final int SOUND_WARN = 15;

    /** Timer of the freeze, steps. */
    private int timer;

    /**
     * Create the behaviour.
     */
    public FreezablePlatform()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().start(Chunks.TURN);
        actor.setBits(Actor.HITABLE);
        timer = 0;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final ActorAnimation animation = actor.getAnimation();
        if (animation.is(Chunks.WARN))
        {
            actors.setWindow(actor.getContacts().getStanding());
        }
        final int code = animation.advance();
        if (code == ActorAnimation.END && animation.is(Chunks.WARN))
        {
            turn(actor);
        }
        else if (timer == 0 || !animation.is(Chunks.STAR) && code != ActorAnimation.LOOPED)
        {
            if (actor.getContacts().isGotHit())
            {
                actors.sound(id, HitCheck.SOUND_HIT);
                actor.setFlashSteps(FLASH);
                actor.clear(Actor.HITABLE);
                timer = actor.getRecord().getParam(1);
            }
        }
        else
        {
            freeze(actors, id, actor);
        }
        if (actor.getFlashSteps() != 0)
        {
            actor.setFlashSteps(actor.getFlashSteps() - 1);
        }
        actor.setFrameOffset(0.0);
    }

    /**
     * Stand frozen and count the timer (steps 4 and 5).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void freeze(Actors actors, long id, Actor actor)
    {
        final ActorAnimation animation = actor.getAnimation();
        if (!animation.is(Chunks.STAR))
        {
            animation.start(Chunks.STAR);
            actor.set(Actor.WALKABLE);
        }
        timer--;
        if (timer == 0)
        {
            if (animation.start(Chunks.WARN))
            {
                actors.sound(id, SOUND_WARN);
            }
            else
            {
                turn(actor);
            }
        }
    }

    /**
     * Turn again: hit-able, not walkable (step 2).
     * 
     * @param actor The trait.
     */
    private static void turn(Actor actor)
    {
        actor.getAnimation().start(Chunks.TURN);
        actor.set(Actor.HITABLE);
        actor.clear(Actor.WALKABLE);
    }

    /**
     * Get the timer of the freeze.
     * 
     * @return The steps left, 0 when it turns.
     */
    int getTimer()
    {
        return timer;
    }

    @Override
    public int getLayer()
    {
        return CollisionLayers.DEVICE;
    }
}
