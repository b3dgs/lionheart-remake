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
package com.b3dgs.lionheart.convert.theme;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionheart.convert.picture.IndexedPicture;

/**
 * Test {@link LayerKeys}: a key of its own for each used index after the first one of its colour, the palette of a
 * picture replaced and nothing else.
 */
final class LayerKeysTest
{
    /** A colour shared by two indexes. */
    private static final int SHARED = 0x223333;

    /**
     * Create a picture whose indexes 1, 3 and 4 share a colour, the index 4 unused.
     * 
     * @return The picture.
     */
    private static IndexedPicture picture()
    {
        final IndexedPicture picture = new IndexedPicture(3, 1, new int[]
        {
            0x666699, SHARED, 0x223334, SHARED, SHARED
        }, 0);
        picture.set(0, 0, 1);
        picture.set(1, 0, 2);
        picture.set(2, 0, 3);
        return picture;
    }

    /**
     * Test the keys: the index 3 takes the first colour after its own that the palette does not have, the unused
     * index 4 keeps its colour.
     */
    @Test
    void testKeys()
    {
        assertArrayEquals(new int[]
        {
            0x666699, SHARED, 0x223334, 0x223335, SHARED
        }, LayerKeys.of(picture()));
    }

    /**
     * Test the palette replaced: the same indexes, the keys as palette, and the file of a picture without shared
     * colour read as it is.
     * 
     * @param folder The folder of the files.
     * @throws IOException If a file cannot be written or read.
     */
    @Test
    void testRead(@TempDir Path folder) throws IOException
    {
        final IndexedPicture picture = picture();
        final Path file = folder.resolve("shared.png");
        Files.write(file, picture.toPng());
        final Path keyed = folder.resolve("keyed.png");
        Files.write(keyed, LayerKeys.read(file));
        final IndexedPicture read = IndexedPicture.read(keyed);
        assertArrayEquals(LayerKeys.of(picture), Arrays.copyOf(read.getPalette(), 5));
        for (int x = 0; x < 3; x++)
        {
            assertEquals(picture.get(x, 0), read.get(x, 0));
        }
        assertEquals(0, read.getTransparent());

        final Path treetops = Path.of("..", "original", "backgrounds", "5_1-treetops1-raw.png");
        assertArrayEquals(Files.readAllBytes(treetops), LayerKeys.read(treetops));
        final byte[] png = picture.toPng();
        assertThrows(IOException.class, () -> LayerKeys.replacePalette(png, new int[2]));
    }
}
