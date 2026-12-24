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

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.phased.PhasedBoss;
import com.b3dgs.lionheart.actor.boss.phased.PhasedFight;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Play the playtests of world 7 in their normal levels at 50 steps per second, with no restart, and check the
 * expectations of their routes (docs/levels.md, "What a playtest expects"): 7_1 from its start to its exit while the
 * water rises behind the hero, 7_2 from its start to boss 7 beaten and the end of the story (batch G20c, routes seeded
 * from the owner's recordings of the original).
 */
final class World7PlaytestTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Most bytes of a script. */
    private static final int MAX_SCRIPT = 1 << 20;
    /** Size of the view, the one of the search of the playtests. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** The water of 7_1 at the start, meters above the bottom of the map: 48 pixels. */
    private static final double WATER_START = 3.0;
    /** Precision of the water at the start, meters. */
    private static final double PRECISION = 0.5;
    /** Meters the water of 7_1 rises at least on the route: the hero climbs ahead of it. */
    private static final double WATER_RISE = 100.0;
    /**
     * Hits of the route on the demon: 269 points at 15 a hit with the first sword, the jump strokes turned into the
     * downward stroke in the step of the hit included (bosses.md, "Boss 7: the demon", "When the fight type is read");
     * the boss is gone in the step of the last one.
     */
    private static final int DEMON_HITS = 18;
    /** Strength of the downward stroke with the first sword. */
    private static final int DOWNWARD_STRENGTH = 15;
    /** The level of the exit of 7_1. */
    private static final ResourceKey LEVEL_7_2 = new ResourceKey("worlds/world-7/levels/7-2/level.json");

    /**
     * Read a playtest.
     *
     * @param stage The stage, as {@code 7-1}.
     * @return The playtest.
     */
    private static JsonObject read(String stage)
    {
        final ResourceKey key = new ResourceKey("playtests/stage-" + stage + ".json");
        final JsonObject script = new JsonReader().read(RESOURCES.readBytes(key, MAX_SCRIPT), key.path()).asObject();
        assertEquals("worlds/world-7/levels/" + stage + "/stage.json", script.get("level").asString());
        return script;
    }

    /**
     * Test that the script of 7_1 climbs the tower ahead of the rising water to the exit to 7_2: the water starts 48
     * pixels above the bottom of the map and rises by more than 100 meters on the way (the hero waits in it on the floor at
     * 60 meters, as in the recording), the hero never drowns, rides the
     * swinging platforms and hears the stone heads and the leapers.
     */
    @Test
    void testStage71()
    {
        final JsonObject script = read("7-1");
        final int steps = script.get("steps").asInt();
        try (RouteSearch.Run run = new RouteSearch.Run(RouteSearch.create(new ResourceKey(script.get("level")
                                                                                                    .asString()),
                                                                          SIZE)))
        {
            final StagePlay play = run.getPlay();
            final WaterLine water = WaterLine.get(play.getActors());
            double highest = Double.NEGATIVE_INFINITY;
            int before = 0;
            for (final RouteSearch.Hold hold : RouteSearch.read(script))
            {
                for (int i = 0; i < hold.steps() && !play.isEnded(); i++)
                {
                    final int keys = RouteSearch.held(hold, i, before);
                    run.step(keys);
                    before = keys;
                    if (run.getStep() == 1)
                    {
                        assertEquals(WATER_START, water.getLine(), PRECISION, "the water at the start");
                    }
                    highest = Math.max(highest, water.getLine());
                }
            }
            assertTrue(play.isEnded(), () -> "Reached x " + Scale.toPixels(run.getX()) + ", feet " + run.getFeet());
            assertFalse(play.isGameOver());
            assertEquals(0, play.getRestarts(0));
            assertEquals(LEVEL_7_2, play.getExit().level());
            assertTrue(run.getStep() <= steps);
            assertTrue(highest - WATER_START > WATER_RISE, "the water rose: " + highest);
            World1PlaytestTest.assertExpectations(script, run.getSeen());
            assertSeen(run, List.of("sfx61", "sfx62", "sfx63", "carried"));
        }
    }

    /**
     * Test that the script of 7_2 beats boss 7: the flyer, the statue and the demon, the lava raised to its top, then
     * the victory, the pose and the end of the stage, which ends the story. The steps are played one by one: the fight
     * of 7_2 is a boss part from its start, where {@link RouteSearch.Run#play(RouteSearch.Hold)} stops.
     */
    @Test
    void testStage72()
    {
        final JsonObject script = read("7-2");
        final int steps = script.get("steps").asInt();
        try (RouteSearch.Run run = new RouteSearch.Run(RouteSearch.create(new ResourceKey(script.get("level")
                                                                                                    .asString()),
                                                                          SIZE)))
        {
            final StagePlay play = run.getPlay();
            final PhasedFight fight = PhasedFight.get(play.getActors());
            int lava = 0;
            int state = PhasedBoss.SLEEP;
            int hits = 0;
            int points = PhasedBoss.HIT_POINTS;
            int before = 0;
            for (final RouteSearch.Hold hold : RouteSearch.read(script))
            {
                for (int i = 0; i < hold.steps() && !play.isEnded(); i++)
                {
                    final int keys = RouteSearch.held(hold, i, before);
                    run.step(keys);
                    before = keys;
                    lava = Math.max(lava, fight.getLava());
                    state = Math.max(state, fight.getState());
                    final PhasedBoss demon = findDemon(play.getActors());
                    if (demon != null && demon.getHits() > hits)
                    {
                        hits = demon.getHits();
                        points = demon.getHitPoints();
                        assertEquals(PhasedBoss.HIT_POINTS - DOWNWARD_STRENGTH * hits, points, "hit " + hits);
                    }
                }
            }
            assertTrue(play.isEnded(), () -> "state " + fight.getState());
            assertFalse(play.isGameOver());
            assertEquals(0, play.getRestarts(0));
            assertTrue(play.isBossVictory());
            assertTrue(BossPart.get(play.getActors()).isVictory());
            assertNull(play.getExit());
            assertEquals(PhasedBoss.DEAD, state);
            assertEquals(PhasedBoss.LAVA_TOP, lava, "the lava raised to its top");
            assertEquals(DEMON_HITS - 1, hits, "the hits before the last one, which kills");
            assertTrue(points <= DOWNWARD_STRENGTH, "the last hit kills");
            assertTrue(run.getStep() <= steps);
            World1PlaytestTest.assertExpectations(script, run.getSeen());
            assertSeen(run, List.of("sfx64", "sfx65", "sfx66", "sfx67", "sfx68", "sfx69", "sfx70", "becameStrokeDownward", "becameHappy"));
        }
    }

    /**
     * Find boss 7.
     *
     * @param actors The actors of the play.
     * @return The boss, {@code null} if it is not alive.
     */
    private static PhasedBoss findDemon(Actors actors)
    {
        PhasedBoss demon = null;
        for (int i = 0; i < actors.getCount() && demon == null; i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && actors.get(id).getBehaviour() instanceof final PhasedBoss boss)
            {
                demon = boss;
            }
        }
        return demon;
    }

    /**
     * Check that the route met probes.
     *
     * @param run The run.
     * @param probes The probes.
     */
    private static void assertSeen(RouteSearch.Run run, List<String> probes)
    {
        for (final String probe : probes)
        {
            assertTrue(run.getSeen().containsKey(probe), probe);
        }
    }
}
