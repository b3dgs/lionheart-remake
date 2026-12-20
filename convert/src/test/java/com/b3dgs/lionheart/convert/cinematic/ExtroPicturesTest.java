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
package com.b3dgs.lionheart.convert.cinematic;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.picture.IndexedPicture;

/**
 * Test the conversion of the extro: its pictures, the darkened hall, the colours of each line of the plain and the
 * credits (specs/cinematics.md 9 to 11).
 */
final class ExtroPicturesTest
{
    /** The original material. */
    private static final Path ORIGINAL = Path.of("..", "original");

    /**
     * Test the darkening: the entry nearest to half each colour, half of a component c being (c + 1) &gt;&gt; 1, the
     * first entry winning a tie (11.3).
     */
    @Test
    void testDarken()
    {
        final int[] palette =
        {
            0x000, 0xEEE, 0x777, 0x888, 0x400
        };
        assertArrayEquals(new int[]
        {
            0, 2, 2, 2, 0
        }, PictureEffects.darken(palette));
    }

    /**
     * Test the colours of each line: numbered from 0 in the order of the palette, at most 8.
     */
    @Test
    void testLines()
    {
        final IndexedPicture picture = new IndexedPicture(3, 2, new int[11], 10);
        picture.set(0, 0, 7);
        picture.set(1, 0, 2);
        picture.set(2, 0, 7);
        picture.set(0, 1, 9);
        picture.set(1, 1, 9);
        picture.set(2, 1, 10);
        final int[] palette =
        {
            0, 1, 2, 3, 4, 5, 6, 7, 8, 9
        };
        final int[][] lines = PictureEffects.numberLines(picture, palette);
        assertArrayEquals(new int[]
        {
            2, 7, 0, 0, 0, 0, 0, 0
        }, lines[0]);
        assertArrayEquals(new int[]
        {
            9, 0, 0, 0, 0, 0, 0, 0
        }, lines[1]);
        assertEquals(1, picture.get(0, 0));
        assertEquals(0, picture.get(1, 0));
        assertEquals(0, picture.get(0, 1));
        assertEquals(10, picture.get(2, 1));
    }

    /**
     * Test the folder of the extro: its pictures and the credits.
     * 
     * @param folder The resources written.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testExtro(@TempDir Path folder) throws IOException
    {
        new CinematicConverter().convert(ORIGINAL, new Output(folder));
        final Path extro = folder.resolve("cinematics/extro/");
        final IndexedPicture plain = IndexedPicture.read(extro.resolve("plain.png"));
        assertEquals(640, plain.getWidth());
        assertEquals(234, plain.getHeight());
        assertEquals(8, plain.getTransparent());
        assertEquals(13 * 128, IndexedPicture.read(extro.resolve("dragon.png")).getWidth());
        assertEquals(40 * 48, IndexedPicture.read(extro.resolve("magic.png")).getWidth());
        final IndexedPicture hall = IndexedPicture.read(extro.resolve("hall.png"));
        final IndexedPicture dark = IndexedPicture.read(extro.resolve("hall-dark.png"));
        assertEquals(hall.getWidth(), dark.getWidth());
        assertTrue(dark.get(0, 0) != hall.get(0, 0) || hall.get(0, 0) == 0);

        final String credits = Files.readString(extro.resolve(CreditsText.FILE), StandardCharsets.UTF_8);
        for (final String name : List.of("Erwin Kloibhofer",
                                         "Michael Bittner",
                                         "Henk Nieborg",
                                         "Erik Simon",
                                         "Matthias Steinwachs",
                                         "Jurie Horneman",
                                         "T H E   E N D"))
        {
            assertTrue(credits.contains(name), name);
        }
        assertTrue(!credits.contains("`"), "The fonts have no grave accent");
    }
}
