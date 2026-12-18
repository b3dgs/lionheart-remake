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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.level.Stage;

/**
 * Test {@link ThemeConverter}: one theme per stage, the sky of {@code sky.tsv}, the mean of both skies, the gradation.
 */
final class ThemeConverterTest
{
    /** The original material of the repository. */
    private static final Path ORIGINAL = Path.of("..", "original");

    /**
     * Test the mean of two colours.
     */
    @Test
    void testMean()
    {
        assertEquals("003300", ThemeConverter.mean("030", "030"));
        assertEquals("003309", ThemeConverter.mean("030", "031"));
        assertEquals("ffffff", ThemeConverter.mean("fff", "fff"));
        assertEquals("000000", ThemeConverter.mean("000", "000"));
    }

    /**
     * Test one theme per stage, with the first and last stops of 1_1 and its gradation.
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testThemes(@TempDir Path folder) throws IOException
    {
        new ThemeConverter().convert(ORIGINAL, new Output(folder));

        for (final Stage stage : Stage.ALL)
        {
            assertTrue(Files.isRegularFile(folder.resolve(stage.getWorldFolder() + "/theme/" + stage.getName()
                                                          + ".json")),
                       stage.id());
        }
        final String theme = Files.readString(folder.resolve("worlds/world-1/theme/1-1.json"),
                                              StandardCharsets.UTF_8);
        assertTrue(theme.contains("\"format\": \"lionheart.theme\""));
        assertTrue(theme.contains("\"mean\": \"003309\""));
        assertTrue(theme.contains("\"gradation\""));
        assertTrue(theme.contains("\"repeat-last\""));
        final String plain = Files.readString(folder.resolve("worlds/world-2/theme/2-1.json"), StandardCharsets.UTF_8);
        assertFalse(plain.contains("\"gradation\""));
    }
}
