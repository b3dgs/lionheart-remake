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
package com.b3dgs.lionheart.actor.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the effects (objects-common.md, "Type 10", "Type 11", "Type 16"): explosions and debris.
 */
final class EffectTest
{
    /**
     * Make the kinds of the explosions.
     * 
     * @param values The values of the big explosion.
     * @return The play, its big explosion of 12 pictures of 4 steps, its small one of 6 pictures of 1 step.
     */
    private static ActorFixture explosions(String values)
    {
        return new ActorFixture(ActorFixture.kind(EffectRegistry.BIG_EXPLOSION, values, "star 12 4 once"),
                                ActorFixture.kind(EffectRegistry.SMALL_EXPLOSION, null, "star 6 1 once"));
    }

    /**
     * Test the big explosion: the sound 12 and a small explosion every 8 steps, 4 times, at the places of the table;
     * the end with its animation.
     */
    @Test
    void testBigExplosion()
    {
        final ActorFixture play = explosions(null);
        final ActorKind big = play.getActors().getSet().getRole("explosion-big");
        final long id = play.create(big, 5.0, 8.0);
        play.step(1);
        play.takeEvents();

        int sounds = 0;
        for (int step = 1; step <= 48; step++)
        {
            play.step(1);
            final int heard = play.countEvents(EventKind.SOUND, Actors.SOUND_EXPLOSION);
            assertEquals(step % 8 == 0 && step <= 32 ? 1 : 0, heard, "step " + step);
            sounds += heard;
            if (step == 8)
            {
                assertEquals(3, play.behaviour(id, Explosion.class).getRemaining());
            }
            if (step == 9)
            {
                assertEquals(1, play.count(EffectRegistry.SMALL_EXPLOSION));
                final long small = play.getActors().getOrdered(play.getActors().getCount() - 1);
                assertEquals(5.0 + Scale.toMeters(8.0 - 13.0), play.getActors().getLeft(small), 1.0E-9);
                assertEquals(8.0 - Scale.toMeters(8.0 + 6.0), play.getActors().getTop(small), 1.0E-9);
                assertTrue(play.getActors().get(small).isFront());
            }
            if (step == 15)
            {
                assertEquals(0, play.count(EffectRegistry.SMALL_EXPLOSION), "6 steps of the small one");
            }
        }
        assertEquals(4, sounds);
        assertEquals(0, play.count(EffectRegistry.BIG_EXPLOSION));
    }

    /**
     * Test the big explosion of world 6: silent, its small explosions kept.
     */
    @Test
    void testSilent()
    {
        final ActorFixture play = explosions("{\"sound\": false}");
        play.create(play.getActors().getSet().getRole("explosion-big"), 5.0, 8.0);
        play.step(10);

        assertEquals(0, play.countEvents(EventKind.SOUND, Actors.SOUND_EXPLOSION));
        assertEquals(1, play.count(EffectRegistry.SMALL_EXPLOSION));
    }

    /**
     * Test that an actor that explodes gives its place to a big or a small explosion, with the sound 12 when visible.
     */
    @Test
    void testExplode()
    {
        final ActorFixture play = explosions(null);
        final ActorKind target = ActorFixture.kind(6, 32, 32, 0, null, "star 1 1 loop");
        final long id = play.create(target, 5.0, 8.0);
        play.step(2);
        play.takeEvents();
        play.getActors().explode(id);
        play.step(1);

        assertEquals(1, play.countEvents(EventKind.SOUND, Actors.SOUND_EXPLOSION));
        assertEquals(1, play.count(EffectRegistry.BIG_EXPLOSION));
        assertEquals(0, play.count(6));
    }

    /**
     * Test the debris: a life of 16 to 31 steps, thrown to the side of its parameter, slowed by 1/8 pixel per step.
     */
    @Test
    void testDebris()
    {
        final ActorFixture play = new ActorFixture(ActorFixture.kind(EffectRegistry.DEBRIS, null, "star 2 2 loop"));
        final ActorKind kind = play.getActors().getSet().getEnemy(EffectRegistry.DEBRIS);
        final long left = play.create(kind, 5.0, 8.0, 1);
        final long right = play.create(kind, 5.0, 8.0, 0);
        play.step(1);
        final int life = play.behaviour(left, Debris.class).getLife();
        assertTrue(life >= Debris.LIFE_MIN && life < Debris.LIFE_MIN + Debris.LIFE_RANGE, () -> "life " + life);

        play.step(3);
        assertTrue(play.getSimulation().getTransformables().get(left).getX() < 5.0);
        assertTrue(play.getSimulation().getTransformables().get(right).getX() > 5.0);
        assertEquals(life - 3, play.behaviour(left, Debris.class).getLife());

        int steps = 3;
        while (play.getSimulation().getWorld().isAlive(left) && !play.getActors().get(left).isErased())
        {
            play.step(1);
            steps++;
        }
        assertEquals(life, steps);
    }
}
