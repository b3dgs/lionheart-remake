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
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionheart.actor.ground.WaterLine;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.OriginalScreen;
import com.b3dgs.lionheart.view.PlayerView;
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
    /** First line of the frame of the risen water checked at the left border, under the surface. */
    private static final int BORDER_FIRST = 128;
    /** Line of the frame after the last one checked at the left border. */
    private static final int BORDER_END = 208;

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
        return draw(steps, size, PlayTouch.split(size, 1), new int[ORIGINAL_HEIGHT]);
    }

    /**
     * Play 7-1, draw its frame and check that the water drawn is the line of the play.
     *
     * @param steps The steps played.
     * @param size The size of the frame.
     * @param views The view of the player.
     * @param shifts The shift of each line of the view by the wobble of the water, filled.
     * @return The pixels of the frame, ARGB, and the rest line of the play last.
     */
    private static int[] draw(int steps, ViewSize size, List<PlayerView> views, int[] shifts)
    {
        final AwtRenderBackend backend = backend(size);
        final ImageCache cache = new ImageCache(RESOURCES, backend.getTextureStore());
        final SheetGroup group = new SheetGroup(cache);
        try (StagePlay play = new StagePlay(RESOURCES,
                                            group,
                                            new StageStart(STAGE, StageStart.NORMAL, 1.0, LevelProgress.NO_ORDER, false),
                                            Actions.createPlayers(views.size()),
                                            views,
                                            Strings.load(RESOURCES, Strings.REFERENCE));
             PlayDrawing drawing = new PlayDrawing(play,
                                                   RESOURCES,
                                                   cache,
                                                   group,
                                                   backend.getTextureStore(),
                                                   size.height()))
        {
            final List<ActionFrame> inputs = new ArrayList<>();
            for (int player = 0; player < views.size(); player++)
            {
                inputs.add(new ActionFrame(Actions.LIST));
            }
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
            for (int y = 0; y < shifts.length; y++)
            {
                shifts[y] = drawing.getPicture(0).getWobble(y);
            }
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

    /**
     * Test the left border of the risen water: the lines shifted to the right by the wobble show the columns of the
     * picture left of the view, drawn in the guard band of the frame (lionengine ADR-0452), not the first column of the
     * view repeated, as the Amiga fetched its playfields beyond the window (copper.md, "Water", "Wobble").
     */
    @Test
    void testWaterBorder()
    {
        final ViewSize size = ViewMode.ORIGINAL.size(ORIGINAL_WIDTH, ORIGINAL_HEIGHT);
        final int[] shifts = new int[ORIGINAL_HEIGHT];
        final int[] pixels = pixels(draw(RISEN_STEPS, size, PlayTouch.split(size, 1), shifts));
        assertRealBorder(pixels, size.width(), 0, 0, shifts);
    }

    /**
     * Test the borders of the risen water in the original display: the lines of the window shifted by the wobble show
     * the columns of the picture left of the window, and the columns drawn beyond the window are masked, black as the
     * screen of the Amiga outside its window (OriginalScreen, copper.md, "Screen").
     *
     * @throws IOException If a frame cannot be written.
     */
    @Test
    void testOriginalBorder() throws IOException
    {
        final ViewSize size = OriginalScreen.FRAME;
        final Viewport viewport = OriginalScreen.getViewport(OriginalScreen.getLeftOne(), 0, 1);
        final int[] shifts = new int[ORIGINAL_HEIGHT];
        final int[] pixels = pixels(draw(RISEN_STEPS, size, List.of(new PlayerView(0, viewport)), shifts));
        write(pixels, size, "7-1-original.png");
        assertRealBorder(pixels, size.width(), viewport.x(), viewport.y(), shifts);
        for (int line = viewport.y(); line < viewport.y() + viewport.height(); line++)
        {
            for (int x = 0; x < viewport.x(); x++)
            {
                assertEquals(0, pixels[line * size.width() + x] & 0xFFFFFF, "left of the window at " + x);
            }
            for (int x = viewport.x() + viewport.width(); x < size.width(); x++)
            {
                assertEquals(0, pixels[line * size.width() + x] & 0xFFFFFF, "right of the window at " + x);
            }
        }
    }

    /**
     * Test the borders of the risen water in two views side by side: the outer edge of the first view shows the
     * columns of the picture left of it; the edge between the views keeps its edge pixel, drawn by each view alone.
     *
     * @throws IOException If a frame cannot be written.
     */
    @Test
    void testSplitBorder() throws IOException
    {
        final ViewSize size = ViewMode.ORIGINAL.size(ORIGINAL_WIDTH, ORIGINAL_HEIGHT);
        final List<PlayerView> views = PlayTouch.split(size, 2);
        final int[] shifts = new int[ORIGINAL_HEIGHT];
        final int[] pixels = pixels(draw(RISEN_STEPS, size, views, shifts));
        write(pixels, size, "7-1-split.png");
        assertEquals(PlayDrawing.GUARD, views.get(0).getGuardLeft());
        assertEquals(0, views.get(0).getGuardRight());
        assertEquals(0, views.get(1).getGuardLeft());
        assertEquals(PlayDrawing.GUARD, views.get(1).getGuardRight());
        assertRealBorder(pixels, size.width(), 0, 0, shifts);
    }

    /**
     * Check the left border of a view under the risen water: most lines shifted to the right show other pixels than
     * the first column of the view repeated.
     *
     * @param pixels The pixels of the frame.
     * @param width The width of the frame.
     * @param left The left of the view in the frame.
     * @param top The top of the view in the frame.
     * @param shifts The shift of each line of the view.
     */
    private static void assertRealBorder(int[] pixels, int width, int left, int top, int[] shifts)
    {
        int shifted = 0;
        int real = 0;
        for (int line = BORDER_FIRST; line < BORDER_END; line++)
        {
            final int shift = shifts[line];
            if (shift > 0)
            {
                shifted++;
                final int start = (top + line) * width + left;
                final int edge = pixels[start + shift];
                boolean repeated = true;
                for (int x = 0; x < shift; x++)
                {
                    repeated &= pixels[start + x] == edge;
                }
                if (!repeated)
                {
                    real++;
                }
            }
        }
        final int lines = shifted;
        final int shown = real;
        assertTrue(lines > (BORDER_END - BORDER_FIRST) / 2, () -> "Lines shifted " + lines);
        assertTrue(shown > lines / 2, () -> "Lines with real pixels " + shown + " of " + lines);
    }
}
