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
package com.b3dgs.lionheart.actor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.effect.EffectRegistry;
import com.b3dgs.lionheart.actor.part.PartRegistry;

/**
 * Test the shared services of {@link Actors}: an object created in a step read by its creator, the hero of the actors
 * and the explosion of an actor that stays.
 */
final class ActorsTest
{
    /** Precision of a place, meters. */
    private static final double EPSILON = 1.0E-9;

    /**
     * Make a part without marks, that stays where it is put (type 25).
     * 
     * @return The kind.
     */
    private static ActorKind part()
    {
        return ActorFixture.kind(PartRegistry.PASSIVE_PART, null, "star 1 1 once");
    }

    /**
     * An object created in a step is read at once (objects-swamp-tower.md, "Creation"): its trait, its place and its
     * box before the flush, the same trait after it; erased before the flush, it is no longer there.
     */
    @Test
    void testCreatedReadInItsStep()
    {
        final ActorKind kind = part();
        final ActorFixture play = new ActorFixture(kind);
        final Actors actors = play.getActors();
        final World world = play.getSimulation().getWorld();
        final long id = actors.create(kind, Placed.at(kind.getType(), 2.0, 3.0, 0), 2.0, 3.0);
        assertTrue(world.isPending(id));
        assertTrue(actors.exists(id));
        final Actor actor = actors.get(id);
        assertEquals(PartRegistry.PASSIVE_PART, actor.getType());
        actor.setBits(Actor.CHECKING | Actor.WALKABLE);
        assertEquals(2.0, actors.getTransformable(id).getX(), EPSILON);
        assertEquals(1.0, actors.getRight(id) - actors.getLeft(id), EPSILON, "a box of 16 pixels");

        play.step(1);
        assertTrue(world.isAlive(id));
        assertSame(actor, actors.get(id));
        assertEquals(Actor.CHECKING | Actor.WALKABLE, actors.get(id).getBits(), "the bits given at the creation");

        final long erased = actors.create(kind, Placed.at(kind.getType(), 4.0, 3.0, 0), 4.0, 3.0);
        actors.erase(erased);
        assertFalse(actors.exists(erased));
        assertFalse(actors.exists(World.NO_OBJECT));
        play.step(1);
        assertFalse(actors.exists(erased));
        assertTrue(actors.exists(id));
    }

    /**
     * The hero of the actors (docs/game.md, "Hero of the actors"): the nearest living hero by the sum of the distances
     * on both axes.
     */
    @Test
    void testFindHero()
    {
        final ActorKind kind = part();
        final ActorFixture play = new ActorFixture(2, ActorFixture.set(kind));
        final Actors actors = play.getActors();
        final long id = play.create(kind, 10.0, 5.0);
        play.step(1);
        play.hero(0, 4.0, 5.0);
        play.hero(1, 13.0, 8.0);
        assertEquals(play.getSimulation().getHero(0), actors.findHero(id), "6 against 3 + 3, the first wins");
        play.hero(1, 13.0, 7.0);
        assertEquals(play.getSimulation().getHero(1), actors.findHero(id), "3 + 2 is nearer");
    }

    /**
     * An actor that explodes and stays (the stump of the pod): a small explosion at the middle of its box, the actor
     * not erased; {@link Actors#explode(long)} erases it.
     */
    @Test
    void testBurst()
    {
        final ActorKind kind = part();
        final ActorKind small = ActorFixture.kind(EffectRegistry.SMALL_EXPLOSION, null, "star 6 1 once");
        final ActorFixture play = new ActorFixture(kind, small);
        final Actors actors = play.getActors();
        final long id = play.create(kind, 10.0, 5.0);
        play.step(1);
        actors.burst(id);
        play.step(1);
        assertTrue(actors.exists(id));
        assertEquals(1, play.count(EffectRegistry.SMALL_EXPLOSION));
        actors.explode(id);
        play.step(1);
        assertFalse(actors.exists(id));
        assertEquals(2, play.count(EffectRegistry.SMALL_EXPLOSION));
    }
}
