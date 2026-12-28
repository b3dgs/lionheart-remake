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
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.core.DataExamples;

/**
 * Test {@link ActorTypeFile} on its example, {@code data/actor.json}: a box of 16 x 32 pixels whose top left is 8
 * pixels left of the pivot and 32 above it.
 */
final class ActorTypeFileTest
{
    /** Name of the example. */
    private static final String EXAMPLE = "actor";
    /** Type of the example. */
    private static final int TYPE = 3;

    /**
     * Test the reading of the example, the box in meters, y upwards.
     */
    @Test
    void testExample()
    {
        final ActorTypeFile actor = ActorTypeFile.load(DataExamples.resources(), DataExamples.key(EXAMPLE));

        assertEquals(TYPE, actor.type());
        assertEquals(DataExamples.key("sheet"), actor.sheet());
        assertEquals(2, actor.hits());
        assertEquals(new ActorBox(-0.5, 2.0, 1.0, 2.0), actor.box());
        assertNull(actor.values());
    }

    /**
     * Test the defaults: no hit counted, no box, values kept as written.
     */
    @Test
    void testDefaults()
    {
        final ActorTypeFile actor = ActorTypeFile.read(DataExamples.change(EXAMPLE,
                                                                           "\"hits\": 2,\n  \"box\": {\n    \"x\": -8,\n    \"y\": -32,\n    \"width\": 16,\n    \"height\": 32\n  }",
                                                                           "\"values\": {\"speed\": 1}"));

        assertEquals(Actor.CANNOT_BE_HIT, actor.hits());
        assertNull(actor.box());
        assertEquals(1, actor.values().asObject().get("speed").asInt());
    }

    /**
     * Test the boxes of some pictures: theirs for their cells, the box of the actor for the others.
     */
    @Test
    void testBoxes()
    {
        final ActorTypeFile actor = ActorTypeFile.read(DataExamples.change(EXAMPLE,
                                                                           "\"hits\": 2,",
                                                                           "\"boxes\": [{\"first\": 2, \"last\": 3, \"box\": {\"x\": 16, \"width\": 8, \"height\": 8}}],"));

        assertEquals(actor.box(), actor.getBox(-1));
        assertEquals(actor.box(), actor.getBox(1));
        assertEquals(new ActorBox(1.0, -0.0, 0.5, 0.5), actor.getBox(2));
        assertEquals(actor.getBox(2), actor.getBox(3));
        assertEquals(actor.box(), actor.getBox(4));
    }

    /**
     * Test the refusals: another format, a newer version, each missing field, an unknown field, values out of range.
     */
    @Test
    void testRefusals()
    {
        DataExamples.assertCommonRefusals(ActorTypeFile::read, EXAMPLE, ActorTypeFile.FORMAT, "type");
        DataExamples.assertCommonRefusals(ActorTypeFile::read, EXAMPLE, ActorTypeFile.FORMAT, "sheet");
        DataExamples.assertRefused(ActorTypeFile::read, EXAMPLE, "\"width\":", "\"wide\":", "width");
        DataExamples.assertRefused(ActorTypeFile::read, EXAMPLE, "\"type\": 3", "\"type\": -1", "type");
        DataExamples.assertRefused(ActorTypeFile::read, EXAMPLE, "\"hits\": 2", "\"hits\": -2", "hits");
        DataExamples.assertRefused(ActorTypeFile::read, EXAMPLE, "\"height\": 32", "\"height\": 0", "height");
    }
}
