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

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.testsupport.RecordingBackend;

/**
 * Test {@link MenuImage}: its picture is read, not kept. The frame of the launcher menu stayed in the memory each time
 * the menu was shown, 1 MB more by game started.
 */
final class MenuImageTest
{
    /** The height of the frame. */
    private static final int HEIGHT = 480;

    /**
     * Test that the image leaves the cache once it is read, so that nothing stays after the menu.
     */
    @Test
    void testNothingKept()
    {
        final RecordingBackend backend = new RecordingBackend();
        final ImageCache cache = new ImageCache(LauncherFixture.RESOURCES, backend);
        final ResourceKey key = new ResourceKey("menu/launcher-frame.png");
        try (MenuImage image = new MenuImage(key, cache, backend, HEIGHT))
        {
            assertEquals(0, cache.size());
        }
        assertEquals(0, cache.size());
    }
}
