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
package com.b3dgs.lionheart.editor.theme;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.graphics.PixelBuffer;

/**
 * Test {@link SunPicture}.
 */
final class SunPictureTest
{
    /**
     * Test that the picture of the game is the one the tool draws, on every machine.
     * 
     * @param folder The folder where the tool writes.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testSameBytes(@TempDir Path folder) throws IOException
    {
        final Path picture = folder.resolve(SunPicture.IMAGE);
        Files.createDirectories(picture.getParent());
        SunPicture.main(new String[]
        {
            folder.toString()
        });

        assertArrayEquals(Files.readAllBytes(new File(ThemeData.FOLDER, SunPicture.IMAGE).toPath()),
                          Files.readAllBytes(picture));
        assertThrows(IllegalArgumentException.class, () -> SunPicture.main(new String[0]));
    }

    /**
     * Test the disc: seen through in its corners, plain in its middle, the same colours as the theme replaces.
     */
    @Test
    void testDisc()
    {
        final PixelBuffer sun = SunPicture.draw();
        final int last = SunPicture.SIZE - 1;

        assertEquals(0, sun.getPixel(0, 0));
        assertEquals(0, sun.getPixel(last, last));
        assertEquals(0xFFFFFFFF, sun.getPixel(SunPicture.SIZE / 2, SunPicture.SIZE / 2));
        assertArrayEquals(new int[]
        {
            0xFFCC77, 0xFFEE99, 0xFFFFFF
        }, SunPicture.getSources());
    }
}
