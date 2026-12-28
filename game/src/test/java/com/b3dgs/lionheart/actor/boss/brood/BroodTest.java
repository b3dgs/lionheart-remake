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
package com.b3dgs.lionheart.actor.boss.brood;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorTypeFile;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.boss.BossBody;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.BossRandom;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.OriginalRandom;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.ActorSprites;

/**
 * Test of the boss of the swamp and its brood (docs/reference/specs/bosses.md, "Boss 1", "Objects of boss 1", "Death
 * of boss 1", "Colours of boss 1"): the steps of its attacks and their lengths at 50 steps per second, its hits, its
 * death and its objects.
 */
final class BroodTest
{
    /** Height of the map of 1_3, pixels. */
    private static final int MAP_HEIGHT = 1248;
    /** {@code heroX} of the hero in the tests. */
    private static final int HERO_X = 9322;
    /** Values of the boss. */
    private static final String BOSS_VALUES = "{\"eggEnemy\": 46, \"fluttererEnemy\": 51, \"overlayEnemy\": 25, "
                                              + "\"platformEnemy\": 52, \"hitBoxEnemy\": 52, \"trunkEnemy\": 25, "
                                              + "\"explosionEnemy\": 53, \"poseFlying\": [100, 400], "
                                              + "\"poseTrunk\": [200, 500], \"poseLying\": [300]}";

    /**
     * Make the play of the boss part: the kinds of the set by type, the view on the arena, the hero on the ground.
     * 
     * @param bossValues The values of the boss.
     * @return The play.
     */
    private static ActorFixture play(String bossValues)
    {
        final ActorFixture play = new ActorFixture(ActorFixture.kind(BroodRegistry.BROOD_BOSS, 16, 10, 60, bossValues,
                                                                     "move 1 1 once",
                                                                     "move-2 1 1 once"),
                                                   ActorFixture.kind(BroodRegistry.EGG,
                                                                     "{\"ground\": 1104, \"hatchlingEnemy\": 47, "
                                                                          + "\"hatchDelay\": 52, \"hatchRise\": 19}",
                                                                     "move 8 4 loop",
                                                                     "move-2 7 8 once"),
                                                   ActorFixture.kind(BroodRegistry.HATCHLING, 16, 32, 32,
                                                                     "{\"ground\": 1088, \"limits\": [9100, 9800]}",
                                                                     "move 8 4 loop",
                                                                     "move-2 8 4 loop"),
                                                   ActorFixture.kind(BroodRegistry.FLUTTERER, 32, 29, 61,
                                                                     "{\"overlayEnemy\": 25}",
                                                                     "move 10 4 loop"),
                                                   ActorFixture.kind(BroodRegistry.FOLLOWING_BOX, 48, 9, 60,
                                                                     "{\"offset\": [10, 8]}",
                                                                     "move 1 1 once"),
                                                   ActorFixture.kind(BroodRegistry.RISING_EXPLOSION, 48, 32, 60, null,
                                                                     "move 13 4 once",
                                                                     "move-2 13 4 once"),
                                                   ActorFixture.kind(25, null, "star 1 1 once", "move 1 1 once",
                                                                     "move-2 5 5 once", "move-3 8 5 loop"),
                                                   ActorFixture.kind(11, null, "star 6 1 once"));
        BossPart.get(play.getActors()).start(play.getActors().getSet(), MAP_HEIGHT);
        play.view(0, Scale.toMeters(9150), 0.0);
        play.hero(0, Scale.toMeters(HERO_X + 16), Scale.toMeters(128));
        return play;
    }

    /**
     * Create the boss.
     * 
     * @param play The play.
     * @param x The left of its hit box, pixels.
     * @param y The top of its hit box, pixels down.
     * @return The boss.
     */
    private static long boss(ActorFixture play, int x, int y)
    {
        final ActorKind kind = play.getActors().getSet().getEnemy(BroodRegistry.BROOD_BOSS);
        final double left = Scale.toMeters(x);
        final double top = Scale.toMetersY(y, MAP_HEIGHT);
        final Placed placed = new Placed(Placed.NO_RECORD,
                                         Placed.NO_TYPE,
                                         kind.getType(),
                                         new PlacedArea(left, top, 0.0, 0.0),
                                         Placed.NO_RECORD,
                                         0,
                                         Placed.LARGE_WINDOW,
                                         new int[0]);
        return play.getActors().create(kind, placed, left, top, 0, false);
    }

    /**
     * Run steps until the phase of the boss changes.
     * 
     * @param play The play.
     * @param boss The boss.
     * @param most The most steps.
     * @return The steps run, the last one the step of the change.
     */
    private static int untilChange(ActorFixture play, BroodBoss boss, int most)
    {
        final int phase = boss.getPhase();
        int steps = 0;
        while (boss.getPhase() == phase && steps < most)
        {
            play.step(1);
            steps++;
        }
        return steps;
    }

    /**
     * Get the place of an actor.
     * 
     * @param play The play.
     * @param id The actor.
     * @return Its left and top, pixels, y down.
     */
    private static int[] place(ActorFixture play, long id)
    {
        return Brood.place(play.getActors(), id);
    }

    /**
     * Find the actors of a type.
     * 
     * @param play The play.
     * @param type The type.
     * @return The actors alive.
     */
    private static List<Long> find(ActorFixture play, int type)
    {
        final List<Long> found = new ArrayList<>();
        final Actors actors = play.getActors();
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && actors.get(id).getType() == type)
            {
                found.add(Long.valueOf(id));
            }
        }
        return found;
    }

    /**
     * Test the picture of the object of the boss: object 3 of the set, empty, in the trunk pose, so the hole between
     * the left arms stays open; object 2, the knob under the horn, every second step of the flying pose (owner: it
     * flickers in the original) and every step of the lying one, drawn with the body behind the tiles (owner's recording of 1_e:
     * hole open at frames 180 and 210, knob at frames 616, 1424, 1480 and 2470).
     */
    @Test
    void testKnob()
    {
        final ActorFixture play = play(BOSS_VALUES);
        final long id = boss(play, 9276, 1238);
        final Actor actor = play.getActors().get(id);
        final BroodBoss boss = play.behaviour(id, BroodBoss.class);
        final Set<Integer> attacks = new HashSet<>();
        final Set<Integer> parts = new HashSet<>();
        int before = BroodBoss.NO_PIECE;
        boolean free = false;
        for (int step = 0; step < 3000; step++)
        {
            play.step(1);
            final int expected = actor.getAnimation().getPart();
            if (boss.getShownPose() == BroodBoss.POSE_TRUNK)
            {
                assertEquals(BroodBoss.NO_PIECE, expected, "step " + step);
            }
            else if (boss.getShownPose() == BroodBoss.POSE_LYING)
            {
                assertEquals(BroodBoss.BODY_PIECE, expected, "step " + step);
            }
            else if (free)
            {
                assertNotEquals(before, expected, "step " + step);
            }
            free = boss.getShownPose() == BroodBoss.POSE_FLYING;
            before = expected;
            parts.add(Integer.valueOf(expected));
            attacks.add(Integer.valueOf(boss.getAttack()));
            if (boss.getSegments() == BroodBoss.SEGMENTS)
            {
                final List<Long> segments = find(play, 25);
                play.getActors().get(segments.get(segments.size() - 1).longValue()).strike(10, Actor.RIGHT);
            }
        }
        assertEquals(3, attacks.size(), "every attack");
        assertEquals(2, parts.size(), "both parts");
        final ActorTypeFile file = ActorTypeFile.load(Game.createResources(),
                                                      new ResourceKey("worlds/world-1/sprites/brood-boss-type.json"));
        assertTrue(new Configuration(file.values().asObject()).getBoolean(ActorSprites.BEHIND_TILES),
                   "behind the tiles with the body");
    }

    /**
     * Test the trunk attack from the start of the fight: up 318 pixels at 1 per step, the five segments every 4 steps,
     * gone 20 steps after a hit, then up to 760 at 4 per step, and the egg attack.
     */
    @Test
    void testTrunk()
    {
        final ActorFixture play = play(BOSS_VALUES);
        final long id = boss(play, 9276, 1238);
        play.step(2);
        final BroodBoss boss = play.behaviour(id, BroodBoss.class);
        assertEquals(BroodBoss.MOVE, boss.getStep());
        assertEquals(BroodBoss.POSE_TRUNK, boss.getShownPose());
        assertFalse(boss.isHittable());

        assertEquals(319, untilChange(play, boss, 1000), "1238 to 920 and the arrival");
        assertEquals(920, boss.getY());
        assertEquals(HERO_X - 30, boss.getX());
        assertEquals(BroodBoss.WAIT_STEP, boss.getStep());

        play.takeEvents();
        play.step(4);
        assertEquals(1, boss.getSegments());
        play.step(16);
        assertEquals(BroodBoss.SEGMENTS, boss.getSegments());
        assertEquals(BroodBoss.SEGMENTS,
                     play.countEvents(EventKind.SOUND, BroodBoss.SOUND_SEGMENT),
                     "effect 8 at each new segment, not yet visible");
        final List<Long> segments = find(play, 25);
        assertEquals(BroodBoss.SEGMENTS, segments.size());
        play.step(100);
        assertEquals(BroodBoss.SEGMENTS, boss.getSegments(), "10,000 steps without a hit");

        play.getActors().get(segments.get(4).longValue()).strike(10, Actor.RIGHT);
        final int left = untilChange(play, boss, 100);
        assertTrue(left >= 20 && left <= 23, () -> "gone in 20 steps after the hit: " + left);
        assertEquals(0, boss.getSegments());
        assertEquals(BroodBoss.TRUNK_UP, boss.getStep());
        assertEquals(41, untilChange(play, boss, 100), "920 to 760 by 4 and the arrival");
        assertEquals(BroodBoss.EGGS, boss.getAttack());
        assertEquals(59, boss.getHitPoints(), "a segment gives no damage");
    }

    /**
     * Test the egg attack: 21 steps of wait, a dive of 90 steps from 940 down to 988 and up to 748, four eggs on the
     * steps 11, 27, 43 and 59 of the dive, back to the hero 2 pixels per step.
     */
    @Test
    void testEggs()
    {
        final ActorFixture play = play(BOSS_VALUES);
        final long id = boss(play, HERO_X + 50, 940);
        final BroodBoss boss = play.behaviour(id, BroodBoss.class);
        boss.begin(BroodBoss.EGGS, 59);
        play.step(2);
        assertEquals(BroodBoss.MOVE, boss.getStep());
        assertEquals(BroodBoss.POSE_FLYING, boss.getShownPose());
        assertTrue(boss.isHittable());
        assertEquals(1, untilChange(play, boss, 10), "arrived");
        assertEquals(21, untilChange(play, boss, 100), "the wait");
        assertEquals(BroodBoss.DIVE, boss.getStep());

        final List<Integer> eggs = new ArrayList<>();
        int lowest = 0;
        int steps = 0;
        while (boss.getStep() == BroodBoss.DIVE)
        {
            final int before = find(play, BroodRegistry.EGG).size();
            play.step(1);
            steps++;
            lowest = Math.max(lowest, boss.getY());
            if (find(play, BroodRegistry.EGG).size() > before)
            {
                eggs.add(Integer.valueOf(steps));
            }
        }
        assertEquals(90, steps);
        assertEquals(988, lowest);
        assertEquals(748, boss.getY());
        assertEquals(List.of(11, 27, 43, 59), eggs);
        assertEquals(HERO_X + 50 - 450, boss.getX());

        assertEquals(BroodBoss.BACK, boss.getStep());
        assertEquals(201, untilChange(play, boss, 1000), "back 400 pixels at 2 per step, and the step past the hero");
        assertEquals(BroodBoss.GROUND, boss.getAttack());
    }

    /**
     * Test the ground attack: the fall of 19 steps from 942 to 1037, lying 356 steps with two flutterers on its steps 1
     * and 129, the lift to 944 in 31 steps.
     */
    @Test
    void testGround()
    {
        final ActorFixture play = play(BOSS_VALUES);
        final long id = boss(play, HERO_X + 70, 942);
        final BroodBoss boss = play.behaviour(id, BroodBoss.class);
        boss.begin(BroodBoss.GROUND, 59);
        play.step(2);
        assertTrue(boss.isHurting());
        assertEquals(1, untilChange(play, boss, 10), "arrived");
        assertEquals(21, untilChange(play, boss, 100), "the wait");
        assertEquals(BroodBoss.FALL, boss.getStep());
        assertEquals(19, untilChange(play, boss, 100), "the fall");
        assertEquals(1037, boss.getY());
        assertEquals(HERO_X + 70 + 38, boss.getX());
        play.step(1);
        assertEquals(BroodBoss.POSE_LYING, boss.getShownPose());
        assertTrue(boss.isOpen());
        assertFalse(boss.isHittable());
        assertEquals(BroodBoss.EARTHQUAKE - 1, boss.getEarthquake());
        assertEquals(1, find(play, BroodRegistry.FLUTTERER).size(), "first flutterer at the first step lying");

        play.step(127);
        assertEquals(1, find(play, BroodRegistry.FLUTTERER).size());
        play.step(1);
        assertEquals(2, find(play, BroodRegistry.FLUTTERER).size(), "second flutterer at the step 129");
        assertEquals(356 - 129, untilChange(play, boss, 1000), "lying 356 steps");
        assertEquals(BroodBoss.LIFT, boss.getStep());
        assertFalse(boss.isHurting());
        assertTrue(boss.isHittable());
        assertTrue(boss.isOpen());

        int lift = 0;
        while (boss.getY() > 944)
        {
            play.step(1);
            lift++;
        }
        assertEquals(31, lift, "1037 to 944 by 3");
    }

    /**
     * Test the hits: the strength from the hit points, an earthquake of 16 steps in which no hit counts, the hit points
     * kept for the next try, the flash palette on the odd steps of the earthquake.
     */
    @Test
    void testHits()
    {
        final ActorFixture play = play(BOSS_VALUES);
        final long id = boss(play, HERO_X + 50, 940);
        final BroodBoss boss = play.behaviour(id, BroodBoss.class);
        boss.begin(BroodBoss.EGGS, 59);
        play.step(2);
        play.getActors().get(id).strike(10, Actor.LEFT);
        play.step(2);
        assertEquals(49, boss.getHitPoints());
        assertEquals(49, BossPart.get(play.getActors()).getKept());
        assertTrue(BossPart.get(play.getActors()).takeEarthquake());
        assertEquals(BroodBoss.EARTHQUAKE - 1, boss.getEarthquake());
        final int[] colours = new int[BossBody.COLOURS];
        boss.getColours(colours);
        assertEquals(boss.isFlashing() ? 0xFFF : 0xDCC, colours[1]);

        for (int step = 0; step < 14; step++)
        {
            play.getActors().get(id).strike(10, Actor.LEFT);
            play.step(1);
        }
        assertEquals(49, boss.getHitPoints(), "no hit in the earthquake");
        play.step(2);
        play.getActors().get(id).strike(15, Actor.LEFT);
        play.step(2);
        assertEquals(34, boss.getHitPoints(), "16 steps after the first hit");
    }

    /**
     * Test the death of the original (P12 on): at 0 hit points it goes on to the lift, then sinks with 34 explosions in
     * 139 steps, then one every 32 steps; the victory with its pose of 200 steps.
     */
    @Test
    void testDeathAtEndOfAttack()
    {
        final ActorFixture play = play(BOSS_VALUES);
        final long id = boss(play, HERO_X + 70, 942);
        final BroodBoss boss = play.behaviour(id, BroodBoss.class);
        boss.begin(BroodBoss.GROUND, 0);
        play.step(2);
        assertFalse(boss.isDying());
        while (boss.getStep() != BroodBoss.LIFT)
        {
            play.step(1);
        }
        assertFalse(BossPart.get(play.getActors()).isVictory());
        play.step(1);
        assertTrue(boss.isDying());
        assertTrue(BossPart.get(play.getActors()).isVictory());
        assertEquals(BroodBoss.HAPPY, BossPart.get(play.getActors()).getHappy());
        assertTrue(BossPart.get(play.getActors()).takeDefeatSong());

        final Set<Long> explosions = new HashSet<>();
        final int y = boss.getY();
        play.takeEvents();
        int sounds = 0;
        for (int step = 0; step < 139; step++)
        {
            play.step(1);
            explosions.addAll(find(play, BroodRegistry.RISING_EXPLOSION));
            sounds += play.countEvents(EventKind.SOUND, BroodBoss.SOUND_LAND);
        }
        assertEquals(34, explosions.size(), "34 explosions in 139 steps");
        assertEquals(34, sounds, "effect 12 with each explosion of the death");
        for (int step = 0; step < 32; step++)
        {
            play.step(1);
            explosions.addAll(find(play, BroodRegistry.RISING_EXPLOSION));
        }
        assertEquals(35, explosions.size(), "then one every 32 steps");
        assertEquals(y + 139 + 32, boss.getY(), "sinks 1 pixel per step");
        assertFalse(boss.isHittable());
        assertFalse(boss.isOpen());
    }

    /**
     * Test the death of the hero between the fatal hit and the death of the boss (bosses.md, "The hero dies"): a stroke of
     * 10 on 9 hit points leaves -1, kept as it is, which reads as none kept: the boss comes back with its 59 points.
     */
    @Test
    void testBeatenThenHeroDies()
    {
        final ActorFixture play = play(BOSS_VALUES);
        final long id = boss(play, HERO_X + 50, 940);
        final BroodBoss boss = play.behaviour(id, BroodBoss.class);
        boss.begin(BroodBoss.EGGS, 9);
        play.step(2);
        play.getActors().get(id).strike(10, Actor.LEFT);
        play.step(2);
        final BossPart part = BossPart.get(play.getActors());
        assertEquals(-1, boss.getHitPoints());
        assertFalse(boss.isDying());
        assertFalse(part.isVictory());
        assertEquals(-1, part.getKept(), "the negative count is kept");

        play.getActors().erase(id);
        play.step(1);
        final long next = boss(play, HERO_X + 70, 942);
        final BroodBoss again = play.behaviour(next, BroodBoss.class);
        assertEquals(BroodBoss.HIT_POINTS, again.getHitPoints(), "59 points again");
    }

    /**
     * Test the death of the hero after a fatal hit that left exactly 0 hit points (bosses.md, "The hero dies"): the boss
     * comes back with 0 and dies at the end of its first ground attack.
     */
    @Test
    void testBeatenAtZeroThenHeroDies()
    {
        final ActorFixture play = play(BOSS_VALUES);
        final long id = boss(play, HERO_X + 50, 940);
        final BroodBoss boss = play.behaviour(id, BroodBoss.class);
        boss.begin(BroodBoss.EGGS, 10);
        play.step(2);
        play.getActors().get(id).strike(10, Actor.LEFT);
        play.step(2);
        final BossPart part = BossPart.get(play.getActors());
        assertEquals(0, boss.getHitPoints());
        assertFalse(boss.isDying());
        assertEquals(0, part.getKept());

        play.getActors().erase(id);
        play.step(1);
        final long next = boss(play, HERO_X + 70, 942);
        final BroodBoss again = play.behaviour(next, BroodBoss.class);
        assertEquals(0, again.getHitPoints(), "beaten");
        again.begin(BroodBoss.GROUND, again.getHitPoints());
        int steps = 0;
        while (again.getStep() != BroodBoss.LIFT && steps < 1000)
        {
            play.step(1);
            steps++;
        }
        assertFalse(part.isVictory());
        play.step(1);
        assertTrue(again.isDying());
        assertTrue(part.isVictory());
    }

    /**
     * Test the death at once (P12 off): the hit that takes the last points starts the death.
     */
    @Test
    void testDeathAtOnce()
    {
        final ActorFixture play = play(BOSS_VALUES.replace("}", ", \"dieAtEndOfAttack\": false}"));
        final long id = boss(play, HERO_X + 50, 940);
        final BroodBoss boss = play.behaviour(id, BroodBoss.class);
        boss.begin(BroodBoss.EGGS, 5);
        play.step(2);
        play.getActors().get(id).strike(10, Actor.LEFT);
        play.step(2);
        assertTrue(boss.isDying());
        assertTrue(BossPart.get(play.getActors()).isVictory());
    }

    /**
     * Test the index of the colours (2 - hit points / 20, towards 0) and the records read below -39 with the flag of the
     * original; without it the colours stay those of 0 hit points.
     */
    @Test
    void testColours()
    {
        assertEquals(0, BroodColours.getWrongIndex(59));
        assertEquals(0, BroodColours.getWrongIndex(40));
        assertEquals(1, BroodColours.getWrongIndex(39));
        assertEquals(1, BroodColours.getWrongIndex(20));
        assertEquals(2, BroodColours.getWrongIndex(19));
        assertEquals(2, BroodColours.getWrongIndex(-19));
        assertEquals(3, BroodColours.getWrongIndex(-20));
        assertEquals(4, BroodColours.getWrongIndex(-40));
        assertEquals(10, BroodColours.getWrongIndex(-179));
        assertEquals(10, BroodColours.getWrongIndex(-500));
        assertEquals(2, BroodColours.getIndex(-40));

        final BroodColours colours = new BroodColours();
        final int[] read = new int[BossBody.COLOURS];
        colours.getWrong(59, read);
        assertArrayEquals(new int[]
        {
            0x000, 0xDCC, 0xC98, 0x976, 0x756, 0x535, 0x414, 0x000
        }, Arrays.copyOf(read, 8));
        colours.getFlash(read);
        assertArrayEquals(new int[]
        {
            0x000, 0xFFF, 0xEFC, 0xCEA, 0xCCA, 0xBBA, 0xAAA, 0x888
        }, Arrays.copyOf(read, 8));
        colours.getWrong(-45, read);
        assertArrayEquals(new int[BossBody.COLOURS], read, "records 0 at the start, the registers 8 to 15 never written");
        colours.setPlace(BroodColours.TRUNK, 9323, 1000);
        colours.getWrong(-45, read);
        assertEquals(9323 & 0xFFF, read[4]);
        assertEquals(1000, read[5]);
        colours.setPlace(BroodColours.EGG, 9400, 900);
        colours.getWrong(-85, read);
        assertEquals(9400 & 0xFFF, read[1]);
        assertEquals(900, read[2]);
        colours.getWrong(-170, read);
        assertArrayEquals(new int[]
        {
            0, 0, 0, 0, 0x43C, 0x002, 0xEB9, 0
        }, Arrays.copyOf(read, 8));
        colours.get(-45, read);
        assertEquals(0xFC0, read[1], "the right colours: those of 0 hit points");
    }

    /**
     * Test the egg: up at 1.75 pixels per step, 0.25 more down each step, on the ground line at 1104, the hatchling 52
     * steps later 19 pixels above, looking at the hero.
     */
    @Test
    void testEgg()
    {
        final ActorFixture play = play(BOSS_VALUES);
        final ActorKind kind = play.getActors().getSet().getEnemy(BroodRegistry.EGG);
        final long egg = Brood.create(play.getActors(), kind, 9400, 1000, false);
        play.step(2);
        assertEquals(998, place(play, egg)[1], "1.75 up");
        int steps = 1;
        while (!play.behaviour(egg, Egg.class).isGrounded())
        {
            play.step(1);
            steps++;
        }
        play.step(1);
        assertEquals(1104, place(play, egg)[1]);
        assertTrue(steps > 20, "it flies up then down");
        play.step(51);
        final List<Long> hatchlings = find(play, BroodRegistry.HATCHLING);
        assertEquals(1, hatchlings.size(), "hatched 52 steps after the landing");
        assertFalse(play.getActors().exists(egg));
        final long hatchling = hatchlings.get(0).longValue();
        play.step(1);
        assertEquals(Actor.LEFT, play.behaviour(hatchling, Hatchling.class).getWay(), "the hero is left of it");
        assertEquals(Hatchling.PART_LEFT,
                     play.getActors().get(hatchling).getAnimation().getPart(),
                     "object 5 faces left");
        assertEquals(9400, place(play, hatchling)[0]);
        while (!play.behaviour(hatchling, Hatchling.class).isGrounded())
        {
            play.step(1);
        }
        play.step(1);
        assertEquals(1088, place(play, hatchling)[1]);
        final int x = place(play, hatchling)[0];
        play.step(10);
        assertEquals(x - 10, place(play, hatchling)[0], "walks 1 pixel per step");
    }

    /**
     * Test a hatchling whose type file has {@code turns}: it turns at its limits, facing its way, instead of being
     * erased out of them.
     */
    @Test
    void testHatchlingTurns()
    {
        final ActorFixture play = new ActorFixture(ActorFixture.kind(BroodRegistry.HATCHLING, 16, 32, 32,
                                                                     "{\"ground\": 1088, \"limits\": [9300, 9340], "
                                                                             + "\"turns\": 1}",
                                                                     "move 8 4 loop",
                                                                     "move-2 8 4 loop"));
        BossPart.get(play.getActors()).start(play.getActors().getSet(), MAP_HEIGHT);
        play.view(0, Scale.toMeters(9150), 0.0);
        play.hero(0, Scale.toMeters(9200), Scale.toMeters(128));
        final ActorKind kind = play.getActors().getSet().getEnemy(BroodRegistry.HATCHLING);
        final long id = Brood.create(play.getActors(), kind, 9320, 1080, false);
        int turns = 0;
        int way = Actor.LEFT;
        for (int i = 0; i < 200; i++)
        {
            play.step(1);
            assertTrue(play.getActors().exists(id) || i == 0);
            final int x = place(play, id)[0];
            assertTrue(x >= 9298 && x <= 9342, "x " + x);
            if (i > 0 && play.behaviour(id, Hatchling.class).getWay() != way)
            {
                way = -way;
                turns++;
                assertEquals(way == Actor.RIGHT ? Hatchling.PART_RIGHT : Hatchling.PART_LEFT,
                             play.getActors().get(id).getAnimation().getPart());
            }
        }
        assertTrue(turns >= 3, "turns " + turns);
    }

    /**
     * Test the flutterer: 1 pixel per step to the left, its overlay with it; hit, it stops 200 steps and can be stood
     * on, then leaves upwards at 2 pixels per step and hurts again; its overlay flashes with it (recording of 1_e: hit
     * at frame 997, stood on 1036-1084, leaves at 1197).
     */
    @Test
    void testFlutterer()
    {
        final ActorFixture play = play(BOSS_VALUES);
        final ActorKind kind = play.getActors().getSet().getEnemy(BroodRegistry.FLUTTERER);
        final long id = Brood.create(play.getActors(), kind, 9400, 1000, false);
        play.step(2);
        assertEquals(9399, place(play, id)[0]);
        assertEquals(1, find(play, 25).size(), "its overlay");
        final Actor actor = play.getActors().get(id);
        assertTrue(actor.has(Actor.DAMAGING));

        actor.strike(10, Actor.LEFT);
        play.step(2);
        final Flutterer flutterer = play.behaviour(id, Flutterer.class);
        assertTrue(flutterer.isHit());
        final Actor overlay = play.getActors().get(flutterer.getOverlay());
        assertTrue(actor.getFlashSteps() > 0);
        assertEquals(actor.getFlashSteps() - 1,
                     overlay.getFlashSteps(),
                     "the overlay gets the flash and lowers it in its own step, as the shell of type 26");
        assertTrue(actor.has(Actor.WALKABLE));
        assertFalse(actor.has(Actor.DAMAGING));
        final int[] stopped = place(play, id);
        play.step(150);
        assertArrayEquals(stopped, place(play, id));
        play.step(50);
        assertTrue(actor.has(Actor.DAMAGING));
        assertFalse(actor.has(Actor.HITABLE));
        final int y = place(play, id)[1];
        play.step(5);
        assertEquals(y - 10, place(play, id)[1], "leaves at 2 pixels per step");
    }

    /**
     * Test the side of the flutterer: it flies to the left even with the hero on its right (recording of 1_e, frames
     * 1120-1190 and 2288-2352: the hero stands on the right of the boss and the flutterers leave by the left).
     */
    @Test
    void testFluttererFliesLeftWithTheHeroOnItsRight()
    {
        final ActorFixture play = play(BOSS_VALUES);
        final ActorKind kind = play.getActors().getSet().getEnemy(BroodRegistry.FLUTTERER);
        final long id = Brood.create(play.getActors(), kind, HERO_X - 100, 1000, false);
        play.step(2);
        final int x = place(play, id)[0];
        play.step(10);
        assertEquals(x - 10, place(play, id)[0], "1 pixel per step to the left");
    }

    /**
     * Test the tuft of the overlay: standing from the creation (frame 962), shrinking away from the hit (997-1017),
     * growing back at the leave (1197-1205) of the recording of 1_e.
     */
    @Test
    void testFluttererOverlayTuft()
    {
        final ActorFixture play = play(BOSS_VALUES);
        final ActorKind kind = play.getActors().getSet().getEnemy(BroodRegistry.FLUTTERER);
        final long id = Brood.create(play.getActors(), kind, 9400, 1000, false);
        play.step(2);
        final Flutterer flutterer = play.behaviour(id, Flutterer.class);
        final Actor overlay = play.getActors().get(flutterer.getOverlay());
        assertEquals(0, overlay.getAnimation().getPart(), "standing tuft");
        play.getActors().get(id).strike(10, Actor.LEFT);
        play.step(2);
        assertEquals(Flutterer.OVERLAY_HIT, overlay.getAnimation().getPart(), "the tuft shrinks away");
        play.step(Flutterer.STOP);
        assertEquals(Flutterer.OVERLAY_LEAVE, overlay.getAnimation().getPart(), "the tuft grows back");
    }

    /**
     * Test the aim of the flutterer: its vertical speed is (heroY - 50 - y) / 100 with {@code heroY} the feet of the
     * hero, not the middle of his place (bosses.md, "Objects of boss 1").
     */
    @Test
    void testFluttererAimsAtTheFeet()
    {
        final ActorFixture play = play(BOSS_VALUES);
        final ActorKind kind = play.getActors().getSet().getEnemy(BroodRegistry.FLUTTERER);
        final long id = Brood.create(play.getActors(), kind, 9400, 770, false);
        final Transformable hero = play.getHeroPlace(0);
        hero.setSize(1.0, 3.25);
        hero.setPosition(hero.getX(), Scale.toMeters(128) + 3.25 / 2.0);
        hero.setPreviousPosition(hero.getX(), hero.getY());
        play.step(2);
        assertEquals(773, place(play, id)[1], "(1120 - 50 - 770) / 100 = 3 pixels per step");
    }

    /**
     * Test the repeatable generator of the bosses ({@code get_random}) from its seed 17.
     */
    @Test
    void testRandom()
    {
        final OriginalRandom random = BossRandom.create();
        assertEquals(17 * 53527 >>> 8 & 32767, random.next());
        final long seed = 17 * 53527L & 0xFFFF;
        assertEquals((int) (seed * 53527L & 0xFFFF_FFFFL) >>> 8 & 32767, random.next());
    }

    /**
     * Test the boxes that follow the boss: created at its offset, they move with it.
     */
    @Test
    void testFollowingBoxes()
    {
        final ActorFixture play = play(BOSS_VALUES);
        final long id = boss(play, HERO_X + 50, 940);
        final BroodBoss boss = play.behaviour(id, BroodBoss.class);
        boss.begin(BroodBoss.EGGS, 59);
        play.step(30);
        final long platform = boss.getPlatform();
        assertNotEquals(World.NO_OBJECT, platform);
        final int[] box = place(play, platform);
        final int[] self = place(play, id);
        assertEquals(10, box[0] - self[0]);
        assertEquals(8, box[1] - self[1]);
    }
}
