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

import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderCommand;
import com.b3dgs.lionheart.core.FrameEntries;

/**
 * The check of the black of a {@link ScreenFade} in a frame, for the tests of the scenes that fade.
 */
public final class FadeCover
{
    /** Tolerance of a place, pixels. */
    private static final double PIXEL = 1E-3;
    /** Largest alpha. */
    private static final int OPAQUE = 0xFF;
    /** Bits of the alpha of a colour. */
    private static final int ALPHA = 24;
    /** Mask of the colour without its alpha. */
    private static final int RGB = 0xFFFFFF;

    /**
     * Utility class.
     */
    private FadeCover()
    {
        super();
    }

    /**
     * Check that the last entry drawn is the black of the fade, over the whole logical frame, at an opacity, and that
     * it is the only entry of its layer.
     * 
     * @param frame The frame drawn.
     * @param opacity The opacity expected, from 0 to 1, above 0.
     */
    public static void assertBlackLast(CommandBuffer frame, double opacity)
    {
        final List<RenderCommand> drawn = FrameEntries.drawn(frame);
        assertFalse(drawn.isEmpty(), "nothing drawn");
        final RenderCommand black = drawn.get(drawn.size() - 1);
        final int width = frame.getLogicalWidth();
        final int height = frame.getLogicalHeight();
        final String where = width + " x " + height;
        assertEquals(ScreenFade.LAYER, black.getLayer(), where);
        assertEquals(1, FrameEntries.ofLayer(frame, ScreenFade.LAYER).size(), where);
        assertEquals(0.0, black.getX() - black.getPivotX() * black.getScaleX(), PIXEL, where);
        assertEquals(0.0, black.getY() - black.getPivotY() * black.getScaleY(), PIXEL, where);
        assertEquals(width, black.getSourceWidth() * black.getScaleX(), PIXEL, where);
        assertEquals(height, black.getSourceHeight() * black.getScaleY(), PIXEL, where);
        assertEquals(0, black.getTint() & RGB, where);
        assertEquals(Math.round(opacity * OPAQUE), black.getTint() >>> ALPHA, where);
    }

    /**
     * Check that no black of a fade is drawn.
     * 
     * @param frame The frame drawn.
     */
    public static void assertNoBlack(CommandBuffer frame)
    {
        assertEquals(0, FrameEntries.ofLayer(frame, ScreenFade.LAYER).size());
    }
}
