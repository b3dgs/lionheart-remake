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
package com.b3dgs.lionheart.cinematic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Canvas;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngDecoder;
import com.b3dgs.lionengine.graphics.PngEncoder;
import com.b3dgs.lionengine.platform.awt.AwtSurface;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.FrameSource;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.strings.Strings;

/**
 * Compare the frames of the extro recorded on the original, ending with the amulet (original/frames/extro_*.png, PAL screen doubled) with the
 * same frames of the remake in the original view of 320 x 240. With {@code -Dlionheart.frames=<folder>}, each pair is
 * written side by side, the original on the left (docs/pictures/extro/).
 */
final class ExtroFramesTest
{
    /** Property of the folder of the pictures. */
    private static final String FRAMES = "lionheart.frames";
    /** The frames of the original. */
    private static final Path ORIGINAL = Path.of("..", "original", "frames");
    /** Left of the screen of the remake in a frame of the original, pixels of the frame. */
    private static final int ORIGINAL_LEFT = 60;
    /** Top of the screen of the remake in a frame of the original, pixels of the frame: raster line $30. */
    private static final int ORIGINAL_TOP = 42;
    /** Width of the frame of the remake. */
    private static final int WIDTH = 320;
    /** Height of the frame of the remake. */
    private static final int HEIGHT = 240;
    /** Capacity of the command buffer. */
    private static final int CAPACITY = 4096;
    /** Most difference of the share of lit pixels between the two frames. */
    private static final double LIT_TOLERANCE = 0.2;
    /** Frames left out of the comparison of the share of lit pixels: the remake meets the music sooner. */
    private static final List<Integer> SHIFTED = List.of();

    /**
     * Get the share of pixels that are not black.
     * 
     * @param pixels The pixels.
     * @return The share, from 0 to 1.
     */
    private static double lit(int[] pixels)
    {
        int count = 0;
        for (final int pixel : pixels)
        {
            if ((pixel & 0xF0F0F0) != 0)
            {
                count++;
            }
        }
        return count / (double) pixels.length;
    }

    /**
     * Read a frame of the original, at the size of the remake.
     * 
     * @param file The file.
     * @return The pixels, 320 x 240.
     * @throws IOException If it cannot be read.
     */
    private static int[] original(Path file) throws IOException
    {
        final PixelBuffer buffer;
        try (InputStream input = Files.newInputStream(file))
        {
            buffer = new PngDecoder().decode(input);
        }
        final int[] pixels = new int[WIDTH * HEIGHT];
        for (int y = 0; y < HEIGHT; y++)
        {
            for (int x = 0; x < WIDTH; x++)
            {
                pixels[y * WIDTH + x] = buffer.getPixel(ORIGINAL_LEFT + x * 2, ORIGINAL_TOP + y * 2);
            }
        }
        return pixels;
    }

    /**
     * Write both frames side by side, if asked.
     * 
     * @param original The frame of the original.
     * @param remake The frame of the remake.
     * @param name The name of the file.
     * @throws IOException If it cannot be written.
     */
    private static void write(int[] original, int[] remake, String name) throws IOException
    {
        final String folder = System.getProperty(FRAMES);
        if (folder == null)
        {
            return;
        }
        final PixelBuffer buffer = new PixelBuffer(WIDTH * 2, HEIGHT);
        for (int y = 0; y < HEIGHT; y++)
        {
            for (int x = 0; x < WIDTH; x++)
            {
                buffer.setPixel(x, y, original[y * WIDTH + x] | 0xFF000000);
                buffer.setPixel(WIDTH + x, y, remake[y * WIDTH + x] | 0xFF000000);
            }
        }
        Files.createDirectories(Path.of(folder));
        try (OutputStream output = Files.newOutputStream(Path.of(folder, name)))
        {
            new PngEncoder().encode(buffer, output);
        }
    }

    /**
     * Create the renderer.
     * 
     * @return The renderer, headless.
     */
    private static AwtRenderBackend backend()
    {
        final HeadlessPlatform platform = new HeadlessPlatform(WIDTH, HEIGHT, Game.display(), new Log().getSink());
        final Canvas canvas = new Canvas();
        platform.setCapability(AwtSurface.class, () -> canvas);
        final AwtRenderBackend backend = new AwtRenderBackend(platform);
        platform.attach(backend);
        return backend;
    }

    /**
     * Test each recorded frame of the extro against the remake: as much of the screen lit, within 20 percent. In a fade
     * of the screen the remake may be more lit: the black over the frame darkens every colour by the same share, where
     * the original lowers each component by one level per step, so its dim colours are black sooner.
     * 
     * @throws IOException If a frame cannot be read or written.
     */
    @Test
    void testFrames() throws IOException
    {
        final List<Path> files;
        try (Stream<Path> list = Files.list(ORIGINAL))
        {
            files = list.filter(file -> file.getFileName().toString().startsWith("extro_")).sorted().toList();
        }
        assertEquals(41, files.size());
        final AwtRenderBackend backend = backend();
        final StringTable strings = Strings.load(Extro.RESOURCES, Strings.REFERENCE);
        final CinematicPlayer player = Extro.player(true);
        final List<String> problems = new ArrayList<>();
        try (CinematicDrawing drawing = new CinematicDrawing(Extro.RESOURCES,
                                                             backend.getTextureStore(),
                                                             Extro.PICTURES,
                                                             HEIGHT);
             Shapes shapes = new Shapes(backend.getTextureStore()))
        {
            for (final Path file : files)
            {
                final String name = file.getFileName().toString();
                final int frame = Integer.parseInt(name.substring("extro_".length(), name.indexOf('.')));
                Extro.until(player, frame);
                final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, CAPACITY);
                drawing.render(commands, player.getShot(), strings, WIDTH);
                player.getScreen().render(commands, shapes);
                backend.present(commands);
                final int[] remake = new int[WIDTH * HEIGHT];
                backend.capture(FrameSource.LOGICAL, remake);
                final int[] original = original(file);
                write(original, remake, name.replace('_', '-'));
                final double difference = lit(original) - lit(remake);
                final boolean fading = player.getScreen().isRunning();
                if ((fading ? difference : Math.abs(difference)) > LIT_TOLERANCE
                    && !SHIFTED.contains(Integer.valueOf(frame)))
                {
                    problems.add(name + " lit " + lit(original) + " remake " + lit(remake));
                }
            }
        }
        assertTrue(problems.isEmpty(), problems::toString);
    }
}
