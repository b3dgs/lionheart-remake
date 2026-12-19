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
package com.b3dgs.lionheart.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Canvas;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.composition.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngEncoder;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.platform.awt.AwtSurface;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.FrameSource;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionheart.actor.ground.WaterLine;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;
import com.b3dgs.lionheart.view.WaterLevel;

/**
 * Draw 7-1 with the renderer of the desktop in the view of the original (280 x 208): the start, the water at its rest
 * line, and the water risen after 300 steps, the hero standing; the line drawn is the line of the play. With the
 * system property {@value StageFramesTest#FRAMES} naming a folder, the frames are written there as PNG, to put beside
 * {@code original/screens/7_1.png}.
 */
final class World7FramesTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** The stage file of 7-1. */
    private static final ResourceKey STAGE = new ResourceKey("worlds/world-7/levels/7-1/stage.json");
    /** Steps played before the frame of the start: the hero lands. */
    private static final int START_STEPS = 50;
    /** Steps played before the frame of the risen water: 93 pixels higher, under the feet of the hero. */
    private static final int RISEN_STEPS = 300;
    /** Most black share of a frame. */
    private static final double MOST_BLACK = 0.9;
    /** Width of the view of the original. */
    private static final int ORIGINAL_WIDTH = 280;
    /** Height of the view of the original. */
    private static final int ORIGINAL_HEIGHT = 208;
    /** Capacity of the buffer of the frame. */
    private static final int CAPACITY = 8192;

    /**
     * Share of the black pixels of a frame.
     *
     * @param pixels The pixels, ARGB.
     * @return The share, 0 to 1.
     */
    private static double black(int[] pixels)
    {
        int count = 0;
        for (final int pixel : pixels)
        {
            if ((pixel & 0xFFFFFF) == 0)
            {
                count++;
            }
        }
        return count / (double) pixels.length;
    }

    /**
     * Write a frame if the property names a folder.
     *
     * @param pixels The pixels.
     * @param size The size of the frame.
     * @param name The name of the file.
     * @throws IOException If it cannot be written.
     */
    private static void write(int[] pixels, ViewSize size, String name) throws IOException
    {
        final String folder = System.getProperty(StageFramesTest.FRAMES);
        if (folder != null)
        {
            final PixelBuffer buffer = new PixelBuffer(size.width(), size.height());
            buffer.setPixels(pixels);
            Files.createDirectories(Path.of(folder));
            try (OutputStream output = Files.newOutputStream(Path.of(folder, name)))
            {
                new PngEncoder().encode(buffer, output);
            }
        }
    }

    /**
     * Create the renderer of the desktop over a headless platform.
     *
     * @param size The size of the frame.
     * @return The renderer.
     */
    private static AwtRenderBackend backend(ViewSize size)
    {
        final HeadlessPlatform platform = new HeadlessPlatform(size.width(),
                                                               size.height(),
                                                               Game.display(),
                                                               new Log().getSink());
        final Canvas canvas = new Canvas();
        platform.setCapability(AwtSurface.class, () -> canvas);
        final AwtRenderBackend backend = new AwtRenderBackend(platform);
        platform.attach(backend);
        return backend;
    }

    /**
     * Play 7-1, draw its frame and check that the water drawn is the line of the play.
     *
     * @param steps The steps played.
     * @return The pixels of the frame, ARGB, and the rest line of the play last.
     */
    private static int[] draw(int steps)
    {
        final ViewSize size = ViewMode.ORIGINAL.size(ORIGINAL_WIDTH, ORIGINAL_HEIGHT);
        final AwtRenderBackend backend = backend(size);
        final ImageCache cache = new ImageCache(RESOURCES, backend.getTextureStore());
        final SheetGroup group = new SheetGroup(cache);
        try (StagePlay play = new StagePlay(RESOURCES,
                                            group,
                                            new StageStart(STAGE, StageStart.NORMAL, 1.0, LevelProgress.NO_ORDER, false),
                                            Actions.createPlayers(1),
                                            PlayTouch.split(size, 1),
                                            Strings.load(RESOURCES, Strings.REFERENCE));
             PlayDrawing drawing = new PlayDrawing(play,
                                                   RESOURCES,
                                                   cache,
                                                   group,
                                                   backend.getTextureStore(),
                                                   size.height()))
        {
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            for (int i = 0; i < steps; i++)
            {
                if (play.step(inputs))
                {
                    drawing.step();
                }
            }
            final WaterLine line = WaterLine.get(play.getActors());
            final WaterLevel water = drawing.getPicture(0).getWater();
            assertEquals(line.getRealLine(), water.getLine(), "the line of the play is drawn");
            assertEquals(line.getCounter(), water.getCounter());
            final CommandBuffer commands = new CommandBuffer(size.width(), size.height(), CAPACITY);
            drawing.render(commands, 1.0);
            backend.present(commands);
            final int[] pixels = new int[size.width() * size.height() + 1];
            backend.capture(FrameSource.LOGICAL, pixels);
            pixels[pixels.length - 1] = line.getRest();
            return pixels;
        }
    }

    /**
     * Get the pixels of a frame without the rest line.
     *
     * @param drawn The pixels and the rest line.
     * @return The pixels.
     */
    private static int[] pixels(int[] drawn)
    {
        final int[] pixels = new int[drawn.length - 1];
        System.arraycopy(drawn, 0, pixels, 0, pixels.length);
        return pixels;
    }

    /**
     * Test the frames of 7-1: the start with the water at its rest line, then the water risen 0.409 pixel per step
     * until the marker of record 76 slows it, both less than 90 % black.
     *
     * @throws IOException If a frame cannot be written.
     */
    @Test
    void testWater() throws IOException
    {
        final ViewSize size = ViewMode.ORIGINAL.size(ORIGINAL_WIDTH, ORIGINAL_HEIGHT);
        final int[] start = draw(START_STEPS);
        final int[] risen = draw(RISEN_STEPS);
        final int[] startPixels = pixels(start);
        final int[] risenPixels = pixels(risen);
        write(startPixels, size, "7-1-start.png");
        write(risenPixels, size, "7-1-risen.png");
        assertTrue(black(startPixels) < MOST_BLACK, () -> "Black " + black(startPixels));
        assertTrue(black(risenPixels) < MOST_BLACK, () -> "Black " + black(risenPixels));
        final int startRest = start[start.length - 1];
        final int risenRest = risen[risen.length - 1];
        assertEquals(2560 - 48 - 21, startRest, "50 steps of 0.409 pixel");
        assertEquals(2560 - 48 - 93, risenRest, "the marker of record 76 (y 2465) slows it to 28 x 536 / 65536 pixel");
    }
}
