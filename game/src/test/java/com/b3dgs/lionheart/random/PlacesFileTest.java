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
package com.b3dgs.lionheart.random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.tilemap.TileBlock;
import com.b3dgs.lionengine.tilemap.TileBlocks;
import com.b3dgs.lionheart.actor.PlacedArea;

/**
 * Test {@link PlacesFile} and {@link BlockSet}: the file beside a blocks file, and the two together.
 */
final class PlacesFileTest
{
    /** A place with a pickup. */
    private static final BlockPlace HOLE = new BlockPlace("hole",
                                                          6,
                                                          8,
                                                          List.of(new BlockPickup(2,
                                                                                  5,
                                                                                  new PlacedArea(4.0, 8.5, 1.0, 1.0))));

    /**
     * Read a document.
     * 
     * @param text The document.
     * @return The places.
     */
    private static PlacesFile read(String text)
    {
        return PlacesFile.read(new JsonReader().read(text, "places.json"));
    }

    /**
     * Test that a file written is read back.
     */
    @Test
    void testWrite()
    {
        final PlacesFile file = new PlacesFile(12, List.of(HOLE, new BlockPlace("flat", 4, 4, List.of())));
        final PlacesFile back = PlacesFile.read(new JsonReader().read(file.write(), "places.json"));

        assertEquals(file, back);
        assertArrayEquals(file.write(), back.write());
        assertEquals(2, back.places().get(0).getRise());
    }

    /**
     * Test the documents refused.
     */
    @Test
    void testRefused()
    {
        assertEquals(1, read("""
            {"format": "lionheart.blocks", "version": 1, "sky": 0, "places": [{"name": "a", "entry": 1, "exit": 1}]}
            """).places().size());
        for (final String text : List.of("""
            {"format": "lionheart.other", "version": 1, "sky": 0, "places": [{"name": "a", "entry": 1, "exit": 1}]}
            """, """
            {"format": "lionheart.blocks", "version": 1, "sky": 0, "places": []}
            """, """
            {"format": "lionheart.blocks", "version": 1, "sky": 0, "places": [{"name": "a", "entry": 1}]}
            """, """
            {"format": "lionheart.blocks", "version": 1, "sky": 0, "places": [{"name": "a", "entry": 1, "exit": 1,
             "pickups": [{"enemy": 1, "type": 5, "area": [1.0, 2.0]}]}]}
            """))
        {
            assertThrows(DefinitionException.class, () -> read(text), text);
        }
    }

    /**
     * Test that the blocks and the places have the same names, in the same order.
     */
    @Test
    void testBlockSet()
    {
        final TileBlocks blocks = new TileBlocks(new ResourceKey("tiles.json"));
        blocks.add(new TileBlock("hole", 1, 1, new int[1], null));

        final BlockSet set = new BlockSet(blocks, new PlacesFile(12, List.of(HOLE)));
        assertEquals(List.of("hole"), set.getNames());
        assertEquals(HOLE, set.getPlace("hole"));
        assertThrows(IllegalArgumentException.class, () -> set.getPlace("other"));
        final PlacesFile two = new PlacesFile(12, List.of(HOLE, HOLE));
        assertThrows(IllegalArgumentException.class, () -> new BlockSet(blocks, two));
        final PlacesFile other = new PlacesFile(12, List.of(new BlockPlace("other", 0, 0, List.of())));
        assertThrows(IllegalArgumentException.class, () -> new BlockSet(blocks, other));
    }
}
