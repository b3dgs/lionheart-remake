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
package com.b3dgs.lionheart.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.view.ScreenFade.State;

/**
 * Test of {@link ScreenFade}: the opacity of the black through a fade up and down, its levels of several fields, and
 * the one black entry over the whole frame of every view and of the doubled frame of the menus.
 */
final class ScreenFadeTest
{
    /** Tolerance of an opacity. */
    private static final double EPSILON = 1E-9;

    /**
     * Create the test.
     */
    ScreenFadeTest()
    {
        super();
    }

    /**
     * A fade up of the menus: black at the start, 1 - k / 15 at the field k, shown at the field 15.
     */
    @Test
    void testFadeUp()
    {
        final ScreenFade fade = new ScreenFade();
        assertEquals(State.BLACK, fade.getState());
        assertEquals(1.0, fade.getOpacity(), EPSILON);

        fade.fadeUp();
        assertTrue(fade.isRunning());
        assertEquals(1.0, fade.getOpacity(), EPSILON, "start");
        for (int field = 1; field < ScreenFade.LEVELS; field++)
        {
            fade.step();
            assertEquals(State.UP, fade.getState(), "field " + field);
            assertEquals(1.0 - field / 15.0, fade.getOpacity(), EPSILON, "field " + field);
        }
        fade.step();
        assertEquals(State.SHOWN, fade.getState());
        assertFalse(fade.isRunning());
        assertEquals(0.0, fade.getOpacity(), EPSILON, "end");
    }

    /**
     * A fade down of the menus: shown at the start, k / 15 at the field k, half way at the middle, black at the field
     * 15. A fade down of black is nothing.
     */
    @Test
    void testFadeDown()
    {
        final ScreenFade fade = new ScreenFade();
        fade.fadeDown();
        assertEquals(State.BLACK, fade.getState());

        fade.show();
        assertEquals(0.0, fade.getOpacity(), EPSILON, "start");
        fade.fadeDown();
        assertEquals(0.0, fade.getOpacity(), EPSILON, "start");
        for (int field = 1; field < ScreenFade.LEVELS; field++)
        {
            fade.step();
            assertEquals(State.DOWN, fade.getState(), "field " + field);
            assertEquals(field / 15.0, fade.getOpacity(), EPSILON, "field " + field);
        }
        fade.step();
        assertEquals(State.BLACK, fade.getState());
        assertEquals(1.0, fade.getOpacity(), EPSILON, "end");
    }

    /**
     * A fade of levels of several fields, as the cinematics: a level at the first field of each, the end at the
     * first field of the last level; the middle of a fade of 16 levels of 4 fields is half black.
     */
    @Test
    void testLevelsOfFields()
    {
        final ScreenFade fade = new ScreenFade(State.SHOWN);
        fade.fadeDown(16, 4);
        fade.step();
        assertEquals(1.0 / 16, fade.getOpacity(), EPSILON, "first field");
        for (int field = 2; field <= 4; field++)
        {
            fade.step();
            assertEquals(1.0 / 16, fade.getOpacity(), EPSILON, "field " + field);
        }
        fade.step();
        assertEquals(2.0 / 16, fade.getOpacity(), EPSILON, "second level");
        for (int field = 6; field <= 29; field++)
        {
            fade.step();
        }
        assertEquals(0.5, fade.getOpacity(), EPSILON, "middle");
        for (int field = 30; field < 61; field++)
        {
            fade.step();
            assertEquals(State.DOWN, fade.getState(), "field " + field);
        }
        fade.step();
        assertEquals(State.BLACK, fade.getState(), "first field of the last level");

        fade.fadeUp(1, 1);
        fade.step();
        assertEquals(State.SHOWN, fade.getState(), "a cut");
    }

    /**
     * A fade starts from the opacity it finds: a fade down in the middle of a fade up goes on from there.
     */
    @Test
    void testFromTheOpacityFound()
    {
        final ScreenFade fade = new ScreenFade();
        fade.fadeUp(4, 1);
        fade.step();
        fade.step();
        assertEquals(0.5, fade.getOpacity(), EPSILON);
        fade.fadeDown(2, 1);
        assertEquals(0.5, fade.getOpacity(), EPSILON);
        fade.step();
        assertEquals(0.75, fade.getOpacity(), EPSILON);
        fade.step();
        assertEquals(State.BLACK, fade.getState());

        fade.hide();
        fade.fadeUp(2, 1);
        assertEquals(1.0, fade.getOpacity(), EPSILON);

        assertThrows(IllegalArgumentException.class, () -> fade.fadeUp(0, 1));
        assertThrows(IllegalArgumentException.class, () -> fade.fadeDown(1, 0));
        assertThrows(IllegalArgumentException.class, () -> new ScreenFade(State.UP));
    }

    /**
     * The black is one entry over the whole logical frame of each view, and of the doubled frame of the menus, last,
     * at the opacity of the fade; the style of the shapes is kept; nothing is drawn when the frame is shown.
     */
    @Test
    void testCoversTheFrame()
    {
        final RecordingBackend backend = new RecordingBackend();
        try (Shapes shapes = new Shapes(backend))
        {
            shapes.color(0xFF123456).layer(3);
            for (final ViewMode mode : ViewMode.values())
            {
                final ViewSize size = mode.size(1920, 1080);
                cover(shapes, size.width(), size.height());
                cover(shapes, size.width() * 2, size.height() * 2);
            }
            assertEquals(0xFF123456, shapes.getColor());
            assertEquals(3, shapes.getLayer());

            final CommandBuffer frame = new CommandBuffer(320, 240, 4);
            new ScreenFade(State.SHOWN).render(frame, shapes);
            assertEquals(0, frame.size());
        }
    }

    /**
     * Check the black of a fade half way over a frame.
     * 
     * @param shapes The shapes.
     * @param width The width of the frame.
     * @param height The height of the frame.
     */
    private static void cover(Shapes shapes, int width, int height)
    {
        final CommandBuffer frame = new CommandBuffer(width, height, 8);
        shapes.fillRectangle(frame, 10.0F, 10.0F, 20.0F, 20.0F);
        final ScreenFade fade = new ScreenFade(State.SHOWN);
        fade.fadeDown(2, 1);
        fade.step();
        fade.render(frame, shapes);

        FadeCover.assertBlackLast(frame, 0.5);
        assertEquals(2, frame.size());
    }
}
