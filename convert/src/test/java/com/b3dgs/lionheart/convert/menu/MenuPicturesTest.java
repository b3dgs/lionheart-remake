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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.picture.IndexedPicture;
import com.b3dgs.lionheart.core.Rgb12;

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
        assertEquals(0xFFFFFF, Rgb12.toRgb(0xFFF));
        assertEquals(0xFFEE99, Rgb12.toRgb(0xFE9));
        assertEquals(0x000000, Rgb12.toRgb(0x000));
        assertEquals(0x99CCEE, Rgb12.toRgb(0x9CE));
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
        assertEquals(Rgb12.toRgb(0xACE), background.getPalette()[9] & 0xFFFFFF);
        assertEquals(Rgb12.toRgb(0x820), background.getPalette()[10] & 0xFFFFFF);
        final IndexedPicture title = read(folder, "background-title");
        assertEquals(Rgb12.toRgb(0xCC9), title.getPalette()[10] & 0xFFFFFF);
        assertEquals(Rgb12.toRgb(0x135), title.getPalette()[15] & 0xFFFFFF);
        assertEquals(Rgb12.toRgb(0x888), title.getPalette()[8] & 0xFFFFFF);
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
     * Find in the picture of the ending the rectangle of the frame of the launcher menu that starts at a place.
     * 
     * @param frame The frame, before its gold.
     * @param hall The picture of the ending.
     * @param place The left and the top in the frame, the left and the top in the picture, the width and the height.
     * @return The number of pixels whose colour is not the same.
     */
    private static int different(IndexedPicture frame, IndexedPicture hall, int... place)
    {
        int different = 0;
        for (int y = 0; y < place[5]; y++)
        {
            for (int x = 0; x < place[4]; x++)
            {
                final int color = frame.get(place[0] + x, place[1] + y);
                final int source = hall.get(place[2] + x, place[3] + y);
                if (color == 0 ? source != 0 : frame.getPalette()[color] != hall.getPalette()[source])
                {
                    different++;
                }
            }
        }
        return different;
    }

    /**
     * Test the frame of the launcher menu: its size, the colour 0 transparent, nothing inside; the four corners with
     * their first leaves, the ornament of each side and the crown of the top as the picture of the ending has them; its
     * leaves repeated; the crown of the bottom, hidden in the picture, the one of the top upside down but for its gem.
     * 
     * @param folder A folder.
     * @throws IOException If a file cannot be written or read.
     */
    @Test
    void testLauncherFrame(@TempDir Path folder) throws IOException
    {
        MenuPictures.convert(ORIGINAL, new Output(folder));
        final IndexedPicture hall = IndexedPicture.read(ORIGINAL.resolve("programs/x_3_ext/hall.png"));
        final IndexedPicture frame = LauncherFrame.create(hall);
        final IndexedPicture gold = read(folder, "launcher-frame");
        assertEquals(620, frame.getWidth());
        assertEquals(420, frame.getHeight());
        assertEquals(0, frame.getTransparent());
        for (int y = LauncherFrame.BAND; y < LauncherFrame.HEIGHT - LauncherFrame.BAND; y++)
        {
            for (int x = LauncherFrame.SIDE; x < LauncherFrame.WIDTH - LauncherFrame.SIDE; x++)
            {
                assertTrue(frame.isTransparent(x, y), x + " " + y);
            }
        }
        assertEquals(0, different(frame, hall, 0, 0, 2, 0, 118, 30), "top left");
        assertEquals(0, different(frame, hall, 502, 0, 202, 0, 118, 30), "top right");
        assertEquals(0, different(frame, hall, 0, 390, 2, 218, 118, 30), "bottom left");
        assertEquals(0, different(frame, hall, 502, 390, 202, 218, 118, 30), "bottom right");
        assertEquals(0, different(frame, hall, 588, 30, 288, 30, 32, 80), "side at the top right");
        assertEquals(0, different(frame, hall, 0, 130, 2, 44, 32, 160), "side and ornament at the left");
        assertEquals(0, different(frame, hall, 588, 130, 288, 44, 32, 160), "side and ornament at the right");
        assertEquals(0, different(frame, hall, 300, 0, 151, 0, 20, 30), "crown");
        for (int y = 0; y < LauncherFrame.BAND; y++)
        {
            for (int x = 0; x < LauncherFrame.WIDTH; x++)
            {
                assertEquals(frame.get(x, y), gold.get(x, y), "pixel " + x + " " + y);
            }
            for (int x = 400; x < 480; x++)
            {
                assertEquals(frame.get(x, y), frame.get(x + 83, y), "leaf " + x + " " + y);
            }
            for (int x = 303; x < 319; x++)
            {
                if (y < 8 || y > 17 || x < 307 || x > 314)
                {
                    assertEquals(frame.get(x, y), frame.get(x, 419 - y), "crown " + x + " " + y);
                }
            }
        }
        assertTrue(Files.readString(folder.resolve("menu/provenance.json")).contains("x_3_ext/hall.png"));
    }

    /**
     * Test the logo of the launcher menu: the pixels of the logo of the introduction, the colour 0 transparent, its
     * colours the black and the gold of the frame of the menu.
     * 
     * @param folder A folder.
     * @throws IOException If a file cannot be written or read.
     */
    @Test
    void testLauncherTitle(@TempDir Path folder) throws IOException
    {
        MenuPictures.convert(ORIGINAL, new Output(folder));
        final IndexedPicture logo = read(folder, "launcher-title");
        final IndexedPicture title = IndexedPicture.read(ORIGINAL.resolve("programs/x_1_int/title.png"));
        final Set<Integer> gold = getGold(folder);
        gold.add(Integer.valueOf(0));
        assertEquals(192, logo.getWidth());
        assertEquals(64, logo.getHeight());
        assertEquals(0, logo.getTransparent());
        for (int y = 0; y < logo.getHeight(); y++)
        {
            for (int x = 0; x < logo.getWidth(); x++)
            {
                assertEquals(title.isTransparent(x, y) ? 0 : title.get(x, y), logo.get(x, y), x + " " + y);
                assertTrue(logo.isTransparent(x, y)
                           || gold.contains(Integer.valueOf(logo.getPalette()[logo.get(x, y)])),
                           "gold " + x + " " + y);
            }
        }
        assertTrue(Files.readString(folder.resolve("menu/provenance.json")).contains("x_1_int/title.png"));
    }

    /**
     * Test the colours of the frame of the launcher menu: the gold of the frame of the menu and the reds of the gems,
     * nothing else.
     * 
     * @param folder A folder.
     * @throws IOException If a file cannot be written or read.
     */
    @Test
    void testLauncherFrameGold(@TempDir Path folder) throws IOException
    {
        MenuPictures.convert(ORIGINAL, new Output(folder));
        final IndexedPicture frame = read(folder, "launcher-frame");
        final Set<Integer> colors = getGold(folder);
        colors.addAll(List.of(Integer.valueOf(0xCC4422), Integer.valueOf(0x992222), Integer.valueOf(0x770022)));
        for (int y = 0; y < frame.getHeight(); y++)
        {
            for (int x = 0; x < frame.getWidth(); x++)
            {
                assertTrue(frame.isTransparent(x, y)
                           || colors.contains(Integer.valueOf(frame.getPalette()[frame.get(x, y)])),
                           "gold or gem " + x + " " + y);
            }
        }
    }

    /**
     * Get the colours of the frame of the menu.
     * 
     * @param folder The folder of the pictures converted.
     * @return The colours 1 to 7 of its palette, {@code 0xRRGGBB}.
     * @throws IOException If the picture cannot be read.
     */
    private static Set<Integer> getGold(Path folder) throws IOException
    {
        final int[] palette = read(folder, "background").getPalette();
        return Arrays.stream(palette, 1, 8).boxed().collect(Collectors.toCollection(HashSet::new));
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
