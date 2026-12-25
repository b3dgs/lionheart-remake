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
 * Test that the views of the panel leave no picture in the cache after their close.
 */
final class PanelReleaseTest
{
    /** A picture of a loading screen. */
    private static final ResourceKey PICTURE = new ResourceKey("worlds/world-1/theme/loading.png");

    /**
     * Test the panel.
     */
    @Test
    void testPanelView()
    {
        final Resources resources = Game.createResources();
        final ImageCache cache = new ImageCache(resources, new RecordingBackend());
        final PanelView view = new PanelView(cache, resources);
        assertTrue(cache.size() > 0);
        view.close();
        assertEquals(0, cache.size());
    }

    /**
     * Test the clock and the hints.
     */
    @Test
    void testBandViews()
    {
        final Resources resources = Game.createResources();
        final RecordingBackend backend = new RecordingBackend();
        final ImageCache cache = new ImageCache(resources, backend);
        try (ClockView clock = new ClockView(cache, resources, backend);
             HintView hint = new HintView(cache, resources, backend))
        {
            assertTrue(cache.size() > 0);
        }
        assertEquals(0, cache.size());
    }

    /**
     * Test the loading picture.
     */
    @Test
    void testLoadingPicture()
    {
        final Resources resources = Game.createResources();
        final RecordingBackend backend = new RecordingBackend();
        final ImageCache cache = new ImageCache(resources, backend);
        try (LoadingPicture picture = new LoadingPicture(PICTURE,
                                                         1,
                                                         LoadingPicture.WINDOW_HEIGHT,
                                                         cache,
                                                         backend,
                                                         resources,
                                                         Strings.load(resources, Strings.REFERENCE)))
        {
            assertTrue(cache.size() > 0);
        }
        assertEquals(0, cache.size());
    }
}
