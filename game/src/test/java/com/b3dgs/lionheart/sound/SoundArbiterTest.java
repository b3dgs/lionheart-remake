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
package com.b3dgs.lionheart.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * Test {@link SoundArbiter} on the rules of audio.md, "Request: PlayFX".
 */
final class SoundArbiterTest
{
    /**
     * Create an effect.
     * 
     * @param effect The number.
     * @param priority The priority.
     * @param lock The lock.
     * @return The effect.
     */
    private static SoundEffect effect(int effect, int priority, int lock)
    {
        return new SoundEffect(effect, lock, priority, new ResourceKey("sounds/x/sample-" + effect + ".wav"));
    }

    /**
     * Test that the last accepted of a step is the one played, a lower priority being refused while the lock lasts.
     */
    @Test
    void testLowerPriorityRefusedDuringLock()
    {
        final SoundArbiter arbiter = new SoundArbiter();
        final SoundEffect strong = effect(1, 5, 20);
        final SoundEffect weak = effect(2, 0, 20);

        assertTrue(arbiter.offer(strong));
        assertFalse(arbiter.offer(weak));
        assertEquals(strong, arbiter.step());
        assertNull(arbiter.step());
    }

    /**
     * Test that the last accepted replaces the first, a priority not lower being accepted.
     */
    @Test
    void testLastAcceptedKept()
    {
        final SoundArbiter arbiter = new SoundArbiter();
        final SoundEffect first = effect(1, 3, 20);
        final SoundEffect same = effect(2, 3, 20);
        final SoundEffect higher = effect(3, 4, 20);

        assertTrue(arbiter.offer(first));
        assertTrue(arbiter.offer(same));
        assertTrue(arbiter.offer(higher));
        assertEquals(higher, arbiter.step());
    }

    /**
     * Test that a lower priority is accepted once the lock is over, and the priority stays at the last value.
     */
    @Test
    void testLowerPriorityAcceptedAfterLock()
    {
        final SoundArbiter arbiter = new SoundArbiter();
        final SoundEffect strong = effect(1, 5, 3);
        final SoundEffect weak = effect(2, 0, 3);

        assertTrue(arbiter.offer(strong));
        arbiter.step();
        arbiter.step();
        assertFalse(arbiter.offer(weak));
        arbiter.step();
        assertTrue(arbiter.offer(weak));
        assertEquals(weak, arbiter.step());
        assertTrue(arbiter.offer(weak));
    }

    /**
     * Test that a reset forgets the lock.
     */
    @Test
    void testReset()
    {
        final SoundArbiter arbiter = new SoundArbiter();
        assertTrue(arbiter.offer(effect(1, 5, 20)));
        arbiter.reset();

        assertNull(arbiter.step());
        assertTrue(arbiter.offer(effect(2, 0, 20)));
    }
}
