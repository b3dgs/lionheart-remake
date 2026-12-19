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
package com.b3dgs.lionheart.fight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.platform.PathPlatform;
import com.b3dgs.lionheart.actor.walker.HoleJumper;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;

/**
 * The hero with the actors of world 1, on the test stage with the real type files and sheets: he stands on every kind
 * of platform as long as it can be walked on (collisions.md, "Carrying"; objects-common.md, "Type 0", "Spring", "Type
 * 2"; objects-swamp-tower.md, "Type 22"), takes a pickup with the body of the specs (collisions.md, "Contacts with the
 * objects": 56 pixels high, 7 wide), and the Jabberwalky (type 3) jumps with the offsets of its chunk and frames and
 * goes through a liana.
 */
final class ActorContactsTest
{
    /** Five seconds of play, steps. */
    private static final int FIVE_SECONDS = 5 * Scale.RATE;
    /** Same height. */
    private static final double EXACT = 1.0E-6;
    /** Left of the platforms, pixels, over the pit. */
    private static final double PLATFORM_X = 1990.0;
    /** Top of the record of the platforms, pixels. */
    private static final double PLATFORM_TOP = 88.0;
    /** Middle of the hero over the platforms, pixels. */
    private static final double HERO_X = 2006.0;
    /** Feet of the hero dropped over the platforms, pixels. */
    private static final double DROP = 124.0;
    /** Lowest sinking of the spring, pixels (objects-common.md, "Spring", 4: 6). */
    private static final double SPRING_DEPTH = 6.0;
    /** Body of the hero standing, pixels (collisions.md: 56). */
    private static final double BODY = 56.0;
    /** Head of the hero for the map, pixels: the old box of his contacts. */
    private static final double HEAD = 48.0;
    /** Type of a crystal. */
    private static final int CRYSTAL = 5;
    /** Type file of a crystal. */
    private static final String CRYSTAL_FILE = "worlds/world-1/sprites/pickup-3-type.json";
    /** Type file of the Jabberwalky. */
    private static final String JUMPER_FILE = "worlds/world-1/sprites/hole-jumper-type.json";
    /** Distance from the position of the Jabberwalky to its feet, pixels ({@code baseLine}). */
    private static final double JUMPER_BASE = 24.0;
    /** Middle of the rope of the test stage, pixels. */
    private static final double ROPE_X = 89 * 16.0;
    /** Line of the rope, pixels. */
    private static final double ROPE = 128.0;

    /**
     * Create a record of world 1.
     * 
     * @param type The type.
     * @param x The left, pixels.
     * @param top The top, pixels.
     * @param flags The flags.
     * @param params The parameters.
     * @return The record.
     */
    private static Placed record(int type, double x, double top, int flags, int... params)
    {
        return new Placed(1,
                          1,
                          type,
                          new PlacedArea(Scale.toMeters(x), Scale.toMeters(top), 0.0, 0.0),
                          Placed.NO_RECORD,
                          0,
                          flags,
                          params);
    }

    /**
     * Run steps until the hero lands.
     * 
     * @param stage The stage.
     */
    private static void land(FightStage stage)
    {
        stage.step(1);
        for (int i = 0; i < Scale.RATE && stage.hero().isInAir(); i++)
        {
            stage.step(1);
        }
        assertFalse(stage.hero().isInAir(), "landed");
    }

    /**
     * Check that the hero stands on an actor in this step: on the ground, his feet on its top.
     * 
     * @param stage The stage.
     * @param id The actor.
     * @param step The step, for the message.
     */
    private static void assertStands(FightStage stage, long id, int step)
    {
        assertFalse(stage.hero().isInAir(), "Step " + step);
        assertEquals(Scale.toPixels(stage.actors().getTop(id)), stage.feet(), EXACT, "Step " + step);
        assertEquals(0, stage.actors().get(id).getContacts().getStanding(), "Step " + step);
    }

    /**
     * Count the pickups of the first player seen, then forget the events.
     * 
     * @param stage The stage.
     * @return The number.
     */
    private static long countPickups(FightStage stage)
    {
        return stage.takeEvents().stream().filter(e -> e.kind() == EventKind.PICKUP && e.player() == 0).count();
    }

    /**
     * A platform that springs under him (objects 1 and 2 of 1-1: speed 0, one waypoint (0, 0), bit 2): it sinks by 6
     * pixels and comes back while he stands on it, and carries him all the way for 5 seconds. Its offset moves its box:
     * the collision sees it move up and lifts him.
     */
    @Test
    void testStandOnSpringPlatform()
    {
        final FightStage stage = new FightStage(HERO_X, DROP);
        final long id = stage.addActor("worlds/world-1/sprites/path-platform-type.json",
                                       record(0, PLATFORM_X, PLATFORM_TOP, PathPlatform.FLAG_SPRING, 0, 0, 0, -1));
        stage.step(1);
        final double rest = Scale.toPixels(stage.actors().getTop(id));
        land(stage);
        double lowest = rest;
        for (int step = 0; step < FIVE_SECONDS; step++)
        {
            stage.step(1);
            assertStands(stage, id, step);
            lowest = Math.min(lowest, stage.feet());
        }
        assertEquals(rest - SPRING_DEPTH, lowest, EXACT);
        assertEquals(rest, stage.feet(), EXACT);
        stage.close();
    }

    /**
     * A platform floating on the water (type 22) sinks while he stands on it: he stays on it for 5 seconds.
     */
    @Test
    void testStandOnSinkingPlatform()
    {
        final FightStage stage = new FightStage(HERO_X, DROP);
        final long id = stage.addActor("worlds/world-1/sprites/sinking-platform-type.json",
                                       record(22, PLATFORM_X, PLATFORM_TOP, 0));
        stage.step(1);
        final double rest = Scale.toPixels(stage.actors().getTop(id));
        land(stage);
        for (int step = 0; step < FIVE_SECONDS; step++)
        {
            stage.step(1);
            assertStands(stage, id, step);
        }
        assertTrue(stage.feet() < rest, "sunk");
        stage.close();
    }

    /**
     * The hit-me platform (type 2, freezing time 150): hit, it freezes at the end of its turn and stays walkable during
     * its 150 steps, the warning included, then turns and lets him fall. Its frozen picture, played once in the sheet,
     * does not end the freeze (objects-common.md, "Type 2", 2: only {@code WARN} has an end).
     */
    @Test
    void testStandOnFreezablePlatform()
    {
        final int freeze = 150;
        final FightStage stage = new FightStage(HERO_X, ROPE);
        final long id = stage.addActor("worlds/world-1/sprites/freezable-platform-type.json",
                                       record(2, PLATFORM_X, PLATFORM_TOP, 0, freeze));
        stage.step(1);
        final Actor actor = stage.actors().get(id);
        assertTrue(actor.strike(1, Actor.RIGHT));
        for (int i = 0; i < Scale.RATE * 2 && !actor.has(Actor.WALKABLE); i++)
        {
            stage.step(1);
        }
        assertTrue(actor.has(Actor.WALKABLE), "frozen");
        stage.drop(HERO_X, Scale.toPixels(stage.actors().getTop(id)) + 1.0);
        land(stage);
        int stood = 0;
        while (actor.has(Actor.WALKABLE))
        {
            assertStands(stage, id, stood);
            stage.step(1);
            stood++;
        }
        assertTrue(stood > freeze - Scale.RATE / 2, "stood " + stood);
        stage.step(2);
        assertTrue(stage.hero().isInAir(), "it turns: he falls");
        stage.close();
    }

    /**
     * A pickup over his head, higher than his box for the map (48 pixels) but in his body (56): he takes it standing.
     * One whose bottom is the top of his body is not taken (the top and the bottom do not count).
     */
    @Test
    void testTakePickupOverHead()
    {
        final FightStage stage = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        stage.step(1);
        final double bottom = FightStage.FLOOR + (HEAD + BODY) / 2.0;
        final long over = stage.addActor(CRYSTAL_FILE,
                                         record(CRYSTAL, FightStage.FLAT_X - 8.0, bottom + 16.0, 0));
        stage.takeEvents();
        stage.step(3);

        assertEquals(1L, countPickups(stage));
        assertFalse(stage.actors().exists(over));

        final FightStage above = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        above.step(1);
        final long out = above.addActor(CRYSTAL_FILE,
                                        record(CRYSTAL, FightStage.FLAT_X - 8.0, FightStage.FLOOR + BODY + 16.0, 0));
        above.takeEvents();
        above.step(3);

        assertEquals(0L, countPickups(above));
        assertTrue(above.actors().exists(out));
        stage.close();
        above.close();
    }

    /**
     * He takes a pickup on the floor by walking into it, and one above his reach standing by jumping into it.
     */
    @Test
    void testTakePickupWalkingAndJumping()
    {
        final FightStage walk = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        walk.step(1);
        walk.addActor(CRYSTAL_FILE, record(CRYSTAL, FightStage.FLAT_X + 32.0, FightStage.FLOOR + 16.0, 0));
        walk.takeEvents();
        walk.hold(Actions.RIGHT, true);
        long taken = 0;
        for (int i = 0; i < Scale.RATE && taken == 0; i++)
        {
            walk.step(1);
            taken = countPickups(walk);
        }
        assertEquals(1L, taken, "walking");

        final FightStage jump = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        jump.step(1);
        jump.addActor(CRYSTAL_FILE, record(CRYSTAL, FightStage.FLAT_X - 8.0, FightStage.FLOOR + BODY + 32.0, 0));
        jump.step(3);
        assertEquals(0L, countPickups(jump), "out of reach standing");
        jump.hold(Actions.UP, true);
        taken = 0;
        for (int i = 0; i < Scale.RATE && taken == 0; i++)
        {
            jump.step(1);
            taken = countPickups(jump);
        }
        assertEquals(1L, taken, "jumping");
        walk.close();
        jump.close();
    }

    /**
     * The Jabberwalky jumps with the offsets of the original (original/animations.tsv, 1_x enemy 8): the chunk
     * {@code JUMP} is 2 pixels right and 8 up, its crouching frame adds none, its rising frame 1 right and 14 up, so that
     * its frames of 32 and 46 pixels stand on its feet like its walk of 24.
     */
    @Test
    void testJumperJumpOffsets()
    {
        final FightStage stage = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        final long id = stage.addActor(JUMPER_FILE,
                                       record(3, 1900.0, FightStage.FLOOR + JUMPER_BASE, 0, 50, 150));
        final Actor actor = stage.actors().get(id);
        stage.step(1);
        final HoleJumper jumper = (HoleJumper) actor.getBehaviour();
        for (int i = 0; i < FIVE_SECONDS * 2 && jumper.getPhase() == HoleJumper.WALKS; i++)
        {
            stage.step(1);
        }
        assertEquals(HoleJumper.CROUCHES, jumper.getPhase());
        assertEquals(2.0, Scale.toPixels(actor.getOffsetX()), EXACT);
        assertEquals(8.0, Scale.toPixels(actor.getOffsetY()), EXACT);
        while (jumper.getPhase() == HoleJumper.CROUCHES)
        {
            stage.step(1);
        }
        assertEquals(HoleJumper.RISES, jumper.getPhase());
        assertEquals(3.0, Scale.toPixels(actor.getOffsetX()), EXACT);
        assertEquals(22.0, Scale.toPixels(actor.getOffsetY()), EXACT);
        stage.close();
    }

    /**
     * A liana is no ground for the Jabberwalky ({@code EnemyGroundCheck}: a {@code ROPE} tile is ignored): put over the
     * rope of the test stage, it does not walk on it but falls through it to the floor.
     */
    @Test
    void testJumperThroughLiana()
    {
        final FightStage stage = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        final double feet = ROPE + 4.0;
        final long id = stage.addActor(JUMPER_FILE,
                                       record(3, ROPE_X - 24.0, feet + JUMPER_BASE, 0, 50, 95));
        final Actor actor = stage.actors().get(id);
        stage.step(1);
        final HoleJumper jumper = (HoleJumper) actor.getBehaviour();
        for (int step = 0; step < FIVE_SECONDS; step++)
        {
            stage.step(1);
            final double now = Scale.toPixels(stage.actors().getTransformable(id).getY()) - JUMPER_BASE;
            assertFalse(jumper.getPhase() == HoleJumper.WALKS && Math.abs(now - ROPE) < 1.0, "on the rope " + step);
        }
        assertEquals(FightStage.FLOOR,
                     Scale.toPixels(stage.actors().getTransformable(id).getY()) - JUMPER_BASE,
                     EXACT);
        stage.close();
    }
}
