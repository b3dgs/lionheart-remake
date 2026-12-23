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


import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Canvas;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Draw the start of 4-1 and 8-1 and the boss of 4-1 with the renderer of the desktop, in the view of the original (280
 * x 208), and check that they are drawn. With the system property {@value StageFramesTest#FRAMES} naming a folder, the
 * frames are written there as PNG, to put beside {@code original/screens/4_1.png} and {@code 8_1.png}.
 */
final class World4FramesTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Steps played before the frame of the start: the hero lands. */
    private static final int START_STEPS = 50;
    /** Steps played near the boss: it rises (153 steps) and stands. */
    private static final int BOSS_STEPS = 200;
    /** The x of the hero on the first point 5555 of 4-1, meters (record 100, 13856 pixels). */
    private static final double VOLCANO_X = 867.0;
    /** The feet of the hero on the points 5555, meters. */
    private static final double VOLCANO_FEET = 19.0;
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
     * Play a stage and draw its frame.
     *
     * @param stage The stage, world and number ("4-1").
     * @param steps The steps played.
     * @param boss {@code true} to place the hero on the first point 5555 of 4-1 and keep him alive.
     * @return The pixels of the frame, ARGB.
     */
    private static int[] draw(String stage, int steps, boolean boss)
    {
        final ResourceKey key = new ResourceKey("worlds/world-"
                                                + stage.charAt(0)
                                                + "/levels/"
                                                + stage
                                                + "/stage.json");
        final ViewSize size = ViewMode.ORIGINAL.size(ORIGINAL_WIDTH, ORIGINAL_HEIGHT);
        final AwtRenderBackend backend = backend(size);
        final ImageCache cache = new ImageCache(RESOURCES, backend.getTextureStore());
        final SheetGroup group = new SheetGroup(cache);
        try (StagePlay play = new StagePlay(RESOURCES,
                                            group,
                                            new StageStart(key, StageStart.NORMAL, 1.0, LevelProgress.NO_ORDER, false),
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
                if (boss && i == 0)
                {
                    play.place(0, VOLCANO_X, VOLCANO_FEET);
                }
                if (boss)
                {
                    play.getStock(0).setHitPoints(play.getStock(0).getHearts());
                }
                if (play.step(inputs))
                {
                    drawing.step();
                }
            }
            if (boss)
            {
                assertTrue(BossPart.get(play.getActors()).isStarted(), "the boss part");
            }
            final CommandBuffer commands = new CommandBuffer(size.width(), size.height(), CAPACITY);
            drawing.render(commands, 1.0);
            backend.present(commands);
            final int[] pixels = new int[size.width() * size.height()];
            backend.capture(FrameSource.LOGICAL, pixels);
            return pixels;
        }
    }

    /**
     * Test the frame of the start of a stage: the play drawn, the hero landed, less than 90 % black.
     *
     * @param stage The stage.
     * @throws IOException If a frame cannot be written.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "4-1", "8-1"
    })
    void testStart(String stage) throws IOException
    {
        final int[] pixels = draw(stage, Integer.getInteger("lionheart.frames.steps", START_STEPS).intValue(), false);
        write(pixels, ViewMode.ORIGINAL.size(ORIGINAL_WIDTH, ORIGINAL_HEIGHT), stage + "-start.png");
        assertTrue(black(pixels) < MOST_BLACK, () -> "Black " + black(pixels));
    }

    /**
     * Test the frame of the boss of 4-1 (boss-4.md): the boss part started in place, the boss risen and standing.
     *
     * @throws IOException If a frame cannot be written.
     */
    @Test
    void testBoss() throws IOException
    {
        final int[] pixels = draw("4-1", Integer.getInteger("lionheart.frames.boss", BOSS_STEPS).intValue(), true);
        write(pixels, ViewMode.ORIGINAL.size(ORIGINAL_WIDTH, ORIGINAL_HEIGHT), "4-e-boss.png");
        assertTrue(black(pixels) < MOST_BLACK, () -> "Black " + black(pixels));
    }
}
