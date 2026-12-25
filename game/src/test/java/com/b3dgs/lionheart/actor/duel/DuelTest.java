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
package com.b3dgs.lionheart.actor.duel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.HeroLook;
import com.b3dgs.lionheart.actor.HeroSight;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the duel (docs/reference/specs/objects-swamp-tower.md, "Type 41: hooded fighter", "Type 42: post").
 */
final class DuelTest
{
    /** Tolerance of the positions. */
    private static final double EPSILON = 1.0E-6;
    /** Left of the duelist, pixels. */
    private static final int X = 320;
    /** Top of the duelist, meters. */
    private static final double TOP = 8.0;
    /** Area of the duelist, pixels. */
    private static final int AREA = 160;

    /**
     * A look of the hero set by the test.
     */
    private static final class Look implements HeroLook
    {
        /** {@code true} if he looks to the right. */
        private boolean right;
        /** His attack. */
        private int fight;

        /**
         * Create the look.
         */
        Look()
        {
            super();
        }

        @Override
        public boolean isFacingRight(long hero)
        {
            return right;
        }

        @Override
        public int getFightType(long hero)
        {
            return fight;
        }

        @Override
        public boolean isPushed(long hero)
        {
            return false;
        }
    }

    /**
     * Make a play with a duelist and its post.
     *
     * @return The play.
     */
    private static ActorFixture play()
    {
        final String[] animations =
        {
            "move 4 10 loop", "move-2 4 10 loop", "warn 1 1 once", "warn-2 1 1 once", "atck 2 7 once",
            "atck-2 2 7 once", "jump 1 1 once", "jump-2 1 1 once", "hdbg 1 1 once", "hdbg-2 1 1 once", "gehi 1 1 once",
            "gehi-2 1 1 once", "blck 1 1 once", "blck-2 1 1 once"
        };
        final ActorKind duelist = ActorFixture.kind(DuelRegistry.DUELIST,
                                                    48,
                                                    79,
                                                    66,
                                                    "{\"postEnemy\": 32}",
                                                    animations);
        final ActorKind post = ActorFixture.kind(DuelRegistry.BARRIER, 16, 80, 80, null, "star 1 1 once");
        return new ActorFixture(1,
                                new ActorSet(Map.of(Integer.valueOf(28), duelist, Integer.valueOf(32), post),
                                             Map.of()));
    }

    /**
     * Create the duelist, alive at once.
     *
     * @param play The play.
     * @return The object.
     */
    private static long duelist(ActorFixture play)
    {
        final ActorKind kind = play.getActors().getSet().getEnemy(28);
        final double x = Scale.toMeters(X);
        final Placed placed = new Placed(3,
                                         28,
                                         DuelRegistry.DUELIST,
                                         new PlacedArea(x, TOP - 4.0, 3.0, 4.0),
                                         0,
                                         0,
                                         0,
                                         new int[]
                                         {
                                             AREA, 50
                                         });
        final long id = play.getActors().create(kind, placed, x, TOP, 0, false);
        play.getSimulation().getWorld().flush();
        return id;
    }

    /**
     * Place the hero at a distance {@code d = heroX - 8 - x} of the duelist.
     *
     * @param play The play.
     * @param x The x of the duelist, pixels.
     * @param d The distance, pixels.
     */
    private static void hero(ActorFixture play, int x, int d)
    {
        play.hero(0, Scale.toMeters(x + d + 8.0 + 16.0), TOP - Scale.toMeters(66.0));
    }

    /**
     * Get the x of the duelist.
     *
     * @param play The play.
     * @param id The duelist.
     * @return The x, whole pixels.
     */
    private static int x(ActorFixture play, long id)
    {
        return (int) Math.floor(Scale.toPixels(play.getActors().getTransformable(id).getX()) + EPSILON);
    }

    /**
     * Test the length of a charge ("Other modes"): the distance and 20, reduced to the area, over 3; one step past the
     * limit.
     */
    @Test
    void testChargeSteps()
    {
        assertEquals(20, Duelist.getChargeSteps(100, 40, -1, 200, 160), "reduced to the left limit");
        assertEquals(26, Duelist.getChargeSteps(100, 40, 1, 200, 160));
        assertEquals(0, Duelist.getChargeSteps(30, 40, -1, 200, 160), "past the limit");
    }

    /**
     * Test the start ("Type 41", "Type 42"): its points from parameter 2, hurting by contact; in its first step the
     * post at ((x + 48) &amp; -16, y + 66), 80 pixels out of the ground, blocking, drawn only above the ground.
     */
    @Test
    void testPost()
    {
        final ActorFixture play = play();
        final long id = duelist(play);
        final Actor actor = play.getActors().get(id);
        assertEquals(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING, actor.getBits());
        play.step(1);
        final Duelist duelist = play.behaviour(id, Duelist.class);
        assertEquals(50, duelist.getPoints());
        final long post = duelist.getPost();
        assertEquals(post, actor.getChainNext());
        final Transformable place = play.getActors().getTransformable(post);
        assertEquals(Scale.toMeters(X + 48 & -16), place.getX(), EPSILON);
        assertEquals(TOP - Scale.toMeters(66.0), place.getY(), EPSILON);
        final Actor barrier = play.getActors().get(post);
        assertEquals(Actor.CHECKING | Actor.BLOCKING | Actor.CHAIN, barrier.getBits());
        assertEquals(place.getY(), barrier.getClip(), EPSILON);
        assertEquals(Scale.toMeters(80.0), barrier.getOffsetY(), EPSILON);
    }

    /**
     * Test the walk ("Walk (0)"): half a pixel per step towards the hero; a hero 0 to 32 pixels away gets a warning of
     * 10 steps, then a punch of 40 steps with sound 38, then 5 steps of walk without attack.
     */
    @Test
    void testPunch()
    {
        final ActorFixture play = play();
        final long id = duelist(play);
        final Duelist duelist = play.behaviour(id, Duelist.class);
        play.hero(0, Scale.toMeters(X - 200.0), TOP - Scale.toMeters(66.0));
        play.step(1);
        assertEquals(-1, duelist.getDir());
        assertEquals(Duelist.WALK, duelist.getMode());
        play.step(2);
        assertEquals(X - 2, x(play, id), "half a pixel per step");

        hero(play, x(play, id), 20);
        play.step(1);
        assertEquals(Duelist.WARNING, duelist.getMode());
        assertEquals(10, duelist.getTimer());
        play.step(10);
        assertEquals(Duelist.WARNING, duelist.getMode());
        play.takeEvents();
        play.step(1);
        assertEquals(Duelist.PUNCH, duelist.getMode());
        assertEquals(40, duelist.getTimer());
        final int x = x(play, id);
        play.step(40);
        assertEquals(Duelist.PUNCH, duelist.getMode());
        assertEquals(x, x(play, id), "still while it punches");
        play.step(1);
        assertEquals(Duelist.WALK, duelist.getMode());
        assertEquals(5, duelist.getTimer());
    }

    /**
     * Test the charge: a hero 81 to 100 pixels away gets a warning of 40 steps, then a hop of 512 and a charge of 3
     * pixels per step for its length over 3 steps.
     */
    @Test
    void testCharge()
    {
        final ActorFixture play = play();
        final long id = duelist(play);
        final Duelist duelist = play.behaviour(id, Duelist.class);
        hero(play, X, -90);
        play.step(1);
        assertEquals(Duelist.WARNING, duelist.getMode());
        assertEquals(40, duelist.getTimer());
        play.step(41);
        assertEquals(Duelist.CHARGE, duelist.getMode());
        final int x = x(play, id);
        play.step(1);
        assertEquals(x - 3, x(play, id), "3 pixels per step");
        assertTrue(duelist.getHeight() < 0, "a hop");
    }

    /**
     * Test the defence ("Defence"): a stroke from the front within 48 pixels makes it block for 25 steps, not
     * hit-able; a leg sweep makes it jump with a speed of 1024, a jump of 65 steps rising 66 pixels.
     */
    @Test
    void testDefence()
    {
        final ActorFixture play = play();
        final long id = duelist(play);
        final Duelist duelist = play.behaviour(id, Duelist.class);
        final Look look = new Look();
        HeroSight.get(play.getActors()).setLook(look);
        hero(play, X, 40);
        play.step(1);
        assertEquals(Duelist.WALK, duelist.getMode(), "33 to 80: nothing");
        look.fight = 4;
        look.right = true;
        play.step(1);
        assertEquals(Duelist.WALK, duelist.getMode(), "the hero looks away");
        look.right = false;
        hero(play, x(play, id), 40);
        play.step(1);
        assertEquals(Duelist.BLOCK, duelist.getMode());
        assertFalse(play.getActors().get(id).has(Actor.HITABLE));
        look.fight = 0;
        play.step(25);
        assertEquals(Duelist.BLOCK, duelist.getMode());
        play.step(1);
        assertEquals(Duelist.WALK, duelist.getMode(), "after 25 steps");
        assertTrue(play.getActors().get(id).has(Actor.HITABLE));

        look.fight = HeroLook.LEG_SWEEP;
        hero(play, x(play, id), 40);
        play.step(1);
        assertEquals(Duelist.JUMP, duelist.getMode());
        look.fight = 0;
        int highest = 0;
        int steps = 1;
        while (duelist.getHeight() != 0)
        {
            highest = Math.min(highest, duelist.getHeight() >> 8);
            play.step(1);
            steps++;
        }
        assertEquals(65, steps, "a jump of 65 steps");
        assertEquals(-66, highest, "rising 66 pixels");
        play.step(1);
        assertEquals(Duelist.WALK, duelist.getMode());
    }

    /**
     * Test the hits (point 1): a hit makes it hurt for 30 steps, not hurting, sound 37, flash 9, a hop of 512; the
     * points are kept by the play; 0 points survive, below 0 it explodes and its post goes down in 81 steps.
     */
    @Test
    void testHits()
    {
        final ActorFixture play = play();
        final long id = duelist(play);
        final Duelist duelist = play.behaviour(id, Duelist.class);
        final Actor actor = play.getActors().get(id);
        play.view(0, 10.0, 4.0);
        play.hero(0, Scale.toMeters(X + 400.0), TOP - Scale.toMeters(66.0));
        play.step(1);
        play.takeEvents();
        assertTrue(actor.strike(10, Actor.RIGHT));
        play.step(1);
        assertEquals(40, duelist.getPoints());
        assertEquals(40, Duelist.getKeptPoints(play.getActors()));
        assertEquals(Duelist.HURT, duelist.getMode());
        assertFalse(actor.has(Actor.DAMAGING));
        assertEquals(9, actor.getFlashSteps());
        assertEquals(1, play.countEvents(EventKind.SOUND, 37));
        actor.strike(10, Actor.RIGHT);
        play.step(1);
        assertEquals(40, duelist.getPoints(), "no hit while hurt");
        play.step(40);
        assertEquals(Duelist.WALK, duelist.getMode());
        assertTrue(actor.has(Actor.DAMAGING));

        actor.strike(40, Actor.RIGHT);
        play.step(1);
        assertEquals(0, duelist.getPoints());
        assertEquals(Duelist.HURT, duelist.getMode(), "0 survives");
        play.step(40);
        final long post = duelist.getPost();
        final Barrier barrier = play.behaviour(post, Barrier.class);
        actor.strike(1, Actor.RIGHT);
        play.step(1);
        assertEquals(0, play.count(DuelRegistry.DUELIST), "below 0 it explodes");
        assertTrue(barrier.isLowering());
        play.step(79);
        assertEquals(1, play.count(DuelRegistry.BARRIER));
        play.step(1);
        assertEquals(0, play.count(DuelRegistry.BARRIER), "the post is gone after 81 steps");

        final long next = duelist(play);
        assertEquals(50, play.behaviour(next, Duelist.class).getPoints(), "no points kept after a death");
    }
}
