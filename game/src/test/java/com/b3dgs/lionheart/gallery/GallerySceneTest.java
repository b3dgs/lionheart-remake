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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngEncoder;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link GalleryScene}, headless: the lists of two converters, a picture shown, the files changed and the gallery
 * left by the actions of the player.
 */
final class GallerySceneTest
{
    /** Size of the frame. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Width of the pictures. */
    private static final int WIDTH = 6;
    /** Height of the pictures. */
    private static final int HEIGHT = 4;

    /** The resources. */
    private final MemoryProvider provider = new MemoryProvider();
    /** The inputs of the player. */
    private final InputState input = new InputState(Actions.createDefaultBindings());
    /** The renderer. */
    private final RecordingBackend backend = new RecordingBackend();
    /** The frame. */
    private final CommandBuffer frame = new CommandBuffer(SIZE.width(), SIZE.height(), 16);
    /** The warnings logged. */
    private final List<String> warnings = new ArrayList<>();
    /** Number of times the gallery was left. */
    private int left;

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
     * Write a picture in the resources.
     * 
     * @param path The path of the picture.
     * @throws IOException If it cannot be written.
     */
    private void putPicture(String path) throws IOException
    {
        final PixelBuffer pixels = new PixelBuffer(WIDTH, HEIGHT);
        try (OutputStream output = provider.openWrite(new ResourceKey(path)))
        {
            new PngEncoder().encode(pixels, output);
        }
    }

    /**
     * Press then release a key, one step each.
     * 
     * @param scene The scene.
     * @param key The key.
     */
    private void tap(GalleryScene scene, int key)
    {
        input.press(key);
        scene.update(Scale.STEP_SECONDS);
        input.release(key);
        scene.update(Scale.STEP_SECONDS);
    }

    /**
     * Test the gallery over the lists of two converters, the others missing.
     * 
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testBrowse() throws IOException
    {
        put("gallery/level.json", new Contents("level", List.of(new ResourceKey("a.json"))).write());
        put("gallery/picture.json",
            new Contents("picture", List.of(new ResourceKey("p/two.png"), new ResourceKey("p/one.png"))).write());
        putPicture("p/one.png");
        putPicture("p/two.png");
        final GalleryScene scene = new GalleryScene(frame,
                                                    SIZE,
                                                    input,
                                                    new Resources(provider),
                                                    backend,
                                                    new Log((level, message, error) ->
                                                    {
                                                        if (level == LogLevel.WARNING)
                                                        {
                                                            warnings.add(message.toString());
                                                        }
                                                    }),
                                                    () -> left++,
                                                    new SilentJukebox());

        scene.enter();

        assertEquals(List.of(new ResourceKey("p/one.png"), new ResourceKey("p/two.png")),
                     scene.getFiles(),
                     "A data file with nothing to show is left out");
        assertEquals(Contents.CONVERTERS.size() - 2, warnings.size(), warnings.toString());
        assertEquals(0, scene.getIndex());
        final Image first = scene.getImage();
        assertNotNull(first);
        assertEquals(WIDTH, first.getWidth());
        frame.clear();
        scene.render(0.0, Scale.STEP_SECONDS);
        backend.present(frame);
        assertEquals(3, backend.getLastFrame().size(), "Picture, bar, place in the list");

        tap(scene, Key.RIGHT);

        assertEquals(1, scene.getIndex());
        assertTrue(first.isReleased());
        final Image image = scene.getImage();
        assertNotNull(image);

        tap(scene, Key.RIGHT);

        assertEquals(0, scene.getIndex(), "Wrapped to the first file");
        assertTrue(image.isReleased());

        tap(scene, Key.LEFT);

        assertEquals(1, scene.getIndex(), "Wrapped to the last file");

        tap(scene, Key.ESCAPE);

        assertEquals(1, left);
        scene.exit();
        assertNull(scene.getImage());
    }

    /**
     * Test the gallery without any list: an empty bar, no file, still left by back.
     */
    @Test
    void testEmpty()
    {
        final GalleryScene scene = new GalleryScene(frame,
                                                    SIZE,
                                                    input,
                                                    new Resources(provider),
                                                    backend,
                                                    new Log((level, message, error) -> warnings.add("")),
                                                    () -> left++,
                                                    new SilentJukebox());
        scene.enter();
        tap(scene, Key.RIGHT);
        frame.clear();
        scene.render(0.0, Scale.STEP_SECONDS);
        backend.present(frame);

        assertTrue(scene.getFiles().isEmpty());
        assertEquals(1, backend.getLastFrame().size());
        assertFalse(warnings.isEmpty());

        tap(scene, Key.ESCAPE);
        assertEquals(1, left);
        scene.exit();
    }
}
