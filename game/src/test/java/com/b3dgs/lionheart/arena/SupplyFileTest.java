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
package com.b3dgs.lionheart.arena;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.actor.pickup.PickupRegistry;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test the file of the supply of an arena (docs/remake/versus.md, "Potion").
 */
final class SupplyFileTest
{
    /** A supply, its members to complete. */
    private static final String TEXT = """
        {"format": "lionheart.supply", "version": 1, %s,
         "object": {"record": 1, "enemy": 5, "type": 38, "area": [31, 32, 1, 1], "flags": 128}}
        """;

    /**
     * Read a supply.
     * 
     * @param members The time and the places.
     * @return The supply.
     */
    private static SupplyFile read(String members)
    {
        final JsonValue root = new JsonReader().read(TEXT.formatted(members), "supply");
        return SupplyFile.read(root);
    }

    /**
     * Test the supply of the versus: a small potion.
     */
    @Test
    void testVersus()
    {
        final SupplyFile file = SupplyFile.load(Game.createResources(),
                                                new ResourceKey("worlds/arena/levels/versus/supply.json"));
        assertEquals(PickupRegistry.SMALL_POTION, file.object().getType());
        assertEquals(1000, file.every());
        assertEquals(16.0, file.left());
        assertEquals(46.0, file.right());
    }

    /**
     * Test the refused values: no time, places in the wrong order.
     */
    @Test
    void testRefused()
    {
        assertEquals(100, read("\"every\": 2, \"left\": 1, \"right\": 3").every());
        for (final String refused : List.of("\"every\": 0, \"left\": 1, \"right\": 3",
                                            "\"every\": 2, \"left\": 4, \"right\": 3",
                                            "\"every\": 2, \"left\": 1"))
        {
            assertThrows(DefinitionException.class, () -> read(refused), refused);
        }
    }
}
