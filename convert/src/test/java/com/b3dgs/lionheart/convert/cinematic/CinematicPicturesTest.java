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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.picture.IndexedPicture;

/**
 * Test the pictures of the cinematics.
 */
final class CinematicPicturesTest
{
    /** The original material. */
    private static final Path ORIGINAL = Path.of("..", "original");

    /**
     * Read a converted picture of the intro.
     * 
     * @param folder The resources.
     * @param name The name of the picture.
     * @return The picture.
     * @throws IOException If it cannot be read.
     */
    private static IndexedPicture read(Path folder, String name) throws IOException
    {
        return IndexedPicture.read(folder.resolve("cinematics/intro/" + name + ".png"));
    }

    /**
     * Test the colour of a converted picture: the components of the original in the high half of each byte, the
     * index in the low half of red and green.
     */
    @Test
    void testEncode()
    {
        assertEquals(0xF0F0FF, CinematicPictures.encode(0xFFF, 0));
        assertEquals(0x9F01AA, CinematicPictures.encode(0x90A, 31));
        assertEquals(0x050000, CinematicPictures.encode(0x000, 5));
        assertEquals(0x9CE, CinematicPictures.toOriginal(0x99CCEE));
    }

    /**
     * Test the pictures of the intro: sizes, frames row by row, mask and the index of each pixel.
     * 
     * @param folder The resources written.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testIntro(@TempDir Path folder) throws IOException
    {
        final Output output = new Output(folder);
        CinematicPictures.convert(ORIGINAL, output, CinematicPictures.INTRO);

        final IndexedPicture landscape = read(folder, "landscape");
        assertEquals(960, landscape.getWidth());
        assertEquals(144, landscape.getHeight());
        assertEquals(16, landscape.getTransparent());
        final IndexedPicture source = IndexedPicture.read(ORIGINAL.resolve("programs/x_1_int/landscape.png"));
        assertEquals(source.get(500, 100), landscape.get(500, 100));
        assertEquals(3 * 112, read(folder, "gate").getWidth());
        final IndexedPicture ride = read(folder, "ride");
        assertEquals(4 * 144, ride.getWidth());
        assertEquals(5 * 140, ride.getHeight());
        final IndexedPicture last = IndexedPicture.read(ORIGINAL.resolve("programs/x_3_int/ride_1_08.png"));
        for (int x = 0; x < 144; x++)
        {
            final int expected = Math.min(last.get(x, 100), ride.getTransparent());
            assertEquals(expected, ride.get(18 % 4 * 144 + x, 18 / 4 * 140 + 100), "the frame 18");
        }
        assertEquals(2 * 128, read(folder, "dragon-wing").getWidth());
        final IndexedPicture roar = read(folder, "roar");
        assertEquals(32, roar.getTransparent());
        assertEquals(CinematicPictures.encode(0, 17), roar.getPalette()[17] & 0xFFFFFF);

        final String table = Files.readString(folder.resolve("cinematics/intro/pictures.json"));
        assertTrue(table.contains("\"palette\":\"000 99a 778 557 335 123 86a 979 eb6 d94 b74 a54 834 624 514 313\"")
                   || table.contains("\"palette\": \"000 99a 778 557 335 123 86a 979 eb6 d94 b74 a54 834 624 514 313\""),
                   table);
        final List<String> files = output.getFiles().stream().map(ResourceKey::path).toList();
        assertEquals(CinematicPictures.INTRO.sources().size(), files.stream().filter(path -> path.endsWith(".png")).count());
        assertTrue(files.contains("cinematics/intro/provenance.json"));
    }
}
