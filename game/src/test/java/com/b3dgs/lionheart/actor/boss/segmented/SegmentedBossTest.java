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
package com.b3dgs.lionheart.actor.boss.segmented;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of boss 4 (docs/reference/specs/bosses.md, "Boss 4", "Death of boss 4", "The hero dies"): the lengths of its
 * phases at 50 steps, its moves, its hits and its death, its parts.
 */
final class SegmentedBossTest
{
    /** Tolerance of the positions. */
    private static final double EPSILON = 1.0E-6;
    /** The x of its record, meters. */
    private static final double X = 100.0;
    /** The top of its record, meters. */
    private static final double TOP = 20.0;
    /** The animations of the head and the parts. */
    private static final String[] ANIMATIONS =
    {
        "die 30 1 once", "star 20 1 loop", "move 30 1 loop", "jump 60 1 once", "gehi 20 1 once", "atck 150 1 once"
    };

    /**
     * Make a play of the boss and its twelve parts, enemies 10 to 21.
     *
     * @return The play.
     */
    private static ActorFixture play()
    {
        final Map<Integer, ActorKind> enemies = new HashMap<>();
        enemies.put(Integer.valueOf(9),
                    ActorFixture.kind(SegmentedRegistry.SEGMENTED_BOSS,
                                      48,
                                      64,
                                      124,
                                      "{\"parts\": [10, 21], \"hurtingParts\": 4, \"hitSound\": 46, \"jumpSound\": 22,"
                                                + " \"happy\": 200}",
                                      ANIMATIONS));
        for (int enemy = 10; enemy <= 21; enemy++)
        {
            enemies.put(Integer.valueOf(enemy), ActorFixture.kind(25, 16, 32, 60, null, ANIMATIONS));
        }
        final ActorFixture play = new ActorFixture(1, new ActorSet(enemies, Map.of()));
        play.view(0, X - 10.0, TOP - 10.0);
        return play;
    }

    /**
     * Create the boss at its record.
     *
     * @param play The play.
     * @return The boss.
     */
    private static long boss(ActorFixture play)
    {
        final ActorKind kind = play.getActors().getSet().getEnemy(9);
        final Placed placed = new Placed(99,
                                         9,
                                         kind.getType(),
                                         new PlacedArea(X, TOP - 4.0, 3.0, 4.0),
                                         0,
                                         0,
                                         Placed.LARGE_WINDOW,
                                         new int[]
                                         {
                                             0
                                         });
        final long id = play.getActors().create(kind, placed, X, TOP, 0, false);
        play.getSimulation().getWorld().flush();
        return id;
    }

    /**
     * Run steps and note each change of mode.
     *
     * @param play The play.
     * @param boss The boss.
     * @param steps The steps.
     * @return The changes, as {@code step:mode}.
     */
    private static List<String> modes(ActorFixture play, SegmentedBoss boss, int steps)
    {
        final List<String> changes = new ArrayList<>();
        int mode = boss.getMode();
        for (int step = 1; step <= steps; step++)
        {
            play.step(1);
            if (boss.getMode() != mode)
            {
                mode = boss.getMode();
                changes.add(step + ":" + mode);
            }
        }
        return changes;
    }

    /**
     * Test the phases, the hero far to the right: rise 153 steps (parts at 124), stand 120, walk 210 for 420 pixels,
     * stand 360, so the first jump 843 steps after its creation; six jumps of 120 steps, 70 pixels to the left each,
     * 20 steps of stand between them; after the sixth, back to its record and a stand of 160, then the walk again.
     */
    @Test
    void testPhases()
    {
        final ActorFixture play = play();
        play.hero(0, X + 60.0, 6.0);
        final long id = boss(play);
        final SegmentedBoss boss = play.behaviour(id, SegmentedBoss.class);
        assertEquals(SegmentedBoss.RISE, boss.getMode());
        assertEquals(400, boss.getHitPoints());
        assertEquals(id, BossPart.get(play.getActors()).getBoss());
        assertEquals(TOP - 124.0 / 16.0,
                     play.getActors().get(id).getClip(),
                     EPSILON,
                     "cut at the ground line, its base line of 124 pixels under its place: as deep as its rise");
        play.step(123);
        assertEquals(0, boss.getParts().length);
        assertEquals(-SegmentedBoss.SIXTEENTH, boss.getHeight());
        play.step(1);
        assertEquals(12, boss.getParts().length, "the parts at step 124");
        assertEquals(0, boss.getHeight());
        final List<String> changes = modes(play, boss, 153 - 124 + 120 + 210 + 360 - 1);
        assertEquals(List.of("29:0", "149:1", "359:0"), changes, "stand at 153, walk at 273, stand at 483");
        assertEquals(Scale.toPixels(X) + 420, boss.getX(), "the walk, 420 pixels");
        final int walked = boss.getX();
        play.step(1);
        assertEquals(SegmentedBoss.JUMP, boss.getMode(), "the first jump at 843");
        int highest = 0;
        for (int i = 0; i < SegmentedBoss.JUMP_LENGTH; i++)
        {
            play.step(1);
            highest = Math.max(highest, boss.getHeight());
        }
        assertEquals(1855, highest, "115.9 pixels");
        assertEquals(SegmentedBoss.STAND, boss.getMode(), "the jump lasts 120 steps");
        assertEquals(walked - 70, boss.getX(), "70 pixels per jump");
        assertEquals(0, boss.getHeight());
        assertEquals(5, boss.getJumps());
        final List<String> jumps = modes(play, boss, 5 * 140 + 160);
        assertEquals(List.of("20:2", "140:0", "160:2", "280:0", "300:2", "420:0", "440:2", "560:0", "580:2", "700:0",
                             "860:1"),
                     jumps,
                     "far jumps, a stand of 20; after the sixth a stand of 160, then the walk");
        assertEquals((int) Scale.toPixels(X), boss.getX(), "back to its record");
    }

    /**
     * Test the parts: the first four hurt, all take the move and the height of the head, none can be hit.
     */
    @Test
    void testParts()
    {
        final ActorFixture play = play();
        play.hero(0, X + 60.0, 6.0);
        final long id = boss(play);
        final SegmentedBoss boss = play.behaviour(id, SegmentedBoss.class);
        play.step(124 + 2);
        final long[] parts = boss.getParts();
        final Actors actors = play.getActors();
        for (int i = 0; i < parts.length; i++)
        {
            final Actor part = actors.get(parts[i]);
            assertEquals(i < 4, part.has(Actor.DAMAGING), "hands and feet hurt");
            assertFalse(part.has(Actor.HITABLE));
        }
        modes(play, boss, 153 - 126 + 120 + 10);
        final double head = actors.getTransformable(id).getX();
        final double part = actors.getTransformable(parts[5]).getX();
        play.step(20);
        assertEquals(actors.getTransformable(id).getX() - head, actors.getTransformable(parts[5]).getX() - part, EPSILON);
        assertEquals(Scale.toMeters(40.0), actors.getTransformable(id).getX() - head, EPSILON, "2 pixels per step");
    }

    /**
     * Test the hits: effect 46, a flash of 21 steps on the head and the four first parts, the hit points kept; in a
     * stand a hit takes 15 from the delay and starts 20 steps of hurt; a hit every 22 steps at most.
     */
    @Test
    void testHits()
    {
        final ActorFixture play = play();
        play.hero(0, X + 60.0, 6.0);
        final long id = boss(play);
        final SegmentedBoss boss = play.behaviour(id, SegmentedBoss.class);
        final Actor actor = play.getActors().get(id);
        play.step(153 + 10);
        assertEquals(SegmentedBoss.STAND, boss.getMode());
        final int delay = boss.getDelay();
        assertTrue(actor.strike(20, Actor.RIGHT));
        play.step(1);
        assertEquals(380, boss.getHitPoints());
        assertEquals(380, BossPart.get(play.getActors()).getKept());
        assertEquals(SegmentedBoss.HURT, boss.getMode());
        assertEquals(delay - 15, boss.getDelay(), "the delay does not move in the hurt");
        assertEquals(21 - 1, play.getActors().get(boss.getParts()[3]).getFlashSteps(), "21, less its own step");
        assertEquals(0, play.getActors().get(boss.getParts()[4]).getFlashSteps());
        assertEquals(1, play.countEvents(EventKind.SOUND, 46));
        assertEquals(21, actor.getFlashSteps(), "the flash of the head");
        play.step(19);
        assertEquals(SegmentedBoss.STAND, boss.getMode(), "20 steps of hurt");
        play.step(2);
        assertEquals(0, actor.getFlashSteps(), "the flash of the head ends after 21 steps: it is not drawn white");
        int hits = 0;
        int points = boss.getHitPoints();
        for (int i = 0; i < 220; i++)
        {
            actor.strike(10, Actor.RIGHT);
            play.step(1);
            if (boss.getHitPoints() != points)
            {
                hits++;
                points = boss.getHitPoints();
            }
        }
        assertEquals(10, hits, "a hit every 22 steps");
    }

    /**
     * Test the victory by scripted hits: 20 hits of 20, then the death of 300 steps without a move, the parts explode,
     * the head is erased, no hit points kept, and the fight is won with the pose of 200 steps.
     */
    @Test
    void testBeaten()
    {
        final ActorFixture play = play();
        play.hero(0, X + 60.0, 6.0);
        final long id = boss(play);
        final SegmentedBoss boss = play.behaviour(id, SegmentedBoss.class);
        final Actor actor = play.getActors().get(id);
        final long[] parts;
        int steps = 0;
        while (boss.getMode() != SegmentedBoss.DIE && steps < 2000)
        {
            actor.strike(20, Actor.RIGHT);
            play.step(1);
            steps++;
        }
        assertEquals(SegmentedBoss.DIE, boss.getMode());
        assertTrue(steps <= 124 + 20 * 22, "a hit each 22 steps, from its creation");
        assertEquals(BossPart.NONE, BossPart.get(play.getActors()).getKept());
        assertFalse(actor.has(Actor.DAMAGING));
        parts = boss.getParts();
        assertEquals(12, parts.length);
        for (final long part : parts)
        {
            assertFalse(play.getActors().get(part).has(Actor.DAMAGING), "no part hurts any more");
        }
        final int x = boss.getX();
        final int height = boss.getHeight();
        play.step(299);
        assertTrue(play.getActors().exists(id));
        assertEquals(x, boss.getX(), "no move");
        assertEquals(height, boss.getHeight());
        assertFalse(BossPart.get(play.getActors()).isVictory());
        play.step(1);
        assertFalse(play.getActors().exists(id), "erased after 300 steps");
        for (final long part : parts)
        {
            assertFalse(play.getActors().exists(part), "the parts explode");
        }
        assertTrue(BossPart.get(play.getActors()).isVictory());
        assertEquals(200, BossPart.get(play.getActors()).getHappy());
    }

    /**
     * Test the restart after a death of the hero: a new boss rises with the hit points kept.
     */
    @Test
    void testKept()
    {
        final ActorFixture play = play();
        BossPart.get(play.getActors()).keep(120);
        final long id = boss(play);
        assertEquals(120, play.behaviour(id, SegmentedBoss.class).getHitPoints());
        assertEquals(SegmentedBoss.RISE, play.behaviour(id, SegmentedBoss.class).getMode());
    }
}
