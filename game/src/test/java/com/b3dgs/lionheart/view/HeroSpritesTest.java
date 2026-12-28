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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.FrameEntries;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test {@link HeroFrames} and {@link HeroSprites}: the shift of a mirrored picture read from the converted table, the
 * hero and his trail drawn at the pivot, mirrored when he looks left.
 */
final class HeroSpritesTest
{
    /** A picture of the table whose mirrored picture is shifted. */
    private static final int SHIFTED = 12;
    /** Its shift. */
    private static final int SHIFT = 2;
    /** A picture where he hangs, in the other sheet. */
    private static final int HANGING = 23;
    /** A picture with a sword trail. */
    private static final int TRAILED = 56;
    /** Size of the frame. */
    private static final int SIZE = 320;
    /** Capacity of the buffer. */
    private static final int CAPACITY = 64;

    /**
     * Test the converted table: the shift of a mirrored picture, 0 out of the table.
     */
    @Test
    void testFrames()
    {
        final HeroFrames frames = HeroFrames.load(Game.createResources());

        assertEquals(SHIFT, frames.get(SHIFTED).mirror());
        assertEquals(HeroFrames.NO_CELL, frames.get(SHIFTED).trailCell());
        assertTrue(frames.get(HANGING).hanging());
        assertTrue(frames.get(TRAILED).trailCell() >= 0);
        assertFalse(frames.get(TRAILED).hanging());
        assertEquals(HeroFrames.Picture.NONE, frames.get(-1));
        assertEquals(HeroFrames.Picture.NONE, frames.get(0));
        assertEquals(HeroFrames.Picture.NONE, frames.get(Integer.MAX_VALUE));
        assertEquals("lionheart.hero-frames", HeroFrames.FORMAT);
    }

    /**
     * Test that a table breaking its schema is refused.
     */
    @Test
    void testFramesRefused()
    {
        final String text = """
            {"format": "lionheart.hero-frames", "version": 2, "heroToPivot": 18,
             "frames": [{"picture": 1, "sheet": "hero-hang", "cell": 4, "file": "f", "columns": 2, "height": 59, "x": {"left": 0, "right": 0},
                         "y": 0, "mirror": 3, "trails": []%s}]}
            """;
        assertEquals(new HeroFrames.Picture(true, 4, HeroFrames.NO_CELL, 3),
                     HeroFrames.read(new JsonReader().read(text.formatted(""), "frames")).get(1));
        final JsonValue other = new JsonReader().read(text.formatted(", \"other\": 1"), "frames");
        assertThrows(DefinitionException.class, () -> HeroFrames.read(other));
    }

    /**
     * Test the drawing: the body, then the trail, at the pivot, mirrored to the left with the shift of the table.
     */
    @Test
    void testRender()
    {
        final Resources resources = Game.createResources();
        final RecordingBackend backend = new RecordingBackend();
        final ImageCache cache = new ImageCache(resources, backend);
        final CommandBuffer commands = new CommandBuffer(SIZE, SIZE, CAPACITY);
        try (HeroSprites sprites = new HeroSprites(resources, cache, new SheetGroup(cache)))
        {
            sprites.render(commands, 100.0, 120.0, 11, true, 1, HeroSprites.NO_TRAIL, StagePicture.LAYER_HERO);
            assertEquals(1, commands.size());
            assertEquals(StagePicture.LAYER_HERO, FrameEntries.drawn(commands).get(0).getLayer());
            assertEquals(1.0F, FrameEntries.drawn(commands).get(0).getScaleX());

            commands.clear();
            sprites.render(commands, 100.0, 120.0, SHIFTED, false, 4, TRAILED, StagePicture.LAYER_HERO);
            assertEquals(2, commands.size());
            assertEquals(-1.0F, FrameEntries.drawn(commands).get(0).getScaleX());

            commands.clear();
            sprites.render(commands, 100.0, 120.0, HANGING, true, 1, SHIFTED, StagePicture.LAYER_HERO);
            assertEquals(1, commands.size(), "a picture without trail");

            commands.clear();
            sprites.render(commands, 100.0, 120.0, -1, true, 1, HeroSprites.NO_TRAIL, StagePicture.LAYER_HERO);
            assertEquals(0, commands.size());
        }
    }
}
