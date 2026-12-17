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
package com.b3dgs.lionheart.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;

/**
 * Test {@link Migrations}.
 */
final class MigrationsTest
{
    /**
     * Test that a document goes through the steps from its version to the current one, in order.
     */
    @Test
    void testUpgrade()
    {
        final JsonObject root = new JsonReader().read("{\"a\": 1, \"b\": 2, \"c\": 3}", "a.json").asObject();
        final List<UnaryOperator<JsonObject>> steps = List.of(object -> object.with("a", object.get("b")),
                                                              object -> object.with("a", object.get("c")));

        assertEquals(3, Migrations.upgrade(root, 1, steps).get("a").asInt());
        assertEquals(3, Migrations.upgrade(root, 2, steps).get("a").asInt());
        assertSame(root, Migrations.upgrade(root, 3, steps));
        assertEquals(2, Migrations.upgrade(root, 1, steps.subList(0, 1)).get("a").asInt());
        assertThrows(IllegalArgumentException.class, () -> Migrations.upgrade(root, 0, steps));
        assertThrows(IllegalArgumentException.class, () -> Migrations.upgrade(root, 4, steps));
    }
}
