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
package com.b3dgs.lionheart.panel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.panel.LoadingFade.Phase;

/**
 * Test {@link LoadingFade} at each step of hud-text.md, "Loading pictures".
 */
final class LoadingFadeTest
{
    /** A colour of the palette, components of 4 bits scaled by 17: {@code $f83}. */
    private static final int COLOR = 0xFF8833;

    /**
     * Test the fade in of the colours: each component min(target, level), the level every 2 steps.
     */
    @Test
    void testColorFades()
    {
        assertEquals(0x000000, LoadingFade.fadeIn(COLOR, 0));
        assertEquals(0x111111, LoadingFade.fadeIn(COLOR, 1));
        assertEquals(0x888833, LoadingFade.fadeIn(COLOR, 8));
        assertEquals(COLOR, LoadingFade.fadeIn(COLOR, 15));
        assertEquals(COLOR, LoadingFade.fadeOut(COLOR, 0));
        assertEquals(0xEE7722, LoadingFade.fadeOut(COLOR, 1));
        assertEquals(0x000000, LoadingFade.fadeOut(COLOR, 15));
    }

    /**
     * Test the picture and the text over the whole sequence.
     */
    @Test
    void testSequence()
    {
        final LoadingFade fade = new LoadingFade();
        assertEquals(Phase.PICTURE_IN, fade.getPhase());
        assertEquals(0, fade.getPictureLevel());
        assertEquals(0, fade.getPictureColor(COLOR));
        assertFalse(fade.isPushVisible());

        fade.step(true);
        assertEquals(0, fade.getPictureLevel());
        fade.step(true);
        assertEquals(1, fade.getPictureLevel());
        assertEquals(0x111111, fade.getPictureColor(COLOR));
        for (int i = 2; i < LoadingFade.FADE_STEPS - 1; i++)
        {
            fade.step(true);
        }
        assertEquals(Phase.PICTURE_IN, fade.getPhase());
        assertEquals(14, fade.getPictureLevel());
        fade.step(true);
        assertEquals(Phase.TEXT_IN, fade.getPhase());
        assertEquals(COLOR, fade.getPictureColor(COLOR));
        assertEquals(0, fade.getTextLevel());

        for (int i = 0; i < LoadingFade.LEVEL_STEPS * 2; i++)
        {
            fade.step(true);
        }
        assertEquals(1, fade.getTextLevel());
        for (int i = LoadingFade.LEVEL_STEPS * 2; i < LoadingFade.FADE_STEPS; i++)
        {
            fade.step(true);
        }
        assertEquals(Phase.WAIT, fade.getPhase());
        assertEquals(LoadingFade.TEXT_MAX, fade.getTextLevel());
        assertEquals(0xEEEEEE, fade.getTextColor());
    }

    /**
     * Test the wait: "Push button" blinks 21 steps visible, 21 hidden, and only the button leaves it.
     */
    @Test
    void testWaitAndBlink()
    {
        final LoadingFade fade = new LoadingFade();
        for (int i = 0; i < LoadingFade.FADE_STEPS * 2; i++)
        {
            fade.step(true);
        }
        assertEquals(Phase.WAIT, fade.getPhase());
        for (int i = 0; i < LoadingFade.BLINK_STEPS; i++)
        {
            assertTrue(fade.isPushVisible(), "step " + i);
            fade.step(false);
        }
        for (int i = 0; i < LoadingFade.BLINK_STEPS; i++)
        {
            assertFalse(fade.isPushVisible(), "step " + i);
            fade.step(false);
        }
        assertTrue(fade.isPushVisible());
        assertEquals(Phase.WAIT, fade.getPhase());

        fade.step(true);
        assertEquals(Phase.TEXT_OUT, fade.getPhase());
        assertFalse(fade.isPushVisible());
    }

    /**
     * Test the fade out: the text from {@code $eee} to black in 30 steps, then the picture to black in 30 steps.
     */
    @Test
    void testFadeOut()
    {
        final LoadingFade fade = new LoadingFade();
        for (int i = 0; i < LoadingFade.FADE_STEPS * 2; i++)
        {
            fade.step(false);
        }
        fade.step(true);

        assertEquals(LoadingFade.TEXT_MAX, fade.getTextLevel());
        for (int i = 0; i < 4; i++)
        {
            fade.step(false);
        }
        assertEquals(13, fade.getTextLevel());
        for (int i = 4; i < LoadingFade.FADE_STEPS; i++)
        {
            fade.step(false);
        }
        assertEquals(Phase.PICTURE_OUT, fade.getPhase());
        assertEquals(0, fade.getTextLevel());
        assertEquals(COLOR, fade.getPictureColor(COLOR));

        for (int i = 0; i < 2; i++)
        {
            fade.step(false);
        }
        assertEquals(0xEE7722, fade.getPictureColor(COLOR));
        for (int i = 2; i < LoadingFade.FADE_STEPS; i++)
        {
            assertFalse(fade.isDone());
            fade.step(false);
        }
        assertTrue(fade.isDone());
        assertEquals(0, fade.getPictureColor(COLOR));
    }
}
