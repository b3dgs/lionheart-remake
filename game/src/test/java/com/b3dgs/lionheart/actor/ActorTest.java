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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.ecs.TraitStorage;
import com.b3dgs.lionengine.traits.Collidable;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.input.Actions;

/**
 * Test {@link Actor}: an object of the world with its box, its hits and its state.
 */
final class ActorTest
{
    /** Precision of a size. */
    private static final double PRECISION = 1.0E-12;
    /** Type of the wasp nest (objects-swamp-tower.md, "Type 20: wasp nest"). */
    private static final int NEST = 20;
    /** Hit points of the wasp nest (objects-swamp-tower.md, "Type 20: wasp nest"). */
    private static final int NEST_HIT_POINTS = 15;
    /** Steps of flash after a hit with points left (objects-swamp-tower.md, "Standard reaction to a hit"). */
    private static final int FLASH = 10;
    /** Width of a box, in pixels. */
    private static final int BOX_WIDTH = 48;
    /** Height of a box, in pixels. */
    private static final int BOX_HEIGHT = 9;

    /**
     * Create an actor in the world of a play.
     * 
     * @param simulation The play.
     * @param actors The storage of the actors.
     * @return The object.
     */
    private static long create(Simulation simulation, TraitStorage<Actor> actors)
    {
        final long id = simulation.getWorld().create();
        actors.add(id);
        simulation.getTransformables().add(id);
        simulation.getCollidables().add(id).setSize(Scale.toMeters(BOX_WIDTH), Scale.toMeters(BOX_HEIGHT));
        simulation.getWorld().flush();
        return id;
    }

    /**
     * Test a new actor: no type, no hit counted, its box in meters.
     */
    @Test
    void testNew()
    {
        final Simulation simulation = new Simulation(Simulation.DEFAULT_SEED, Actions.createPlayers(1));
        final TraitStorage<Actor> actors = simulation.getWorld().register(Actor.TYPE);
        final long id = create(simulation, actors);
        final Actor actor = actors.get(id);
        final Collidable box = simulation.getCollidables().get(id);

        assertEquals(Actor.NO_TYPE, actor.getType());
        assertFalse(actor.isHittable());
        assertFalse(actor.hit(1));
        assertFalse(actor.isDead());
        assertEquals(3.0, box.getWidth(), PRECISION);
        assertEquals(0.5625, box.getHeight(), PRECISION);
    }

    /**
     * Test the hits: the strength goes from the hit points down to 0, the actor dies at 0, a dead actor counts no
     * more hit.
     */
    @Test
    void testHits()
    {
        final Simulation simulation = new Simulation(Simulation.DEFAULT_SEED, Actions.createPlayers(1));
        final TraitStorage<Actor> actors = simulation.getWorld().register(Actor.TYPE);
        final Actor actor = actors.get(create(simulation, actors));
        actor.setType(NEST);
        actor.setHitPoints(NEST_HIT_POINTS);

        assertTrue(actor.isHittable());
        assertFalse(actor.hit(10));
        assertEquals(5, actor.getHitPoints());
        assertTrue(actor.hit(10));
        assertTrue(actor.isDead());
        assertFalse(actor.hit(1));
        assertEquals(0, actor.getHitPoints());
        assertEquals(NEST, actor.getType());

        actor.setHitPoints(4);
        assertTrue(actor.hit(5));
        assertTrue(actor.isHittable());
        assertTrue(actor.isDead());
    }

    /**
     * Test the state and the flash, counted in steps.
     */
    @Test
    void testStateAndFlash()
    {
        final Simulation simulation = new Simulation(Simulation.DEFAULT_SEED, Actions.createPlayers(1));
        final TraitStorage<Actor> actors = simulation.getWorld().register(Actor.TYPE);
        final Actor actor = actors.get(create(simulation, actors));

        actor.setState(2);
        actor.countStep();
        actor.countStep();
        actor.setState(2);
        assertEquals(2, actor.getStateSteps());
        actor.setState(1);
        assertEquals(1, actor.getState());
        assertEquals(0, actor.getStateSteps());
        actor.setFlashSteps(FLASH);
        assertEquals(FLASH, actor.getFlashSteps());
    }

    /**
     * Test that the trait of a removed actor comes back reset for the next one.
     */
    @Test
    void testReset()
    {
        final Simulation simulation = new Simulation(Simulation.DEFAULT_SEED, Actions.createPlayers(1));
        final TraitStorage<Actor> actors = simulation.getWorld().register(Actor.TYPE);
        final long first = create(simulation, actors);
        final Actor actor = actors.get(first);
        actor.setType(NEST);
        actor.setHitPoints(NEST_HIT_POINTS);
        actor.setState(3);
        actor.setFlashSteps(FLASH);
        simulation.getWorld().remove(first);
        simulation.getWorld().flush();

        final Actor next = actors.get(create(simulation, actors));

        assertEquals(Actor.NO_TYPE, next.getType());
        assertEquals(Actor.CANNOT_BE_HIT, next.getHitPoints());
        assertEquals(0, next.getState());
        assertEquals(0, next.getStateSteps());
        assertEquals(0, next.getFlashSteps());
    }
}
