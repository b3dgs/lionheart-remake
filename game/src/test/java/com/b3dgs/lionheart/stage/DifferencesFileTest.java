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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.edit.Operation;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.core.DataExamples;

/**
 * Test {@link DifferencesFile} on its example, {@code data/differences.json}, applied to a small level and to a small
 * placement, {@code data/differences-level.json} and {@code data/differences-placement.json}.
 */
final class DifferencesFileTest
{
    /** Name of the example. */
    private static final String EXAMPLE = "differences";
    /** The resources of the tests. */
    private static final Resources RESOURCES = DataExamples.resources();
    /** The level changed. */
    private static final ResourceKey LEVEL = DataExamples.key("differences-level");
    /** The placement changed. */
    private static final ResourceKey PLACEMENT = DataExamples.key("differences-placement");

    /**
     * Test the reading of the example: the operations of each list, in order.
     */
    @Test
    void testExample()
    {
        final DifferencesFile differences = DifferencesFile.load(RESOURCES, DataExamples.key(EXAMPLE));

        assertEquals(List.of(Operation.Kind.REPLACE, Operation.Kind.ADD, Operation.Kind.REMOVE),
                     differences.level().stream().map(Operation::getKind).toList());
        assertEquals("/layers/1", differences.level().get(1).getPath().getText());
        assertEquals(List.of(Operation.Kind.REMOVE, Operation.Kind.REPLACE),
                     differences.placement().stream().map(Operation::getKind).toList());
        assertEquals(7, differences.placement().get(1).getValue().asInt());
    }

    /**
     * Test the operations applied to the level: a value replaced, a layer added, a list removed.
     */
    @Test
    void testApplyToLevel()
    {
        final DifferencesFile differences = DifferencesFile.load(RESOURCES, DataExamples.key(EXAMPLE));

        final Level level = LevelReader.read(differences.applyToLevel(RESOURCES, LEVEL), null, null);

        assertEquals(12, level.width());
        assertEquals(5, level.height());
        assertEquals(2, level.layers().size());
        assertEquals("added", level.layers().get(1).name());
        assertTrue(((ObjectLayer) level.layers().get(0)).entries().isEmpty());

        final Level normal = new LevelLoader(RESOURCES).load(LEVEL);
        assertEquals(10, normal.width());
        assertFalse(((ObjectLayer) normal.layers().get(0)).entries().isEmpty(), "The file is not changed");
    }

    /**
     * Test the operations applied to the placement: a record removed, then a parameter of the next one replaced.
     */
    @Test
    void testApplyToPlacement()
    {
        final DifferencesFile differences = DifferencesFile.load(RESOURCES, DataExamples.key(EXAMPLE));

        final PlacementFile placement = PlacementFile.read(differences.applyToPlacement(RESOURCES, PLACEMENT));

        assertEquals(1, placement.records().size());
        assertEquals(2, placement.records().get(0).getRecord());
        assertEquals(5, placement.records().get(0).getParam(1));
        assertEquals(7, placement.records().get(0).getParam(2));
    }

    /**
     * Test that empty lists change nothing.
     */
    @Test
    void testEmpty()
    {
        final DifferencesFile none = new DifferencesFile(List.of(), List.of());

        assertEquals(new LevelLoader(RESOURCES).load(LEVEL),
                     LevelReader.read(none.applyToLevel(RESOURCES, LEVEL), null, null));
        assertEquals(2, PlacementFile.read(none.applyToPlacement(RESOURCES, PLACEMENT)).records().size());
    }

    /**
     * Test that an operation on a place the document does not have is refused, with the name of the file changed.
     */
    @Test
    void testUnknownPlace()
    {
        final DifferencesFile wrong = new DifferencesFile(List.of(Operation.remove("/layers/3")), List.of());

        final DefinitionException exception = assertThrows(DefinitionException.class,
                                                           () -> wrong.applyToLevel(RESOURCES, LEVEL));
        assertTrue(exception.getMessage().contains(LEVEL.path()), exception.getMessage());
    }

    /**
     * Test the refusals: another format, a newer version, each missing list, an unknown field, an operation outside of
     * the three of the format, an operation without place, a wrong place, a value missing or in excess.
     */
    @Test
    void testRefusals()
    {
        DataExamples.assertCommonRefusals(DifferencesFile::read, EXAMPLE, DifferencesFile.FORMAT, "level");
        DataExamples.assertCommonRefusals(DifferencesFile::read, EXAMPLE, DifferencesFile.FORMAT, "placement");
        DataExamples.assertRefused(DifferencesFile::read, EXAMPLE, "\"add\"", "\"move\"", "op");
        DataExamples.assertRefused(DifferencesFile::read, EXAMPLE, "\"path\": \"/width\"", "\"path\": \"\"", "path");
        DataExamples.assertRefused(DifferencesFile::read, EXAMPLE, "\"/width\"", "\"width\"", "path");
        DataExamples.assertRefused(DifferencesFile::read,
                                   EXAMPLE,
                                   "\"path\": \"/width\",\n      \"value\": 12",
                                   "\"path\": \"/width\"",
                                   "value");
        DataExamples.assertRefused(DifferencesFile::read,
                                   EXAMPLE,
                                   "\"path\": \"/objects/0\"",
                                   "\"path\": \"/objects/0\", \"value\": 1",
                                   "value");
    }
}
