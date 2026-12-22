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
package com.b3dgs.lionheart.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * Test {@link MemoryFiles}: a file kept comes from memory, the others from the resources.
 */
final class MemoryFilesTest
{
    /** A file of the game. */
    private static final ResourceKey STORY = new ResourceKey("stories/custom/story.json");

    /**
     * Test the files kept, replaced and not kept.
     */
    @Test
    void testKeep()
    {
        final Resources resources = DataExamples.resources();
        final MemoryFiles files = new MemoryFiles(resources);
        final Resources kept = new Resources(files);
        final byte[] bytes = resources.readBytes(STORY, DataFiles.MAX_BYTES);

        assertArrayEquals(bytes, kept.readBytes(STORY, DataFiles.MAX_BYTES));
        assertArrayEquals(bytes, files.keep(STORY));
        assertArrayEquals(bytes, kept.readBytes(STORY, DataFiles.MAX_BYTES));

        final ResourceKey other = new ResourceKey("other.json");
        assertFalse(kept.exists(other));
        files.keep(other, "{}".getBytes(StandardCharsets.UTF_8));
        assertTrue(kept.exists(other));
        assertEquals("{}", new String(kept.readBytes(other, DataFiles.MAX_BYTES), StandardCharsets.UTF_8));
        assertFalse(files.isWritable());
        assertThrows(IllegalStateException.class, () -> files.openWrite(other));
    }
}
