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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.actor.catalog.ActorCatalog;

/**
 * Test of the actor type files of the game: each reads, names a sheet whose animations read, and a type whose behaviour
 * exists; the values of the worlds follow the specs.
 */
final class ActorKindTest
{
    /** The first animation of the boss of bones and of its parts. */
    private static final String STAND = "stand";

    /** Folder of the resources. */
    private static final Path RESOURCES = Path.of("src/main/resources");

    /**
     * Read a kind from the resources.
     * 
     * @param path The type file.
     * @return The kind.
     * @throws IOException If a file cannot be read.
     */
    private static ActorKind read(Path path) throws IOException
    {
        final String key = RESOURCES.relativize(path).toString().replace('\\', '/');
        final ActorTypeFile file = ActorTypeFile.read(new JsonReader().read(Files.readString(path,
                                                                                               StandardCharsets.UTF_8),
                                                                            key));
        final Path sheet = RESOURCES.resolve(file.sheet().path());
        final ActorSheet animations = ActorSheet.read(file.sheet(),
                                                      new JsonReader().read(Files.readString(sheet,
                                                                                             StandardCharsets.UTF_8),
                                                                            file.sheet().path()));
        return new ActorKind(new ResourceKey(key), file, animations, new ActorCatalog().getFactory(file.type()));
    }

    /**
     * Test every type file: its sheet, its behaviour, one of the first animations of its behaviour (an attack only for
     * the kettle, type 31; the stand for the boss of bones and its parts, type 108 and its parts of type 25).
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testTypeFiles() throws IOException
    {
        final List<Path> files;
        try (Stream<Path> walk = Files.walk(RESOURCES.resolve("worlds")))
        {
            files = walk.filter(path -> path.getFileName().toString().endsWith("-type.json")).sorted().toList();
        }
        assertTrue(files.size() >= 95, () -> files.size() + " type files");
        for (final Path path : files)
        {
            final ActorKind kind = read(path);
            assertNotNull(kind.getFactory().create(), path::toString);
            assertTrue(kind.getSheet().getAnimation(Chunks.STAR) != null
                       || kind.getSheet().getAnimation(Chunks.MOVE) != null
                       || kind.getSheet().getAnimation(Chunks.TURN) != null
                       || kind.getSheet().getAnimation(Chunks.ATCK) != null
                       || kind.getSheet().getAnimation(STAND) != null,
                       path::toString);
        }
    }

    /**
     * Test the values of the worlds: the tiles of the parts of world 1, the sound of the turns of world 3, the silent
     * explosions and the column checkpoints of world 6.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testValues() throws IOException
    {
        final ActorKind part = read(RESOURCES.resolve("worlds/world-1/sprites/breakable-part-type.json"));
        assertEquals(12, part.getInts("middle").length);
        assertEquals(1082, part.getInts("middle")[1]);
        assertEquals(24, part.getInts("above").length);
        assertEquals(1113, part.getInts("below")[23]);

        final ActorKind crawler = read(RESOURCES.resolve("worlds/world-3/sprites/block-crawler-type.json"));
        assertEquals(31, crawler.getInt("turnSound", -1));

        final ActorKind explosion = read(RESOURCES.resolve("worlds/world-6/sprites/explosion-type.json"));
        assertEquals(10, explosion.getType());
        assertEquals(Boolean.FALSE, Boolean.valueOf(explosion.getBoolean("sound", true)));
        final ActorKind checkpoint = read(RESOURCES.resolve("worlds/world-6/sprites/checkpoint-type.json"));
        assertEquals(Boolean.TRUE, Boolean.valueOf(checkpoint.getBoolean("column", false)));

        final ActorKind jumper = read(RESOURCES.resolve("worlds/world-1/sprites/hole-jumper-type.json"));
        assertEquals(1, jumper.getFile().hits());
        assertEquals(1.5, jumper.getFile().baseLine());
    }
}
