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
package com.b3dgs.lionheart.actor.platform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the platforms (objects-common.md, "Type 0: platform on a path", "Spring", "Type 2: freezable platform").
 */
final class PlatformTest
{
    /** Animations of a platform on a path. */
    private static final String[] PATH =
    {
        "move 1 1 once", "warn 3 1 once", "turn 2 1 once"
    };

    /**
     * Create a platform from its record.
     * 
     * @param play The play.
     * @param kind The kind.
     * @param flags The flags of the record.
     * @param params The parameters.
     * @return The object, alive.
     */
    private static long create(ActorFixture play, ActorKind kind, int flags, int... params)
    {
        final Placed placed = ActorFixture.placed(1, kind.getType(), 5.0, 8.0, flags, 0, params);
        final long id = play.getActors().create(kind, placed, 5.0, 8.0, 0, false);
        play.step(1);
        play.takeEvents();
        return id;
    }

    /**
     * Test a platform that stays: the warning with the sound 15 at its third step (first pause of 2), then every pause
     * of 150 steps and one more.
     */
    @Test
    void testWarnings()
    {
        final ActorKind kind = ActorFixture.kind(PlatformRegistry.PATH_PLATFORM, null, PATH);
        final ActorFixture play = new ActorFixture(kind);
        create(play, kind, 0, 0, 0, 0, 150);

        final List<Integer> warned = new ArrayList<>();
        for (int step = 1; step <= 320; step++)
        {
            play.step(1);
            if (play.countEvents(EventKind.SOUND, PathPlatform.SOUND_WARN) > 0)
            {
                warned.add(Integer.valueOf(step));
            }
        }
        assertEquals(List.of(Integer.valueOf(3), Integer.valueOf(154), Integer.valueOf(305)), warned);
    }

    /**
     * Test a leg: 16.16 pixels per step of the speed times 656, the leg ending when its pixels are reached, a silent
     * wait (negative) asking for no sound, the platform back to its record at the end of the path.
     */
    @Test
    void testLeg()
    {
        final ActorKind kind = ActorFixture.kind(PlatformRegistry.PATH_PLATFORM, null, PATH);
        final ActorFixture play = new ActorFixture(kind);
        final long id = create(play, kind, 0, 100, 16, 0, -5);
        play.step(2);
        final double start = play.getSimulation().getTransformables().get(id).getX();
        play.step(10);
        final double moved = play.getSimulation().getTransformables().get(id).getX() - start;
        assertEquals(Scale.toMeters(10 * 100 * 656 / 65536.0), moved, 1.0E-9);
        play.step(20);
        assertEquals(0, play.countEvents(EventKind.SOUND, PathPlatform.SOUND_WARN));
        assertTrue(play.getSimulation().getTransformables().get(id).getX() <= 5.0 + Scale.toMeters(17.0));
    }

    /**
     * Test the spring: pressed by a hero standing on it, it sinks by the table 0, 1, 2, 3, 4, 4, 5, 5, 6, 6, 6 pixels
     * then comes back up while still pressed (a spring without a turn, that stays walkable).
     */
    @Test
    void testSpring()
    {
        final ActorKind kind = ActorFixture.kind(PlatformRegistry.PATH_PLATFORM, null, "move 1 1 once");
        final ActorFixture play = new ActorFixture(kind);
        final long id = create(play, kind, PathPlatform.FLAG_SPRING, 0, 0, 0, 150);
        final Actor actor = play.getActors().get(id);
        play.hero(0, 5.5, 8.0);
        play.step(1);

        final List<Integer> sinks = new ArrayList<>();
        for (int step = 0; step < 14; step++)
        {
            play.hero(0, 5.5, play.getActors().getTop(id));
            play.step(1);
            sinks.add(Integer.valueOf((int) Math.round(-Scale.toPixels(actor.getOffsetY()))));
        }
        assertEquals(List.of(0, 1, 2, 3, 4, 4, 5, 5, 6, 6, 6, 6, 6, 5).stream().map(Integer::valueOf).toList(), sinks);
        assertTrue(actor.getContacts().isStoodOn());
    }

    /**
     * Test the shake of the turning platform before its turn (objects-common.md, "Spring", 4: the offset of the spring
     * is added to the offset of the frame, objects.md, "GetOffset"): its box follows the offsets of the frames of
     * {@code WARN} (1 pixel up, 1 down, 4 up, the first ones of object 10 of world 1, original/animations.tsv), then
     * comes back with {@code TURN}; pressed by a hero, the sink of the spring adds to them.
     */
    @Test
    void testWarnShift()
    {
        final ActorKind base = ActorFixture.kind(PlatformRegistry.PATH_PLATFORM, null, PATH);
        final JsonValue offsets = new JsonReader().read("""
            {"format": "lionheart.offsets", "version": 1, "animations": {"warn": {"offsetX": 0, "offsetY": 0,
             "offsets": [[0, -1], [0, 1], [0, -4]]}}}
            """, "test/0-offsets.json");
        final ActorKind kind = new ActorKind(base.getKey(),
                                             base.getFile(),
                                             base.getSheet().withOffsets(offsets),
                                             base.getFactory());
        final ActorFixture play = new ActorFixture(kind);
        final long id = create(play, kind, 0, 0, 0, 0, 150);
        final Actor actor = play.getActors().get(id);
        final double top = play.getActors().getTop(id);

        final List<Integer> lifts = new ArrayList<>();
        for (int step = 1; step <= 7; step++)
        {
            play.step(1);
            lifts.add(Integer.valueOf((int) Math.round(Scale.toPixels(play.getActors().getTop(id) - top))));
        }
        assertEquals(List.of(0, 0, 1, -1, 4, 0, 0).stream().map(Integer::valueOf).toList(), lifts);

        final ActorFixture pressed = new ActorFixture(kind);
        final long sprung = create(pressed, kind, PathPlatform.FLAG_SPRING, 0, 0, 0, 150);
        final Actor spring = pressed.getActors().get(sprung);
        final List<Integer> sinks = new ArrayList<>();
        for (int step = 1; step <= 5; step++)
        {
            pressed.hero(0, 5.5, pressed.getActors().getTop(sprung));
            pressed.step(1);
            sinks.add(Integer.valueOf((int) Math.round(-Scale.toPixels(spring.getOffsetY()))));
        }
        assertEquals(List.of(0, 0, 0, 3, -1).stream().map(Integer::valueOf).toList(), sinks);
        assertFalse(actor.getAnimation().is(Chunks.WARN));
    }

    /**
     * Test the freezable platform: a hit while it turns freezes it, walkable, for the steps of its parameter 1, after
     * the end of its turn; then it warns with the sound 15 and turns again.
     */
    @Test
    void testFreezable()
    {
        final ActorKind kind = ActorFixture.kind(PlatformRegistry.FREEZABLE_PLATFORM,
                                                 null,
                                                 "turn 4 1 loop",
                                                 "star 1 1 loop",
                                                 "warn 3 1 once");
        final ActorFixture play = new ActorFixture(kind);
        final long id = create(play, kind, 0, 100);
        final Actor actor = play.getActors().get(id);
        play.step(1);
        assertFalse(actor.has(Actor.WALKABLE));

        assertTrue(actor.strike(1, Actor.RIGHT));
        play.step(1);
        assertEquals(FreezablePlatform.FLASH - 1, actor.getFlashSteps());
        assertEquals(1, play.countEvents(EventKind.SOUND, 7));
        assertFalse(actor.has(Actor.HITABLE));
        play.step(1);
        assertFalse(actor.has(Actor.WALKABLE), "frozen at the end of its turn");
        play.step(1);
        assertTrue(actor.has(Actor.WALKABLE));
        assertEquals(99, play.behaviour(id, FreezablePlatform.class).getTimer());
        play.step(98);
        play.takeEvents();
        play.step(1);
        assertEquals(1, play.countEvents(EventKind.SOUND, FreezablePlatform.SOUND_WARN));
        play.step(2);
        assertTrue(actor.has(Actor.WALKABLE));
        play.step(1);
        assertFalse(actor.has(Actor.WALKABLE));
        assertTrue(actor.has(Actor.HITABLE));
    }

    /**
     * Test the vertical window of a platform on a path (objects-common.md, "Spring", 2): in each step it warns with the
     * hero 0 on it, it sets {@code yWindow} for his camera only, read in the next step (the original moves its camera
     * before its objects, game-loop.md, steps 15 and 18); without a hero on it, never.
     */
    @Test
    void testPathWindow()
    {
        final ActorKind kind = ActorFixture.kind(PlatformRegistry.PATH_PLATFORM, null, PATH);
        final ActorFixture play = new ActorFixture(kind);
        final long id = create(play, kind, 0, 0, 0, 0, 150);
        final Actor actor = play.getActors().get(id);

        final List<Integer> warns = new ArrayList<>();
        final List<Integer> windows = new ArrayList<>();
        for (int step = 1; step <= 8; step++)
        {
            play.hero(0, 5.5, play.getActors().getTop(id));
            play.step(1);
            if (actor.getAnimation().is(Chunks.WARN))
            {
                warns.add(Integer.valueOf(step));
            }
            if (play.getActors().isWindow(0))
            {
                windows.add(Integer.valueOf(step));
            }
            assertFalse(play.getActors().isWindow(1));
        }
        assertEquals(List.of(3, 4, 5).stream().map(Integer::valueOf).toList(), warns);
        assertEquals(List.of(4, 5, 6).stream().map(Integer::valueOf).toList(), windows);

        final ActorFixture alone = new ActorFixture(kind);
        create(alone, kind, 0, 0, 0, 0, 150);
        for (int step = 1; step <= 8; step++)
        {
            alone.step(1);
            assertFalse(alone.getActors().isWindow(0));
        }
    }

    /**
     * Test the vertical window of the freezable platform (objects-common.md, "Type 2", 1): set while it warns at the
     * end of its freeze with the hero on it, read in the next step; not while it is frozen without warning.
     */
    @Test
    void testFreezableWindow()
    {
        final ActorKind kind = ActorFixture.kind(PlatformRegistry.FREEZABLE_PLATFORM,
                                                 null,
                                                 "turn 4 1 loop",
                                                 "star 1 1 loop",
                                                 "warn 3 1 once");
        final ActorFixture play = new ActorFixture(kind);
        final long id = create(play, kind, 0, 10);
        final Actor actor = play.getActors().get(id);
        play.step(1);
        assertTrue(actor.strike(1, Actor.RIGHT));

        final List<Integer> warns = new ArrayList<>();
        final List<Integer> windows = new ArrayList<>();
        for (int step = 1; step <= 20; step++)
        {
            play.hero(0, 5.5, play.getActors().getTop(id));
            final boolean warned = actor.getAnimation().is(Chunks.WARN);
            play.step(1);
            if (warned)
            {
                warns.add(Integer.valueOf(step));
            }
            if (play.getActors().isWindow(0))
            {
                windows.add(Integer.valueOf(step));
            }
        }
        assertFalse(warns.isEmpty());
        assertEquals(warns.stream().map(step -> Integer.valueOf(step.intValue() + 1)).toList(), windows);
    }
}
