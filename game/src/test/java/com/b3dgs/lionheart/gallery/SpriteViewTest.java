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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link SpriteView}: what it holds when it cannot be shown.
 */
final class SpriteViewTest
{
    /** The sheet of an actor, without extension. */
    private static final String SHEET = "worlds/world-6/sprites/weak-point";
    /** The size of the frame. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Most bytes of a file. */
    private static final int MAX = 1 << 20;
    /** Most textures looked at. */
    private static final int TEXTURES = 1000;

    /** The resources. */
    private final MemoryProvider provider = new MemoryProvider();

    /**
     * Write a file in the resources.
     * 
     * @param path The path of the file.
     * @param bytes The content.
     * @throws IOException If it cannot be written.
     */
    private void put(String path, byte[] bytes) throws IOException
    {
        try (OutputStream output = provider.openWrite(new ResourceKey(path)))
        {
            output.write(bytes);
        }
    }

    /**
     * Test a sheet beside a type file that is refused: the failure is told, nothing of the sheet is left.
     * 
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testTypeRefused() throws IOException
    {
        final Resources game = Game.createResources();
        put(SHEET + ".json", game.readBytes(new ResourceKey(SHEET + ".json"), MAX));
        put(SHEET + ".png", game.readBytes(new ResourceKey(SHEET + ".png"), MAX));
        put(SHEET + "-type.json", "{}".getBytes(StandardCharsets.UTF_8));
        final RecordingBackend backend = new RecordingBackend();
        final Resources resources = new Resources(provider);
        final Canvas canvas = new Canvas(new CommandBuffer(SIZE.width(), SIZE.height(), 16),
                                         SIZE,
                                         backend,
                                         new ImageCache(resources, backend),
                                         resources,
                                         new Log());
        final ResourceKey key = new ResourceKey(SHEET + ".json");

        assertThrows(DefinitionException.class, () -> new SpriteView(canvas, key));
        for (int texture = 0; texture < TEXTURES; texture++)
        {
            assertFalse(backend.isAlive(texture), "texture " + texture);
        }
    }
}
