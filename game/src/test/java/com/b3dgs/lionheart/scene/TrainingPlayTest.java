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
package com.b3dgs.lionheart.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.stage.StageHint;

/**
 * Test the stage of the training (docs/remake/training.md): its hints along the way, and each move it teaches played
 * with the actions its text names, from its start to its exit.
 */
final class TrainingPlayTest
{
    /** The playtest of the stage. */
    private static final ResourceKey SCRIPT = new ResourceKey("playtests/stage-training.json");
    /** Most bytes of the playtest. */
    private static final int MAX_SCRIPT = 1 << 20;
    /** Type of a dummy. */
    private static final int DUMMY = 6;
    /** Ground of the swords, cells. */
    private static final double BANK = 13.0;
    /** Steps on guard before a stroke. */
    private static final int GUARD = 10;
    /** Steps of a stroke. */
    private static final int STROKE = 24;
    /** A small distance, cells. */
    private static final double NEAR = 0.01;

    /**
     * Check that the strokes since the last call hit a dummy, which stays.
     * 
     * @param walk The walk.
     * @param stroke The stroke, for the message.
     */
    private static void assertStruck(TrainingWalk walk, String stroke)
    {
        final List<Long> struck = walk.hold().step(STROKE).takeStruck();
        assertFalse(struck.isEmpty(), stroke);
        for (final Long id : struck)
        {
            assertEquals(DUMMY, walk.play().getActors().get(id.longValue()).getType(), stroke);
        }
    }

    /**
     * Place the hero on the ground of the swords, facing the right.
     * 
     * @param walk The walk.
     * @param x The middle of the hero, cells.
     */
    private static void place(TrainingWalk walk, double x)
    {
        walk.play().place(0, x, BANK);
        walk.hero().setRight(true);
        walk.hold().step(STROKE).takeStruck();
    }

    /**
     * Test the whole way with the moves of the texts: every hint in the order of the stage, each once, the enemy
     * beaten, the exit, without a death.
     */
    @Test
    void testWalk()
    {
        try (TrainingWalk walk = new TrainingWalk())
        {
            walk.cross();
            assertFalse(walk.play().isEnded());
            walk.fight();
            assertEquals(-1, walk.getEnemy(), "beaten");
            walk.leave();

            final List<String> met = new ArrayList<>(walk.getHints());
            met.removeIf(String::isEmpty);
            assertEquals(walk.play().getStage().getFile().hints().stream().map(StageHint::text).toList(), met);
            assertEquals(0, walk.play().getRestarts(0));
            assertTrue(walk.play().getPickups() >= 3, "the crystals");
        }
    }

    /**
     * Test the parts of the hints: each shows from its left to its right, and nothing outside of them.
     */
    @Test
    void testHints()
    {
        try (TrainingWalk walk = new TrainingWalk())
        {
            final StagePlay play = walk.play();
            final List<StageHint> hints = play.getStage().getFile().hints();
            assertEquals(hints.get(0), play.getHint(0), "shown at the start, before the first step");
            double end = 0.0;
            for (final StageHint hint : hints)
            {
                assertTrue(hint.from() >= end, hint.text());
                if (hint.from() > end + 1.0)
                {
                    assertNull(hintAt(walk, hint.from() - 0.5), hint.text());
                }
                assertEquals(hint, hintAt(walk, hint.from() + NEAR));
                assertEquals(hint, hintAt(walk, hint.to() - NEAR));
                end = hint.to();
            }
            assertNull(hintAt(walk, end + NEAR));
        }
    }

    /**
     * Get the hint of a place, the hero high in the air.
     * 
     * @param walk The walk.
     * @param x The place, cells.
     * @return The hint after a step there.
     */
    private static StageHint hintAt(TrainingWalk walk, double x)
    {
        walk.play().place(0, x, 24.0);
        walk.hold().step(1);
        return walk.play().getHint(0);
    }

    /**
     * Test that the dummy of each place takes the strokes the place teaches: forward, up and turning, the sweep of the
     * legs, the one of a jump, the one down in a fall, and the one of the rope.
     */
    @Test
    void testStrokes()
    {
        try (TrainingWalk walk = new TrainingWalk())
        {
            place(walk, 161.9);
            walk.hold(Actions.ATTACK).step(GUARD).hold(Actions.ATTACK, Actions.RIGHT).step(STROKE);
            assertStruck(walk, "forward");
            walk.hold(Actions.ATTACK).step(GUARD).hold(Actions.ATTACK, Actions.UP).step(STROKE);
            assertStruck(walk, "up");
            place(walk, 162.3);
            walk.hold(Actions.ATTACK).step(GUARD).hold(Actions.ATTACK, Actions.LEFT).step(STROKE);
            assertStruck(walk, "turning");

            place(walk, 170.9);
            walk.hold(Actions.DOWN).step(GUARD).hold(Actions.DOWN, Actions.ATTACK).step(GUARD);
            assertTrue(walk.hero().isKneeling());
            walk.hold(Actions.ATTACK, Actions.RIGHT).step(STROKE);
            assertStruck(walk, "sweep");

            place(walk, 181.9);
            walk.hold(Actions.JUMP).step(30).hold(Actions.ATTACK).step(STROKE);
            assertStruck(walk, "jump");
            place(walk, 184.0);
            walk.hold(Actions.JUMP).step(25).hold(Actions.DOWN, Actions.ATTACK).step(STROKE);
            assertStruck(walk, "down");

            place(walk, 144.8);
            walk.jump();
            assertTrue(walk.hero().isHanging(), "at the rope over the bank");
            walk.hero().setRight(true);
            walk.step(1).takeStruck();
            walk.hold(Actions.ATTACK).step(STROKE);
            assertStruck(walk, "rope");
        }
    }

    /**
     * Test that a fall never hurts before the fight: the hero dropped over each cell of the way lands with his hearts,
     * and the bottoms of the hole and of the pit have a way back up.
     */
    @Test
    void testFalls()
    {
        try (TrainingWalk walk = new TrainingWalk())
        {
            final int hearts = walk.play().getStock(0).getHitPoints();
            for (int x = 10; x < 200; x++)
            {
                walk.play().place(0, x + 0.5, 24.0);
                walk.hold().step(2).until("lands", () -> !walk.hero().isInAir());
                assertTrue(walk.feet() >= 8.0, "at " + x);
            }
            assertEquals(hearts, walk.play().getStock(0).getHitPoints());

            walk.play().place(0, 60.0, 9.0);
            walk.hold().step(1).hold(Actions.RIGHT, Actions.JUMP).step(30).hold(Actions.RIGHT)
                .until("out of the hole", () -> !walk.hero().isInAir());
            assertEquals(11.0, walk.feet(), NEAR);
            walk.play().place(0, 133.0, 8.0);
            walk.hold().step(1).hold(Actions.LEFT, Actions.JUMP).step(30).hold(Actions.LEFT)
                .until("back from the pit", () -> !walk.hero().isInAir());
            assertEquals(11.0, walk.feet(), NEAR);
            walk.play().place(0, 138.0, 8.0);
            walk.hold().step(1).hold(Actions.RIGHT, Actions.JUMP).step(30).hold(Actions.RIGHT)
                .until("lands", () -> !walk.hero().isInAir());
            assertEquals(8.0, walk.feet(), NEAR, "the bank needs the rope");
        }
    }

    /**
     * Test a death in the fight: the hero comes back at the checkpoint before the hollow, the enemy is there again.
     */
    @Test
    void testDeath()
    {
        try (TrainingWalk walk = new TrainingWalk())
        {
            walk.play().place(0, 197.0, BANK);
            walk.hold(Actions.RIGHT).until("the hollow", () -> walk.x() >= 208.0);
            assertTrue(walk.getEnemy() >= 0);
            final Hero hero = walk.hero();
            assertTrue(hero.die(walk.play().getPlace(0)));
            walk.hold().until("restarts", () -> walk.play().getRestarts(0) > 0);
            assertEquals(199.5, walk.x(), 1.0);
            assertEquals("training.fight", walk.step(1).play().getHint(0).text());
            walk.fight().leave();
        }
    }

    /**
     * Test the playtest of the stage: it ends the stage, with every hint met and no restart.
     */
    @Test
    void testScript()
    {
        final JsonObject script = new JsonReader().read(TrainingWalk.RESOURCES.readBytes(SCRIPT, MAX_SCRIPT),
                                                        SCRIPT.path())
                                                  .asObject();
        assertEquals(TrainingWalk.getStage().path(), script.get("level").asString());
        final JsonArray events = script.get("input").asArray();
        try (TrainingWalk walk = new TrainingWalk())
        {
            final List<Action> held = new ArrayList<>();
            int next = 0;
            for (int step = 0; step < script.get("steps").asInt() && !walk.play().isEnded(); step++)
            {
                while (next < events.size() && events.get(next).asObject().get("step").asInt() == step)
                {
                    final JsonObject event = events.get(next).asObject();
                    final Action action = Actions.LIST.stream()
                                                      .filter(a -> a.name().equals(event.get("action").asString()))
                                                      .findFirst()
                                                      .orElseThrow();
                    held.remove(action);
                    if (event.get("down").asBoolean())
                    {
                        held.add(action);
                    }
                    next++;
                }
                walk.hold(held.toArray(new Action[0])).step(1);
            }
            assertTrue(walk.play().isEnded());
            assertEquals(0, walk.play().getRestarts(0));
        }
    }
}
