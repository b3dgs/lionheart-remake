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
package com.b3dgs.lionheart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.render.CommandBuffer;

/**
 * Test {@link FirstScene}.
 */
final class FirstSceneTest
{
    /** Width of the test frame. */
    private static final int WIDTH = 320;
    /** Height of the test frame. */
    private static final int HEIGHT = 240;
    /** Duration of a step, in seconds. */
    private static final double STEP = 0.5;

    /**
     * Test that each update advances the steps and the simulated time.
     */
    @Test
    void testUpdate()
    {
        final FirstScene scene = new FirstScene(WIDTH, HEIGHT);
        assertEquals(0L, scene.getSteps());

        scene.update(STEP);
        scene.update(STEP);

        assertEquals(2L, scene.getSteps());
        assertEquals(2 * STEP, scene.getTime());
    }

    /**
     * Test that the initial scene draws an empty frame, the same frame each time.
     */
    @Test
    void testRender()
    {
        final FirstScene scene = new FirstScene(WIDTH, HEIGHT);
        final CommandBuffer frame = scene.render();

        assertEquals(0, frame.size());
        assertSame(frame, scene.render());
    }
}
