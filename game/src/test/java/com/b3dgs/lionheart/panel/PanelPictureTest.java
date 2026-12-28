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
package com.b3dgs.lionheart.panel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Canvas;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.StringTableBuilder;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngDecoder;
import com.b3dgs.lionengine.platform.awt.AwtSurface;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.FrameSource;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.ViewMode;

/**
 * Test the panel drawn in the original view of 280 pixels, laid out as the play does with the view mode of the game:
 * the face and the lives of the right group are on it, at their place in the original (the panel of
 * {@code original/screenshots/stage1_start.png}).
 */
final class PanelPictureTest
{
    /** Width of the original view. */
    private static final int WIDTH = 280;
    /** Height of the original view. */
    private static final int HEIGHT = 208;
    /** Capacity of the buffer of the frame. */
    private static final int CAPACITY = 1024;
    /** The pictures of the panel, in the resources of the module. */
    private static final Path PANEL = Path.of("src", "main", "resources", "panel");
    /** Screenshot of the start of 1_1, PAL with borders, two pixels by pixel of the view. */
    private static final Path SCREENSHOT = Path.of("..", "original", "screenshots", "stage1_start.png");
    /** Column of the view in the screenshot, in pixels of the view. */
    private static final int SCREENSHOT_X = 40;
    /** Line of the view in the screenshot, in pixels of the view. */
    private static final int SCREENSHOT_Y = 38;
    /** Largest mean difference of a channel between the face and the one of the screenshot (11.3 measured). */
    private static final double FACE_TOLERANCE = 16.0;
    /** Mask of a colour channel. */
    private static final int CHANNEL = 0xFF;
    /** Bits of a colour channel. */
    private static final int CHANNEL_BITS = 8;
    /** Number of the channels compared. */
    private static final int CHANNELS = 3;
    /** Shift of the alpha. */
    private static final int ALPHA = 24;
    /** Mask of the colour, without the alpha. */
    private static final int RGB = 0xFFFFFF;
    /** Colour 16 of the panel palette, {@code $444}, the colour of the index 0 of the hearts, never shown. */
    private static final int REGISTER_16 = 0x444444;
    /** Cell of the empty slot in the sheet of the hearts (hud-text.md, "The hearts", type 2). */
    private static final int EMPTY_HEART = 2;
    /** Column of the frame that the panel does not cover, between the crystals and the face. */
    private static final int FREE_X = 150;
    /** Height of a digit. */
    private static final int DIGIT_HEIGHT = 16;
    /** The texts. */
    private static final StringTable STRINGS = new StringTableBuilder("en").put(Panel.PAUSE, "PAUSE")
                                                                          .put(Panel.OK_TO, "OK TO")
                                                                          .put(Panel.QUIT, "QUIT?")
                                                                          .build();

    /**
     * Read a picture.
     * 
     * @param file The file.
     * @return The pixels.
     * @throws IOException If the file cannot be read.
     */
    private static PixelBuffer read(Path file) throws IOException
    {
        try (InputStream input = Files.newInputStream(file))
        {
            return new PngDecoder().decode(input);
        }
    }

    /**
     * Read a cell of a sheet, whose cells go from left to right then from top to bottom.
     * 
     * @param file The file.
     * @param cell The cell.
     * @param width The width of a cell.
     * @param height The height of a cell.
     * @return The pixels of the cell.
     * @throws IOException If the file cannot be read.
     */
    private static PixelBuffer readCell(Path file, int cell, int width, int height) throws IOException
    {
        final PixelBuffer sheet = read(file);
        final int columns = sheet.getWidth() / width;
        final int left = cell % columns * width;
        final int top = cell / columns * height;
        final PixelBuffer picture = new PixelBuffer(width, height);
        for (int j = 0; j < height; j++)
        {
            for (int i = 0; i < width; i++)
            {
                picture.setPixel(i, j, sheet.getPixel(left + i, top + j));
            }
        }
        return picture;
    }

    /**
     * Read a digit of the panel.
     * 
     * @param digit The digit.
     * @return The pixels of the digit.
     * @throws IOException If the file cannot be read.
     */
    private static PixelBuffer readDigit(int digit) throws IOException
    {
        return readCell(PANEL.resolve("digits.png"), digit, PanelLayout.DIGIT_WIDTH, DIGIT_HEIGHT);
    }

    /**
     * Draw the panel of a new game in the original view.
     * 
     * @param layout The layout.
     * @return The pixels of the frame, ARGB.
     */
    private static int[] draw(PanelLayout layout)
    {
        final HeadlessPlatform platform = new HeadlessPlatform(WIDTH, HEIGHT, Game.display(), new Log().getSink());
        final Canvas canvas = new Canvas();
        platform.setCapability(AwtSurface.class, () -> canvas);
        final AwtRenderBackend backend = new AwtRenderBackend(platform);
        platform.attach(backend);
        final Resources resources = Game.createResources();
        final ImageCache cache = new ImageCache(resources, backend.getTextureStore());
        try (PanelView view = new PanelView(cache, resources))
        {
            final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, CAPACITY);
            view.render(commands, new Panel(Stock.createNewGame(), STRINGS), layout, 0, 0);
            backend.present(commands);
            final int[] pixels = new int[WIDTH * HEIGHT];
            backend.capture(FrameSource.LOGICAL, pixels);
            return pixels;
        }
    }

    /**
     * Count the opaque pixels of a picture that the frame does not show at a place.
     * 
     * @param pixels The frame.
     * @param picture The picture.
     * @param x The column of the picture in the frame.
     * @param y The line of the picture in the frame.
     * @return The number of pixels that differ.
     */
    private static int missing(int[] pixels, PixelBuffer picture, int x, int y)
    {
        int missing = 0;
        for (int j = 0; j < picture.getHeight(); j++)
        {
            for (int i = 0; i < picture.getWidth(); i++)
            {
                final int pixel = picture.getPixel(i, j);
                if (pixel >>> ALPHA != 0 && pixels[(y + j) * WIDTH + x + i] != pixel)
                {
                    missing++;
                }
            }
        }
        return missing;
    }

    /**
     * Test the face and the lives in the original view, with the layout of the view mode of the game: they are drawn
     * whole, at their place of the original.
     * 
     * @throws IOException If a picture cannot be read.
     */
    @Test
    void testRightGroupInOriginalView() throws IOException
    {
        final PanelLayout layout = PanelLayout.of(Game.VIEW, WIDTH);
        assertEquals(PanelLayout.FACE_X, layout.getFaceX());
        assertEquals(PanelLayout.LIVES_TENS_X, layout.getLivesX());
        assertTrue(layout.getLivesX() + 2 * PanelLayout.DIGIT_WIDTH <= WIDTH);

        final int[] pixels = draw(layout);
        final PixelBuffer face = read(PANEL.resolve("face.png"));
        assertEquals(0, missing(pixels, face, PanelLayout.FACE_X, PanelLayout.TOP));
        assertEquals(0, missing(pixels, readDigit(0), PanelLayout.LIVES_TENS_X, PanelLayout.TOP));
        assertEquals(0,
                     missing(pixels,
                             readDigit(Stock.LIVES_NEW_GAME),
                             PanelLayout.LIVES_TENS_X + PanelLayout.DIGIT_WIDTH,
                             PanelLayout.TOP));
    }

    /**
     * Test the face against the panel of the original: same place, colours close to those of the emulator.
     * 
     * @throws IOException If a picture cannot be read.
     */
    @Test
    void testFaceAsOriginal() throws IOException
    {
        final int[] pixels = draw(PanelLayout.of(ViewMode.ORIGINAL, WIDTH));
        final PixelBuffer face = read(PANEL.resolve("face.png"));
        final PixelBuffer screenshot = read(SCREENSHOT);
        long difference = 0;
        int compared = 0;
        for (int j = 0; j < face.getHeight(); j++)
        {
            for (int i = 0; i < face.getWidth(); i++)
            {
                if (face.getPixel(i, j) >>> ALPHA != 0)
                {
                    final int x = PanelLayout.FACE_X + i;
                    final int y = PanelLayout.TOP + j;
                    final int drawn = pixels[y * WIDTH + x];
                    final int original = screenshot.getPixel(2 * (SCREENSHOT_X + x), 2 * (SCREENSHOT_Y + y));
                    for (int c = 0; c < CHANNELS; c++)
                    {
                        final int shift = c * CHANNEL_BITS;
                        difference += Math.abs((drawn >> shift & CHANNEL) - (original >> shift & CHANNEL));
                    }
                    compared++;
                }
            }
        }
        final double mean = difference / (double) (compared * CHANNELS);
        assertTrue(compared > 0 && mean <= FACE_TOLERANCE, () -> "Mean difference " + mean);
    }

    /**
     * Test the digits against the panel of the original (hud-text.md, "Digits"): the tens of the lives, a 0, drawn with
     * the colours of the screenshot, {@code $000 $888 $ccc}, value 0 transparent.
     * 
     * @throws IOException If a picture cannot be read.
     */
    @Test
    void testDigitsAsOriginal() throws IOException
    {
        final PanelLayout layout = PanelLayout.of(ViewMode.ORIGINAL, WIDTH);
        final int[] pixels = draw(layout);
        final PixelBuffer digit = readDigit(0);
        final PixelBuffer screenshot = read(SCREENSHOT);
        final int background = pixels[PanelLayout.TOP * WIDTH + FREE_X];
        int opaque = 0;
        for (int j = 0; j < DIGIT_HEIGHT; j++)
        {
            for (int i = 0; i < PanelLayout.DIGIT_WIDTH; i++)
            {
                final int x = layout.getLivesX() + i;
                final int y = PanelLayout.TOP + j;
                final int drawn = pixels[y * WIDTH + x] & RGB;
                if (digit.getPixel(i, j) >>> ALPHA != 0)
                {
                    final int original = screenshot.getPixel(2 * (SCREENSHOT_X + x), 2 * (SCREENSHOT_Y + y)) & RGB;
                    assertEquals(original, drawn, "Digit pixel " + i + ", " + j);
                    opaque++;
                }
                else
                {
                    assertEquals(background & RGB, drawn, "Transparent digit pixel " + i + ", " + j);
                }
            }
        }
        assertTrue(opaque > 0);
        assertEquals(0xCCCCCC, pixels[(PanelLayout.TOP + 3) * WIDTH + layout.getLivesX() + 4] & RGB);
    }

    /**
     * Test an empty heart against the panel of the original (hud-text.md, "The hearts"): slot 4 of a new game, its
     * outline as in the screenshot, its inside transparent, where the original shows the playfield and not the colour
     * 16.
     * 
     * @throws IOException If a picture cannot be read.
     */
    @Test
    void testEmptyHeartAsOriginal() throws IOException
    {
        final int[] pixels = draw(PanelLayout.of(ViewMode.ORIGINAL, WIDTH));
        final PixelBuffer heart = readCell(PANEL.resolve("hearts.png"),
                                           EMPTY_HEART,
                                           PanelLayout.HEART_SIZE,
                                           PanelLayout.HEART_SIZE);
        final PixelBuffer screenshot = read(SCREENSHOT);
        final int background = pixels[PanelLayout.TOP * WIDTH + FREE_X] & RGB;
        int transparent = 0;
        for (int j = 0; j < PanelLayout.HEART_SIZE; j++)
        {
            for (int i = 0; i < PanelLayout.HEART_SIZE; i++)
            {
                final int x = PanelLayout.HEARTS_X + i;
                final int y = PanelLayout.TOP + PanelLayout.HEART_SIZE + j;
                final int drawn = pixels[y * WIDTH + x] & RGB;
                final int original = screenshot.getPixel(2 * (SCREENSHOT_X + x), 2 * (SCREENSHOT_Y + y)) & RGB;
                if (heart.getPixel(i, j) >>> ALPHA != 0)
                {
                    assertEquals(original, drawn, "Outline pixel " + i + ", " + j);
                }
                else
                {
                    assertEquals(background, drawn, "Inside pixel " + i + ", " + j);
                    assertNotEquals(REGISTER_16, original, "Original inside pixel " + i + ", " + j);
                    transparent++;
                }
            }
        }
        assertTrue(transparent > 0);
    }
}
