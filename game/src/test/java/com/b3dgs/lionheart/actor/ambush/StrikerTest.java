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
package com.b3dgs.lionheart.actor.ambush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the striker, type 105 (docs/remake/desert.md, "Striker").
 */
final class StrikerTest
{
    /** Error of a position. */
    private static final double EPSILON = 1.0E-9;
    /** Left of the picture at the start, meters. */
    private static final double LEFT = 5.0;
    /** Top of the picture, meters. */
    private static final double TOP = 4.0;
    /** Middle at the start, pixels. */
    private static final int MIDDLE = 128;
    /** Feet, meters. */
    private static final double FEET = TOP - Scale.toMeters(62.0);
    /** The striker. */
    private static final ActorKind STRIKER = ActorFixture.kind(AmbushRegistry.STRIKER,
                                                               96,
                                                               64,
                                                               62,
                                                               "{\"stingEnemy\": 25, \"stingPicture\": 3}",
                                                               "move 8 6 loop",
                                                               "move-2 8 6 loop",
                                                               "atck 6 6 once",
                                                               "atck-2 6 6 once");
    /** Its sting. */
    private static final ActorKind STING = ActorFixture.kind(25, 28, 18, 0, null);
    /** The explosion of its death. */
    private static final ActorKind EXPLOSION = ActorFixture.kind(11, 16, 16, 0, null, "star 7 4 once");

    /** The play. */
    private final ActorFixture play = new ActorFixture(STRIKER, STING, EXPLOSION);

    /**
     * Create the striker at its place.
     * 
     * @param from The left end of its walk, pixels.
     * @param to The right end of its walk, pixels.
     * @return The object.
     */
    private long create(int from, int to)
    {
        final long id = play.create(STRIKER, LEFT, TOP, 100, from, to, 48, 15);
        play.getSimulation().getWorld().flush();
        return id;
    }

    /**
     * Get the middle of its picture.
     * 
     * @param id The object.
     * @return The middle, pixels.
     */
    private double getMiddle(long id)
    {
        return Scale.toPixels(play.getSimulation().getTransformables().get(id).getX()) + 48.0;
    }

    /**
     * Tell if its sting hurts.
     * 
     * @param id The object.
     * @return {@code true} if the sting has its bits.
     */
    private boolean isStinging(long id)
    {
        final long sting = play.behaviour(id, Striker.class).getSting();
        return play.getActors().exists(sting) && play.getActors().get(sting).has(Actor.DAMAGING | Actor.CHECKING);
    }

    /**
     * Walks to the left first, turns at both ends, never out of its walk.
     */
    @Test
    void testWalk()
    {
        final long id = create(96, 192);
        final Striker striker = play.behaviour(id, Striker.class);
        assertFalse(striker.isRight());
        play.step(2);
        assertTrue(getMiddle(id) < MIDDLE);
        double min = MIDDLE;
        double max = MIDDLE;
        boolean turned = false;
        for (int i = 0; i < 400; i++)
        {
            play.step(1);
            min = Math.min(min, getMiddle(id));
            max = Math.max(max, getMiddle(id));
            turned |= striker.isRight();
        }
        assertTrue(turned);
        assertEquals(96.0, min, 1.0);
        assertEquals(192.0, max, 1.0);
        assertTrue(play.getActors().get(id).has(Actor.DAMAGING | Actor.HITABLE));
    }

    /**
     * Strikes the hero in front, the sting hurting on the fourth picture only, without moving; then walks again.
     */
    @Test
    void testStrike()
    {
        final long id = create(96, 192);
        play.hero(0, Scale.toMeters(MIDDLE - 40.0), FEET);
        final Transformable place = play.getSimulation().getTransformables().get(id);
        play.step(1);
        final Actor actor = play.getActors().get(id);
        assertTrue(actor.getAnimation().is(Chunks.ATCK));
        int stinging = 0;
        int first = -1;
        for (int i = 0; i < 35; i++)
        {
            play.step(1);
            assertEquals(LEFT, place.getX(), EPSILON);
            if (isStinging(id))
            {
                stinging++;
                first = first < 0 ? i : first;
            }
        }
        assertEquals(6, stinging, "the six steps of the fourth picture");
        assertEquals(17, first);
        final long sting = play.behaviour(id, Striker.class).getSting();
        assertEquals(LEFT, play.getSimulation().getTransformables().get(sting).getX(), EPSILON);
        play.hero(0, -100.0, -100.0);
        play.step(2);
        assertTrue(actor.getAnimation().is(Chunks.MOVE));
        assertTrue(place.getX() < LEFT);
    }

    /**
     * Looking right, its sting is mirrored in its picture.
     */
    @Test
    void testStrikeRight()
    {
        final long id = create(MIDDLE, 192);
        play.step(1);
        assertTrue(play.behaviour(id, Striker.class).isRight());
        play.hero(0, Scale.toMeters(MIDDLE + 40.0), FEET);
        play.step(1);
        assertTrue(play.getActors().get(id).getAnimation().is(Chunks.ATCK));
        assertEquals(0, play.getActors().get(id).getAnimation().getPart());
        play.step(1);
        final Transformable place = play.getSimulation().getTransformables().get(id);
        final long sting = play.behaviour(id, Striker.class).getSting();
        assertEquals(place.getX() + Scale.toMeters(96.0 - 28.0),
                     play.getSimulation().getTransformables().get(sting).getX(),
                     EPSILON);
    }

    /**
     * Strikes neither the hero behind it, nor too far, nor too high.
     */
    @Test
    void testNoStrike()
    {
        final double[][] places =
        {
            {
                MIDDLE + 40.0, 0.0
            },
            {
                MIDDLE - 60.0, 0.0
            },
            {
                MIDDLE - 40.0, 40.0
            }
        };
        for (final double[] hero : places)
        {
            final ActorFixture other = new ActorFixture(STRIKER, STING, EXPLOSION);
            final long id = other.create(STRIKER, LEFT, TOP, 100, 96, 192, 48, 15);
            other.getSimulation().getWorld().flush();
            other.hero(0, Scale.toMeters(hero[0]), FEET + Scale.toMeters(hero[1]));
            for (int i = 0; i < 10; i++)
            {
                other.step(1);
                assertFalse(other.getActors().get(id).getAnimation().is(Chunks.ATCK), hero[0] + " " + hero[1]);
            }
        }
    }

    /**
     * A stroke takes its points without push; the last one kills it with its sting, then it explodes.
     */
    @Test
    void testStrokes()
    {
        final long id = create(96, 192);
        play.step(1);
        final Actor actor = play.getActors().get(id);
        final Transformable place = play.getSimulation().getTransformables().get(id);
        assertTrue(actor.strike(10, Actor.LEFT));
        final double x = place.getX();
        play.step(1);
        assertEquals(5, actor.getHitPoints());
        play.step(9);
        assertEquals(x, place.getX(), EPSILON);
        play.step(1);
        assertTrue(actor.strike(10, Actor.LEFT));
        play.step(1);
        assertTrue(actor.isDead());
        final long sting = play.behaviour(id, Striker.class).getSting();
        play.step(1);
        assertFalse(play.getActors().exists(sting));
        play.step(10);
        assertFalse(play.getActors().exists(id));
    }
}
