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
package com.b3dgs.lionheart.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * Test the start of a stage told by the file of its levels ({@link StageStart#ofLevel}), as a playtest names it.
 */
final class StageStartTest
{
    /** Folder of the levels of the world 1. */
    private static final String FOLDER = "worlds/world-1/levels/";
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();

    /**
     * Test that a stage file, and a level file that no difficulty names, start as they are, in the normal levels.
     * 
     * @param file The file.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "1-1/stage.json", "1-1/level.json", "missing/hard.json"
    })
    void testNormal(String file)
    {
        final ResourceKey key = new ResourceKey(FOLDER + file);

        assertEquals(StageStart.of(key), StageStart.ofLevel(RESOURCES, key));
    }

    /**
     * Test that a hard level of its own, in a folder beside the stage file, starts the stage in its hard levels.
     */
    @Test
    void testOwnLevel()
    {
        final StageStart start = StageStart.ofLevel(RESOURCES, new ResourceKey(FOLDER + "1-1/hard/level.json"));

        assertEquals(FOLDER + "1-1/stage.json", start.stage().path());
        assertEquals("hard", start.levels());
        assertEquals(1.0, start.strength());
    }

    /**
     * Test that the differences of a hard level, beside the stage file, start the stage in its hard levels.
     */
    @Test
    void testDifferences()
    {
        final StageStart start = StageStart.ofLevel(RESOURCES, new ResourceKey(FOLDER + "1-2/hard.json"));

        assertEquals(FOLDER + "1-2/stage.json", start.stage().path());
        assertEquals("hard", start.levels());
    }
}
