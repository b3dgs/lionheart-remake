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
package com.b3dgs.lionheart.convert.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.picture.IndexedPicture;

/**
 * Test {@link MenuPictures}.
 */
final class MenuPicturesTest
{
    /** The original material. */
    private static final Path ORIGINAL = Path.of("..", "original");

    /**
     * Read a converted picture.
     * 
     * @param folder The folder of the output.
     * @param name The name of the picture.
     * @return The picture.
     * @throws IOException If the file cannot be read.
     */
    private static IndexedPicture read(Path folder, String name) throws IOException
    {
        return IndexedPicture.read(folder.resolve(MenuPictures.FOLDER).resolve(name + ".png"));
    }

    /**
     * Test the colours of the Amiga palette expanded to 8 bits per component.
     */
    @Test
    void testExpand()
    {
        assertEquals(0xFFFFFF, MenuPictures.expand(0xFFF));
        assertEquals(0xFFEE99, MenuPictures.expand(0xFE9));
        assertEquals(0x000000, MenuPictures.expand(0x000));
        assertEquals(0x99CCEE, MenuPictures.expand(0x9CE));
    }

    /**
     * Test the pictures: the sizes of the spec, the palettes of the main menu and of the options, the black of the
     * emblem drawn, the colour 0 of the hero transparent.
     * 
     * @param folder A folder.
     * @throws IOException If a file cannot be written or read.
     */
    @Test
    void testPictures(@TempDir Path folder) throws IOException
    {
        final Output output = new Output(folder);
        MenuPictures.convert(ORIGINAL, output);

        final IndexedPicture background = read(folder, "background");
        assertEquals(240, background.getWidth());
        assertEquals(141, background.getHeight());
        assertEquals(MenuPictures.expand(0xACE), background.getPalette()[9] & 0xFFFFFF);
        assertEquals(MenuPictures.expand(0x820), background.getPalette()[10] & 0xFFFFFF);
        final IndexedPicture title = read(folder, "background-title");
        assertEquals(MenuPictures.expand(0xCC9), title.getPalette()[10] & 0xFFFFFF);
        assertEquals(MenuPictures.expand(0x135), title.getPalette()[15] & 0xFFFFFF);
        assertEquals(MenuPictures.expand(0x888), title.getPalette()[8] & 0xFFFFFF);
        assertEquals(96, read(folder, "emblem").getWidth());
        assertEquals(50, read(folder, "emblem").getHeight());
        assertEquals(-1, read(folder, "emblem").getTransparent());
        assertEquals(192, read(folder, "title").getWidth());
        assertEquals(66, read(folder, "title").getHeight());
        for (int i = 0; i < MenuPictures.HEROES; i++)
        {
            final IndexedPicture hero = read(folder, "hero-" + i);
            assertEquals(64, hero.getWidth());
            assertEquals(63, hero.getHeight());
            assertEquals(0, hero.getTransparent());
        }
        final List<String> files = output.getFiles().stream().map(ResourceKey::path).toList();
        assertEquals(13, files.stream().filter(path -> path.endsWith(".png")).count());
        assertTrue(files.contains("menu/provenance.json"));
        assertFalse(Files.readString(folder.resolve("menu/provenance.json")).isEmpty());
    }

    /**
     * Test the pictures of the launcher menu: the larger frame, from the elements that the original does not use, its
     * size, the colour 0 transparent, the palette of the Amiga expanded to 8 bits, every edge reached by a pixel and
     * its middle empty for the texts; the logo of the main menu, its size, the colour 0 transparent, the pieces of the
     * frame of the main menu at its sides cleared and the logo kept.
     * 
     * @param folder A folder.
     * @throws IOException If a file cannot be written or read.
     */
    @Test
    void testLauncherPictures(@TempDir Path folder) throws IOException
    {
        MenuPictures.convert(ORIGINAL, new Output(folder));
        final IndexedPicture frame = read(folder, "launcher-frame");
        assertEquals(297, frame.getWidth());
        assertEquals(200, frame.getHeight());
        assertEquals(0, frame.getTransparent());
        assertEquals(MenuPictures.expand(0xFE9), frame.getPalette()[2] & 0xFFFFFF);
        assertEquals(MenuPictures.expand(0x8BE), frame.getPalette()[8] & 0xFFFFFF);
        assertEquals(MenuPictures.expand(0x999), frame.getPalette()[15] & 0xFFFFFF);
        final IndexedPicture.Bounds bounds = frame.bounds();
        assertEquals(0, bounds.minX());
        assertEquals(296, bounds.maxX());
        assertEquals(0, bounds.minY());
        assertEquals(199, bounds.maxY());
        for (int y = 78; y < 122; y++)
        {
            for (int x = 30; x < 266; x++)
            {
                assertTrue(frame.isTransparent(x, y), x + " " + y);
            }
        }
        final IndexedPicture logo = read(folder, "launcher-title");
        final IndexedPicture title = read(folder, "title");
        assertEquals(192, logo.getWidth());
        assertEquals(66, logo.getHeight());
        assertEquals(0, logo.getTransparent());
        int kept = 0;
        for (int y = 0; y < logo.getHeight(); y++)
        {
            for (int x = 0; x < logo.getWidth(); x++)
            {
                final int color = logo.get(x, y);
                assertTrue(color == 0 || color == title.get(x, y), x + " " + y);
                assertFalse(color >= 3 && color <= 7, "frame " + x + " " + y);
                if (color >= 10)
                {
                    kept++;
                }
            }
        }
        assertTrue(title.get(0, 40) >= 3 && title.get(0, 40) <= 7, "the frame in the title");
        assertEquals(0, logo.get(0, 40), "the frame cleared");
        assertTrue(kept > 3000, "the logo kept");
        assertTrue(Files.readString(folder.resolve("menu/provenance.json")).contains("original/unused"));
    }

    /**
     * Test that a conversion gives the same bytes twice.
     * 
     * @param first A folder.
     * @param second Another folder.
     * @throws IOException If a file cannot be written or read.
     */
    @Test
    void testSameBytes(@TempDir Path first, @TempDir Path second) throws IOException
    {
        MenuPictures.convert(ORIGINAL, new Output(first));
        MenuPictures.convert(ORIGINAL, new Output(second));

        assertEquals(List.of(), Files.list(first.resolve("menu"))
                                     .filter(file -> !sameBytes(file, second.resolve("menu").resolve(file.getFileName())))
                                     .toList());
    }

    /**
     * Compare two files.
     * 
     * @param a A file.
     * @param b Another file.
     * @return {@code true} if they hold the same bytes.
     */
    private static boolean sameBytes(Path a, Path b)
    {
        try
        {
            return Arrays.equals(Files.readAllBytes(a), Files.readAllBytes(b));
        }
        catch (final IOException exception)
        {
            return false;
        }
    }
}
