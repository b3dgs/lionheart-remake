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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.strings.Strings;

/**
 * Test the placement of the texts of {@link LoadingPicture}.
 */
final class LoadingPictureTest
{
    /** Height of a line of the font of the loading texts. */
    private static final int LINE = 12;
    /** The loading picture of world 1. */
    private static final ResourceKey PICTURE = new ResourceKey("worlds/world-1/theme/loading.png");

    /**
     * Test that the lines of the story of world 1 are centred by their widths (hud-text.md: 302, 275 and 273).
     */
    @Test
    void testCentred()
    {
        assertEquals(9, LoadingPicture.centred(302));
        assertEquals(22, LoadingPicture.centred(275));
        assertEquals(23, LoadingPicture.centred(273));
        assertEquals(0, LoadingPicture.centred(320));
        assertEquals(0, LoadingPicture.centred(330));
    }

    /**
     * Test that "Push button" stays whole in a frame of 240 lines and that a taller frame centres the window.
     */
    @Test
    void testWindowTop()
    {
        assertEquals(-2, LoadingPicture.windowTop(240, LINE));
        assertEquals(280, LoadingPicture.windowTop(800, LINE));
    }

    /**
     * Test that "Push button" is centred by its own width in each language: the same margin left and right of it, to
     * one pixel.
     */
    @Test
    void testPushCentred()
    {
        final Resources resources = Game.createResources();
        for (final String language : Strings.LANGUAGES)
        {
            final RecordingBackend backend = new RecordingBackend();
            try (LoadingPicture picture = new LoadingPicture(PICTURE,
                                                             1,
                                                             LoadingPicture.WINDOW_HEIGHT,
                                                             new ImageCache(resources, backend),
                                                             backend,
                                                             resources,
                                                             Strings.load(resources, language)))
            {
                final int width = picture.getPushWidth();
                final int left = picture.getPushX();
                final int right = LoadingPicture.WINDOW_WIDTH - left - width;
                assertTrue(width > 0 && width <= LoadingPicture.WINDOW_WIDTH, () -> language + " " + width);
                assertEquals(LoadingPicture.centred(width), left, language);
                assertTrue(right == left || right == left + 1, () -> language + " " + left + " " + right);
            }
        }
    }
}
