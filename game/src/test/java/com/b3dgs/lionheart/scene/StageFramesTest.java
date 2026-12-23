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

import static org.junit.jupiter.api.Assertions.assertSame;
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
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngEncoder;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.platform.awt.AwtSurface;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.FrameSource;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.panel.LoadingFade;
import com.b3dgs.lionheart.panel.LoadingPicture;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Draw the start of 1_1 and its loading picture with the renderer of the desktop, in the view of the original
 * (280 x 208) and the window of the loading picture (320 x 240), and check that they are drawn. With the system
 * property {@value #FRAMES} naming a folder, the frames are written there as PNG, to put beside
 * {@code original/screenshots/stage1_start.png} and {@code stage1_pic.png}.
 */
final class StageFramesTest
{
    /** Property of the folder of the frames written. */
    static final String FRAMES = "lionheart.frames";
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Steps played before the frame of the start: the hero lands. */
    private static final int START_STEPS = 50;
    /** Steps of the loading picture: its fades in, then it waits. */
    private static final int LOADING_STEPS = 120;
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
        final String folder = System.getProperty(FRAMES);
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
     * Test the frame of the start of 1_1: the play drawn, the hero landed, less than 90 % black.
     * 
     * @throws IOException If a frame cannot be written.
     */
    @Test
    void testStart() throws IOException
    {
        final ViewSize size = ViewMode.ORIGINAL.size(ORIGINAL_WIDTH, ORIGINAL_HEIGHT);
        final AwtRenderBackend backend = backend(size);
        final ImageCache cache = new ImageCache(RESOURCES, backend.getTextureStore());
        final SheetGroup group = new SheetGroup(cache);
        try (StagePlay play = new StagePlay(RESOURCES,
                                            group,
                                            new StageStart(StoryPlayTest.STAGE,
                                                           StageStart.NORMAL,
                                                           1.0,
                                                           LevelProgress.NO_ORDER,
                                                           false),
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
            for (int i = 0; i < START_STEPS; i++)
            {
                if (play.step(inputs))
                {
                    drawing.step();
                }
            }
            final CommandBuffer commands = new CommandBuffer(size.width(), size.height(), CAPACITY);
            drawing.render(commands, 1.0);
            backend.present(commands);
            final int[] pixels = new int[size.width() * size.height()];
            backend.capture(FrameSource.LOGICAL, pixels);
            write(pixels, size, "1-1-start.png");
            assertTrue(black(pixels) < MOST_BLACK, () -> "Black " + black(pixels));
        }
    }

    /**
     * Test the frame of the loading picture of 1_1, waiting for the fire button: less than 90 % black.
     * 
     * @throws IOException If a frame cannot be written.
     */
    @Test
    void testLoading() throws IOException
    {
        final ViewSize size = new ViewSize(LoadingPicture.WINDOW_WIDTH, LoadingPicture.WINDOW_HEIGHT);
        final AwtRenderBackend backend = backend(size);
        final ImageCache cache = new ImageCache(RESOURCES, backend.getTextureStore());
        final StageLevel stage = new StageLevel(RESOURCES, new SheetGroup(cache), StoryPlayTest.STAGE, "normal");
        stage.close();
        try (LoadingPicture picture = new LoadingPicture(stage.getFile().rules().loading(),
                                                         stage.getFile().rules().world(),
                                                         size.height(),
                                                         cache,
                                                         backend.getTextureStore(),
                                                         RESOURCES,
                                                         Strings.load(RESOURCES, Strings.REFERENCE)))
        {
            final LoadingFade fade = new LoadingFade();
            for (int i = 0; i < LOADING_STEPS; i++)
            {
                fade.step();
            }
            assertSame(LoadingFade.Phase.WAIT, fade.getPhase(), fade.getPhase()::toString);
            final CommandBuffer commands = new CommandBuffer(size.width(), size.height(), CAPACITY);
            picture.render(commands, fade, size.width(), size.height());
            backend.present(commands);
            final int[] pixels = new int[size.width() * size.height()];
            backend.capture(FrameSource.LOGICAL, pixels);
            write(pixels, size, "1-1-loading.png");
            assertTrue(black(pixels) < MOST_BLACK, () -> "Black " + black(pixels));
        }
    }
}
