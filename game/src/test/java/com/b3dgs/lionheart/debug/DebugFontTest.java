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
package com.b3dgs.lionheart.debug;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test {@link DebugFont}: the font of the panel with its small letters.
 */
final class DebugFontTest
{
    /**
     * Test that each letter of the texts of the statistics has a glyph, a small one that of its capital.
     */
    @Test
    void testSmallLetters()
    {
        final Resources resources = Game.createResources();
        final SheetGroup group = new SheetGroup(new ImageCache(resources, new RecordingBackend()));
        final BitmapFont font = DebugFont.load(resources, group);
        for (char letter = 'a'; letter <= 'z'; letter++)
        {
            assertNotEquals(BitmapFont.NO_GLYPH, font.getGlyph(letter));
            assertEquals(font.getAdvance(Character.toUpperCase(letter)), font.getAdvance(letter));
        }
        group.release();
    }

    /**
     * Test the lines added: the rectangle of the capital, none for a capital that the file has not.
     */
    @Test
    void testLines()
    {
        assertEquals("char id=65 x=1 y=2\nchar id=97 x=1 y=2\n", DebugFont.addSmallLetters("char id=65 x=1 y=2"));
        assertEquals("char id=33 x=1\n", DebugFont.addSmallLetters("char id=33 x=1\n"));
    }
}
