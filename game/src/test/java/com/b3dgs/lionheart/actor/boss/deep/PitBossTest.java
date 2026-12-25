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
package com.b3dgs.lionheart.actor.boss.deep;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.platform.PlatformRegistry;
import com.b3dgs.lionheart.actor.swimmer.SwimmerRegistry;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test {@link PitBoss} (docs/remake/underworld.md, "Boss"), with its type file: the steps of its phases, its bubbles
 * and its swimmers by turn, its hits and its end.
 */
final class PitBossTest
{
    /** Tolerance of the places, pixels. */
    private static final double EPSILON = 1.0E-6;
    /** Steps of the wait. */
    private static final int WAIT = 300;
    /** Steps of a rise or of a way down. */
    private static final int MOVE = 144;
    /** Steps of an attack. */
    private static final int ATTACK = 500;
    /** Steps hidden. */
    private static final int HIDDEN = 150;
    /** Steps of a turn. */
    private static final int TURN = 2 * MOVE + ATTACK + HIDDEN;
    /** Strength of the first sword. */
    private static final int STROKE = 10;

    /** The play. */
    private final ActorFixture play = PitPlay.create();
    /** The boss, at the place of its record. */
    private final long id = PitPlay.create(play, 13, 208.0, 0.0);
    /** Its behaviour. */
    private final PitBoss boss = play.behaviour(id, PitBoss.class);

    /**
     * Create the test.
     */
    PitBossTest()
    {
        super();
    }

    /**
     * Take the shake of the screen asked since the last call.
     * 
     * @return {@code true} if one was asked.
     */
    private boolean takeShake()
    {
        return BossPart.get(play.getActors()).takeEarthquake();
    }

    /**
     * Strike the boss, then run the step where it sees it.
     * 
     * @param strength The strength.
     */
    private void strike(int strength)
    {
        play.getActors().get(id).strike(strength, Actor.RIGHT);
        play.step(1);
    }

    /**
     * Check a phase: it lasts its steps, from the state of its start.
     * 
     * @param phase The phase.
     * @param steps Its steps.
     * @param feet The feet at its last step, pixels.
     */
    private void assertPhase(PitBoss.Phase phase, int steps, double feet)
    {
        for (int i = 0; i < steps; i++)
        {
            assertEquals(phase, boss.getPhase(), "step " + i);
            play.step(1);
        }
        assertEquals(feet, PitPlay.getFeet(play, id), EPSILON, phase + " feet");
        assertEquals(224.0, PitPlay.getMiddle(play, id), EPSILON);
    }

    /**
     * Test the phases: 6 s hidden once, then turns of 938 steps, a shake at the start of each rise and way down.
     */
    @Test
    void testPhases()
    {
        play.hero(0, 25.0, 1.0);
        assertPhase(PitBoss.Phase.WAIT, WAIT, -80.0);
        assertTrue(takeShake(), "the start of the rise");
        final double sway = Math.sin(Math.toRadians((ATTACK - 1) * 4.0)) * 4.0;
        for (int turn = 0; turn < 2; turn++)
        {
            assertPhase(PitBoss.Phase.RISE, MOVE, -8.0);
            assertFalse(takeShake());
            assertPhase(PitBoss.Phase.ATTACK, ATTACK, -8.0 + sway);
            assertTrue(takeShake(), "the start of the way down");
            assertPhase(PitBoss.Phase.DOWN, MOVE, -80.0);
            takeShake();
            assertPhase(PitBoss.Phase.HIDDEN, HIDDEN, -80.0);
            assertTrue(takeShake(), "the start of the next rise");
        }
        assertEquals(938, TURN);
    }

    /**
     * Test the moves: half a pixel by step, then the sway of 4 pixels, 90 steps by turn.
     */
    @Test
    void testMoves()
    {
        play.step(WAIT + 1);
        assertEquals(-79.5, PitPlay.getFeet(play, id), EPSILON);
        play.step(MOVE);
        assertEquals(-8.0, PitPlay.getFeet(play, id), EPSILON, "the first step of the attack");
        double low = 0.0;
        double high = -80.0;
        for (int i = 0; i < 90; i++)
        {
            play.step(1);
            low = Math.min(low, PitPlay.getFeet(play, id));
            high = Math.max(high, PitPlay.getFeet(play, id));
        }
        assertEquals(-8.0, PitPlay.getFeet(play, id), EPSILON);
        assertEquals(-12.0, low, 0.01);
        assertEquals(-4.0, high, 0.01);
    }

    /**
     * Test the bubbles by attack: four, one each second, then six by groups of three, then four again; 30 pixels over the
     * feet of the boss.
     */
    @Test
    void testBubbles()
    {
        play.step(WAIT + MOVE);
        final List<Integer> four = List.of(50, 100, 150, 200);
        assertEquals(four, getBubbles());
        assertEquals(List.of(50, 55, 60, 150, 155, 160), getBubbles());
        assertEquals(four, getBubbles());
    }

    /**
     * Run an attack and the steps to the next one, and get the steps where its bubbles start.
     * 
     * @return The steps since the start of the attack.
     */
    private List<Integer> getBubbles()
    {
        assertEquals(PitBoss.Phase.ATTACK, boss.getPhase());
        final List<Integer> steps = new ArrayList<>();
        final Set<Long> seen = new HashSet<>(PitPlay.find(play, DeepRegistry.AIMED_BUBBLE));
        for (int i = 0; i < TURN; i++)
        {
            final double feet = PitPlay.getFeet(play, id);
            play.step(1);
            for (final Long bubble : PitPlay.find(play, DeepRegistry.AIMED_BUBBLE))
            {
                if (seen.add(bubble))
                {
                    steps.add(Integer.valueOf(i));
                    assertEquals(224.0, PitPlay.getMiddle(play, bubble.longValue()), EPSILON);
                    assertEquals(feet + 30.0, PitPlay.getFeet(play, bubble.longValue()), EPSILON);
                }
            }
        }
        return steps;
    }

    /**
     * Get the swimmers alive.
     * 
     * @return The swimmers, in the order of their creation.
     */
    private List<Long> getSwimmers()
    {
        return PitPlay.find(play, SwimmerRegistry.TIDE_SWIMMER);
    }

    /**
     * Test the swimmers: three at the first turn, 0, 1 and 2 s after the boss is down, at their places, 144 pixels high.
     */
    @Test
    void testSwimmers()
    {
        WaterLine.get(play.getActors()).set(4.0);
        play.step(WAIT + TURN - HIDDEN);
        assertEquals(PitBoss.Phase.HIDDEN, boss.getPhase());
        assertEquals(List.of(), getSwimmers());
        final double[] places =
        {
            432.0, 112.0, 304.0
        };
        for (int i = 0; i < places.length; i++)
        {
            play.step(1);
            final List<Long> alive = getSwimmers();
            assertEquals(i + 1, alive.size());
            assertEquals(places[i], PitPlay.getMiddle(play, alive.get(i).longValue()), EPSILON);
            assertEquals(144.0, PitPlay.getFeet(play, alive.get(i).longValue()), EPSILON);
            assertEquals(20, play.getActors().get(alive.get(i).longValue()).getHitPoints());
            play.step(49);
            assertEquals(i + 1, getSwimmers().size());
        }
    }

    /**
     * Test that never more than three swimmers are alive: none comes while they are, and the next turn gives one back for
     * each one beaten.
     */
    @Test
    void testSwimmersAlive()
    {
        WaterLine.get(play.getActors()).set(4.0);
        play.step(WAIT + TURN);
        final List<Long> first = getSwimmers();
        assertEquals(3, first.size());
        play.step(TURN);
        assertEquals(first, getSwimmers(), "no other while the three are alive");
        play.getActors().erase(first.get(1).longValue());
        play.step(TURN - HIDDEN);
        assertEquals(2, getSwimmers().size(), "the next one comes when the boss is down");
        int most = 0;
        for (int i = 0; i < 2 * TURN; i++)
        {
            play.step(1);
            most = Math.max(most, getSwimmers().size());
        }
        assertEquals(3, most);
        assertEquals(3, getSwimmers().size());
    }

    /**
     * Test the look: to the side of the hero.
     */
    @Test
    void testLook()
    {
        play.step(1);
        assertEquals(Chunks.MOVE, play.getActors().get(id).getAnimation().getName());
        play.hero(0, 25.0, 1.0);
        play.step(1);
        assertEquals("move-2", play.getActors().get(id).getAnimation().getName());
        play.hero(0, 5.0, 1.0);
        play.step(1);
        assertEquals(Chunks.MOVE, play.getActors().get(id).getAnimation().getName());
    }

    /**
     * Test the strokes: 200 hit points, each stroke counts, but in the 15 steps after a hit.
     */
    @Test
    void testStrokes()
    {
        final Actor actor = play.getActors().get(id);
        final BossPart part = BossPart.get(play.getActors());
        assertEquals(200, actor.getHitPoints());
        assertEquals(BossPart.NONE, part.getKept());
        play.step(1);
        play.takeEvents();
        strike(STROKE);
        assertEquals(190, actor.getHitPoints());
        assertEquals(190, part.getKept());
        assertEquals(1, play.countEvents(EventKind.SOUND, 25));
        for (int i = 0; i < PitBoss.SAFE; i++)
        {
            strike(STROKE);
            assertEquals(190, actor.getHitPoints(), "step " + i + " after the hit");
        }
        strike(15);
        assertEquals(175, actor.getHitPoints(), "a downward stroke");
    }

    /**
     * Test the number of strokes that beat it: fewer do not.
     * 
     * @param strength The strength of a stroke.
     * @param strokes The strokes.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "10, 20", "20, 10", "5, 40", "15, 14"
    })
    void testBeaten(int strength, int strokes)
    {
        final BossPart part = BossPart.get(play.getActors());
        play.step(1);
        for (int i = 1; i < strokes; i++)
        {
            strike(strength);
            play.step(PitBoss.SAFE);
            assertFalse(part.isVictory(), "stroke " + i);
        }
        assertTrue(play.getActors().exists(id));
        strike(strength);
        assertTrue(part.isVictory());
    }

    /**
     * Test the end: the tide stopped, the bridge of two platforms, the pose of 5 s asked with the jingle, a last flash of
     * 5 steps, then a big explosion; its bubbles and its swimmers stay, no other comes.
     */
    @Test
    void testEnd()
    {
        final WaterLine water = WaterLine.get(play.getActors());
        water.setWater(208, 136, 0, 0);
        water.setTide(24, 0.006, 128, 0.48);
        play.step(WAIT + TURN);
        play.step(MOVE + 60);
        final int bubbles = PitPlay.find(play, DeepRegistry.AIMED_BUBBLE).size();
        assertTrue(bubbles > 0);
        water.step();
        final int line = water.getRealLine();
        strike(200);
        final BossPart part = BossPart.get(play.getActors());
        assertTrue(part.isVictory());
        assertEquals(250, part.getHappy());
        assertTrue(part.takeDefeatSong());
        assertFalse(play.getActors().get(id).has(Actor.DAMAGING | Actor.HITABLE));
        for (int i = 0; i < 200; i++)
        {
            water.step();
            assertEquals(line, water.getRealLine());
        }
        final List<Long> bridge = PitPlay.find(play, PlatformRegistry.PATH_PLATFORM);
        assertEquals(List.of(208.0, 240.0),
                     bridge.stream().map(platform -> PitPlay.getMiddle(play, platform.longValue())).toList());
        assertEquals(Scale.toMeters(20.0), play.getActors().getTransformable(bridge.get(0).longValue()).getY());
        play.step(PitBoss.LAST_FLASH - 1);
        assertTrue(play.getActors().exists(id));
        play.step(1);
        assertFalse(play.getActors().exists(id));
        assertEquals(1, play.count(10), "one big explosion");
        assertEquals(bubbles, PitPlay.find(play, DeepRegistry.AIMED_BUBBLE).size());
        assertEquals(3, getSwimmers().size());
        play.step(2 * TURN);
        assertEquals(3, getSwimmers().size());
    }

    /**
     * Test the hit points after a death of the hero: the next boss has those left, and starts at its wait.
     */
    @Test
    void testKept()
    {
        play.step(WAIT + MOVE);
        for (int i = 0; i < 5; i++)
        {
            strike(STROKE);
            play.step(PitBoss.SAFE);
        }
        play.getActors().erase(id);
        final long other = PitPlay.create(play, 13, 208.0, 0.0);
        assertEquals(150, play.getActors().get(other).getHitPoints());
        assertEquals(PitBoss.Phase.WAIT, play.behaviour(other, PitBoss.class).getPhase());
        assertFalse(play.behaviour(other, PitBoss.class).isNext());
        assertEquals(other, BossPart.get(play.getActors()).getBoss());
    }
}
