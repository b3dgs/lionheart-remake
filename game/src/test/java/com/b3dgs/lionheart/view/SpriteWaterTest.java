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
package com.b3dgs.lionheart.view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.LinePalette;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordedCommand;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * Test the colours of the sprites by line of the screen (formats/copper.md, "Water", "Colours under the surface"):
 * the hero keeps his colours above the water and takes them changed by the fade under it ({@link SpriteWater}); the
 * objects take the registers of the tiles ({@link ActorSheets#getSlots(int[], int[])}).
 */
final class SpriteWaterTest
{
    /** Height of the frame. */
    private static final int FRAME = 240;
    /** First line of the frame under the water. */
    private static final int WATER = 150;
    /** Fade of the water of the swamps: -5, -0, -1. */
    private static final int FADE = 0x7501;
    /** Capacity of the buffer. */
    private static final int CAPACITY = 64;
    /** A picture of the hero. */
    private static final int PICTURE = 11;

    /**
     * Test the palette of the hero: his colours above the water line, the same faded from it down, on every line.
     */
    @Test
    void testHeroPalette()
    {
        final Resources resources = Game.createResources();
        final RecordingBackend backend = new RecordingBackend();
        final ImageCache cache = new ImageCache(resources, backend);
        try (HeroSprites sprites = new HeroSprites(resources, cache, new SheetGroup(cache));
             SpriteWater water = sprites.createWater(backend, FADE, FRAME))
        {
            final int[] colors = sprites.getColors();
            assertTrue(colors.length > 0);
            water.update(WATER);
            final LinePalette palette = water.getPalette();
            assertEquals(colors.length, palette.getColorCount());
            for (int line = 0; line < FRAME; line++)
            {
                for (int k = 0; k < colors.length; k++)
                {
                    final int expected = line < WATER ? colors[k] : ThemeColor.fade(colors[k], FADE);
                    assertEquals(expected, palette.getColor(line, k) & StagePicture.RGB, "Line " + line);
                }
            }
            assertNotEquals(colors[colors.length - 1], ThemeColor.fade(colors[colors.length - 1], FADE));

            water.update(FRAME);
            for (int k = 0; k < colors.length; k++)
            {
                assertEquals(colors[k], palette.getColor(FRAME - 1, k) & StagePicture.RGB);
            }
        }
    }

    /**
     * Test the drawing of the hero with the water: the body is drawn with the line palette of the view and the index
     * map of his colours, without it as it is.
     */
    @Test
    void testHeroDrawn()
    {
        final Resources resources = Game.createResources();
        final RecordingBackend backend = new RecordingBackend();
        final ImageCache cache = new ImageCache(resources, backend);
        final CommandBuffer commands = new CommandBuffer(FRAME, FRAME, CAPACITY);
        try (HeroSprites sprites = new HeroSprites(resources, cache, new SheetGroup(cache));
             SpriteWater water = sprites.createWater(backend, FADE, FRAME))
        {
            water.update(WATER);
            sprites.render(commands, 0, 100.0, 160.0, PICTURE, true, 1, PICTURE, StagePicture.LAYER_HERO, water);
            sprites.render(commands, 100.0, 160.0, PICTURE, true, 1, HeroSprites.NO_TRAIL, StagePicture.LAYER_HERO);
            backend.present(commands);
            final List<RecordedCommand> frame = backend.getLastFrame();
            assertEquals(3, frame.size());
            for (int i = 0; i < 2; i++)
            {
                assertEquals(water.getPalette().getHandle(), frame.get(i).getLinePalette());
                assertEquals(water.getPalette().getColorCount(),
                             backend.getIndexMap(frame.get(i).getIndexMap()).colors());
            }
            assertEquals(CommandBuffer.NO_RASTER, frame.get(2).getIndexMap());
        }
    }

    /**
     * Test the slots of the objects: the lowest register of their colour, 0 for the register 0, a colour of no
     * register and a transparent pixel.
     */
    @Test
    void testActorSlots()
    {
        final int[] registers =
        {
            0x001155, 0xCCCCCC, 0x669944, 0x446622, 0x669944, 0x000000
        };
        final int[] pixels =
        {
            0, 0xFF001155, 0xFFCCCCCC, 0xFF669944, 0xFF446622, 0xFF000000, 0xFF123456, 0x00669944
        };
        assertArrayEquals(new byte[]
        {
            0, 0, 1, 2, 3, 5, 0, 0
        }, ActorSheets.getSlots(pixels, registers));
    }
}
