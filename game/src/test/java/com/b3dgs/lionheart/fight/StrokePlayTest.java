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

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.HeroLook;
import com.b3dgs.lionheart.actor.HeroSight;
import com.b3dgs.lionheart.actor.boss.phased.PhasedBoss;
import com.b3dgs.lionheart.actor.device.Target;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;

/**
 * The strokes played by the stick (docs/reference/specs/hero-fight.md, "Stroke counter", "On the ground", "Kneeling",
 * "In the air", "A stroke hits", "The downward stroke bounces"), on the test stage with its training dummy.
 */
final class StrokePlayTest
{
    /** Steps of the sword raised before the guard ("Consequences": 6). */
    private static final int RAISE = 6;
    /** Middle of the hero in reach of the dummy with a forward stroke, pixels: the dummy starts at 160. */
    private static final double NEAR_DUMMY = 140.0;
    /** Middle of the hero above the middle of the dummy, pixels. */
    private static final double OVER_DUMMY = 176.0;
    /** A rope of the stage, pixels. */
    private static final double ROPE_X = 89 * 16.0;
    /** Bottom of the zone of the rope stroke under the rope, pixels ("Hit zones": 32). */
    private static final double ROPE_ZONE_BOTTOM = 32.0;
    /** Lowest feet of the drop searched for a falling jump stroke on the dummy, pixels. */
    private static final double DROP_LOW = 60.0;
    /** Highest feet of the drop searched for a falling jump stroke on the dummy, pixels. */
    private static final double DROP_HIGH = 200.0;
    /** Feet over the dummy, pixels: its top is at 96. */
    private static final double HIGH = 140.0;

    /**
     * Put the hero on guard: fire held for the 6 steps of the sword raised, then one step of guard.
     * 
     * @param stage The stage.
     */
    private static void guard(FightStage stage)
    {
        stage.step(2);
        stage.hold(Actions.ATTACK, true);
        for (int i = 0; i < RAISE; i++)
        {
            stage.step(1);
            assertEquals(StrokeRoutines.PICTURE_LOWER, stage.hero().getPicture());
            assertEquals(i + 1, stage.fighter().getCounter());
        }
        stage.step(1);
        assertEquals(StrokeRoutines.PICTURE_GUARD, stage.hero().getPicture());
        assertEquals(StrokeRoutines.GUARD, stage.fighter().getCounter());
    }

    /**
     * Play a stroke and record the picture of each step until it is over.
     * 
     * @param stage The stage.
     * @return The pictures of the indices from 1, then the picture of the step it ends.
     */
    private static List<Integer> play(FightStage stage)
    {
        final List<Integer> pictures = new ArrayList<>();
        stage.step(1);
        while (stage.fighter().getType() != 0)
        {
            pictures.add(Integer.valueOf(stage.hero().getPicture()));
            stage.step(1);
        }
        pictures.add(Integer.valueOf(stage.hero().getPicture()));
        return pictures;
    }

    /**
     * Get the pictures of a stroke from its table, then the guard.
     * 
     * @param number The stroke.
     * @param end The picture of the step it ends.
     * @return The pictures.
     */
    private static List<Integer> expected(int number, int end)
    {
        final Strokes strokes = new Strokes(StrokesFile.load(com.b3dgs.lionheart.core.DataExamples.resources(),
                                                             StrokesFile.FILE));
        final List<Integer> pictures = new ArrayList<>();
        for (int index = 1; index < strokes.get(number).length(); index++)
        {
            pictures.add(Integer.valueOf(strokes.getPicture(number, index)));
        }
        pictures.add(Integer.valueOf(end));
        return pictures;
    }

    /**
     * Fire alone raises the sword for 6 steps, then he is on guard; he does not move. The forward stroke starts at the
     * index 1 from the guard, shows the pictures of its table, sounds once at the index 6, and ends on guard after 20
     * steps; a side still held gives no second stroke, a new press does.
     */
    @Test
    void testForward()
    {
        final FightStage stage = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        guard(stage);
        final double x = stage.x();
        stage.takeEvents();
        stage.hold(Actions.RIGHT, true);
        assertEquals(expected(Strokes.FORWARD, StrokeRoutines.PICTURE_GUARD), play(stage));
        assertEquals(1, stage.countSounds(StrokeRoutines.SOUND_STROKE));
        assertEquals(x, stage.x(), 1.0E-9);
        stage.step(10);
        assertEquals(0, stage.fighter().getType());
        stage.hold(Actions.RIGHT, false).step(1).hold(Actions.RIGHT, true).step(1);
        assertEquals(Strokes.FORWARD, stage.fighter().getType());
        stage.close();
    }

    /**
     * Fire and a side together: the sword raised in the first step, the stroke from the index 2 in the second.
     */
    @Test
    void testShortCut()
    {
        final FightStage stage = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        stage.step(2);
        stage.hold(Actions.ATTACK, true).hold(Actions.RIGHT, true).step(1);
        assertEquals(StrokeRoutines.PICTURE_LOWER, stage.hero().getPicture());
        stage.step(1);
        assertEquals(Strokes.FORWARD, stage.fighter().getType());
        assertEquals(StrokeRoutines.GUARD + 2, stage.fighter().getCounter());
        stage.close();
    }

    /**
     * Up from the guard: the stroke up; the other side: the spin, which turns him round at its end.
     */
    @Test
    void testUpAndSpin()
    {
        final FightStage stage = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        guard(stage);
        stage.hold(Actions.UP, true).hold(Actions.LEFT, true);
        assertEquals(expected(Strokes.UP, StrokeRoutines.PICTURE_GUARD), play(stage));
        stage.hold(Actions.UP, false).hold(Actions.LEFT, false).step(1);
        assertTrue(stage.hero().isRight());
        stage.hold(Actions.LEFT, true);
        assertEquals(expected(Strokes.SPIN, StrokeRoutines.PICTURE_GUARD), play(stage));
        assertFalse(stage.hero().isRight());
        stage.close();
    }

    /**
     * Down from the guard kneels; then left gives the leg sweep looking left, strength 10 whatever the sword; up
     * stands up.
     */
    @Test
    void testSweep()
    {
        final FightStage stage = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        stage.fighter().stock.setSword(Strokes.SWORD_MAX);
        guard(stage);
        stage.hold(Actions.DOWN, true).step(1);
        assertTrue(stage.hero().isKneeling());
        assertEquals(StrokeRoutines.PICTURE_KNEEL_GUARD, stage.hero().getPicture());
        stage.hold(Actions.DOWN, false).step(1);
        assertTrue(stage.hero().isKneeling());
        stage.hold(Actions.LEFT, true);
        assertEquals(expected(Strokes.SWEEP, StrokeRoutines.PICTURE_KNEEL_GUARD), play(stage));
        assertFalse(stage.hero().isRight());
        assertEquals(10, stage.fighter().getStrength());
        stage.hold(Actions.LEFT, false);
        for (int i = 0; i < 2; i++)
        {
            stage.step(1);
            assertEquals(StrokeRoutines.PICTURE_KNEEL_GUARD, stage.hero().getPicture(), "guard at once (B20)");
        }
        stage.hold(Actions.UP, true).step(1);
        assertFalse(stage.hero().isKneeling());
        assertEquals(StrokeRoutines.PICTURE_GUARD, stage.hero().getPicture());
        stage.close();
    }

    /**
     * A jump stroke: a short press of fire in the air is enough for the whole stroke, which hits from the index 7.
     */
    @Test
    void testJump()
    {
        final FightStage stage = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        stage.step(2);
        stage.hold(Actions.JUMP, true).step(2);
        assertTrue(stage.hero().isInAir());
        stage.hold(Actions.ATTACK, true).step(1).hold(Actions.ATTACK, false);
        assertEquals(Strokes.JUMP, stage.fighter().getType());
        final List<Integer> pictures = new ArrayList<>();
        pictures.add(Integer.valueOf(stage.hero().getPicture()));
        int hitting = 0;
        while (stage.fighter().getType() == Strokes.JUMP)
        {
            hitting += stage.fighter().isZonePending() ? 1 : 0;
            stage.step(1);
            if (stage.fighter().getType() == Strokes.JUMP)
            {
                pictures.add(Integer.valueOf(stage.hero().getPicture()));
            }
        }
        assertEquals(expected(Strokes.JUMP, 0).subList(0, pictures.size()), pictures);
        assertEquals(14, pictures.size());
        assertEquals(7, hitting);
        stage.close();
    }

    /**
     * A forward stroke on the dummy: the zone of a hitting step strikes it in the next step (an event of the strength
     * of the sword), the dummy flashes in the step after; each hitting index strikes again.
     */
    @Test
    void testHitsDummy()
    {
        final FightStage stage = new FightStage(NEAR_DUMMY, FightStage.FLOOR);
        final long dummy = stage.addDummy();
        stage.fighter().stock.setSword(2);
        guard(stage);
        stage.takeEvents();
        stage.hold(Actions.RIGHT, true);
        for (int index = 1; index <= 10; index++)
        {
            stage.step(1);
        }
        assertTrue(stage.fighter().isZonePending());
        assertEquals(0, count(stage.takeEvents(), EventKind.HIT));
        stage.step(1);
        final List<FightStage.Seen> events = stage.takeEvents();
        assertEquals(1, count(events, EventKind.HIT));
        final FightStage.Seen hit = events.stream().filter(e -> e.kind() == EventKind.HIT).findFirst().orElseThrow();
        assertEquals(dummy, hit.target());
        assertEquals(20, hit.value());
        final Actor actor = stage.actors().get(dummy);
        assertEquals(0, actor.getFlashSteps());
        stage.step(1);
        assertEquals(Target.FLASH, actor.getFlashSteps());
        stage.step(10);
        assertEquals(5, count(stage.takeEvents(), EventKind.HIT));
        stage.close();
    }

    /**
     * Lionhard halves the strength.
     */
    @Test
    void testLionhard()
    {
        final FightStage stage = new FightStage(NEAR_DUMMY, FightStage.FLOOR);
        stage.addDummy();
        stage.fights().setStrength(0.5);
        guard(stage);
        stage.takeEvents();
        stage.hold(Actions.RIGHT, true).step(11);
        assertEquals(5, stage.takeEvents().stream().filter(e -> e.kind() == EventKind.HIT).findFirst().orElseThrow()
                             .value());
        stage.close();
    }

    /**
     * The downward stroke falling on the dummy: it bounces, the fall turned into a rise, the counter at 0 and no stroke
     * in the air until fire is released.
     */
    @Test
    void testDownwardBounce()
    {
        final FightStage stage = new FightStage(OVER_DUMMY, HIGH);
        stage.addDummy();
        stage.hold(Actions.DOWN, true).hold(Actions.ATTACK, true);
        boolean bounced = false;
        for (int step = 0; step < 30 && !bounced; step++)
        {
            stage.step(1);
            bounced = count(stage.takeEvents(), EventKind.HIT) > 0;
            if (!bounced && stage.fighter().getCounter() > 1)
            {
                assertEquals(Strokes.DOWNWARD, stage.fighter().getType());
                assertTrue(stage.fighter().getCounter() <= StrokeRoutines.GUARD);
            }
        }
        assertTrue(bounced);
        assertTrue(stage.hero().getSpeedY() > 0.0);
        assertEquals(0, stage.fighter().getCounter());
        assertTrue(stage.fighter().isDisabled());
        stage.close();
    }

    /**
     * Hanging on a rope: the rope stroke from the first step with fire, at the index 1, its zone from the rope; it goes
     * on when fire is released.
     */
    @Test
    void testRope()
    {
        final FightStage stage = new FightStage(ROPE_X, FightStage.FLOOR);
        stage.step(2).hold(Actions.UP, true);
        int steps = 0;
        while (!stage.hero().isHanging() && steps < 100)
        {
            stage.step(1);
            steps++;
        }
        assertTrue(stage.hero().isHanging());
        stage.hold(Actions.UP, false).step(20);
        final double rope = stage.feet();
        stage.hold(Actions.ATTACK, true).step(1).hold(Actions.ATTACK, false);
        assertEquals(Strokes.ROPE, stage.fighter().getType());
        final List<Integer> pictures = new ArrayList<>();
        pictures.add(Integer.valueOf(stage.hero().getPicture()));
        while (stage.fighter().getType() == Strokes.ROPE)
        {
            if (stage.fighter().isZonePending())
            {
                assertEquals(rope - ROPE_ZONE_BOTTOM, Scale.toPixels(stage.fighter().getZoneBottom()), 1.0E-6);
            }
            stage.step(1);
            if (stage.fighter().getType() == Strokes.ROPE)
            {
                pictures.add(Integer.valueOf(stage.hero().getPicture()));
            }
        }
        assertEquals(expected(Strokes.ROPE, 0).subList(0, pictures.size()), pictures);
        assertEquals(12, pictures.size());
        assertTrue(stage.hero().isHanging());
        stage.close();
    }

    /**
     * Count the events of a kind.
     * 
     * @param events The events.
     * @param kind The kind.
     * @return The number.
     */
    private static int count(List<FightStage.Seen> events, EventKind kind)
    {
        return (int) events.stream().filter(e -> e.kind() == kind).count();
    }

    /**
     * Play a falling jump stroke beside the dummy, fire held, and turn it into the downward stroke at a step.
     * 
     * @param stage The stage.
     * @param feet The feet at the drop, pixels.
     * @param down The step at which down is pressed, -1 for never.
     * @return The first step with a hit while he falls, -1 for none in 60 steps.
     */
    private static int fallingJumpStroke(FightStage stage, double feet, int down)
    {
        stage.addDummy();
        stage.drop(NEAR_DUMMY, feet).step(1);
        stage.hold(Actions.ATTACK, true);
        stage.takeEvents();
        for (int step = 0; step < 60; step++)
        {
            if (step == down)
            {
                stage.hold(Actions.DOWN, true);
            }
            stage.step(1);
            if (count(stage.takeEvents(), EventKind.HIT) > 0)
            {
                return stage.hero().isInAir() ? step : -1;
            }
        }
        return -1;
    }

    /**
     * A jump stroke whose zone meets the dummy, turned into the downward stroke in the step of the hit (bosses.md, "Boss
     * 7: the demon", "When the fight type is read"): the test of that step still sees the jump stroke, so the hero does
     * not bounce; then the downward stroke starts inside its hitting steps, so the strength the objects read in the next
     * step, with the fight type, is the one of the downward stroke, 15 with the first sword, not the 10 of the jump
     * stroke.
     */
    @Test
    void testJumpTurnedDownward()
    {
        int hit = -1;
        double feet = DROP_LOW;
        while (hit < 0 && feet <= DROP_HIGH)
        {
            feet += 1.0;
            final FightStage probe = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
            hit = fallingJumpStroke(probe, feet, -1);
            probe.close();
        }
        assertTrue(hit >= 0, "a falling jump stroke meets the dummy");

        final FightStage stage = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        assertEquals(hit, fallingJumpStroke(stage, feet, hit), "the same hit");
        final Fighter fighter = stage.fighter();
        assertEquals(Strokes.DOWNWARD, fighter.getType(), "turned into the downward stroke");
        assertTrue(stage.hero().getSpeedY() < 0.0, "no bounce: still falling");
        assertFalse(fighter.isDisabled());
        final HeroLook look = HeroSight.get(stage.actors()).getLook();
        final long hero = stage.simulation().getHero(0);
        assertEquals(PhasedBoss.DOWNWARD, look.getFightType(hero));
        assertEquals(15, look.getStrength(hero), "15 x sword, read in the next step");
        stage.close();
    }
}
