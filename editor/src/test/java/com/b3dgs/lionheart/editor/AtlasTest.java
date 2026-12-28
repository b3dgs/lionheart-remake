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
package com.b3dgs.lionheart.editor;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.editor.EditorLauncher;
import com.b3dgs.lionengine.graphics.PngDecoder;

/**
 * Test that the atlas of the game is the one the editor packs from its images: an image changed and not packed
 * again fails here.
 */
final class AtlasTest
{
    /** The sources of the game. */
    private static final Path SOURCES = Path.of("..", "game", "src");
    /** The files of the game, that hold the images and the atlases. */
    private static final Path FILES = SOURCES.resolve("main").resolve("resources");
    /** The lists of what each atlas packs. */
    private static final Path PACKING = SOURCES.resolve("assets").resolve("packing");

    /**
     * Read the pixels of a picture: the bytes of its file depend on the Java runtime that compressed it.
     * 
     * @param file The picture.
     * @return Its pixels.
     * @throws IOException If it cannot be read.
     */
    private static int[] readPixels(Path file) throws IOException
    {
        try (InputStream input = Files.newInputStream(file))
        {
            return new PngDecoder().decode(input).copyPixels();
        }
    }

    /**
     * Test that the atlas packed again is the one of the game.
     * 
     * @param folder The folder written.
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testPack(@TempDir Path folder) throws IOException
    {
        final String[] args =
        {
            "pack", FILES.toString(), folder.toString(), PACKING.resolve("hero.json").toString()
        };
        final ByteArrayOutputStream log = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(log, true, StandardCharsets.UTF_8))
        {
            assertEquals(0, EditorLauncher.launch(args, out, out), log.toString(StandardCharsets.UTF_8));
        }

        final Path description = Path.of("atlas", "hero.json");
        assertEquals(Files.readString(FILES.resolve(description)), Files.readString(folder.resolve(description)));
        final Path page = Path.of("atlas", "hero-0.png");
        assertArrayEquals(readPixels(FILES.resolve(page)), readPixels(folder.resolve(page)));
    }
}
