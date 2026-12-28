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
package com.b3dgs.lionheart.gallery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * Test {@link Kind}: what the gallery shows of a file, from its path.
 */
final class KindTest
{
    /**
     * Get the kind of a path.
     * 
     * @param path The path.
     * @return The kind.
     */
    private static Kind of(String path)
    {
        return Kind.of(new ResourceKey(path));
    }

    /**
     * Test every kind, and the data files that are not shown.
     */
    @Test
    void testKinds()
    {
        assertEquals(Kind.PICTURE, of("worlds/world-1/theme/loading.png"));
        assertEquals(Kind.SPRITE, of("worlds/world-1/sprites/block-crawler.json"));
        assertEquals(Kind.SPRITE, of("hero/hero.json"));
        assertEquals(Kind.SPRITE, of("hero/hero-hang.json"));
        assertEquals(Kind.SPRITE, of("panel/hearts.json"));
        assertEquals(Kind.LEVEL, of("worlds/world-1/levels/1-1/level.json"));
        assertEquals(Kind.LEVEL, of("worlds/world-1/levels/1-1/hard/level.json"));
        assertEquals(Kind.THEME, of("worlds/world-1/theme/1-1.json"));
        assertEquals(Kind.SOUND, of("sounds/1-e/sample-00.wav"));
        assertEquals(Kind.MUSIC, of("music/1-e.sa"));

        assertNull(of("worlds/world-1/levels/1-1/placement.json"));
        assertNull(of("worlds/world-1/levels/1-1/stage.json"));
        assertNull(of("worlds/world-1/levels/1-2/hard.json"));
        assertNull(of("worlds/world-1/tilesets/1-1.json"));
        assertNull(of("worlds/world-1/sprites/provenance.json"));
        assertNull(of("worlds/world-1/theme/provenance.json"));
        assertNull(of("worlds/world-1/sprites/walker-type.json"));
        assertNull(of("hero/frames.json"));
        assertNull(of("music/replay.bin"));
        assertNull(of("panel/fonts/font-panel.fnt"));
        assertNull(of("sounds/sounds.json"));
    }
}
