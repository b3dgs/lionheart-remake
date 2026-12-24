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
package com.b3dgs.lionheart.actor.boss.crumbling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.EventKind;

/**
 * Test of the boss of bones (docs/remake/desert.md, "Boss"; original/desert/BOSS.md, "Numbers", "Each frame"): the
 * fight of reference, each row of the moves, the hits and the thirds, the thrown bones, the ends of the walk.
 */
final class CrumblingBossTest
{
    /** Strength of the strokes of the fight of reference. */
    private static final int STROKE = 60;
    /** Distance of a step of the hero of the fight of reference, pixels. */
    private static final double HERO_STEP = 2.0;
    /** Type of the small explosion of the Desert. */
    private static final int EXPLOSION = 11;
    /** Steps of the run of each third with a hero who runs anywhere. */
    private static final int RUN = 20_000;

    /**
     * Get the place of the hero who knows the fight, after this step ({@code rehearsed} of
     * original/desert/Desert.java): he keeps away from the hand and changes side after each fall.
     *
     * @param play The play.
     * @param hero His middle, pixels.
     * @return His middle after the step, pixels.
     */
    private static double rehearsed(BonePlay play, double hero)
    {
        final CrumblingBoss boss = play.getBoss();
        final double side = hero < boss.getX() ? -1.0 : 1.0;
        double wanted = hero;
        if (boss.getMode() == CrumblingBoss.SLAM)
        {
            wanted = boss.getX() + side * (boss.getFrame() < CrumblingBoss.SLAM_GROUND ? 104.0 : 70.0);
        }
        else if (boss.getMode() == CrumblingBoss.FALL
                 || boss.getMode() == CrumblingBoss.ASSEMBLE && boss.getPhase() > 0)
        {
            wanted = boss.getPhase() == 1 ? 440.0 : 140.0;
        }
        else if (boss.getMode() == CrumblingBoss.SPIT || !play.getShots().isEmpty())
        {
            wanted = boss.getX() + side * 150.0;
        }
        return Math.clamp(hero + Math.clamp(wanted - hero, -HERO_STEP, HERO_STEP), 48.0, 528.0);
    }

    /**
     * Tell if the hero who knows the fight strikes ({@code strikes}): twice while the skull is low.
     *
     * @param boss The boss.
     * @return {@code true} if he strikes in this step.
     */
    private static boolean strikes(CrumblingBoss boss)
    {
        return boss.getMode() == CrumblingBoss.SLAM && (boss.getFrame() == 34 || boss.getFrame() == 56);
    }

    /**
     * Test the fight of reference (BOSS.md, "Each frame"; the video of the fight): the boss at 400, the hero at 150
     * moved by {@code rehearsed}, a stroke of 60 when {@code strikes} says so: the same moves at the same steps, and
     * the 300 steps of its death end after 1,672 steps.
     */
    @Test
    void testReferenceFight()
    {
        final BonePlay play = new BonePlay(3, BossPart.NONE);
        assertEquals(360, play.getBoss().getHitPoints());
        double hero = 150.0;
        int steps = 0;
        int mode = CrumblingBoss.RISE;
        final List<String> changes = new ArrayList<>();
        while (play.isFighting() && steps < 3000)
        {
            hero = rehearsed(play, hero);
            play.hero(hero);
            if (strikes(play.getBoss()))
            {
                assertTrue(play.strike(STROKE));
            }
            play.step(1);
            steps++;
            if (play.isFighting() && play.getBoss().getMode() != mode)
            {
                mode = play.getBoss().getMode();
                changes.add(steps + ":" + CrumblingBoss.CHUNKS[mode] + ":" + Math.round(play.getBoss().getX()));
            }
        }
        assertEquals(List.of("140:assemble:400",
                             "170:stand:400",
                             "250:walk:400",
                             "400:slam:250",
                             "457:fall:250",
                             "606:assemble:250",
                             "636:stand:250",
                             "696:walk:250",
                             "726:spit:295",
                             "766:stand:295",
                             "826:walk:295",
                             "886:slam:385",
                             "943:fall:385",
                             "1092:assemble:385",
                             "1122:stand:385",
                             "1162:walk:385",
                             "1192:spit:325",
                             "1232:stand:325",
                             "1272:walk:325",
                             "1317:slam:235",
                             "1374:die:235"),
                     changes);
        assertEquals(1672, steps);
        assertTrue(BossPart.get(play.getActors()).isVictory());
        assertEquals(0, play.getPlay().count(BonePlay.PART));
        assertEquals(0, play.getPlay().count(CrumblingRegistry.CRUMBLING_BOSS));
    }

    /**
     * Test the rise and the assemble: the skull and the jaw alone, 140 lines under their place and one up per step,
     * cut at the ground line, hurting and not hit; then the 12 other parts fly to their places in 30 steps, and the
     * stand waits 60 steps.
     */
    @Test
    void testRiseAndAssemble()
    {
        final BonePlay play = new BonePlay(3, BossPart.NONE);
        final Actors actors = play.getActors();
        play.step(1);
        assertEquals(1, play.getPlay().countEvents(EventKind.SOUND, CrumblingBoss.SOUND_RISE));
        assertEquals(16, play.getBoss().getParts().length);
        int shown = 0;
        for (final long part : play.getBoss().getParts())
        {
            shown += actors.get(part).getAnimation().getFrame() >= 0 ? 1 : 0;
            assertEquals(BonePlay.GROUND, actors.get(part).getClip(), 1.0E-9);
        }
        assertEquals(2, shown, "skull and jaw");
        // The skull of the stand: corner 149 lines up, box from 125 to 79 lines up
        assertEquals(125.0 - 139.0, play.getBox(play.getHead())[3], 1.0E-6);
        play.assertBits(play.getHead(), Actor.DAMAGING, true);
        assertFalse(play.strike(STROKE));
        play.step(138);
        assertEquals(CrumblingBoss.RISE, play.getBoss().getMode());
        play.step(1);
        assertEquals(CrumblingBoss.ASSEMBLE, play.getBoss().getMode());
        assertEquals(1, play.getPlay().countEvents(EventKind.SOUND, CrumblingBoss.SOUND_ASSEMBLE));
        for (final long part : play.getBoss().getParts())
        {
            assertTrue(actors.get(part).getAnimation().getFrame() >= 0);
            assertEquals(Actor.NO_CLIP, actors.get(part).getClip());
        }
        assertFalse(play.strike(STROKE));
        play.step(30);
        assertEquals(CrumblingBoss.STAND, play.getBoss().getMode());
        assertEquals(60, play.getBoss().getDelay());
        assertEquals(360, play.getBoss().getHitPoints());
        assertTrue(play.strike(STROKE));
    }

    /**
     * Test the stand, the walk and the slam: the walk starts at the end of a loop of the stand once the wait is below
     * 0, toward the hero, one pixel a step, a step heard on pictures 0 and 15; it ends by a slam when the hero is 72
     * pixels away or less at a choice, each 15 steps; frame 26 of the slam shakes the ground (effect 10); after 60
     * steps the stand.
     */
    @Test
    void testWalkAndSlam()
    {
        final BonePlay play = new BonePlay(3, BossPart.NONE);
        play.hero(500.0);
        play.until(CrumblingBoss.WALK, 0, 300);
        assertTrue(play.getBoss().isRight());
        play.getPlay().takeEvents();
        play.step(15);
        assertEquals(415.0, play.getBoss().getX(), 1.0E-9);
        assertEquals(CrumblingBoss.WALK, play.getBoss().getMode());
        assertEquals(1, play.getPlay().countEvents(EventKind.SOUND, CrumblingBoss.SOUND_STEP));
        play.step(15);
        assertEquals(CrumblingBoss.SLAM, play.getBoss().getMode(), "the hero 70 pixels away");
        play.step(25);
        assertFalse(BossPart.get(play.getActors()).takeEarthquake());
        play.getPlay().takeEvents();
        play.step(1);
        assertEquals(26, play.getBoss().getFrame());
        assertTrue(BossPart.get(play.getActors()).takeEarthquake());
        assertEquals(1, play.getPlay().countEvents(EventKind.SOUND, CrumblingBoss.SOUND_SLAM));
        play.step(34);
        assertEquals(CrumblingBoss.STAND, play.getBoss().getMode());
        assertEquals(60, play.getBoss().getDelay());
    }

    /**
     * Test the longest walk and its ends: a hero far away is never reached, the slam comes after 150 steps; past the
     * end of the walk on its side at a choice, the slam; in a stand past the end on the side of the hero, the slam at
     * once.
     */
    @Test
    void testWalkEnds()
    {
        final BonePlay play = new BonePlay(3, BossPart.NONE);
        play.hero(48.0);
        play.until(CrumblingBoss.SLAM, 0, 500);
        assertEquals(250.0, play.getBoss().getX(), 1.0E-9, "150 steps");
        play.until(CrumblingBoss.SLAM, 0, 500);
        assertEquals(115.0, play.getBoss().getX(), 1.0E-9, "past 128 at a choice");
        play.until(CrumblingBoss.STAND, 0, 100);
        play.until(CrumblingBoss.SLAM, 0, 100);
        assertEquals(115.0, play.getBoss().getX(), 1.0E-9, "slam at once, past the end");
    }

    /**
     * Test the hit points by the sword: 120 a level, the falls at two thirds and one third.
     *
     * @param sword The sword of the hero.
     */
    @ParameterizedTest
    @ValueSource(ints =
    {
        1, 2, 3, 4
    })
    void testHitPoints(int sword)
    {
        final BonePlay play = new BonePlay(sword, BossPart.NONE);
        assertEquals(120 * sword, play.getBoss().getHitPoints());
        play.until(CrumblingBoss.STAND, 0, 200);
        play.strike(40 * sword - 1);
        play.step(1);
        assertEquals(CrumblingBoss.HURT, play.getBoss().getMode());
        play.step(21);
        play.strike(1);
        play.step(1);
        assertEquals(CrumblingBoss.FALL, play.getBoss().getMode(), "at two thirds");
        assertEquals(80 * sword, play.getBoss().getHitPoints());
    }

    /**
     * Test a hit: the effect 46, the flash of 21 steps when no other hit counts, in the stand the hurt of 20 steps and
     * the stand again with its wait as it was; in the slam the move goes on.
     */
    @Test
    void testHit()
    {
        final BonePlay play = new BonePlay(3, BossPart.NONE);
        play.until(CrumblingBoss.STAND, 0, 200);
        play.step(10);
        final int delay = play.getBoss().getDelay();
        play.getPlay().takeEvents();
        assertTrue(play.strike(30));
        play.step(1);
        assertEquals(1, play.getPlay().countEvents(EventKind.SOUND, CrumblingBoss.SOUND_HIT));
        assertEquals(330, play.getBoss().getHitPoints());
        assertEquals(CrumblingBoss.HURT, play.getBoss().getMode());
        assertEquals(CrumblingBoss.FLASH, play.getBoss().getFlashSteps());
        for (final long part : play.getBoss().getParts())
        {
            assertEquals(CrumblingBoss.FLASH, play.getActors().get(part).getFlashSteps());
        }
        assertEquals(330, BossPart.get(play.getActors()).getKept());
        for (int i = 0; i < 20; i++)
        {
            play.strike(30);
            play.step(1);
        }
        assertEquals(330, play.getBoss().getHitPoints(), "no hit while it flashes");
        assertEquals(CrumblingBoss.STAND, play.getBoss().getMode());
        assertEquals(delay - 1, play.getBoss().getDelay(), "the wait as it was");
        play.strike(30);
        play.step(1);
        assertEquals(300, play.getBoss().getHitPoints());
        play.hero(470.0);
        play.until(CrumblingBoss.SLAM, 30, 400);
        play.strike(30);
        play.step(1);
        assertEquals(270, play.getBoss().getHitPoints());
        assertEquals(CrumblingBoss.SLAM, play.getBoss().getMode());
        assertEquals(31, play.getBoss().getFrame());
    }

    /**
     * Test the fall to pieces at each third (effect 21): 150 steps that cannot be hit nor hurt, then the assemble,
     * the shorter wait and the quicker walk of the next third.
     *
     * @param kept The hit points before the stroke.
     * @param phase The third after the fall.
     * @param delay The wait after the assemble.
     * @param speed The walk, pixels per step.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "360, 1, 40, 1.5", "240, 2, 24, 2.0"
    })
    void testFall(int kept, int phase, int delay, double speed)
    {
        final BonePlay play = new BonePlay(3, kept);
        play.until(CrumblingBoss.STAND, 0, 200);
        play.getPlay().takeEvents();
        play.strike(120);
        play.step(1);
        assertEquals(CrumblingBoss.FALL, play.getBoss().getMode());
        assertEquals(phase, play.getBoss().getPhase());
        assertEquals(1, play.getPlay().countEvents(EventKind.SOUND, CrumblingBoss.SOUND_FALL));
        play.assertBits(play.getHead(), Actor.DAMAGING, false);
        play.assertBits(play.getHead(), Actor.HITABLE, false);
        play.assertBits(play.getPart(BonePlay.CLAW), Actor.DAMAGING, false);
        play.assertBits(play.getPart(BonePlay.FOOT), Actor.DAMAGING, false);
        play.step(149);
        assertEquals(CrumblingBoss.ASSEMBLE, play.getBoss().getMode());
        play.step(30);
        assertEquals(CrumblingBoss.STAND, play.getBoss().getMode());
        assertEquals(delay, play.getBoss().getDelay());
        play.hero(48.0);
        play.until(CrumblingBoss.WALK, 0, 200);
        final double x = play.getBoss().getX();
        play.step(2);
        assertEquals(x - 2.0 * speed, play.getBoss().getX(), 1.0E-9);
    }

    /**
     * Test the spit: from the first fall, after a slam a bone is due, thrown after 30 steps of the walk at frame 14
     * of the spit (effect 24), from the mouth 40 in front and 72 up, forward at the distance of the hero over 32
     * between 1 and 4, up at 1.75 and 0.25 more downward each step; it explodes on the ground line (effect 12). After
     * the second fall a second bone at frame 24.
     *
     * @param kept The hit points kept: the third.
     * @param bones The bones of a spit.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "240, 1", "120, 2"
    })
    void testSpit(int kept, int bones)
    {
        final BonePlay play = new BonePlay(3, kept);
        play.hero(48.0);
        play.until(CrumblingBoss.SLAM, 0, 600);
        play.hero(528.0);
        play.until(CrumblingBoss.WALK, 0, 300);
        final int walked = play.until(CrumblingBoss.SPIT, 0, 300);
        assertEquals(30, walked);
        play.getPlay().takeEvents();
        play.step(13);
        assertTrue(play.getShots().isEmpty());
        play.step(1);
        assertEquals(1, play.getShots().size());
        assertEquals(1, play.getPlay().countEvents(EventKind.SOUND, CrumblingBoss.SOUND_THROW));
        final long shot = play.getShots().get(0).longValue();
        final LobbedShot bone = play.getPlay().behaviour(shot, LobbedShot.class);
        final double speed = Math.clamp(Math.abs(play.getBoss().getX() - 528.0) / 32.0, 1.0, 4.0);
        assertEquals(speed, bone.getSpeedX(), 1.0E-9);
        final double[] box = play.getBox(shot);
        assertEquals(40.0, (box[0] + box[1]) / 2.0, 1.0E-6);
        assertEquals(72.0, (box[2] + box[3]) / 2.0, 1.0E-6);
        assertEquals(16.0, box[1] - box[0], 1.0E-6);
        assertEquals(16.0, box[3] - box[2], 1.0E-6);
        double depth = -72.0;
        double vertical = LobbedShot.START_SPEED;
        int flight = 0;
        while (depth <= 0.0)
        {
            depth += vertical;
            vertical += LobbedShot.GAIN;
            flight++;
        }
        play.step(CrumblingBoss.SPIT_SECOND - CrumblingBoss.SPIT_THROW);
        assertEquals(bones, play.getShots().size());
        play.step(flight - 1 - CrumblingBoss.SPIT_SECOND + CrumblingBoss.SPIT_THROW);
        assertTrue(play.getActors().exists(shot) && !play.getActors().get(shot).isErased());
        final int explosions = play.getPlay().count(EXPLOSION);
        play.step(1);
        assertFalse(play.getActors().exists(shot) && !play.getActors().get(shot).isErased());
        assertEquals(explosions + 1, play.getPlay().count(EXPLOSION), "explodes on the ground");
    }

    /**
     * Test the death: no hit counts any more, nothing hurts (effect 21); after 300 steps every bone explodes, the head
     * is erased and the fight is won; no hit points are kept.
     */
    @Test
    void testDeath()
    {
        final BonePlay play = new BonePlay(1, 10);
        play.until(CrumblingBoss.STAND, 0, 200);
        play.getPlay().takeEvents();
        play.strike(STROKE);
        play.step(1);
        assertEquals(CrumblingBoss.DIE, play.getBoss().getMode());
        assertEquals(1, play.getPlay().countEvents(EventKind.SOUND, CrumblingBoss.SOUND_FALL));
        assertEquals(BossPart.NONE, BossPart.get(play.getActors()).getKept());
        play.assertBits(play.getHead(), Actor.DAMAGING, false);
        play.assertBits(play.getPart(BonePlay.CLAW), Actor.DAMAGING, false);
        assertFalse(play.strike(STROKE));
        play.step(297);
        assertTrue(play.isFighting());
        play.step(1);
        assertFalse(play.isFighting());
        assertEquals(0, play.getPlay().count(BonePlay.PART));
    }

    /**
     * Test the hit points kept from a try: the third follows them.
     *
     * @param kept The hit points kept.
     * @param phase The third.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "300, 0", "240, 1", "130, 1", "120, 2", "10, 2"
    })
    void testKept(int kept, int phase)
    {
        final BonePlay play = new BonePlay(3, kept);
        assertEquals(kept, play.getBoss().getHitPoints());
        assertEquals(phase, play.getBoss().getPhase());
    }

    /**
     * Test the boxes (BOSS.md, "Boxes"): the skull 34 left to 32 right of its point and 24 above to 22 below, from
     * 79 to 125 lines above the ground when the boss stands, low after the slam, mirrored looking right; a claw, a
     * square of 24, 20 pixels from the point of the hand, on the ground 66 pixels in front at the slam; a foot, the
     * lower 12 lines of its picture, 32 wide.
     */
    @Test
    void testBoxes()
    {
        final BonePlay play = new BonePlay(3, BossPart.NONE);
        play.until(CrumblingBoss.STAND, 0, 200);
        final double[] skull = play.getBox(play.getHead());
        assertEquals(-60.0 + 48.0 - 34.0, skull[0], 1.0E-6);
        assertEquals(-60.0 + 48.0 + 32.0, skull[1], 1.0E-6);
        assertEquals(79.0, skull[2], 1.0E-6);
        assertEquals(125.0, skull[3], 1.0E-6);
        final double[] foot = play.getBox(play.getPart(BonePlay.FOOT));
        assertEquals(32.0, foot[1] - foot[0], 1.0E-6);
        assertEquals(12.0, foot[3] - foot[2], 1.0E-6);
        final double[] picture = play.getBox(play.getPart(BonePlay.HAND));
        final double[] claw = play.getBox(play.getPart(BonePlay.CLAW));
        assertEquals(24.0, claw[1] - claw[0], 1.0E-6);
        assertEquals(24.0, claw[3] - claw[2], 1.0E-6);
        final double distance = Math.hypot((claw[0] + claw[1] - picture[0] - picture[1]) / 2.0,
                                           (claw[2] + claw[3] - picture[2] - picture[3]) / 2.0);
        assertEquals(20.0, distance, 1.0);
        play.hero(500.0);
        play.until(CrumblingBoss.SLAM, 30, 400);
        assertTrue(play.getBoss().isRight());
        final double[] low = play.getBox(play.getHead());
        assertEquals(66.0, play.getBox(play.getPart(BonePlay.CLAW))[0] + 12.0, 12.0, "hand in front");
        assertEquals(0.0, play.getBox(play.getPart(BonePlay.CLAW))[2], 12.0, "hand on the ground");
        assertTrue(low[3] < 100.0 && low[2] < 50.0, "skull low");
        play.assertBits(play.getPart(BonePlay.CLAW), Actor.DAMAGING, true);
        play.assertBits(play.getPart(BonePlay.FOOT), Actor.DAMAGING, true);
        play.assertBits(play.getPart(BonePlay.SKULL), Actor.DAMAGING, false);
        play.until(CrumblingBoss.STAND, 0, 100);
        final double[] mirrored = play.getBox(play.getHead());
        assertEquals(-skull[1], mirrored[0], 1.0E-6, "mirrored");
        assertEquals(-skull[0], mirrored[1], 1.0E-6, "mirrored");
        assertEquals(skull[2], mirrored[2], 1.0E-6);
    }

    /**
     * Test the ends of the walk: in each third, 20,000 steps with a hero who runs anywhere on the table, the middle of
     * the feet stays between 98 and 478, so that the hand always strikes the rock.
     *
     * @param kept The hit points kept: the third.
     */
    @ParameterizedTest
    @ValueSource(ints =
    {
        360, 240, 120
    })
    void testFeetOnTheTable(int kept)
    {
        final BonePlay play = new BonePlay(3, kept);
        final RandomSource random = new RandomSource(kept);
        double hero = 150.0;
        double speed = 0.0;
        double least = Double.POSITIVE_INFINITY;
        double most = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < RUN; i++)
        {
            if (i % 25 == 0)
            {
                speed = (random.nextInt(5) - 2) * 1.5;
            }
            hero = Math.clamp(hero + speed, 48.0, 528.0);
            play.hero(hero);
            play.step(1);
            least = Math.min(least, play.getBoss().getX());
            most = Math.max(most, play.getBoss().getX());
        }
        assertTrue(least >= 98.0, "least " + least);
        assertTrue(most <= 478.0, "most " + most);
        assertTrue(most - least > 200.0, "it walks");
    }
}
