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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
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

/**
 * Test of {@link PlacementFile}: an example, every converted level, the refusals. The example stays in the test until
 * the editor validates the format (docs/game.md, "Objects of a level").
 */
final class PlacementFileTest
{
    /** The example: a checkpoint with its attached record, a record without object. */
    private static final String EXAMPLE = """
        {
          "format": "lionheart.placement",
          "version": 1,
          "camera": {
            "x": 2.0,
            "y": 90.0,
            "width": 300.0,
            "height": 100.0
          },
          "objects": [
            {
              "record": 1,
              "enemy": 4,
              "type": 12,
              "area": [
                7.0,
                91.0,
                2.0,
                2.0
              ],
              "attached": 2,
              "delay": 0.5,
              "flags": 16384,
              "params": [
                3,
                -1
              ]
            },
            {
              "record": 2,
              "enemy": -1,
              "type": -1,
              "area": [
                0.0,
                0.0,
                0.0,
                0.0
              ],
              "attached": 0,
              "delay": 0.0,
              "flags": 0,
              "params": []
            }
          ]
        }
        """;
    /** Source named by the reader. */
    private static final String SOURCE = "placement.json";
    /**
     * Number of levels with objects: 22 of the original, the third cave, the training, meet-1 and meet-2, the three of
     * the Underworld and the three of the Desert, empty until its monsters, the ten of the beginner, the three small
     * ones of the Underworld and the arena.
     */
    private static final int LEVELS = 46;
    /**
     * Number of records of the converted levels, without the storage records of the converter, those of the third cave,
     * of the training, of meet-1 and of meet-2, of the Underworld, of the monsters of the Desert and of its boss, of the
     * beginner levels and of the arena (its start: its waves hold the others).
     */
    private static final int RECORDS = 2904 + 123 + 9 + 4 + 4 + 103 + 15 + 1 + 862 + 1;

    /**
     * Test the example: meters y upwards, the delay in steps, the flags and the parameters.
     */
    @Test
    void testExample()
    {
        final PlacementFile file = read(EXAMPLE);

        assertEquals(2.0, file.cameraX());
        assertEquals(300.0, file.cameraWidth());
        assertEquals(2, file.records().size());
        final Placed first = file.find(1);
        assertEquals(4, first.getEnemy());
        assertEquals(12, first.getType());
        assertEquals(7.0, first.getX());
        assertEquals(91.0, first.getY());
        assertEquals(93.0, first.getTop());
        assertEquals(2, first.getAttached());
        assertEquals(25, first.getDelay());
        assertTrue(first.hasFlag(Placed.SMALL_WINDOW));
        assertFalse(first.hasFlag(Placed.LARGE_WINDOW));
        assertEquals(3, first.getParam(1));
        assertEquals(-1, first.getParam(2));
        assertEquals(0, first.getParam(3));
        assertTrue(first.hasObject());
        assertFalse(file.find(2).hasObject());
        assertNull(file.find(3));
    }

    /**
     * Test that the objects of every level are read.
     * 
     * @throws IOException If a file cannot be listed.
     */
    @Test
    void testConverted() throws IOException
    {
        final List<Path> files;
        try (Stream<Path> walk = Files.walk(Path.of("src/main/resources/worlds")))
        {
            files = walk.filter(path -> path.endsWith("placement.json")).sorted().toList();
        }
        int records = 0;
        for (final Path path : files)
        {
            final String text = Files.readString(path, StandardCharsets.UTF_8);
            records += PlacementFile.read(new JsonReader().read(text, path.toString())).records().size();
        }
        assertEquals(LEVELS, files.size());
        assertEquals(RECORDS, records);
    }

    /**
     * Test the refusals: another format, a newer version, a missing field, an unknown field, values out of range.
     */
    @Test
    void testRefusals()
    {
        assertRefused("\"lionheart.placement\"", "\"lionheart.other\"", "format");
        assertRefused("\"version\": 1", "\"version\": 2", "version");
        assertRefused("\"camera\":", "\"camera-other\":", "camera");
        assertRefused("\"record\": 1", "\"record\": 0", "record");
        assertRefused("\"flags\": 0", "\"flags\": -1", "flags");
        assertRefused("\"type\": 12", "\"type\": -2", "type");
    }

    /**
     * Read a placement text.
     * 
     * @param text The text.
     * @return The placement.
     */
    private static PlacementFile read(String text)
    {
        return PlacementFile.read(new JsonReader().read(text, SOURCE));
    }

    /**
     * Check that a change of the example is refused, naming its field.
     * 
     * @param from The text to change.
     * @param to The text that replaces it.
     * @param field The field named.
     */
    private static void assertRefused(String from, String to, String field)
    {
        final String changed = EXAMPLE.replace(from, to);
        final DefinitionException exception = assertThrows(DefinitionException.class, () -> read(changed));
        assertEquals(field, exception.getParameter(), exception.getMessage());
    }
}
