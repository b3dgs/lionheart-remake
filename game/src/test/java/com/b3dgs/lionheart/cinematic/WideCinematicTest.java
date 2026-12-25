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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Canvas;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.platform.awt.AwtSurface;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.FrameSource;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionheart.cinematic.effect.EffectFilter;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.strings.Strings;

/**
 * Test the intro and the extro in a frame wider than the screen of the original: the scenes whose pictures go on at the
 * sides fill it, with the picture of the original in the middle; the others keep black sides.
 */
final class WideCinematicTest
{
    /** Width of the screen of the original. */
    private static final int WIDTH = 320;
    /** Width of the widest frame. */
    private static final int WIDE = 426;
    /** Height of the frame. */
    private static final int HEIGHT = 240;
    /** Mask of the colour of a pixel. */
    private static final int RGB = 0xFFFFFF;

    /**
     * Draw a frame of a cinematic on the CPU and read it.
     * 
     * @param extro {@code true} for the extro without the amulet, {@code false} for the intro.
     * @param width The width of the frame.
     * @param frame The frame of the recording.
     * @return The pixels of the frame.
     */
    private static int[] pixels(boolean extro, int width, int frame)
    {
        final HeadlessPlatform platform = new HeadlessPlatform(width, HEIGHT, Game.display(), new Log().getSink());
        final Canvas canvas = new Canvas();
        platform.setCapability(AwtSurface.class, () -> canvas);
        final AwtRenderBackend renderer = new AwtRenderBackend(platform);
        EffectFilter.register(renderer);
        platform.attach(renderer);
        final CinematicPlayer player = player(extro, CinematicOptions.of(false, width));
        Intro.until(player, frame);
        final PictureTable pictures = extro ? Extro.PICTURES : Intro.PICTURES;
        final CommandBuffer commands = new CommandBuffer(width, HEIGHT, 4096);
        try (CinematicDrawing drawing = new CinematicDrawing(Intro.RESOURCES,
                                                             renderer.getTextureStore(),
                                                             pictures,
                                                             HEIGHT,
                                                             null))
        {
            drawing.render(commands,
                           player.getShot(),
                           Strings.load(Intro.RESOURCES, Strings.REFERENCE),
                           width);
            renderer.present(commands);
        }
        final int[] pixels = new int[width * HEIGHT];
        renderer.capture(FrameSource.LOGICAL, pixels);
        return pixels;
    }

    /**
     * Create a player.
     * 
     * @param extro {@code true} for the extro without the amulet, {@code false} for the intro.
     * @param options What the remake adds.
     * @return The player.
     */
    private static CinematicPlayer player(boolean extro, CinematicOptions options)
    {
        return extro ? new CinematicPlayer(Extro.FILE,
                                           Extro.PICTURES,
                                           1L,
                                           Set.of(Extro.NO_AMULET),
                                           Extro.CREDITS,
                                           options)
                     : new CinematicPlayer(Intro.FILE, Intro.PICTURES, 1L, Set.of(), Credits.NONE, options);
    }

    /**
     * Get columns of a frame.
     * 
     * @param pixels The pixels of the frame.
     * @param width The width of the frame.
     * @param from The first column.
     * @param count The number of columns.
     * @return The colours, line by line.
     */
    private static int[] columns(int[] pixels, int width, int from, int count)
    {
        final int[] columns = new int[count * HEIGHT];
        for (int y = 0; y < HEIGHT; y++)
        {
            for (int x = 0; x < count; x++)
            {
                columns[y * count + x] = pixels[y * width + from + x] & RGB;
            }
        }
        return columns;
    }

    /**
     * Count the lit pixels of columns.
     * 
     * @param columns The colours.
     * @return The pixels that are not black.
     */
    private static int lit(int[] columns)
    {
        int count = 0;
        for (final int color : columns)
        {
            if (color != 0)
            {
                count++;
            }
        }
        return count;
    }

    /**
     * Test the scenes that fill the frame with the picture of the original kept in its middle: the corridor when a
     * pillar passes, the sky of the fortress and the plain, whose lines go on at the left at the first passes too.
     * 
     * @param extro {@code true} for the extro.
     * @param frame The frame of the recording.
     * @param sides {@code true} if both sides are lit on most lines.
     */
    @ParameterizedTest
    @CsvSource({"false, 3300, false", "true, 100, true", "true, 300, true", "true, 1280, true", "true, 1400, true"})
    void testFilledAround(boolean extro, int frame, boolean sides)
    {
        final int[] wide = pixels(extro, WIDE, frame);
        final int margin = (WIDE - WIDTH) / 2;
        assertArrayEquals(columns(pixels(extro, WIDTH, frame), WIDTH, 0, WIDTH), columns(wide, WIDE, margin, WIDTH));
        assertTrue(lit(columns(wide, WIDE, margin + WIDTH, margin)) > 0);
        if (sides)
        {
            assertTrue(lit(columns(wide, WIDE, 0, 8)) > 8 * 100);
            assertTrue(lit(columns(wide, WIDE, WIDE - 8, 8)) > 8 * 100);
        }
    }

    /**
     * Get the part of the landscape that holds its column at the left of the screen, or the first after it.
     * 
     * @param player The player.
     * @return The first picture of the shot.
     */
    private static Draw landscape(CinematicPlayer player)
    {
        final Draw landscape = player.getShot().getDraws().get(0);
        assertEquals("landscape", landscape.name());
        return landscape;
    }

    /**
     * Test the scroll of the landscape by step, in every width: the column at the left of the screen of the original
     * is the one of the original, one pixel every second step without a longer or a shorter one, up to the wall.
     * 
     * @param width The width of the frame.
     */
    @ParameterizedTest
    @ValueSource(ints = {WIDTH, 384, WIDE})
    void testLandscapeScroll(int width)
    {
        final CinematicPlayer player = player(false, CinematicOptions.of(false, width));
        final int start = 234 + 438;
        Intro.until(player, 240);
        while (player.getFrame() < start + 1450)
        {
            final Draw landscape = landscape(player);
            final int frame = player.getFrame();
            final int expected = frame < start ? 0 : (frame - start + 2) / 2;
            assertEquals(expected, landscape.sx() - landscape.x(), () -> "Frame " + frame);
            player.step(false);
        }
    }

    /**
     * Test that the landscape fills the frame from the first step to the wall, in every width: its parts leave no
     * column out and read none out of the picture.
     * 
     * @param width The width of the frame.
     */
    @ParameterizedTest
    @ValueSource(ints = {WIDTH, 384, WIDE})
    void testLandscapeFills(int width)
    {
        final int margin = (width - WIDTH) / 2;
        final CinematicPlayer player = player(false, CinematicOptions.of(false, width));
        final int wall = 1508;
        for (int frame = 240; frame < 2200; frame++)
        {
            Intro.until(player, frame);
            assertEquals(margin, player.getShot().getMargin());
            final int opaque = wall - Math.max(0, frame - 234 - 438) + 71;
            for (int line = 0; line < 144; line += 4)
            {
                int left = WIDTH;
                int right = -margin;
                for (final Draw draw : player.getShot().getDraws())
                {
                    if ("landscape".equals(draw.name()) && line >= draw.y() && line < draw.y() + draw.height())
                    {
                        assertTrue(draw.sx() >= 0 && draw.sx() + draw.sw() <= 960, "Frame " + frame);
                        assertTrue(draw.x() <= right || draw.x() + draw.width() >= left, "Frame " + frame);
                        left = Math.min(left, draw.x());
                        right = Math.max(right, draw.x() + draw.width());
                    }
                }
                assertEquals(-margin, left, "Frame " + frame + ", line " + line);
                assertTrue(right >= Math.min(WIDTH + margin, opaque), "Frame " + frame + ", right " + right);
            }
        }
    }

    /**
     * Test the picture of the landscape in the wide frame: the picture of the original in the middle, but for the few
     * columns where what goes on before the first one ends, only as long as they are in the frame.
     * 
     * @param frame The frame of the recording.
     * @param joined The columns where the two may differ, from the left of the screen of the original.
     */
    @ParameterizedTest
    @CsvSource({"500, 18", "760, 0", "1300, 0", "1870, 0", "2000, 0"})
    void testLandscapePicture(int frame, int joined)
    {
        final int[] wide = pixels(false, WIDE, frame);
        final int margin = (WIDE - WIDTH) / 2;
        final int count = WIDTH - joined;
        assertArrayEquals(columns(pixels(false, WIDTH, frame), WIDTH, joined, count),
                          columns(wide, WIDE, margin + joined, count));
        assertTrue(lit(columns(wide, WIDE, 0, margin)) > margin * 25);
    }

    /**
     * Test the castle: the whole picture is shown when the frame has room for it, black beyond, and the ride leaves by
     * its right side.
     */
    @Test
    void testCastle()
    {
        final CinematicPlayer player = player(false, CinematicOptions.of(false, WIDE));
        for (final int frame : new int[] {4960, 5200, 5400})
        {
            Intro.until(player, frame);
            final Draw castle = player.getShot().getDraws().get(0);
            assertEquals(40, player.getShot().getMargin());
            assertEquals(-40, castle.x());
            assertEquals(0, castle.sx());
            assertEquals(400, castle.sw());
        }
        int right = 0;
        while (player.getShot().getDraws().size() > 1)
        {
            right = player.getShot().getDraws().get(1).x();
            player.step(false);
        }
        assertTrue(right >= WIDTH + 40);

        final CinematicPlayer narrower = player(false, CinematicOptions.of(false, 340));
        Intro.until(narrower, 4960);
        assertEquals(0, narrower.getShot().getDraws().get(0).sx());
        Intro.until(narrower, 5300);
        assertEquals(60, narrower.getShot().getDraws().get(0).sx());
        assertEquals(340, narrower.getShot().getDraws().get(0).sw());
    }

    /**
     * Test the scenes drawn for the screen of the original alone: the same picture in the middle, black at its sides,
     * from the first step where the armour covers the hall.
     * 
     * @param extro {@code true} for the extro.
     * @param frame The frame of the recording.
     * @param least The least lit pixels of the middle.
     */
    @ParameterizedTest
    @CsvSource({"false, 3782, 0", "false, 3900, 1000", "false, 4440, 1000", "false, 6000, 1000", "true, 2500, 1000",
        "true, 4400, 1000", "true, 6000, 1000"})
    void testStill(boolean extro, int frame, int least)
    {
        final int[] wide = pixels(extro, WIDE, frame);
        final int margin = (WIDE - WIDTH) / 2;
        final int[] middle = columns(wide, WIDE, margin, WIDTH);
        assertArrayEquals(columns(pixels(extro, WIDTH, frame), WIDTH, 0, WIDTH), middle);
        assertTrue(lit(middle) >= least);
        assertEquals(0, lit(columns(wide, WIDE, 0, margin)));
        assertEquals(0, lit(columns(wide, WIDE, margin + WIDTH, margin)));
    }

    /**
     * Test the options: the margin of a frame, none for the frame of the original or a narrower one, refused negative.
     */
    @Test
    void testOptions()
    {
        assertEquals(53, CinematicOptions.of(false, WIDE).margin());
        assertEquals(0, CinematicOptions.of(true, WIDTH).margin());
        assertEquals(0, CinematicOptions.of(true, 280).margin());
        assertThrows(IllegalArgumentException.class, () -> new CinematicOptions(false, -1));
    }
}
