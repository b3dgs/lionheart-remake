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
package com.b3dgs.lionheart.actor.launcher;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorGround;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 44: the stone of the window man, thrown up, falling straight down until the ground (docs/reference/specs/
 * objects-swamp-tower.md, "Type 44: stone of the window man"). Killed by strokes, it falls and explodes. Its animation
 * does not advance. Its speed is positive down.
 */
public final class ThrownStone implements ActorBehaviour
{
    /** Start speed y, 16.16, positive down: up 2 pixels per step. */
    static final int START_Y = -131_072;
    /** Gravity, 16.16 per step. */
    static final int GRAVITY = 8192;
    /** Highest speed downwards, 16.16. */
    static final int FALL_LIMIT = 262_144;
    /** Column of the scan right of the position, pixels ({@code x + 8}). */
    private static final int SCAN_X = 8;

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** Speed y, 16.16, positive down. */
    private int speedY;

    /**
     * Create the behaviour.
     */
    public ThrownStone()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING);
        actor.getAnimation().start(Chunks.MOVE);
        speedY = START_Y;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (!hits.check(actors, id, actor, HitCheck.FALLS))
        {
            fall(actors, id, actor);
        }
    }

    /**
     * Fall, or explode on the ground.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void fall(Actors actors, long id, Actor actor)
    {
        final Transformable transformable = actors.getTransformable(id);
        final ActorGround ground = actors.getGround();
        final double baseLine = actor.getKind().getFile().baseLine();
        final boolean found = ground.find(transformable.getX() + Scale.toMeters(SCAN_X),
                                          transformable.getY() - baseLine + Scale.toMeters(ActorUnits.SCAN_START),
                                          ActorUnits.SCAN_CELLS);
        final int feetLine = ActorUnits.y(transformable.getY()) + (int) Math.round(Scale.toPixels(baseLine));
        if (found && feetLine >= ActorUnits.y(ground.getHeight()))
        {
            actors.explode(id);
        }
        else
        {
            speedY = Math.min(FALL_LIMIT, speedY + GRAVITY);
            actor.setMotion(0.0, ActorUnits.down(speedY));
        }
    }

    /**
     * Get the speed y.
     *
     * @return The speed, 16.16, positive down.
     */
    public int getSpeedY()
    {
        return speedY;
    }
}
