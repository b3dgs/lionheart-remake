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
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the lurker, type 106 (docs/remake/desert.md, "Lurker").
 */
final class LurkerTest
{
    /** Left of the picture, meters. */
    private static final double LEFT = 5.0;
    /** Top of the picture, meters. */
    private static final double TOP = 6.0;
    /** Middle, meters. */
    private static final double MIDDLE = LEFT + Scale.toMeters(40.0);
    /** Feet, meters. */
    private static final double FEET = TOP - Scale.toMeters(76.0);
    /** Steps out and hidden. */
    private static final int STEPS = 150;
    /** Steps of the rise. */
    private static final int RISE = 48;
    /** Bits out of the ground. */
    private static final int OUT = Actor.HITABLE | Actor.CHECKING | Actor.DAMAGING;
    /** The lurker. */
    private static final ActorKind LURKER = ActorFixture.kind(AmbushRegistry.LURKER,
                                                              80,
                                                              80,
                                                              76,
                                                              null,
                                                              "rise 6 8 once",
                                                              "rise-2 6 8 once",
                                                              "move 8 8 loop",
                                                              "move-2 8 8 loop",
                                                              "sink 6 8 once",
                                                              "sink-2 6 8 once");
    /** The explosion of its death. */
    private static final ActorKind EXPLOSION = ActorFixture.kind(11, 16, 16, 0, null, "star 7 4 once");

    /** The play. */
    private final ActorFixture play = new ActorFixture(LURKER, EXPLOSION);

    /**
     * Create the lurker.
     * 
     * @return The object.
     */
    private long create()
    {
        final long id = play.create(LURKER, LEFT, TOP, 128, STEPS, 30);
        play.getSimulation().getWorld().flush();
        return id;
    }

    /**
     * Hidden while the hero is far: no picture, nothing meets it.
     */
    @Test
    void testHidden()
    {
        final long id = create();
        play.hero(0, MIDDLE + Scale.toMeters(130.0), FEET);
        play.step(100);
        final Actor actor = play.getActors().get(id);
        assertEquals(Lurker.HIDDEN, play.behaviour(id, Lurker.class).getPhase());
        assertTrue(actor.getAnimation().getFrame() < 0);
        assertFalse(actor.has(OUT));
    }

    /**
     * Rises looking at the near hero, sways out of the ground, goes back, stays hidden, then rises again.
     */
    @Test
    void testCycle()
    {
        final long id = create();
        final Lurker lurker = play.behaviour(id, Lurker.class);
        final Actor actor = play.getActors().get(id);
        play.hero(0, MIDDLE - Scale.toMeters(100.0), FEET + Scale.toMeters(16.0));
        play.step(1);
        assertEquals(Lurker.RISING, lurker.getPhase());
        assertFalse(lurker.isRight());
        assertEquals(1, actor.getAnimation().getPart());
        assertFalse(actor.has(OUT));
        play.step(RISE);
        assertEquals(Lurker.SWAYING, lurker.getPhase());
        assertTrue(actor.has(OUT));
        play.step(STEPS - 1);
        assertEquals(Lurker.SWAYING, lurker.getPhase());
        play.step(1);
        assertEquals(Lurker.SINKING, lurker.getPhase());
        assertFalse(actor.has(OUT));
        play.step(RISE);
        assertEquals(Lurker.RESTING, lurker.getPhase());
        assertTrue(actor.getAnimation().getFrame() < 0);
        play.step(STEPS);
        assertEquals(Lurker.HIDDEN, lurker.getPhase());
        play.hero(0, MIDDLE + Scale.toMeters(100.0), FEET);
        play.step(1);
        assertEquals(Lurker.RISING, lurker.getPhase());
        assertTrue(lurker.isRight());
        final Transformable place = play.getSimulation().getTransformables().get(id);
        assertEquals(LEFT, place.getX(), 1.0E-9);
        assertEquals(TOP, place.getY(), 1.0E-9);
    }

    /**
     * Stays hidden while the hero passes high over it.
     */
    @Test
    void testHigh()
    {
        final long id = create();
        play.hero(0, MIDDLE, FEET + Scale.toMeters(64.0));
        play.step(10);
        assertEquals(Lurker.HIDDEN, play.behaviour(id, Lurker.class).getPhase());
    }

    /**
     * Out of the ground, a stroke takes its points; the last one kills it, then it explodes.
     */
    @Test
    void testStrokes()
    {
        final long id = create();
        play.hero(0, MIDDLE - Scale.toMeters(100.0), FEET);
        play.step(1 + RISE);
        final Actor actor = play.getActors().get(id);
        assertTrue(actor.strike(10, Actor.RIGHT));
        play.step(1);
        assertEquals(20, actor.getHitPoints());
        play.step(10);
        assertTrue(actor.strike(20, Actor.RIGHT));
        play.step(1);
        assertTrue(actor.isDead());
        play.step(5);
        assertFalse(play.getActors().exists(id));
    }
}
