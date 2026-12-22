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
package com.b3dgs.lionheart.reach;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.DataExamples;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.input.Actions;

/**
 * Test {@link Route} and {@link Hold}.
 */
final class RouteTest
{
    /** Right, then right and jump, then nothing. */
    private static final Route ROUTE = new Route(List.of(Hold.of(5, Actions.RIGHT),
                                                         Hold.of(7, Actions.RIGHT),
                                                         Hold.of(3, Actions.RIGHT, Actions.JUMP),
                                                         Hold.of(10)));

    /**
     * Write a route and read it again.
     * 
     * @param route The route.
     * @return The route read.
     */
    private static Route copy(Route route)
    {
        final JsonWriter json = new JsonWriter().beginObject();
        route.write(json);
        json.endObject();
        return Route.read(new JsonReader().read(json.toBytes(), "route").asObject());
    }

    /**
     * The holds of the same actions are one, the steps are added, the next route follows.
     */
    @Test
    void testHolds()
    {
        assertEquals(3, ROUTE.holds().size());
        assertEquals(Hold.of(12, Actions.RIGHT), ROUTE.holds().get(0));
        assertEquals(25, ROUTE.getSteps());
        assertEquals(0, Route.EMPTY.getSteps());
        assertEquals(50, ROUTE.then(ROUTE).getSteps());
        assertEquals(ROUTE, Route.EMPTY.then(ROUTE));
        assertThrows(IllegalArgumentException.class, () -> new Hold(0, 0));
    }

    /**
     * A route is the steps and the input of a playtest.
     */
    @Test
    void testPlaytest()
    {
        final JsonObject script = DataFiles.read(DataExamples.resources(), new ResourceKey("playtests/stage-dusk.json"))
                                           .asObject();
        final Route route = Route.read(script);

        assertEquals(List.of(Hold.of(275, Actions.RIGHT),
                             Hold.of(20, Actions.RIGHT, Actions.JUMP),
                             Hold.of(405, Actions.RIGHT)),
                     route.holds());
        assertEquals(route, copy(route));
        assertEquals(ROUTE, copy(ROUTE));
        assertEquals(Route.EMPTY, copy(Route.EMPTY));
    }

    /**
     * An unknown action is refused.
     */
    @Test
    void testUnknown()
    {
        final String text = "{\"steps\": 2, \"input\": [{\"step\": 1, \"action\": \"fly\", \"down\": true}]}";
        final JsonObject script = new JsonReader().read(text.getBytes(StandardCharsets.UTF_8), "route").asObject();

        assertThrows(IllegalArgumentException.class, () -> Route.read(script));
    }
}
