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
import java.io.InputStream;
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
import com.b3dgs.lionengine.graphics.PngDecoder;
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
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.boss.phased.PhasedBoss;
import com.b3dgs.lionheart.actor.boss.phased.PhasedFight;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.PictureOptions;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Draw 7-2 with the renderer of the desktop: the start with the statue in the map and the figure on the throne in the
 * view of the original (280 x 208), the lava risen by the boss (116 pixels), the statue as an object, the demon, and
 * the wide view of 426 pixels on the map of 432 (requirement V2); the line of the lava drawn is the line of the play.
 * With the system property {@value StageFramesTest#FRAMES} naming a folder, the frames are written there as PNG, to put
 * beside {@code original/screenshots/stage13_start.png}.
 */
final class World7BossFramesTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** The stage file of 7-2. */
    private static final ResourceKey STAGE = new ResourceKey("worlds/world-7/levels/7-2/stage.json");
    /** Steps played before the frame of the start: the hero lands. */
    private static final int START_STEPS = 60;
    /** Most black share of a frame. */
    private static final double MOST_BLACK = 0.9;
    /** Width of the view of the original. */
    private static final int ORIGINAL_WIDTH = 280;
    /** Height of the view of the original. */
    private static final int ORIGINAL_HEIGHT = 208;
    /** Capacity of the buffer of the frame. */
    private static final int CAPACITY = 8192;
    /** Screenshot of the start of 7_2 on an emulator, PAL with borders, two pixels by pixel of the view. */
    private static final Path SCREENSHOT = Path.of("..", "original", "screenshots", "stage13_start.png");
    /** Column of the view in the screenshot, in pixels of the view. */
    private static final int SCREENSHOT_X = 49;
    /** Line of the view in the screenshot, in pixels of the view. */
    private static final int SCREENSHOT_Y = 21;
    /** Lines of the panel at the top of the view, left out: the crystals and the lives of the recording differ. */
    private static final int PANEL_LINES = 17;
    /** Box of the post left of the hero, left out: it rises out of the ground, the screenshot is from another step. */
    private static final int[] POST =
    {
        60, 96, 100, 144
    };
    /** Steps played before the frame compared with the screenshot: the hero stands, the red pulse is at rest. */
    private static final int REST_STEPS = 50;
    /** Colour of the register 11 of 7_2 on the screenshot, the red pulse at rest, RGB. */
    private static final int SCREENSHOT_RED = 0x110000;
    /** Least pixels of this colour on the screenshot: the red behind the trees. */
    private static final int LEAST_RED = 2500;
    /** Most share of the pixels that differ from the screenshot. */
    private static final double MOST_DIFFERENT = 0.001;
    /** The options of a picture to put beside the original: those by default, without the ambience of the remake. */
    private static final PictureOptions NO_AMBIENCE = new PictureOptions(false, true, false, false);
    /** Mask of the colour of a pixel. */
    private static final int RGB = 0xFFFFFF;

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
     * Strike what the fight needs to reach a state: the flyer by 200, the statue by a point each 20 steps.
     *
     * @param actors The actors.
     * @param steps The steps run.
     */
    private static void strike(Actors actors, int steps)
    {
        final PhasedFight fight = PhasedFight.get(actors);
        final long flyer = fight.getFlyer();
        if (fight.getState() == PhasedBoss.RISE && fight.getLava() >= PhasedBoss.LAVA_TOP && actors.exists(flyer))
        {
            actors.get(flyer).strike(200, Actor.RIGHT);
        }
        else if (fight.getState() == PhasedBoss.WAITING && actors.exists(fight.getStatue()) && steps % 20 == 0)
        {
            fight.hitStatue();
        }
    }

    /**
     * Create the drawing of a play.
     *
     * @param play The play.
     * @param cache The images.
     * @param group The sheets of the stage.
     * @param backend The renderer.
     * @param size The size of the view.
     * @param options The options of the picture.
     * @return The drawing.
     */
    private static PlayDrawing create(StagePlay play,
                                      ImageCache cache,
                                      SheetGroup group,
                                      AwtRenderBackend backend,
                                      ViewSize size,
                                      PictureOptions options)
    {
        play.getViews().getDrawnView(0).setPictureOptions(options);
        return new PlayDrawing(play, RESOURCES, cache, group, backend.getTextureStore(), size.height());
    }

    /**
     * Play 7-2 until a state and a number of steps in it, the hero kept alive and standing at a place, then draw.
     *
     * @param mode The view.
     * @param state The state of the fight to reach, {@link PhasedFight#NONE} to draw after the steps only.
     * @param after Steps played after the state is reached.
     * @param heroX The middle of the hero, pixels.
     * @param options The options of the picture.
     * @return The pixels of the frame, ARGB, and the line of the lava drawn last.
     */
    private static int[] draw(ViewMode mode, int state, int after, int heroX, PictureOptions options)
    {
        final ViewSize size = mode.size(ORIGINAL_WIDTH, ORIGINAL_HEIGHT);
        final AwtRenderBackend backend = backend(size);
        final ImageCache cache = new ImageCache(RESOURCES, backend.getTextureStore());
        final SheetGroup group = new SheetGroup(cache);
        try (StagePlay play = new StagePlay(RESOURCES,
                                            group,
                                            new StageStart(STAGE, StageStart.NORMAL, 1.0, LevelProgress.NO_ORDER, false),
                                            Actions.createPlayers(1),
                                            PlayTouch.split(size, 1),
                                            Strings.load(RESOURCES, Strings.REFERENCE));
             PlayDrawing drawing = create(play, cache, group, backend, size, options))
        {
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            final Actors actors = play.getActors();
            int steps = 0;
            int left = after;
            while (left > 0 && steps < 5000)
            {
                play.getStock(0).setHitPoints(4);
                strike(actors, steps);
                if (play.step(inputs))
                {
                    drawing.step();
                }
                if (steps == START_STEPS)
                {
                    play.place(0, heroX / 16.0, play.getPlace(0).getY() - play.getPlace(0).getHeight() / 2.0);
                }
                if (state == PhasedFight.NONE || PhasedFight.get(actors).getState() == state)
                {
                    left--;
                }
                steps++;
            }
            final WaterLine line = WaterLine.get(actors);
            assertEquals(line.getRealLine(), drawing.getPicture(0).getWater().getLine(), "the line of the play is drawn");
            final CommandBuffer commands = new CommandBuffer(size.width(), size.height(), CAPACITY);
            drawing.render(commands, 1.0);
            backend.present(commands);
            final int[] pixels = new int[size.width() * size.height()];
            backend.capture(FrameSource.LOGICAL, pixels);
            return pixels;
        }
    }

    /**
     * Draw a frame, write it and check it is not black.
     *
     * @param mode The view.
     * @param state The state to reach.
     * @param after The steps after it.
     * @param name The name of the file.
     * @throws IOException If a frame cannot be written.
     */
    private static void check(ViewMode mode, int state, int after, String name) throws IOException
    {
        final int[] pixels = draw(mode, state, after, 120, PictureOptions.DEFAULT);
        write(pixels, mode.size(ORIGINAL_WIDTH, ORIGINAL_HEIGHT), name);
        assertTrue(black(pixels) < MOST_BLACK, () -> name + " black " + black(pixels));
    }

    /**
     * Tell whether a pixel of the view is left out of the comparison with the screenshot.
     *
     * @param x The column.
     * @param y The line.
     * @return {@code true} in the panel and the box of the post.
     */
    private static boolean isLeftOut(int x, int y)
    {
        return y < PANEL_LINES || x >= POST[0] && y >= POST[1] && x < POST[2] && y < POST[3];
    }

    /**
     * Test the start of 7-2 against the screenshot of the emulator {@code original/screenshots/stage13_start.png}, pixel
     * by pixel, the camera and the hero at the same place: the panel and the rising post left out, at most 0.1 % of the
     * other pixels differ. The red of the register 11, that pulses, is {@code 100} on the screenshot, its rest: it is
     * compared as the other colours ({@code com.b3dgs.lionheart.theme.ThemePulse}). Without the embers, that the original
     * has not.
     *
     * @throws IOException If the screenshot cannot be read.
     */
    @Test
    void testScreenshot() throws IOException
    {
        final PixelBuffer screenshot;
        try (InputStream input = Files.newInputStream(SCREENSHOT))
        {
            screenshot = new PngDecoder().decode(input);
        }
        final int[] pixels = draw(ViewMode.ORIGINAL, PhasedFight.NONE, REST_STEPS, 120, NO_AMBIENCE);
        int red = 0;
        int compared = 0;
        int different = 0;
        for (int y = 0; y < ORIGINAL_HEIGHT; y++)
        {
            for (int x = 0; x < ORIGINAL_WIDTH; x++)
            {
                if (!isLeftOut(x, y))
                {
                    final int original = screenshot.getPixel(2 * (SCREENSHOT_X + x), 2 * (SCREENSHOT_Y + y)) & RGB;
                    final int remake = pixels[y * ORIGINAL_WIDTH + x] & RGB;
                    red += original == SCREENSHOT_RED && remake == SCREENSHOT_RED ? 1 : 0;
                    compared++;
                    different += original != remake ? 1 : 0;
                }
            }
        }
        final int same = red;
        assertTrue(same > LEAST_RED, () -> same + " pixels of the red");
        final int count = different;
        final int all = compared;
        assertTrue(count <= MOST_DIFFERENT * all, () -> count + " of " + all + " pixels differ");
    }

    /**
     * Test the frames of 7-2: the start, the lava risen, the statue, the demon, the wide view; each less than 90 %
     * black.
     *
     * @throws IOException If a frame cannot be written.
     */
    @Test
    void testFrames() throws IOException
    {
        check(ViewMode.ORIGINAL, PhasedFight.NONE, REST_STEPS, "7-2-start.png");
        check(ViewMode.ORIGINAL, PhasedBoss.RISE, 230, "7-2-lava.png");
        check(ViewMode.ORIGINAL, PhasedBoss.WAITING, 120, "7-2-statue.png");
        check(ViewMode.ORIGINAL, PhasedBoss.WALK, 40, "7-2-demon.png");
        check(ViewMode.WIDE, PhasedFight.NONE, START_STEPS, "7-2-wide.png");
    }
}
