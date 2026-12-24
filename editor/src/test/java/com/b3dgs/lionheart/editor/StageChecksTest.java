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
package com.b3dgs.lionheart.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.editor.DataFile;
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.resources.FileProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * Test {@link StageChecks} (requirement E4, "Checks"): missing level, missing start, unknown pairs of tiles.
 */
final class StageChecksTest
{
    /** The data folder of the game. */
    private static final File DATA = new File("../game/src/main/resources");
    /** The resources of the data folder. */
    private static final Resources RESOURCES = new Resources(new FileProvider(DATA));
    /** Cells of the dusk stage with a pair of tiles never seen in the swamp (docs/editor.md). */
    private static final int DUSK_UNKNOWN = 38;
    /** Cells of the first stage of a tileset drawn for the remake with a pair absent from its catalogue. */
    private static final int CATALOGUE_UNKNOWN = 94;

    /** A stage file, its level to give. */
    private static final String STAGE = """
        {"format": "lionheart.stage", "version": 1, "theme": "worlds/custom/theme/dusk.json",
         "level": "%s", "difficulties": [{"levels": "normal"}]}
        """;

    /**
     * Read a stage file as {@code validate} does.
     * 
     * @param resources The resources of the stage.
     * @param level The level of the stage.
     */
    private static void check(Resources resources, String level)
    {
        final ResourceKey key = new ResourceKey("stage.json");
        StageChecks.check(new DataFile(key.path(),
                                       new JsonReader().read(STAGE.formatted(level), key.path()),
                                       resources,
                                       key,
                                       null));
    }

    /**
     * Test that a stage file is checked with the levels it plays: a level with an exit to nowhere is refused.
     * 
     * @param folder The folder of the stage.
     * @throws IOException If the level cannot be written.
     */
    @Test
    void testCheck(@TempDir Path folder) throws IOException
    {
        check(RESOURCES, DuskStage.LEVEL.path());
        check(RESOURCES, "worlds/custom/none.json");

        Files.writeString(folder.resolve("level.json"), """
            {"format": "lionengine.level", "version": 1, "width": 4, "height": 4, "layers": [
             {"name": "objects", "objects": [], "entries": [{"name": "start", "point": [1, 1]}],
              "exits": [{"name": "exit", "area": [3, 1, 1, 1], "level": "none.json", "entry": "start"}]}]}
            """);
        final Resources resources = new Resources(new FileProvider(folder.toFile()));
        final RuntimeException refused = assertThrows(RuntimeException.class, () -> check(resources, "level.json"));
        assertTrue(String.valueOf(refused.getMessage()).contains("none.json"), refused.getMessage());
    }

    /**
     * Test the start of the levels.
     */
    @Test
    void testStart()
    {
        assertEquals(List.of(DuskStage.LEVEL), StageChecks.levels(RESOURCES, DuskStage.STAGE));
        assertTrue(StageChecks.hasStart(new LevelLoader(RESOURCES).load(DuskStage.LEVEL)));
        final ResourceKey slopes = new ResourceKey("worlds/test/levels/slopes/level.json");
        assertFalse(StageChecks.hasStart(new LevelLoader(RESOURCES).load(slopes)));
    }

    /**
     * Test the unknown pairs of tiles of the dusk stage against the maps of the swamp: the seams the brush left.
     * 
     * @throws IOException If the data cannot be listed.
     */
    @Test
    void testUnknownPairs() throws IOException
    {
        assertEquals(DUSK_UNKNOWN, StageChecks.unknownPairs(RESOURCES, DATA, DuskStage.LEVEL).size());
    }

    /**
     * Test that a tileset drawn for the remake, without a map of the original, learns its pairs from its catalogue
     * ({@code brush/catalogue.json}).
     *
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testUnknownPairsOfCatalogue() throws IOException
    {
        assertEquals(CATALOGUE_UNKNOWN,
                     StageChecks.unknownPairs(RESOURCES, DATA, new ResourceKey("worlds/desert/levels/d-1/level.json"))
                                .size());
    }
}
