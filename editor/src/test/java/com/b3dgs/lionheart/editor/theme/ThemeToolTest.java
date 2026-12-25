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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * Test {@link ThemeTool} and {@link ThemeFiles} on a copy of the themes.
 */
final class ThemeToolTest
{
    /** The data folder of the copy. */
    @TempDir
    private Path folder;
    /** The output of the last run. */
    private String output = "";

    /**
     * Copy the themes.
     * 
     * @throws IOException If a file cannot be copied.
     */
    @BeforeEach
    void copy() throws IOException
    {
        ThemeData.copy(folder);
    }

    /**
     * Run the tool.
     * 
     * @param theme The theme file.
     * @param options The options.
     * @return {@code true} if it is done.
     * @throws IOException If a file cannot be read or written.
     */
    private boolean run(ResourceKey theme, String... options) throws IOException
    {
        final String[] args = new String[options.length + 2];
        args[0] = folder.toString();
        args[1] = theme.path();
        System.arraycopy(options, 0, args, 2, options.length);
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (PrintStream stream = new PrintStream(out, true, StandardCharsets.UTF_8))
        {
            return ThemeTool.run(args, stream);
        }
        finally
        {
            output = out.toString(StandardCharsets.UTF_8);
        }
    }

    /**
     * Read a file of the copy.
     * 
     * @param key The file.
     * @return Its bytes.
     * @throws IOException If it cannot be read.
     */
    private byte[] read(ResourceKey key) throws IOException
    {
        return Files.readAllBytes(folder.resolve(key.path()));
    }

    /**
     * Test that the kept choices give the same files, and that the options change them and are kept.
     * 
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testChoices() throws IOException
    {
        final byte[] before = read(ThemeData.DUSK);
        assertTrue(run(ThemeData.DUSK), output);
        assertArrayEquals(before, read(ThemeData.DUSK));

        assertTrue(run(ThemeData.DUSK,
                       "--hour",
                       "dawn",
                       "--warmth",
                       "0.25",
                       "--contrast",
                       "0.75",
                       "--limits",
                       "off",
                       "--ambience",
                       "embers",
                       "--base",
                       "worlds/world-1/theme/1-2.json"),
                   output);

        final ThemeChoices choices = new ThemeChoices(Hour.DAWN,
                                                      0.25,
                                                      0.75,
                                                      false,
                                                      new ResourceKey("worlds/world-1/theme/1-2.json"),
                                                      "embers");
        assertEquals(choices, new ThemeFiles(folder.toFile()).getKept(ThemeData.DUSK));
        assertFalse(run(ThemeData.DUSK, "--check"));
        assertTrue(output.contains("gradation."), output);
    }

    /**
     * Test a theme that is not there: made from the default choices, with its pictures.
     * 
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testNewTheme() throws IOException
    {
        final ResourceKey key = ThemeData.key("noon");

        assertTrue(run(key), output);
        assertTrue(run(key, "--check"), output);
        assertEquals(ThemeChoices.DEFAULT, new ThemeFiles(folder.toFile()).getKept(key));
        assertTrue(Files.isRegularFile(folder.resolve("worlds/custom/theme/noon-mountains.png")));
    }

    /**
     * Test that a theme changed by hand is kept, nothing written and the file named, unless told to lose the change.
     * 
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testChangedByHand() throws IOException
    {
        final Path file = folder.resolve(ThemeData.DUSK.path());
        final byte[] choices = read(ThemeFiles.choicesOf(ThemeData.DUSK));
        final String changed = Files.readString(file).replaceFirst("\"first\": \"[0-9a-f]+\"", "\"first\": \"fff\"");
        Files.writeString(file, changed);

        assertFalse(run(ThemeData.DUSK, "--hour", "day"));
        assertTrue(output.contains(ThemeData.DUSK.path()), output);
        assertFalse(output.contains(".png"), output);
        assertEquals(changed, Files.readString(file));
        assertArrayEquals(choices, read(ThemeFiles.choicesOf(ThemeData.DUSK)));

        assertTrue(run(ThemeData.DUSK, "--hour", "day", "--force"), output);
        assertEquals(Hour.DAY, new ThemeFiles(folder.toFile()).getKept(ThemeData.DUSK).hour());
    }

    /**
     * Test the arguments refused.
     */
    @Test
    void testArguments()
    {
        final ResourceKey picture = new ResourceKey("worlds/custom/theme/dusk.png");
        assertThrows(IllegalArgumentException.class, () -> run(picture));
        assertThrows(IllegalArgumentException.class, () -> run(ThemeData.DUSK, "--hour"));
        assertThrows(IllegalArgumentException.class, () -> run(ThemeData.DUSK, "--hour", "noon"));
        assertThrows(IllegalArgumentException.class, () -> run(ThemeData.DUSK, "--limits", "maybe"));
        assertThrows(IllegalArgumentException.class, () -> run(ThemeData.DUSK, "--ambience", "rain"));
        assertThrows(IllegalArgumentException.class, () -> run(ThemeData.DUSK, "--colour", "red"));
    }

    /**
     * Test the names of the two files.
     */
    @Test
    void testNames()
    {
        final ResourceKey choices = new ResourceKey("worlds/custom/theme/choices/dusk.json");

        assertEquals(choices, ThemeFiles.choicesOf(ThemeData.DUSK));
        assertEquals(ThemeData.DUSK, ThemeFiles.themeOf(choices));
        assertThrows(IllegalArgumentException.class, () -> ThemeFiles.themeOf(ThemeData.DUSK));
    }
}
