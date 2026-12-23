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
package com.b3dgs.lionheart.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.camera.Camera;
import com.b3dgs.lionengine.camera.CameraView;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.traits.Movable;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.input.Actions;

/**
 * Test {@link Simulation}: one world with its players, seeded, stepped in a fixed order.
 */
final class SimulationTest
{
    /** Precision of a position. */
    private static final double PRECISION = 1.0E-12;
    /** Seed of a test. */
    private static final long SEED = 42L;
    /** Draws compared between two random sources. */
    private static final int DRAWS = 20;
    /** Bound of a draw. */
    private static final int BOUND = 1000;
    /** Width of a test camera. */
    private static final int WIDTH = 320;
    /** Height of a test camera. */
    private static final int HEIGHT = 240;

    /**
     * Draw numbers from the randomness of a world.
     * 
     * @param simulation The world.
     * @return The numbers.
     */
    private static List<Integer> draw(Simulation simulation)
    {
        final List<Integer> numbers = new ArrayList<>();
        for (int i = 0; i < DRAWS; i++)
        {
            numbers.add(Integer.valueOf(simulation.getRandom().nextInt(BOUND)));
        }
        return numbers;
    }

    /**
     * Test that a play needs a player.
     */
    @Test
    void testNoPlayer()
    {
        assertThrows(IllegalArgumentException.class, () -> new Simulation(SEED, List.of()));
    }

    /**
     * Test that the same seed gives the same randomness, and another seed another one.
     */
    @Test
    void testSeededRandom()
    {
        final Simulation first = new Simulation(SEED, Actions.createPlayers(1));
        final Simulation second = new Simulation(SEED, Actions.createPlayers(1));
        final Simulation other = new Simulation(SEED + 1, Actions.createPlayers(1));

        assertEquals(draw(first), draw(second));
        assertNotEquals(draw(new Simulation(SEED, Actions.createPlayers(1))), draw(other));
        assertNotNull(new Simulation(Simulation.DEFAULT_SEED, Actions.createPlayers(1)).getRandom());
    }

    /**
     * Test that each player has his own inputs, advanced at the start of each step and read as actions.
     */
    @Test
    void testInputsByPlayer()
    {
        final Simulation simulation = new Simulation(SEED, Actions.createPlayers(2));
        final List<String> seen = new ArrayList<>();
        simulation.getWorld()
                  .addSystem(step -> seen.add(simulation.getInput(0).wasPressed(Actions.JUMP)
                                              + " "
                                              + simulation.getInput(1).isDown(Actions.JUMP)),
                             Slots.HERO);

        simulation.getPlayer(0).getState().press(Key.SPACE);
        simulation.step(Scale.STEP_SECONDS);
        simulation.step(Scale.STEP_SECONDS);

        assertEquals(List.of("true false", "false false"), seen);
        assertEquals(2, simulation.getPlayerCount());
        assertTrue(simulation.getInput(0).isDown(Actions.JUMP));
    }

    /**
     * Test the step with recorded inputs: one per player, given to his inputs.
     */
    @Test
    void testRecordedInputs()
    {
        final Simulation simulation = new Simulation(SEED, Actions.createPlayers(2));
        final ActionFrame first = new ActionFrame(Actions.LIST);
        final ActionFrame second = new ActionFrame(Actions.LIST);
        first.setDigital(Actions.ATTACK, true, true, false);

        simulation.step(Scale.STEP_SECONDS, List.of(first, second));

        assertTrue(simulation.getInput(0).wasPressed(Actions.ATTACK));
        assertFalse(simulation.getInput(1).isDown(Actions.ATTACK));
        final List<ActionFrame> single = List.of(first);
        assertThrows(IllegalArgumentException.class, () -> simulation.step(Scale.STEP_SECONDS, single));
        assertEquals(1L, simulation.getStepCount());
    }

    /**
     * Test the heroes of the players: none at the start, then one object each, found back by its player.
     */
    @Test
    void testHeroes()
    {
        final Simulation simulation = new Simulation(SEED, Actions.createPlayers(2));
        assertEquals(World.NO_OBJECT, simulation.getHero(0));
        assertEquals(Event.NONE, simulation.getPlayerOf(World.NO_OBJECT));

        final long first = simulation.getWorld().create();
        final long second = simulation.getWorld().create();
        simulation.setHero(0, first);
        simulation.setHero(1, second);

        assertEquals(first, simulation.getHero(0));
        assertEquals(second, simulation.getHero(1));
        assertEquals(0, simulation.getPlayerOf(first));
        assertEquals(1, simulation.getPlayerOf(second));
        assertEquals(Event.NONE, simulation.getPlayerOf(World.NO_OBJECT));
        assertThrows(IndexOutOfBoundsException.class, () -> simulation.setHero(2, first));
    }

    /**
     * Test the stocks of the players: one each, of a new game, never shared.
     */
    @Test
    void testStocks()
    {
        final Simulation simulation = new Simulation(SEED, Actions.createPlayers(2));
        final Stock first = simulation.getStock(0);

        assertEquals(Stock.HEARTS_NEW_GAME, first.getHearts());
        assertEquals(Stock.HEARTS_NEW_GAME, first.getHitPoints());
        assertEquals(Stock.LIVES_NEW_GAME, first.getLives());
        assertEquals(Stock.SWORD_NEW_GAME, first.getSword());
        assertEquals(0, first.getCrystals());

        first.setLives(5);
        assertEquals(Stock.LIVES_NEW_GAME, simulation.getStock(1).getLives());
        assertEquals(first, simulation.getStock(0));
        assertThrows(IndexOutOfBoundsException.class, () -> simulation.getStock(2));
    }

    /**
     * Test the order of a step: the systems by slot, then the events, the camera captured before them.
     */
    @Test
    void testOrder()
    {
        final Simulation simulation = new Simulation(SEED, Actions.createPlayers(1));
        final Camera camera = new Camera(WIDTH, HEIGHT, Scale.toMeters(WIDTH));
        simulation.addCamera(camera);
        assertEquals(1, simulation.getCameraCount());
        assertSame(camera, simulation.getCamera(0));
        final List<String> order = new ArrayList<>();
        simulation.getEvents().addListener(e -> order.add("event " + e.getKind()));
        simulation.getWorld().addSystem(step ->
        {
            order.add("stage");
            simulation.getEvents().stageEnd(0, 0);
        }, Slots.STAGE);
        simulation.getWorld().addSystem(step ->
        {
            order.add("actors");
            camera.translate(1.0, 0.0);
        }, Slots.ACTORS);
        simulation.getWorld().addSystem(step -> order.add("hero"), Slots.HERO);

        simulation.step(Scale.STEP_SECONDS);

        assertEquals(List.of("hero", "actors", "stage", "event STAGE_END"), order);
        assertEquals(0, simulation.getEvents().getCount());
        assertEquals(1.0, camera.getX(), PRECISION);
        final CameraView start = new CameraView();
        start.sample(camera, 0.0);
        assertEquals(start.getScale(), start.getOffsetX() - simulation.getView(0).getOffsetX(), PRECISION);
    }

    /**
     * Test the standard traits of the world: a speed moves the position, the previous position is kept for the
     * drawing.
     */
    @Test
    void testMovement()
    {
        final Simulation simulation = new Simulation(SEED, Actions.createPlayers(1));
        final long id = simulation.getWorld().create();
        simulation.getTransformables().add(id).setPosition(1.0, 2.0);
        simulation.getMovables().add(id).setVelocity(Scale.toSpeed(3.0), Scale.toSpeedY(1.0));
        simulation.getCollidables().add(id).setSize(1.0, 1.0);
        simulation.getWorld().flush();

        simulation.step(Scale.STEP_SECONDS);

        final Transformable position = simulation.getTransformables().get(id);
        final Movable speed = simulation.getMovables().get(id);
        assertEquals(1.0, position.getPreviousX(), PRECISION);
        assertEquals(1.0 + Scale.toMeters(3.0), position.getX(), PRECISION);
        assertEquals(2.0 - Scale.toMeters(1.0), position.getY(), PRECISION);
        assertEquals(Scale.toSpeed(3.0), speed.getVelocityX(), PRECISION);
        assertNotNull(simulation.getJumpables());
        assertNotNull(simulation.getCollision());
    }
}
