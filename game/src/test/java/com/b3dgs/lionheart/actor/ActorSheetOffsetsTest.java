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
package com.b3dgs.lionheart.actor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * Test the offsets files beside the sheets of the actors, converted from the original.
 */
final class ActorSheetOffsetsTest
{
    /** Resources of the game. */
    private static final Path RESOURCES = Path.of("src/main/resources");
    /** Number of worlds. */
    private static final int WORLDS = 8;

    /**
     * Read a file.
     * 
     * @param key The key under the resources.
     * @return The root of the document.
     * @throws IOException If the file cannot be read.
     */
    private static JsonValue read(String key) throws IOException
    {
        return new JsonReader().read(Files.readString(RESOURCES.resolve(key), StandardCharsets.UTF_8), key);
    }

    /**
     * Test one offsets file of each world loads with its sheet and gives its offsets.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testWorlds() throws IOException
    {
        for (int world = 1; world <= WORLDS; world++)
        {
            final List<Path> files;
            try (Stream<Path> walk = Files.list(RESOURCES.resolve("worlds/world-" + world + "/sprites")))
            {
                files = walk.filter(f -> f.getFileName().toString().endsWith("-offsets.json")).sorted().toList();
            }
            assertTrue(!files.isEmpty(), "offsets file in world " + world);
            final String offsets = RESOURCES.relativize(files.get(0)).toString().replace('\\', '/');
            final String sheetKey = offsets.replace("-offsets.json", ".json");
            final ResourceKey key = new ResourceKey(sheetKey);
            assertEquals(new ResourceKey(offsets), ActorSheet.getOffsetsKey(key));
            final ActorSheet sheet = ActorSheet.read(key, read(sheetKey)).withOffsets(read(offsets));
            final JsonValue animations = read(offsets).asObject().get("animations");
            final String first = animations.asObject().getKey(0);
            assertNotNull(sheet.getAnimation(first), offsets);
            assertNotSame(ActorOffsets.NONE, sheet.getOffsets(first), offsets);
        }
    }

    /**
     * Test the offsets of the hole jumper: chunk of JUMP, and its frames.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testHoleJumper() throws IOException
    {
        final String key = "worlds/world-1/sprites/hole-jumper";
        final ActorSheet sheet = ActorSheet.read(new ResourceKey(key + ".json"), read(key + ".json"))
                                           .withOffsets(read(key + "-offsets.json"));
        assertEquals(2, sheet.getOffsets("jump").getChunkX());
        assertEquals(-8, sheet.getOffsets("jump").getChunkY());
        assertEquals(-14, sheet.getOffsets("jump-2").getFrameY(0));
    }

    /**
     * Test a file of another format, or with an unknown field, is refused.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testRefused() throws IOException
    {
        final String key = "worlds/world-1/sprites/hole-jumper";
        final ActorSheet sheet = ActorSheet.read(new ResourceKey(key + ".json"), read(key + ".json"));
        final JsonReader reader = new JsonReader();
        final JsonValue other = reader.read("{\"format\": \"lionheart.other\", \"version\": 1,"
                                            + " \"animations\": {}}", "a.json");
        final JsonValue bad = reader.read("{\"format\": \"lionheart.offsets\", \"version\": 1,"
                                          + " \"animations\": {\"jump\": {\"bad\": 1}}}", "a.json");
        assertThrows(DefinitionException.class, () -> sheet.withOffsets(other));
        assertThrows(DefinitionException.class, () -> sheet.withOffsets(bad));
    }
}
