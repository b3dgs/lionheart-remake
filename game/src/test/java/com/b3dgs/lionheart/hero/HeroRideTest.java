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

import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;

/**
 * The ride of world 5 (docs/reference/specs/hero.md, "Ride, world 5", "19. Picture" case 2, "Down"; collisions.md,
 * "Invented ground"; copper.md, "Parallax of the ride"), on the test stage "moves" with a ride ground above its floor.
 */
final class HeroRideTest
{
    /** Precision of the numbers of the spec, pixels. */
    private static final double PIXEL = 1.0E-6;
    /** Line of the ground of the ride in the test, pixels, y upwards: above the floor of the stage. */
    private static final double RIDE = 100.0;
    /** Place on the flat. */
    private static final double FLAT_X = 100.0;
    /** Pictures of the rider for the 14 pictures of the mount (hero.md, "Ride, world 5"). */
    private static final int[] RIDERS =
    {
        109, 109, 110, 110, 111, 111, 112, 112, 109, 109, 110, 110, 111, 111
    };
    /** Vertical offsets of the mount (hero.md, "Ride, world 5"). */
    private static final int[] OFFSETS =
    {
        0, -1, -2, -3, -1, 1, 1, 0, -1, -2, -4, -1, 1, 1
    };

    /**
     * Make a stage with a ride, the hero falling from above its ground.
     * 
     * @param feet The feet of the hero, pixels.
     * @return The stage.
     */
    private static TestStage ride(double feet)
    {
        final TestStage stage = new TestStage(TestStage.MOVES, FLAT_X, feet);
        stage.heroes().setRideGround(Scale.toMeters(RIDE));
        return stage;
    }

    /**
     * The tables of the mount: 14 pictures, one each 8 pixels of the counter, the rider and the offset of each.
     */
    @Test
    void testTables()
    {
        for (int mount = 0; mount < HeroRide.PICTURES; mount++)
        {
            assertEquals(RIDERS[mount], HeroRide.getRider(mount));
            assertEquals(OFFSETS[mount], Heroes.getMountOffset(mount));
            assertEquals(mount, HeroRide.getMount(mount * HeroRide.PIXELS_BY_PICTURE));
        }
        assertEquals(0, HeroRide.getMount(HeroRide.PICTURES * HeroRide.PIXELS_BY_PICTURE));
        assertEquals(80.0, Scale.toPixels(Heroes.RIDE_GROUND), PIXEL);
    }

    /**
     * A hero over the ride falls on its line, not on the floor of the map under it, and sits on the mount: he looks
     * right and shows the rider of the picture of the mount, which follows the counter of the ride, 3 pixels by step.
     */
    @Test
    void testLandsOnTheMount()
    {
        final TestStage stage = ride(RIDE + 40.0);
        stage.step(1);
        assertTrue(stage.hero().isInAir());
        assertTrue(stage.hero().isRiding(), "the line under him is the one of the ride");
        stage.step(40);
        assertFalse(stage.hero().isInAir());
        assertEquals(RIDE, stage.feet(), PIXEL);
        assertTrue(stage.hero().isRiding());
        assertTrue(stage.hero().isFacingRight());
        final List<Integer> mounts = new ArrayList<>();
        for (int i = 0; i < 20; i++)
        {
            stage.step(1);
            final Hero hero = stage.hero();
            assertEquals(HeroRide.getRider(hero.getSteed().getMount()), hero.getPicture());
            assertEquals(Heroes.getMountOffset(hero.getSteed().getMount()), hero.getSteed().getMountOffset());
            mounts.add(Integer.valueOf(hero.getSteed().getMount()));
            assertEquals(RIDE, stage.feet(), PIXEL);
        }
        final int steps = 41 + 20;
        assertEquals(HeroRide.getMount(steps * Heroes.RIDE_COUNTER), stage.hero().getSteed().getMount());
        assertTrue(mounts.stream().distinct().count() > 1, "the mount moves");
        stage.close();
    }

    /**
     * On the mount down does not kneel, and he runs and jumps as on the ground; he lands on the mount again.
     */
    @Test
    void testRidesAndJumps()
    {
        final TestStage stage = ride(RIDE);
        stage.step(2);
        assertTrue(stage.hero().isRiding());
        stage.hold(Actions.DOWN, true).step(5);
        assertFalse(stage.hero().isKneeling(), "no kneel on the mount");
        stage.release().hold(Actions.RIGHT, true).step(20);
        assertTrue(stage.hero().getSpeedX() > 0.0);
        assertTrue(stage.x() > FLAT_X);
        stage.release().hold(Actions.JUMP, true).step(3);
        assertTrue(stage.hero().isInAir());
        assertTrue(stage.feet() > RIDE);
        stage.release().step(80);
        assertFalse(stage.hero().isInAir());
        assertTrue(stage.hero().isRiding());
        assertEquals(RIDE, stage.feet(), PIXEL);
        stage.close();
    }

    /**
     * Without a ride, the same hero falls to the floor of the map and does not ride.
     */
    @Test
    void testNoRide()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, FLAT_X, RIDE);
        stage.step(60);
        assertFalse(stage.hero().isRiding());
        assertEquals(TestStage.FLOOR, stage.feet(), PIXEL);
        assertEquals(0, stage.hero().getSteed().getMountOffset());
        stage.close();
    }

    /**
     * On the invented ground of the flight the hero is drawn without the offset of the mount (regression of the owner
     * play of 6-e, the deck of the metal dragon: his height bobbed by -4 to 1 pixels). The original gives the offset
     * in world 5 only (hero.md, "Position"); the pictures of the rider stay (hero.md, "19. Picture": case 1, not
     * flying, goes to case 2).
     */
    @Test
    void testFlightGroundHasNoOffset()
    {
        final TestStage stage = ride(RIDE + 40.0);
        stage.heroes().setFlight(true, true);
        stage.step(41);
        assertFalse(stage.hero().isInAir());
        assertEquals(RIDE, stage.feet(), PIXEL, "he stands on the invented ground");
        final List<Integer> mounts = new ArrayList<>();
        for (int i = 0; i < 20; i++)
        {
            stage.step(1);
            final Hero hero = stage.hero();
            assertTrue(hero.isRiding());
            assertEquals(HeroRide.getRider(hero.getSteed().getMount()), hero.getPicture());
            assertEquals(0, hero.getSteed().getMountOffset(), "no offset of the mount");
            mounts.add(Integer.valueOf(hero.getSteed().getMount()));
        }
        assertTrue(mounts.stream().anyMatch(mount -> Heroes.getMountOffset(mount.intValue()) != 0), "offsets skipped");
        stage.close();
    }

    /**
     * A ground of the map above the ride wins: a platform over its line carries a hero who does not ride (hero.md,
     * "Ride, world 5": on a platform {@code riding} is false).
     */
    @Test
    void testPlatformOverTheRide()
    {
        final TestStage stage = ride(RIDE + 40.0);
        stage.addPlatform(FLAT_X, RIDE + 20.0, 64.0);
        stage.step(40);
        assertFalse(stage.hero().isInAir());
        assertEquals(RIDE + 20.0, stage.feet(), PIXEL);
        assertFalse(stage.hero().isRiding());
        stage.close();
    }

    /**
     * In the air the hero keeps the offset the mount had when he left it, whatever the mount does then: his jump has
     * the heights of the rules. The mount of the original has its offset only for a hero whose feet are on its line.
     */
    @Test
    void testJumpKeepsTheOffset()
    {
        final TestStage stage = ride(RIDE);
        stage.step(2);
        for (int jump = 0; jump < HeroRide.PICTURES; jump++)
        {
            final int left = stage.hero().getSteed().getMountOffset();
            assertEquals(Heroes.getMountOffset(stage.hero().getSteed().getMount()), left);
            stage.hold(Actions.JUMP, true).step(1);
            stage.release();
            int steps = 0;
            while (stage.hero().isInAir())
            {
                final int seat = Heroes.getMountOffset(stage.hero().getSteed().getMount());
                final int height = (int) Math.round(stage.feet() - RIDE);
                assertEquals(Math.min(left, height + seat), stage.hero().getSteed().getMountOffset());
                stage.step(1);
                steps++;
            }
            assertTrue(steps > 1);
            stage.step(jump);
        }
        stage.close();
    }

    /**
     * A hero who jumps from a platform over the ride (the deck of the airship) has no offset, though the line under
     * him in the air is the one of the ride (owner, 2026-12-27: quirky jumps on the boat).
     */
    @Test
    void testJumpFromPlatformHasNoOffset()
    {
        final TestStage stage = ride(RIDE + 40.0);
        stage.addPlatform(FLAT_X, RIDE + 20.0, 64.0);
        stage.step(40);
        assertFalse(stage.hero().isInAir());
        stage.hold(Actions.JUMP, true).step(3);
        stage.release();
        int steps = 0;
        while (stage.hero().isInAir())
        {
            assertTrue(stage.hero().isRiding(), "the line under him is the one of the ride");
            assertEquals(0, stage.hero().getSteed().getMountOffset());
            stage.step(1);
            steps++;
        }
        assertTrue(steps > HeroRide.PICTURES);
        stage.close();
    }
}
