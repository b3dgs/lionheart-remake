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

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.boss.BossPart;

/**
 * Type 46: an egg laid by the boss (docs/reference/specs/bosses.md, "Objects of boss 1", 15997-16037). It hurts and
 * cannot be hit. It starts upwards at 1.75 pixels per step and gains 0.25 downwards each step; on the ground line
 * ({@code ground} of its type file, 1104) it plays the effect {@value #SOUND_GROUND} once, stays there and shows its
 * second animation; {@code hatchDelay} (52) steps later it explodes and creates a hatchling ({@code hatchlingEnemy}) at
 * its x, y - {@code hatchRise} (19).
 */
public final class Egg implements ActorBehaviour
{
    /** Name of the value of the type file: the ground line, pixels from the top of the map. */
    public static final String GROUND = "ground";
    /** Name of the value of the type file: the enemy of the hatchling. */
    public static final String HATCHLING = "hatchlingEnemy";
    /** Name of the value of the type file: the steps on the ground before the hatching. */
    public static final String HATCH_DELAY = "hatchDelay";
    /** Name of the value of the type file: the hatchling above the egg, pixels. */
    public static final String HATCH_RISE = "hatchRise";
    /** Effect on the ground. */
    public static final int SOUND_GROUND = 2;
    /** Speed at the start, quarters of pixel per step, downwards. */
    public static final int START_SPEED = -7;
    /** Gain of speed per step, quarters of pixel, downwards. */
    public static final int GAIN = 1;
    /** Quarters in a pixel. */
    static final int QUARTER = 4;

    /** Vertical place, quarters of pixel, downwards. */
    private int y;
    /** Vertical speed, quarters of pixel per step, downwards. */
    private int speed = START_SPEED;
    /** Steps on the ground, -1 in the air. */
    private int grounded = -1;

    /**
     * Create the behaviour.
     */
    public Egg()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.DAMAGING);
        actor.getAnimation().start(Chunks.MOVE);
        y = Brood.place(actors, id)[1] * QUARTER;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        final int ground = actor.getKind().getInt(GROUND, 0);
        if (grounded < 0)
        {
            y += speed;
            speed += GAIN;
            if (y >= ground * QUARTER)
            {
                y = ground * QUARTER;
                grounded = 0;
                actors.sound(id, SOUND_GROUND);
                actor.getAnimation().start(Chunks.MOVE, 1);
            }
        }
        else
        {
            grounded++;
            if (grounded >= actor.getKind().getInt(HATCH_DELAY, 0))
            {
                hatch(actors, id, actor);
                return;
            }
        }
        final int[] place = Brood.place(actors, id);
        final double[] motion = Brood.motion(actors, id, place[0], y / (double) QUARTER);
        actor.setMotion(0.0, motion[1]);
    }

    /**
     * Explode and create the hatchling.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private static void hatch(Actors actors, long id, Actor actor)
    {
        final int[] place = Brood.place(actors, id);
        Brood.create(actors,
                     BossPart.get(actors).getKind(actor, HATCHLING),
                     place[0],
                     place[1] - (double) actor.getKind().getInt(HATCH_RISE, 0),
                     false);
        actors.explode(id);
    }

    /**
     * Tell if the egg is on the ground.
     * 
     * @return {@code true} once landed.
     */
    public boolean isGrounded()
    {
        return grounded >= 0;
    }
}
