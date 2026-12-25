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
package com.b3dgs.lionheart.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.menu.MenuFade.State;

/**
 * Test {@link MenuFade} with the numbers of menu.md, "Display and palettes": 15 fields up from black, 15 down, each
 * component of 4 bits moving by 1 toward its target at each field.
 */
final class MenuFadeTest
{
    /** The fade under test. */
    private final MenuFade fade = new MenuFade();

    /**
     * Test the fade up: black, then the step k shows min(target, k) in each component, the 15th step is the target.
     */
    @Test
    void testFadeUp()
    {
        assertEquals(State.BLACK, fade.getState());
        assertEquals(0, fade.getColor(0xFFFFFF));

        fade.fadeUp();
        assertTrue(fade.isRunning());
        assertEquals(0, fade.getColor(0xFFFFFF));
        for (int step = 1; step < MenuFade.STEPS; step++)
        {
            fade.step();
            assertEquals(State.UP, fade.getState(), "step " + step);
            assertEquals(step * 0x111111, fade.getColor(0xFFFFFF), "white, step " + step);
            assertEquals(Math.min(8, step) * 0x111111, fade.getColor(0x888888), "grey, step " + step);
            assertEquals((Math.min(0xA, step) * 17 << 16) | (Math.min(0xC, step) * 17 << 8) | Math.min(0xE, step) * 17,
                         fade.getColor(0xAACCEE),
                         "light blue, step " + step);
        }
        fade.step();
        assertEquals(State.SHOWN, fade.getState());
        assertFalse(fade.isRunning());
        assertEquals(0xAACCEE, fade.getColor(0xAACCEE));
    }

    /**
     * Test the fade down: step k shows max(0, target - k), black after 15 fields; a black screen stays black.
     */
    @Test
    void testFadeDown()
    {
        fade.fadeDown();
        assertEquals(State.BLACK, fade.getState());

        fade.fadeUp();
        while (fade.getState() != State.SHOWN)
        {
            fade.step();
        }
        assertEquals(0xFFFFFF, fade.getColor(0xFFFFFF));
        fade.fadeDown();
        for (int step = 1; step < MenuFade.STEPS; step++)
        {
            fade.step();
            assertEquals(State.DOWN, fade.getState());
            assertEquals((MenuFade.STEPS - step) * 0x111111, fade.getColor(0xFFFFFF), "white, step " + step);
            assertEquals(Math.max(0, 8 - step) * 0x111111, fade.getColor(0x888888), "grey, step " + step);
        }
        fade.step();
        assertEquals(State.BLACK, fade.getState());
        assertEquals(0, fade.getColor(0xFFFFFF));
    }

    /**
     * Test the component: the colours of the Amiga move by 1 each, independently.
     */
    @Test
    void testComponent()
    {
        assertEquals(3, MenuFade.component(15, 3, true));
        assertEquals(2, MenuFade.component(2, 3, true));
        assertEquals(12, MenuFade.component(15, 3, false));
        assertEquals(0, MenuFade.component(2, 3, false));
    }
}
