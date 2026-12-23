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
import java.util.function.Consumer;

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
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Draw the flight of world 6 and the boss maps of 5_e and 6_e with the renderer of the desktop, in the view of the
 * original (280 x 208), and check that they are drawn. With the system property {@value StageFramesTest#FRAMES} naming
 * a folder, the frames are written there as PNG, to put beside {@code original/screens/6_1.png} (there is no picture of
 * 5_e nor 6_e in {@code original/}).
 */
final class World6FramesTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Steps played before the frame of 6_1: the hero flies. */
    private static final int FLIGHT_STEPS = 100;
    /** Steps played after the switch to the map of a boss part. */
    private static final int PART_STEPS = 450;
    /** Steps before the switch, at most. */
    private static final int SWITCH_STEPS = 2000;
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
     * Play a stage alone and draw a frame of it.
     *
     * @param stage The stage file.
     * @param steps The steps played before the frame, after the switch to its boss map when it has one.
     * @param name The name of the file of the frame.
     * @param check The checks of the play after the steps.
     * @throws IOException If a frame cannot be written.
     */
    private static void frame(String stage, int steps, String name, Consumer<StagePlay> check) throws IOException
    {
        final ResourceKey key = new ResourceKey(stage);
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
            final boolean part = stage.endsWith("-e/stage.json");
            for (int i = 0; part && !play.getBossSwitch().hasOwnMap() && i < SWITCH_STEPS; i++)
            {
                if (play.step(inputs))
                {
                    drawing.step();
                }
            }
            for (int i = 0; i < steps; i++)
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
            write(pixels, size, name);
            check.accept(play);
            assertTrue(black(pixels) < MOST_BLACK, () -> "Black " + black(pixels));
        }
    }

    /**
     * Test a frame of the flight of 6_1: the hero flies on his dragon.
     *
     * @throws IOException If a frame cannot be written.
     */
    @Test
    void testFlight() throws IOException
    {
        frame("worlds/world-6/levels/6-1/stage.json",
              FLIGHT_STEPS,
              "6-1-flight.png",
              play -> assertTrue(play.getHeroes().get(play.getHero(0)).isFlying(), "on his dragon"));
    }

    /**
     * Test a frame of the metal dragon of 6_e, after the switch at 7777.
     *
     * @throws IOException If a frame cannot be written.
     */
    @Test
    void testMetalDragon() throws IOException
    {
        frame("worlds/world-6/levels/6-e/stage.json",
              PART_STEPS,
              "6-e-dragon.png",
              play -> assertTrue(play.getBossSwitch().hasOwnMap(), "the map of 6_e"));
    }

    /**
     * Test a frame of the airship of 5_e, after the switch at 7777.
     *
     * @throws IOException If a frame cannot be written.
     */
    @Test
    void testAirship() throws IOException
    {
        frame("worlds/world-5/levels/5-e/stage.json",
              PART_STEPS,
              "5-e-airship.png",
              play -> assertTrue(play.getBossSwitch().hasOwnMap(), "the map of 5_e"));
    }
}
