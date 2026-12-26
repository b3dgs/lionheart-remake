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
package com.b3dgs.lionheart.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.ecs.World;

/**
 * Test {@link Events}.
 */
final class EventsTest
{
    /** More events than the first capacity of the queue. */
    private static final int MANY = 200;

    /**
     * Test that each kind carries its fields, and that the listeners get the events in the order of posting.
     */
    @Test
    void testKinds()
    {
        final Events events = new Events();
        final List<String> received = new ArrayList<>();
        events.addListener(e -> received.add(e.getKind()
                                             + " "
                                             + e.getPlayer()
                                             + " "
                                             + e.getSource()
                                             + " "
                                             + e.getTarget()
                                             + " "
                                             + e.getValue()
                                             + " "
                                             + e.getX()
                                             + " "
                                             + e.getY()));

        events.sound(7, 1.5, 2.0);
        events.hit(3L, 4L, 2);
        events.pickup(1, 5L, 38);
        events.stageEnd(0, 1);
        events.eaten(1, 9L);
        events.soundNote(-2, 3.0, 4.0);
        assertEquals(6, events.getCount());
        assertEquals(EventKind.HIT, events.get(1).getKind());
        events.dispatch();

        assertEquals(List.of("SOUND -1 " + World.NO_OBJECT + " " + World.NO_OBJECT + " 7 1.5 2.0",
                             "HIT -1 3 4 2 0.0 0.0",
                             "PICKUP 1 5 " + World.NO_OBJECT + " 38 0.0 0.0",
                             "STAGE_END 0 " + World.NO_OBJECT + " " + World.NO_OBJECT + " 1 0.0 0.0",
                             "EATEN 1 9 " + World.NO_OBJECT + " 0 0.0 0.0",
                             "SOUND_NOTE -1 " + World.NO_OBJECT + " " + World.NO_OBJECT + " -2 3.0 4.0"),
                     received);
        assertEquals(0, events.getCount());
    }

    /**
     * Test that the effects that the original never asks are off until they are turned on.
     */
    @Test
    void testNewSounds()
    {
        final Events events = new Events();
        events.newSound(0, MANY, 0.0, 0.0);
        assertEquals(0, events.getCount());

        events.setNewSounds(true);
        events.newSound(0, MANY, 0.0, 0.0);
        assertEquals(1, events.getCount());
        assertEquals(EventKind.SOUND, events.get(0).getKind());
        assertEquals(0, events.get(0).getPlayer());
        assertEquals(MANY, events.get(0).getValue());
    }

    /**
     * Test that the queue grows beyond its first capacity and keeps the order.
     */
    @Test
    void testGrowth()
    {
        final Events events = new Events();
        final List<Integer> received = new ArrayList<>();
        events.addListener(e -> received.add(Integer.valueOf(e.getValue())));

        for (int i = 0; i < MANY; i++)
        {
            events.sound(i, 0.0, 0.0);
        }
        events.dispatch();

        assertEquals(MANY, received.size());
        for (int i = 0; i < MANY; i++)
        {
            assertEquals(i, received.get(i).intValue());
        }
    }

    /**
     * Test that an event posted by a listener is received in the same dispatch, after the others.
     */
    @Test
    void testPostDuringDispatch()
    {
        final Events events = new Events();
        final List<EventKind> received = new ArrayList<>();
        events.addListener(e ->
        {
            received.add(e.getKind());
            if (e.getKind() == EventKind.HIT)
            {
                events.sound(1, 0.0, 0.0);
            }
        });

        events.hit(1L, 2L, 1);
        events.pickup(0, 3L, 5);
        events.dispatch();

        assertEquals(List.of(EventKind.HIT, EventKind.PICKUP, EventKind.SOUND), received);
    }

    /**
     * Test that a rank out of the step is refused.
     */
    @Test
    void testRange()
    {
        final Events events = new Events();

        events.stageEnd(0, 0);
        events.dispatch();

        assertThrows(IndexOutOfBoundsException.class, () -> events.get(0));
        assertThrows(IndexOutOfBoundsException.class, () -> events.get(-1));
    }
}
