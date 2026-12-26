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
package com.b3dgs.lionheart.hero;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.traits.Movable;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.sound.EffectService;
import com.b3dgs.lionheart.sound.SoundBank;

/**
 * The states of the hero (docs/reference/specs/hero.md, "Landing", "Wobble", "3. Eaten or drowned", "14. Ground",
 * "9. Pushed", "Carried by a platform", "Table of the transitions"), the picture delay and the assisted jump.
 */
final class HeroStateTest
{
    /** Precision of a computed number. */
    private static final double EXACT = 1.0E-6;
    /** Place on the flat. */
    private static final double FLAT_X = 100.0;
    /** Over the flat, pixels. */
    private static final double HIGH = 60.0;
    /** Steps of the landing picture (hero.md, "Landing": 10). */
    private static final int LANDING = 10;
    /** At the right edge of the block, pixels. */
    private static final double EDGE_X = 149 * 16.0 + 3.0;
    /** Top of the block, pixels. */
    private static final double EDGE = 64.0;
    /** First picture of the wobble. */
    private static final int WOBBLE = 19;
    /** Last picture of the wobble. */
    private static final int WOBBLE_LAST = 22;
    /** Steps of the first picture of the wobble (hero.md, "Wobble": 5). */
    private static final int WOBBLE_FIRST = 5;
    /** Fewest steps of a later picture of the wobble (8). */
    private static final int WOBBLE_MIN = 8;
    /** Most steps of a later picture of the wobble (15). */
    private static final int WOBBLE_MAX = 15;
    /** In the pit, pixels. */
    private static final double PIT_X = 2000.0;
    /** Floor of the pit, pixels. */
    private static final double PIT = 16.0;
    /** Depth that drowns, pixels (hero.md, "4. Water and lava": 64). */
    private static final double DROWN = 64.0;
    /** Steps to drown (hero.md, "3. Eaten or drowned": 50). */
    private static final int DROWNED = 50;
    /** Pictures of the drowning, and steps of each. */
    private static final int[][] DROWNING =
    {
        {
            103, 9
        },
        {
            104, 10
        },
        {
            105, 31
        }
    };
    /** Damaging floor, pixels. */
    private static final double DAMAGING_X = 107 * 16.0 + 8.0;
    /** Deadly floor, pixels. */
    private static final double DEADLY_X = 110 * 16.0 + 8.0;
    /** Reach of a hazard over the ground, pixels (requirement B11: 4). */
    private static final double REACH = 4.0;
    /** Speed of the throw of a hazard, pixels per step (hero.md, "14. Ground": 6). */
    private static final double THROW = 6.0;
    /** Gravity of the same step, pixels per step (hero.md, "Falls": 28672). */
    private static final double GRAVITY = 28672.0 / 65536.0;
    /** Push counter without control (hero.md, "9. Pushed": 125 and more). */
    private static final int PUSHED = 135;
    /** Steps without control for {@link #PUSHED}. */
    private static final int PUSHED_STEPS = 11;
    /** Push counter with control. */
    private static final int PUSHED_CONTROL = 100;
    /** Gain of the first step on the flat, pixels per step. */
    private static final double FIRST_GAIN = 0.140625;
    /** Speed of a platform, pixels per step. */
    private static final double PLATFORM = 1.0;
    /** Width of a platform, pixels. */
    private static final double PLATFORM_WIDTH = 64.0;
    /** Highest speed on the flat. */
    private static final double RUN = 2.0;
    /** Rope of the stage. */
    private static final double ROPE_X = 89 * 16.0;
    /** Line of the rope. */
    private static final double ROPE = 128.0;
    /** End of a rope: the fall is 54 pixels under the line (hero.md, "Table of the transitions"). */
    private static final double ROPE_END = 54.0;
    /** Before the gap of 5 cells, pixels. */
    private static final double GAP_EDGE = 68 * 16.0;

    /**
     * Landing: the picture 15 for 10 steps, then 11.
     */
    @Test
    void testLanding()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, FLAT_X, HIGH);
        while (stage.hero().isInAir() || stage.hero().getPicture() != HeroSystem.PICTURE_LAND)
        {
            stage.step(1);
        }
        int steps = 0;
        while (stage.hero().getPicture() == HeroSystem.PICTURE_LAND)
        {
            stage.step(1);
            steps++;
        }
        assertEquals(LANDING, steps);
        assertEquals(Hero.STAND, stage.hero().getPicture());
        stage.close();
    }

    /**
     * At an edge: the first picture for 5 steps, then each picture for 8 to 15 steps; back on the ground, he stands.
     */
    @Test
    void testWobble()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, EDGE_X, EDGE);
        stage.step(1);
        assertTrue(stage.hero().isWobbling());
        int steps = 1;
        while (stage.hero().getPicture() == WOBBLE)
        {
            stage.step(1);
            steps++;
        }
        assertEquals(WOBBLE_FIRST + 1, steps);
        for (int change = 0; change < LANDING; change++)
        {
            final int picture = stage.hero().getPicture();
            assertTrue(picture >= WOBBLE && picture <= WOBBLE_LAST);
            int held = 0;
            while (stage.hero().getPicture() == picture)
            {
                stage.step(1);
                held++;
            }
            assertTrue(held >= WOBBLE_MIN && held <= WOBBLE_MAX, "Held " + held);
        }
        stage.hold(Actions.LEFT, true).step(LANDING).release().step(LANDING * 4);

        assertFalse(stage.hero().isWobbling());
        assertEquals(Hero.STAND, stage.hero().getPicture());
        stage.close();
    }

    /**
     * Water 64 pixels over the feet: the sound 13 once, then the sound 9 as he sinks (requirement S6), the pictures 103
     * to 105, drowned after 50 steps. Shallower water does nothing.
     */
    @Test
    void testWater()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, PIT_X, PIT);
        final List<Integer> sounds = new ArrayList<>();
        stage.simulation().getEvents().addListener(event ->
        {
            if (event.getKind() == EventKind.SOUND)
            {
                sounds.add(Integer.valueOf(event.getValue()));
            }
        });
        stage.heroes().setWaterLine(Scale.toMeters(PIT + DROWN));
        int steps = 0;
        for (final int[] picture : DROWNING)
        {
            for (int step = 0; step < picture[1]; step++)
            {
                stage.step(1);
                steps++;
                assertEquals(steps < HeroSystem.SINK_STEP ? 1 : 2, sounds.size(), "At the step " + steps);
                assertEquals(picture[0], stage.hero().getPicture());
            }
        }
        assertTrue(stage.hero().isDrowned());
        assertEquals(List.of(Integer.valueOf(HeroSystem.SOUND_WATER), Integer.valueOf(HeroSystem.SOUND_SINK)), sounds);

        final TestStage shallow = new TestStage(TestStage.MOVES, PIT_X, PIT);
        shallow.heroes().setWaterLine(Scale.toMeters(PIT + DROWN - 1.0));
        shallow.step(DROWNED);

        assertFalse(shallow.hero().isDrowned());
        assertEquals(Hero.STAND, shallow.hero().getPicture());
        stage.close();
        shallow.close();
    }

    /**
     * The sound 9 of the hero who sinks passes the priority and the lock of the sound 13 that starts the drowning, so
     * both are heard with one voice as with four; a hero eaten by a plant does not sink in the water.
     */
    @Test
    void testSinkHeard()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, PIT_X, PIT);
        final List<Integer> heard = new ArrayList<>();
        final EffectService sounds = new EffectService(SoundBank.load(Game.createResources()),
                                                       (effect, notes, pan) -> heard.add(Integer.valueOf(effect.effect())));
        sounds.setModule("1-x");
        stage.simulation().getEvents().addListener(sounds);
        stage.heroes().setWaterLine(Scale.toMeters(PIT + DROWN));
        for (int step = 0; step < DROWNED; step++)
        {
            stage.step(1);
            sounds.step();
        }
        assertEquals(List.of(Integer.valueOf(HeroSystem.SOUND_WATER), Integer.valueOf(HeroSystem.SOUND_SINK)), heard);
        stage.close();

        heard.clear();
        final TestStage eaten = new TestStage(TestStage.MOVES, PIT_X, PIT);
        eaten.simulation().getEvents().addListener(sounds);
        eaten.hero().startEaten();
        for (int step = 0; step < DROWNED; step++)
        {
            eaten.step(1);
            sounds.step();
        }
        assertTrue(eaten.hero().isDrowned());
        assertEquals(List.of(), heard);
        eaten.close();
    }

    /**
     * Damaging ground under the feet throws him up at 6 pixels per step, less the gravity of the step (hero.md, "15.
     * Stands, falls or lands": he falls); not beyond 4 pixels (B11), not while pushed.
     */
    @Test
    void testDamaging()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, DAMAGING_X, TestStage.FLOOR);
        stage.step(1);

        assertEquals(Marks.DAMAGING, stage.hero().getHazard());
        assertTrue(stage.hero().isInAir());
        assertEquals(THROW - GRAVITY, stage.speedY(), EXACT);

        final TestStage high = new TestStage(TestStage.MOVES, DAMAGING_X, HIGH);
        high.step(1);
        while (high.feet() - TestStage.FLOOR > REACH)
        {
            assertEquals(0, high.hero().getHazard(), "Feet at " + high.feet());
            high.step(1);
        }

        final TestStage pushed = new TestStage(TestStage.MOVES, DAMAGING_X, TestStage.FLOOR);
        pushed.hero().setPushed(PUSHED_CONTROL);
        pushed.step(1);

        assertEquals(Marks.DAMAGING, pushed.hero().getHazard());
        assertFalse(pushed.hero().isInAir());
        stage.close();
        high.close();
        pushed.close();
    }

    /**
     * Deadly ground throws him even while pushed.
     */
    @Test
    void testDeadly()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, DEADLY_X, TestStage.FLOOR);
        stage.hero().setPushed(PUSHED_CONTROL);
        stage.step(1);

        assertEquals(Marks.DEADLY, stage.hero().getHazard());
        assertEquals(THROW - GRAVITY, stage.speedY(), EXACT);
        stage.close();
    }

    /**
     * Pushed from 135: 11 steps without control, then the stick works.
     */
    @Test
    void testPushed()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, FLAT_X, TestStage.FLOOR);
        stage.step(1);
        stage.hero().setPushed(PUSHED);
        stage.hold(Actions.RIGHT, true);
        for (int step = 0; step < PUSHED_STEPS; step++)
        {
            stage.step(1);
            assertEquals(0.0, stage.speedX(), EXACT, "Step " + step);
        }
        stage.step(1);

        assertEquals(FIRST_GAIN, stage.speedX(), EXACT);
        stage.close();
    }

    /**
     * A platform carries him; walking off it adds half its speed, jumping off a quarter (hero.md, "Carried by a
     * platform").
     */
    @Test
    void testPlatform()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, PIT_X, TestStage.FLOOR);
        final Movable platform = stage.addPlatform(PIT_X, TestStage.FLOOR, PLATFORM_WIDTH);
        stage.step(1);
        platform.setVelocity(Scale.toSpeed(PLATFORM), 0.0);
        final double start = stage.x();
        stage.step(LANDING);

        assertEquals(start + LANDING * PLATFORM, stage.x(), EXACT);
        assertEquals(TestStage.FLOOR, stage.feet(), EXACT);

        stage.hold(Actions.RIGHT, true);
        while (!stage.hero().isInAir())
        {
            stage.step(1);
        }
        assertEquals(RUN + PLATFORM / 2.0, stage.speedX(), EXACT);

        final TestStage jump = new TestStage(TestStage.MOVES, PIT_X, TestStage.FLOOR);
        final Movable other = jump.addPlatform(PIT_X, TestStage.FLOOR, PLATFORM_WIDTH);
        jump.step(1);
        other.setVelocity(Scale.toSpeed(PLATFORM), 0.0);
        jump.step(2).hold(Actions.UP, true).step(1);

        assertTrue(jump.hero().isInAir());
        assertEquals(PLATFORM / 4.0, jump.speedX(), EXACT);
        stage.close();
        jump.close();
    }

    /**
     * Dying on a moving platform he stays where he died (requirement B13: in the original he drifts with it): no speed
     * x in the 25 steps of flight nor in the 50 frozen ones (hero-fight.md, "Dying by a hit"), the platform goes on. Frozen, his height does not change either, but
     * in the last step, which runs as a living one ("Edge cases").
     */
    @Test
    void testDeathOnPlatform()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, PIT_X, TestStage.FLOOR);
        final Movable platform = stage.addPlatform(PIT_X, TestStage.FLOOR, PLATFORM_WIDTH);
        stage.step(1);
        platform.setVelocity(Scale.toSpeed(PLATFORM), 0.0);
        final double start = stage.x();
        stage.step(LANDING);
        final double x = stage.x();
        assertEquals(start + LANDING * PLATFORM, x, EXACT, "carried alive");

        assertTrue(stage.hero().die(stage.simulation().getTransformables().get(stage.simulation().getHero(0))));
        double frozen = Double.NaN;
        for (int step = 1; step <= HeroDeath.DEATH_STEPS; step++)
        {
            stage.step(1);
            assertEquals(x, stage.x(), EXACT, "step " + step + " of the death");
            if (step == HeroDeath.DEATH_STEPS - HeroDeath.DEATH_FREEZE + 1)
            {
                frozen = stage.feet();
            }
            else if (stage.hero().isFrozen() && step < HeroDeath.DEATH_STEPS)
            {
                assertEquals(frozen, stage.feet(), EXACT, "frozen at step " + step);
            }
        }
        assertTrue(stage.hero().isReallyDead());
        stage.close();
    }

    /**
     * Along a rope to its end, he falls 54 pixels under the line; standing on the rope, up jumps.
     */
    @Test
    void testRopeEnds()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, ROPE_X, TestStage.FLOOR);
        stage.step(2).hold(Actions.UP, true);
        while (!stage.hero().isHanging())
        {
            stage.step(1);
        }
        stage.release().hold(Actions.RIGHT, true);
        while (stage.hero().isHanging())
        {
            stage.step(1);
        }
        assertTrue(stage.hero().isInAir());
        assertEquals(ROPE - ROPE_END, stage.feet(), EXACT);
        stage.close();
    }

    /**
     * The view shows the picture of 2 steps before with the original delay, the current one by default.
     */
    @Test
    void testPictureDelay()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, FLAT_X, TestStage.FLOOR);
        final TestStage original = new TestStage(TestStage.MOVES, FLAT_X, TestStage.FLOOR);
        original.hero().getDisplay().setDelay(HeroSystem.ORIGINAL_PICTURE_DELAY);
        stage.step(2).hold(Actions.UP, true);
        original.step(2).hold(Actions.UP, true);
        final List<Integer> wanted = new ArrayList<>();
        for (int step = 0; step < LANDING; step++)
        {
            stage.step(1);
            original.step(1);
            wanted.add(Integer.valueOf(original.hero().getPictureWanted()));
            assertEquals(stage.hero().getPictureWanted(), stage.hero().getPicture());
            final int shown = step < HeroSystem.ORIGINAL_PICTURE_DELAY ? Hero.STAND
                    : wanted.get(step - HeroSystem.ORIGINAL_PICTURE_DELAY).intValue();
            assertEquals(shown, original.hero().getPicture(), "Step " + step);
        }
        assertEquals(HeroJumps.PICTURE_JUMP, wanted.get(0).intValue());
        stage.close();
        original.close();
    }

    /**
     * Assisted jump: up a few steps after the edge still jumps, up a few steps before the landing jumps at the landing.
     * Off by default.
     */
    @Test
    void testAssistedJump()
    {
        assertTrue(coyote(true));
        assertFalse(coyote(false));
        assertTrue(buffer(true));
        assertFalse(buffer(false));
    }

    /**
     * Walk off an edge and press up 2 steps later.
     * 
     * @param assisted The assisted jump.
     * @return {@code true} if he jumped.
     */
    private static boolean coyote(boolean assisted)
    {
        final TestStage stage = new TestStage(TestStage.MOVES, GAP_EDGE - 2 * 16.0, TestStage.FLOOR, assisted);
        assertEquals(assisted, stage.hero().getAssist().isEnabled());
        stage.step(1).hold(Actions.RIGHT, true);
        while (!stage.hero().isInAir())
        {
            stage.step(1);
        }
        stage.step(2).hold(Actions.UP, true).step(1);
        final boolean jumped = stage.speedY() > 0.0;
        stage.close();
        return jumped;
    }

    /**
     * Fall, press up shortly 2 steps before the landing, then release.
     * 
     * @param assisted The assisted jump.
     * @return {@code true} if he jumped after the landing.
     */
    private static boolean buffer(boolean assisted)
    {
        final TestStage stage = new TestStage(TestStage.MOVES, FLAT_X, HIGH, assisted);
        stage.step(1);
        while (stage.feet() + stage.speedY() * 2.0 > TestStage.FLOOR)
        {
            stage.step(1);
        }
        stage.hold(Actions.UP, true).step(1).release();
        boolean jumped = false;
        for (int step = 0; step < LANDING; step++)
        {
            stage.step(1);
            jumped |= stage.speedY() > 0.0;
        }
        stage.close();
        return jumped;
    }

    /**
     * The defaults: no assisted jump, no picture delay.
     */
    @Test
    void testDefaults()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, FLAT_X, TestStage.FLOOR);

        assertFalse(stage.hero().getAssist().isEnabled());
        assertEquals(0, stage.hero().getDisplay().getDelay());
        stage.close();
    }
}
