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
package com.b3dgs.lionheart.stage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.DataExamples;

/**
 * Test {@link WorldFile} on its example, {@code data/world.json}.
 */
final class WorldFileTest
{
    /** Name of the example. */
    private static final String EXAMPLE = "world";

    /**
     * Test the reading of the example.
     */
    @Test
    void testExample()
    {
        final WorldFile world = WorldFile.load(DataExamples.resources(), DataExamples.key(EXAMPLE));

        assertEquals("world.example", world.title());
        assertEquals(List.of(DataExamples.key("stage")), world.stages());
        assertEquals("lionheart.world", WorldFile.FORMAT);
        assertEquals(1, WorldFile.VERSION);
    }

    /**
     * Test the refusals: another format, a newer version, a missing field, an unknown field, a world without stage.
     */
    @Test
    void testRefusals()
    {
        DataExamples.assertCommonRefusals(WorldFile::read, EXAMPLE, WorldFile.FORMAT, "title");
        DataExamples.assertCommonRefusals(WorldFile::read, EXAMPLE, WorldFile.FORMAT, "stages");
        DataExamples.assertRefused(WorldFile::read, EXAMPLE, "\"data/stage.json\"", "", "stages");
    }

    /**
     * Test that the stages keep their order.
     */
    @Test
    void testOrder()
    {
        final WorldFile world = WorldFile.read(DataExamples.change(EXAMPLE,
                                                                   "\"data/stage.json\"",
                                                                   "\"b.json\", \"a.json\""));

        assertEquals(List.of(new ResourceKey("b.json"), new ResourceKey("a.json")), world.stages());
    }
}
