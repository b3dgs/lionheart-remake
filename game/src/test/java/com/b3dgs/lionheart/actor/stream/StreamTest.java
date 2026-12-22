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
package com.b3dgs.lionheart.actor.stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.ShotField;
import com.b3dgs.lionheart.actor.ShotParams;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the actors of the stream of 7_1 (docs/reference/specs/objects-castle-flight.md, "62 WaterSpeed", "63
 * StoneHead", "64 SuperFish").
 */
final class StreamTest
{
    /** Tolerance of the positions. */
    private static final double EPSILON = 1.0E-6;
    /** Height of the map of the water, pixels. */
    private static final int MAP_HEIGHT = 2560;
    /** Enemy index of the shots of the stone head. */
    private static final int HEAD_SHOT = 9;
    /** Enemy index of the shots of the leaper. */
    private static final int FISH_SHOT = 11;
    /** Type of a shot. */
    private static final int SHOT = 19;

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
     * Get the height in meters of a line of the map of the water.
     *
     * @param line The line, pixels from the top of the map.
     * @return The height, meters, y upwards.
     */
    private static double meters(int line)
    {
        return Scale.toMetersY(line, MAP_HEIGHT);
    }

    /**
     * Give a play the water of 7_1: rest line {@code mapH x 16 - 48}, wave shift 3, speed 50.
     *
     * @param play The play.
     * @return The line.
     */
    private static WaterLine water(ActorFixture play)
    {
        final WaterLine water = WaterLine.get(play.getActors());
        water.setWater(MAP_HEIGHT, MAP_HEIGHT - 48, 3, 50);
        return water;
    }

    /**
     * Find the only actor of a type.
     *
     * @param actors The actors.
     * @param type The type.
     * @return The object, {@link World#NO_OBJECT} for none.
     */
    private static long find(Actors actors, int type)
    {
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.getSimulation().getWorld().isAlive(id) && actors.get(id).getType() == type)
            {
                return id;
            }
        }
        return World.NO_OBJECT;
    }

    /**
     * Make the kind of the marker.
     *
     * @param values The values of its type file, {@code null} for none.
     * @return The kind.
     */
    private static ActorKind marker(String values)
    {
        return ActorFixture.kind(StreamRegistry.STREAM_MARKER, values, "star 1 1 once");
    }

    /**
     * Test the marker of world 5 and world 6: {@code forceX} = p x 656 / 65536 pixel per step, or 0, then passive;
     * no picture nor contact.
     */
    @Test
    void testMarkerForce()
    {
        final ActorKind ride = marker("{\"force\": 656}");
        final ActorFixture play = play(Integer.valueOf(0), ride);
        final long id = place(play, ride, 5.0, 8.0, 100);
        final Actor actor = play.getActors().get(id);
        assertEquals(0, actor.getBits());
        assertEquals(-1, actor.getAnimation().getFrame(), "no picture");
        assertEquals(100 * 656, ShotField.get(play.getActors()).getForceX());
        final StreamMarker behaviour = play.behaviour(id, StreamMarker.class);
        assertEquals(1, behaviour.getEffects());
        assertTrue(behaviour.isPassive());
        play.step(5);
        assertEquals(1, play.count(StreamRegistry.STREAM_MARKER), "stays");

        final ActorKind stop = marker("{\"force\": 0}");
        place(play, stop, 5.0, 8.0, 0);
        assertEquals(0, ShotField.get(play.getActors()).getForceX(), "6_e: the forced scrolling stops");
    }

    /**
     * Test the marker of the speed (p &gt;= 0): nothing while the rest line is under it; once y - 10 &lt;= the rest
     * line &lt;= y the speed of the rise becomes p and it is removed; passed by more than 10 pixels it does nothing.
     */
    @Test
    void testMarkerSpeed()
    {
        final ActorKind kind = marker(null);
        final ActorFixture play = play(Integer.valueOf(0), kind);
        final WaterLine water = water(play);
        final long id = place(play, kind, 5.0, meters(2400), 100);
        final StreamMarker marker = play.behaviour(id, StreamMarker.class);
        play.step(1);
        assertEquals(50, water.getClimb(), "the water is under the marker");
        assertEquals(1, play.count(StreamRegistry.STREAM_MARKER));
        water.setRest(2400);
        play.step(1);
        assertEquals(100, water.getClimb());
        assertEquals(1, marker.getEffects());
        assertEquals(0, play.count(StreamRegistry.STREAM_MARKER), "removed");

        final long low = place(play, kind, 5.0, meters(2380), 20);
        water.setRest(2369);
        play.step(1);
        assertEquals(100, water.getClimb(), "passed by 11 pixels");
        assertTrue(play.behaviour(low, StreamMarker.class).isPassive());
        water.setRest(2375);
        play.step(1);
        assertEquals(100, water.getClimb(), "nothing any more");
        assertEquals(1, play.count(StreamRegistry.STREAM_MARKER));
    }

    /**
     * Test the marker of the jump (p &lt; 0): once {@code heroY} is at or above its y, the rest line jumps up to y - p
     * if it is under it, and the marker is removed, also when the water is already higher.
     */
    @Test
    void testMarkerJump()
    {
        final ActorKind kind = marker(null);
        final ActorFixture play = play(Integer.valueOf(0), kind);
        final WaterLine water = water(play);
        place(play, kind, 5.0, meters(2400), -80);
        play.hero(0, 6.0, meters(2401));
        play.step(1);
        assertEquals(MAP_HEIGHT - 48, water.getRest(), "the hero is under the marker");
        play.hero(0, 6.0, meters(2400));
        play.step(1);
        assertEquals(2480, water.getRest(), "y + 80");
        assertEquals(0, play.count(StreamRegistry.STREAM_MARKER));

        place(play, kind, 5.0, meters(2400), -80);
        water.setRest(2300);
        play.step(1);
        assertEquals(2300, water.getRest(), "already over the target");
        assertEquals(0, play.count(StreamRegistry.STREAM_MARKER));
    }

    /**
     * Make the kind of the stone head.
     *
     * @return The kind.
     */
    private static ActorKind head()
    {
        return ActorFixture.kind(StreamRegistry.SPITTING_HEAD,
                                 16,
                                 32,
                                 60,
                                 "{\"shotEnemy\": 9, \"shotSound\": 61}",
                                 "move 1 1 once",
                                 "move-2 4 10 loop",
                                 "move-3 1 1 once",
                                 "move-4 4 10 loop");
    }

    /**
     * Test the stone head: it opens in its first step, shoots 21 steps later, then every p1 + 22 steps; the shot of
     * type 19 at (floor(-p2 / 16) + 3, 17) at p2 / 16 pixel per step, not breakable, with sound 61; p2 below 0 takes
     * the third part; it can be stood on and hit; the opening is played once.
     */
    @Test
    void testSpittingHead()
    {
        final ActorKind head = head();
        final ActorKind shot = ActorFixture.kind(SHOT, null, "move 1 1 loop");
        final ActorFixture play = play(Integer.valueOf(8), head, Integer.valueOf(HEAD_SHOT), shot);
        final int pause = 30;
        final long id = place(play, head, 5.0, 8.0, pause, -32);
        final SpittingHead behaviour = play.behaviour(id, SpittingHead.class);
        final Actor actor = play.getActors().get(id);
        assertEquals(Actor.CHECKING | Actor.HITABLE | Actor.WALKABLE, actor.getBits());
        assertEquals(2, actor.getAnimation().getPart(), "p2 < 0: the third part");
        play.step(1);
        assertTrue(behaviour.isOpen());
        assertEquals(3, actor.getAnimation().getPart());
        play.step(20);
        assertEquals(0, behaviour.getShots());
        play.takeEvents();
        play.step(1);
        assertEquals(1, behaviour.getShots(), "21 steps after the opening");
        assertEquals(1, play.countEvents(EventKind.SOUND, 61));
        play.getSimulation().getWorld().flush();
        final long spit = find(play.getActors(), SHOT);
        final Transformable place = play.getActors().getTransformable(spit);
        assertEquals(5.0 + Scale.toMeters(2 + 3), place.getX(), EPSILON);
        assertEquals(8.0 - Scale.toMeters(17), place.getY(), EPSILON);
        final Placed placed = play.getActors().get(spit).getRecord();
        assertEquals(0, placed.getFlags() & ShotParams.DESTRUCTIBLE, "not breakable");
        assertEquals(2 << 16, placed.getParam(1) << 16 | placed.getParam(2), "2 pixels to the left");
        play.step(19);
        assertEquals(2, actor.getAnimation().getPart(), "the opening played once, back to the closed part");
        play.step(pause + 22 - 19 - 1);
        assertEquals(1, behaviour.getShots());
        play.step(1);
        assertEquals(2, behaviour.getShots(), "period p1 + 22");

        actor.setHitPoints(100);
        assertTrue(actor.strike(10, Actor.RIGHT));
    }

    /**
     * Test the stone head under the water ({@code realWaterLine} - 16 &lt; y): it waits, its counter standing still,
     * and opens once the water is 16 pixels under its top.
     */
    @Test
    void testSpittingHeadUnderWater()
    {
        final ActorKind head = head();
        final ActorFixture play = play(Integer.valueOf(8), head);
        final long id = place(play, head, 5.0, 8.0, 30, 32);
        final SpittingHead behaviour = play.behaviour(id, SpittingHead.class);
        assertEquals(0, play.getActors().get(id).getAnimation().getPart());
        WaterLine.get(play.getActors()).set(8.0 - Scale.toMeters(15.0));
        play.step(50);
        assertTrue(behaviour.isUnder());
        assertFalse(behaviour.isOpen());
        WaterLine.get(play.getActors()).set(8.0 - Scale.toMeters(16.0));
        play.step(1);
        assertFalse(behaviour.isUnder());
        assertTrue(behaviour.isOpen(), "the counter stood still");
    }

    /**
     * Make the kind of the leaper.
     *
     * @return The kind.
     */
    private static ActorKind fish()
    {
        return ActorFixture.kind(StreamRegistry.LEAPER,
                                 32,
                                 64,
                                 60,
                                 "{\"shotEnemy\": 11, \"shotSound\": 63, \"leapSound\": 62}",
                                 "move 1 1 once",
                                 "move-2 3 15 once",
                                 "move-3 2 10 once",
                                 "move-4 1 1 once",
                                 "move-5 3 15 once",
                                 "move-6 2 10 once");
    }

    /**
     * Test the leaper: it faces the hero; it swims up, leaps once its top is 48 pixels over the wave, shoots 10 steps
     * later a breakable homing shot (8, 8) at 2 pixels per step, homing 4, limit 200, with sound 63; it leaps 3 times
     * and shoots 3 times, sound 62 at each leap and turn, then sinks; it never moves in x and its speed stays between
     * -4 and +3.
     */
    @Test
    void testLeaper()
    {
        final ActorKind fish = fish();
        final ActorKind shot = ActorFixture.kind(SHOT, null, "move 1 1 loop");
        final ActorFixture play = play(Integer.valueOf(10), fish, Integer.valueOf(FISH_SHOT), shot);
        WaterLine.get(play.getActors()).set(6.0);
        play.hero(0, 12.0, 2.0);
        play.getSimulation().getWorld().flush();
        final long id = place(play, fish, 5.0, 3.0, 8);
        final Leaper behaviour = play.behaviour(id, Leaper.class);
        final Actor actor = play.getActors().get(id);
        final Transformable place = play.getActors().getTransformable(id);
        assertEquals(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING, actor.getBits());
        assertTrue(behaviour.isRight());
        assertEquals(0, actor.getAnimation().getPart());
        play.takeEvents();
        int step = 0;
        int top = 0;
        while (behaviour.getLeaps() == 0)
        {
            top = ActorUnits.y(place.getY());
            play.step(1);
            step++;
        }
        final int leapStep = step;
        assertTrue(top + Leaper.LEAP_LINE < ActorUnits.y(6.0), "48 over the wave");
        assertTrue(top + Leaper.LEAP_LINE + 4 >= ActorUnits.y(6.0), "not before");
        assertEquals(1, actor.getAnimation().getPart());
        while (behaviour.getShots() == 0)
        {
            play.step(1);
            step++;
        }
        assertEquals(10, step - leapStep, "10 steps after the leap");
        play.getSimulation().getWorld().flush();
        final Placed placed = play.getActors().get(find(play.getActors(), SHOT)).getRecord();
        assertEquals(ShotParams.DESTRUCTIBLE, placed.getFlags() & ShotParams.DESTRUCTIBLE);
        assertEquals(-2, placed.getParam(1), "2 pixels to the right");
        assertEquals(Leaper.HOMING, placed.getParam(5));
        assertEquals(Leaper.LIMIT, placed.getParam(6));
        int lowest = 0;
        int highest = 0;
        double bottom = place.getY();
        final World world = play.getSimulation().getWorld();
        for (int i = 0; i < 2000 && world.isAlive(id); i++)
        {
            assertEquals(5.0, place.getX(), EPSILON, "never moves in x");
            bottom = Math.min(bottom, place.getY());
            play.step(1);
            lowest = Math.min(lowest, behaviour.getSpeedY());
            highest = Math.max(highest, behaviour.getSpeedY());
        }
        assertFalse(world.isAlive(id), "removed once out of its window");
        assertEquals(3, behaviour.getLeaps());
        assertEquals(3, behaviour.getShots());
        assertEquals(0, behaviour.getJumps());
        final List<String> events = play.takeEvents();
        assertEquals(3 + 2, events.stream().filter(event -> event.startsWith(EventKind.SOUND + " 62 ")).count(),
                     "3 leaps and 2 turns");
        assertEquals(3, events.stream().filter(event -> event.startsWith(EventKind.SOUND + " 63 ")).count());
        assertEquals(Leaper.UP_LIMIT, lowest);
        assertEquals(Leaper.DOWN_LIMIT, highest);
        assertTrue(bottom < -1.0, "it sinks after the third leap");
    }

    /**
     * Test the way of the leaper: left when the hero is not right of it, the fourth part.
     */
    @Test
    void testLeaperLeft()
    {
        final ActorKind fish = fish();
        final ActorFixture play = play(Integer.valueOf(10), fish);
        play.hero(0, 2.0, 2.0);
        play.getSimulation().getWorld().flush();
        final long id = place(play, fish, 5.0, 3.0, 8);
        assertFalse(play.behaviour(id, Leaper.class).isRight());
        assertEquals(3, play.getActors().get(id).getAnimation().getPart());
    }

    /**
     * Test the leaper hit while it swims up (objects.md, "GegnerHitCheck", A.3 and B.1: motion 0): it stands still for
     * the 10 steps of its flash, then swims on from the speed it had (owner's playtest of 2026-12-20: it went on up).
     */
    @Test
    void testLeaperStillWhenHit()
    {
        final ActorKind fish = fish();
        final ActorFixture play = play(Integer.valueOf(10), fish);
        WaterLine.get(play.getActors()).set(6.0);
        play.hero(0, 12.0, 2.0);
        play.getSimulation().getWorld().flush();
        final long id = place(play, fish, 5.0, 3.0, 8);
        final Leaper behaviour = play.behaviour(id, Leaper.class);
        final Actor actor = play.getActors().get(id);
        final Transformable place = play.getActors().getTransformable(id);
        play.step(10);
        final int speed = behaviour.getSpeedY();
        assertTrue(speed < 0, "it swims up");
        assertTrue(actor.strike(1, Actor.RIGHT));
        play.step(1);
        assertEquals(HitCheck.FLASH_HIT, actor.getFlashSteps());
        final double y = place.getY();
        play.step(HitCheck.FLASH_HIT);
        assertEquals(y, place.getY(), EPSILON, "still while it flashes");
        assertEquals(0, actor.getFlashSteps());
        assertEquals(speed, behaviour.getSpeedY(), "its routine stopped");
        play.step(1);
        assertTrue(place.getY() > y, "then up again");
    }
}
