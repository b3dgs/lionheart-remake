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
package com.b3dgs.lionheart.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the tool that finds a playtest, on the test world.
 */
final class PlaytestSearchTest
{
    /** The test stage. */
    private static final String STAGE = "worlds/test/levels/moves/stage.json";

    /**
     * Test that the tool writes a playtest the reader accepts, and that it repairs it back.
     * 
     * @param dir The temporary folder.
     * @throws IOException If a file fails.
     * @throws InterruptedException If interrupted.
     * @throws ExecutionException If the search fails.
     */
    @Test
    void testWritesReadablePlaytest(@TempDir Path dir) throws IOException, InterruptedException, ExecutionException
    {
        final Path out = dir.resolve("found.json");
        PlaytestSearch.main(new String[]
        {
            STAGE, "normal", "320x240", "1", "120", out.toString()
        });
        final JsonObject script = new JsonReader().read(Files.readAllBytes(out), out.toString()).asObject();
        assertEquals("lionengine.playtest", script.get("format").asString());
        assertEquals(STAGE, script.get("level").asString());
        assertTrue(script.get("steps").asInt() > 0);
        assertTrue(script.get("input").asArray().size() > 0);

        final PlaytestSearch search = new PlaytestSearch(new ResourceKey(STAGE), "normal", new ViewSize(320, 240), 1L);
        final int[] segs = search.read(out);
        assertEquals((script.get("steps").asInt() + PlaytestSearch.SEG - 1) / PlaytestSearch.SEG, segs.length);
        final Path again = dir.resolve("again.json");
        PlaytestSearch.main(new String[]
        {
            STAGE, "normal", "320x240", "1", "120", again.toString(), out.toString()
        });
        assertTrue(Files.size(again) > 0);
    }
}
