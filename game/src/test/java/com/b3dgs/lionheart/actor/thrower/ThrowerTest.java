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
package com.b3dgs.lionheart.actor.thrower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.ShotField;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the throwers of the airship (docs/reference/specs/objects-castle-flight.md, "66 Katapult" to "70 FBExplo").
 */
final class ThrowerTest
{
    /** Hit points of a barrel thrower (objects-castle-flight.md, "68 FasslSepp"). */
    private static final int HIT_POINTS = 30;
    /** Tolerance of the positions. */
    private static final double EPSILON = 1.0E-6;
    /** Enemy index of the stones. */
    private static final int STONE_ENEMY = 5;
    /** Enemy index of the barrels. */
    private static final int BARREL_ENEMY = 18;
    /** Enemy index of the blasts. */
    private static final int BLAST_ENEMY = 19;

    /**
     * Make a play with kinds by enemy index.
     *
     * @param kinds The enemy index then the kind, in turn.
     * @return The play.
     */
    private static ActorFixture play(Object... kinds)
    {
        final Map<Integer, ActorKind> enemies = new HashMap<>();
        for (int i = 0; i < kinds.length; i += 2)
        {
            enemies.put((Integer) kinds[i], (ActorKind) kinds[i + 1]);
        }
        return new ActorFixture(1, new ActorSet(enemies, Map.of()));
    }

    /**
     * Create a placed actor, alive at once.
     *
     * @param play The play.
     * @param kind The kind.
     * @param x The left, meters.
     * @param top The top, meters.
     * @param params The parameters.
     * @return The object.
     */
    private static long place(ActorFixture play, ActorKind kind, double x, double top, int... params)
    {
        final Placed placed = new Placed(3,
                                         kind.getType(),
                                         kind.getType(),
                                         new PlacedArea(x, top - 1.0, 1.0, 1.0),
                                         0,
                                         0,
                                         0,
                                         params);
        final long id = play.getActors().create(kind, placed, x, top, 0, false);
        play.getSimulation().getWorld().flush();
        return id;
    }

    /**
     * Get the only actor alive of a type.
     *
     * @param play The play.
     * @param type The type.
     * @return The object.
     */
    private static long find(ActorFixture play, int type)
    {
        for (int i = 0; i < play.getActors().getCount(); i++)
        {
            final long id = play.getActors().getOrdered(i);
            if (play.getSimulation().getWorld().isAlive(id)
                && play.getActors().get(id).getType() == type
                && !play.getActors().get(id).isErased())
            {
                return id;
            }
        }
        throw new AssertionError("no actor of type " + type);
    }

    /**
     * Make the kind of a barrel.
     *
     * @return The kind.
     */
    private static ActorKind barrel()
    {
        return ActorFixture.kind(ThrowerRegistry.BARREL,
                                 16,
                                 16,
                                 0,
                                 "{\"blastEnemy\": 19, \"blastSound\": 12, \"bounceSound\": 2}",
                                 "move 1 1 loop");
    }

    /**
     * Make the kind of a blast: 32 pictures of one step.
     *
     * @param values The values of the type file.
     * @return The kind.
     */
    private static ActorKind blast(String values)
    {
        return ActorFixture.kind(ThrowerRegistry.BLAST, 32, 32, 0, values, "move 32 1 once");
    }

    /**
     * Test the catapult and its stone ("66 Katapult", "67 KataStone"): the stone at (x, y + 22), or (x + 64, y + 22)
     * when p1 is below 0; still until the first stroke frees it with (p1 / 16, -p2 / 16), sound 53; it falls by 0.125
     * per step and explodes on the ground.
     */
    @Test
    void testCatapult()
    {
        final ActorKind catapult = ActorFixture.kind(ThrowerRegistry.CATAPULT,
                                                     80,
                                                     32,
                                                     0,
                                                     "{\"stoneEnemy\": 5, \"stoneSound\": 53}",
                                                     "move 1 1 loop",
                                                     "move-2 1 1 loop",
                                                     "move-3 1 1 loop",
                                                     "move-4 1 1 loop");
        final ActorKind stone = ActorFixture.kind(ThrowerRegistry.CATAPULT_STONE, null, "move 1 1 loop");
        final ActorFixture play = play(Integer.valueOf(ThrowerRegistry.CATAPULT),
                                       catapult,
                                       Integer.valueOf(STONE_ENEMY),
                                       stone);
        play.getActors().getGround().setRide(2.0);
        final long id = place(play, catapult, 5.0, 8.0, 32, 48);
        final Actor actor = play.getActors().get(id);
        assertEquals(Actor.CHECKING | Actor.HITABLE, actor.getBits(), "contact does not hurt");
        play.step(1);
        final long rock = play.behaviour(id, Catapult.class).getStone();
        final Transformable place = play.getActors().getTransformable(rock);
        assertEquals(Actor.WALKABLE, play.getActors().get(rock).getBits(), "stood on, never hit");
        assertEquals(5.0, place.getX(), EPSILON);
        assertEquals(8.0 - Scale.toMeters(22.0), place.getY(), EPSILON);
        play.step(10);
        assertEquals(8.0 - Scale.toMeters(22.0), place.getY(), EPSILON, "still until freed");
        assertFalse(play.behaviour(rock, CatapultStone.class).isFree());

        play.takeEvents();
        actor.strike(1, Actor.RIGHT);
        final double x = place.getX();
        final double y = place.getY();
        play.step(1);
        assertEquals(x, place.getX(), EPSILON, "freed, still at its place while the arm rises");
        assertEquals(y, place.getY(), EPSILON);
        play.step(1);
        assertEquals(2.0, Scale.toPixels(place.getX() - x), EPSILON, "moved a step later");
        assertEquals(3.0 - 0.125, Scale.toPixels(place.getY() - y), EPSILON, "upwards, less the gravity");
        assertTrue(play.behaviour(id, Catapult.class).isThrown());
        assertEquals(1, play.countEvents(EventKind.SOUND, 53));
        assertEquals(1, actor.getAnimation().getPart(), "next animation");
        assertTrue(play.behaviour(rock, CatapultStone.class).isFree());
        play.step(200);
        assertEquals(0, play.count(ThrowerRegistry.CATAPULT_STONE), "explodes on the ground");

        final long left = place(play, catapult, 5.0, 8.0, -32, 48);
        play.step(1);
        assertEquals(2, play.getActors().get(left).getAnimation().getPart(), "p1 < 0: the left animation");
        final long other = play.behaviour(left, Catapult.class).getStone();
        assertEquals(5.0 + 4.0, play.getActors().getTransformable(other).getX(), EPSILON, "x + 64");
    }

    /**
     * Test the barrel thrower ("68 FasslSepp"): the first throw in its first step, the barrel at (x + 13, y + 21) 44
     * steps later, then a throw every p1 + 44 steps.
     */
    @Test
    void testBarrelThrower()
    {
        final ActorKind thrower = ActorFixture.kind(ThrowerRegistry.BARREL_THROWER,
                                                    32,
                                                    48,
                                                    0,
                                                    "{\"barrelEnemy\": 18}",
                                                    "move 1 1 loop",
                                                    "move-2 44 1 once");
        final ActorFixture play = play(Integer.valueOf(ThrowerRegistry.BARREL_THROWER),
                                       thrower,
                                       Integer.valueOf(BARREL_ENEMY),
                                       barrel());
        final long id = place(play, thrower, 5.0, 12.0, 20);
        final BarrelThrower behaviour = play.behaviour(id, BarrelThrower.class);
        assertEquals(Actor.CHECKING | Actor.HITABLE, play.getActors().get(id).getBits(), "contact does not hurt");
        play.step(1);
        assertTrue(behaviour.isThrowing(), "the first throw in the first step");
        play.step(43);
        assertEquals(0, behaviour.getBarrels());
        play.step(1);
        assertEquals(1, behaviour.getBarrels(), "44 steps after the throw began");
        assertFalse(behaviour.isThrowing());
        final Transformable place = play.getActors().getTransformable(find(play, ThrowerRegistry.BARREL));
        assertEquals(5.0 + Scale.toMeters(13.0), place.getX(), EPSILON);
        assertEquals(12.0 - Scale.toMeters(21.0), place.getY(), EPSILON);
        play.step(19);
        assertFalse(behaviour.isThrowing());
        play.step(1);
        assertTrue(behaviour.isThrowing(), "the next throw p1 + 44 steps after the first");
        play.step(43);
        assertEquals(1, behaviour.getBarrels());
        play.step(1);
        assertEquals(2, behaviour.getBarrels());
    }

    /**
     * Test the death of the barrel thrower (hit rule A, objects-castle-flight.md, and "GegnerHitCheck" C with -2,
     * objects.md): killed in a window of the airship, with no ground of the map under it, it falls and explodes on
     * {@code realFakeGround}, the ground of the objects on the ride (the search of the enemies, objects.md,
     * "EnemyGroundCheck"), as it did not before (owner's playtest of 2026-12-21: it fell for ever). The search of 3
     * cells from 16 pixels over its middle finds it once the bottom of its last cell is under the line
     * ("EnemyGroundCheck", point 4): its bottom, 24 pixels under its middle, is then 8 pixels under the line at least.
     */
    @Test
    void testBarrelThrowerFallsAndExplodes()
    {
        final ActorKind thrower = ActorFixture.kind(ThrowerRegistry.BARREL_THROWER,
                                                    32,
                                                    48,
                                                    0,
                                                    "{\"barrelEnemy\": 18}",
                                                    "move 1 1 loop",
                                                    "move-2 44 1 once");
        final ActorFixture play = play(Integer.valueOf(ThrowerRegistry.BARREL_THROWER),
                                       thrower,
                                       Integer.valueOf(BARREL_ENEMY),
                                       barrel());
        play.getActors().getGround().setRide(2.0);
        final long id = place(play, thrower, 5.0, 12.0, 1000);
        final Actor actor = play.getActors().get(id);
        actor.setHitPoints(HIT_POINTS);
        assertTrue(actor.strike(HIT_POINTS, Actor.RIGHT));
        play.step(1);
        assertTrue(actor.isDead());
        final Transformable place = play.getActors().getTransformable(id);
        final double top = place.getY();
        play.step(20);
        assertTrue(place.getY() < top, "it falls");
        int steps = 0;
        double bottom = place.getY() - Scale.toMeters(48.0);
        while (play.count(ThrowerRegistry.BARREL_THROWER) > 0 && steps < 1000)
        {
            bottom = place.getY() - Scale.toMeters(48.0);
            play.step(1);
            steps++;
        }
        assertEquals(0, play.count(ThrowerRegistry.BARREL_THROWER), "explodes");
        assertTrue(bottom <= 2.0 - Scale.toMeters(8.0) + EPSILON, "the search passed the ground of the ride");
        assertTrue(bottom > 2.0 - Scale.toMeters(16.0), "explodes in the step it does, not later");
    }

    /**
     * Test the barrel ("69 FasslBomb"): it bounces at {@code realFakeGround - 8}, its speed y reversed and 0.5 lost to
     * the left, sound 2; the second bounce lights it, it blinks and makes a blast of type 70 19 steps later, sound 12;
     * after a stroke the blast comes 2 steps later.
     */
    @Test
    void testBarrel()
    {
        final ActorKind barrel = barrel();
        final ActorFixture play = play(Integer.valueOf(ThrowerRegistry.BARREL),
                                       barrel,
                                       Integer.valueOf(BLAST_ENEMY),
                                       blast(null));
        play.getActors().getGround().setRide(2.0);
        final long id = place(play, barrel, 5.0, 4.0);
        final Barrel behaviour = play.behaviour(id, Barrel.class);
        final Transformable place = play.getActors().getTransformable(id);
        assertEquals(Actor.CHECKING | Actor.HITABLE, play.getActors().get(id).getBits(), "contact does nothing");
        play.takeEvents();
        int bounces = 0;
        int steps = 0;
        while (bounces < 2 && steps < 200)
        {
            play.step(1);
            steps++;
            final int bounced = play.countEvents(EventKind.SOUND, 2);
            assertTrue(Scale.toPixels(place.getY()) >= 40.0 - 4.0 - EPSILON, "never under the deck");
            if (bounced > 0)
            {
                bounces++;
                assertTrue(behaviour.getSpeedY() < 0, "the speed y reversed");
            }
        }
        assertEquals(2, bounces);
        assertEquals(-1, behaviour.getLife(), "the second bounce lights it");
        assertTrue(place.getX() < 5.0, "0.5 lost to the left at each bounce");
        play.step(18);
        assertEquals(1, play.count(ThrowerRegistry.BARREL));
        assertEquals(18, play.getActors().get(id).getFlashSteps(), "it blinks");
        play.step(1);
        assertEquals(0, play.count(ThrowerRegistry.BARREL), "19 steps after the second bounce");
        assertEquals(1, play.count(ThrowerRegistry.BLAST));
        assertEquals(1, play.countEvents(EventKind.SOUND, 12));

        final long struck = place(play, barrel, 5.0, 8.0);
        play.getActors().get(struck).strike(1, Actor.RIGHT);
        play.step(2);
        assertEquals(1, play.count(ThrowerRegistry.BARREL));
        play.step(1);
        assertEquals(0, play.count(ThrowerRegistry.BARREL), "2 steps after the stroke");
    }

    /**
     * Test the blast ("70 FBExplo"): it hurts for 20 steps, then loses its properties; removed at the end of its
     * animation, 32 steps; it drifts by {@code forceX - 2} pixels, or the value {@code drift} of its type file.
     */
    @Test
    void testBlast()
    {
        final ActorKind blast = blast(null);
        final ActorFixture play = play(Integer.valueOf(ThrowerRegistry.BLAST), blast);
        ShotField.get(play.getActors()).setForceX(3 << 16);
        final long id = place(play, blast, 5.0, 8.0);
        final Actor actor = play.getActors().get(id);
        final Transformable place = play.getActors().getTransformable(id);
        assertEquals(Actor.CHECKING | Actor.DAMAGING, actor.getBits());
        play.step(1);
        assertEquals(5.0 + Scale.toMeters(1.0), place.getX(), EPSILON, "1 pixel in the map on the ride");
        play.step(19);
        assertEquals(Actor.CHECKING | Actor.DAMAGING, actor.getBits(), "hurts 20 steps");
        play.step(1);
        assertEquals(0, actor.getBits());
        play.step(10);
        assertEquals(1, play.count(ThrowerRegistry.BLAST));
        play.step(1);
        assertEquals(0, play.count(ThrowerRegistry.BLAST), "removed at the end of its animation, after 32 steps");

        final ActorKind deep = blast("{\"drift\": 4}");
        final ActorFixture world6 = play(Integer.valueOf(ThrowerRegistry.BLAST), deep);
        ShotField.get(world6.getActors()).setForceX(3 << 16);
        final long other = place(world6, deep, 5.0, 8.0);
        world6.step(1);
        assertEquals(5.0 - Scale.toMeters(1.0),
                     world6.getActors().getTransformable(other).getX(),
                     EPSILON,
                     "forceX - 4 in world 6");
    }
}
