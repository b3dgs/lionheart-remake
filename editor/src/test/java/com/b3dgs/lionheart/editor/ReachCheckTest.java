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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.file.FileProvider;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.reach.Budget;

/**
 * Test {@link ReachCheck} and {@link StageRoutes} (requirement E4, "Checks"): the checkpoint that no route reaches is named.
 */
final class ReachCheckTest
{
    /** The data folder of the game. */
    private static final File DATA = new File("../game/src/main/resources");
    /** Columns of the test level. */
    private static final int WIDTH = 30;
    /** Rows of the test level. */
    private static final int HEIGHT = 16;
    /** First column of the high ground. */
    private static final int WALL = 13;
    /** Rows of the low ground. */
    private static final int LOW = 3;
    /** Rows of the high ground: 5 cells over the low one, the highest jump makes 4.4. */
    private static final int HIGH = 8;

    /**
     * Write the rows of a level, from the bottom.
     * 
     * @param ground The value of a cell of ground.
     * @param wall The value of a cell of ground that stops the hero from the left.
     * @return The JSON of the rows.
     */
    private static String rows(String ground, String wall)
    {
        final List<String> rows = new ArrayList<>();
        for (int y = 0; y < HEIGHT; y++)
        {
            final List<String> row = new ArrayList<>(Collections.nCopies(WIDTH, "."));
            for (int x = 0; x < WIDTH; x++)
            {
                if (y < LOW || y < HIGH && x >= WALL)
                {
                    row.set(x, ground);
                }
            }
            if (y >= LOW && y < HIGH)
            {
                row.set(WALL, wall);
            }
            rows.add('"' + String.join(" ", row) + '"');
        }
        return "[" + String.join(",", rows) + "]";
    }

    /**
     * Test a stage whose second checkpoint is over a wall too high for a jump, then the exit after it.
     * 
     * @param folder The folder of the stage.
     * @throws IOException If the stage cannot be written.
     */
    @Test
    void testCheckpoint(@TempDir Path folder) throws IOException
    {
        Files.writeString(folder.resolve("stage.json"), """
            {"format": "lionheart.stage", "version": 1, "theme": "worlds/world-1/theme/1-1.json",
             "level": "level.json", "difficulties": [{"levels": "normal"}]}
            """);
        Files.writeString(folder.resolve("level.json"), """
            {"format": "lionengine.level", "version": 1, "width": %d, "height": %d, "layers": [
             {"name": "ground", "tileset": "worlds/world-1/tilesets/1-1.json", "rows": %s, "marks": %s},
             {"name": "objects", "objects": [], "entries": [{"name": "start", "point": [2, 3]}],
              "checkpoints": [
               {"name": "low", "area": [8, 3, 1, 1], "restart": [8, 3], "order": 0},
               {"name": "high", "area": [18, 8, 1, 1], "restart": [18, 8], "order": 1}],
              "exits": [{"name": "exit", "area": [26, 8, 1, 1], "level": "level.json", "entry": "start"}]}]}
            """.formatted(Integer.valueOf(WIDTH),
                          Integer.valueOf(HEIGHT),
                          rows("0", "0"),
                          rows(".", Integer.toHexString(Marks.WALL_LEFT))));
        final Resources resources = new Resources(new FileProvider(folder.toFile()), new FileProvider(DATA));
        final List<StageRoute> told = new ArrayList<>();
        final List<StageRoute> routes = new StageRoutes(resources,
                                                        new ResourceKey("stage.json"),
                                                        "normal",
                                                        new Budget(500, 120, 0)).search(told::add);

        assertEquals(routes, told);
        assertEquals(List.of("low", "high", "exit"), routes.stream().map(StageRoute::name).toList());
        assertTrue(routes.get(0).answer().found());
        assertTrue(routes.get(0).toString().startsWith("low: reached from start in "), routes.get(0).toString());
        assertFalse(routes.get(1).answer().found());
        assertTrue(routes.get(1).toString().startsWith("high: " + StageRoute.NO_ROUTE + " from low "),
                   routes.get(1).toString());
        assertTrue(routes.get(1).answer().arrival().place().x() < WALL, routes.get(1).toString());
        assertTrue(routes.get(2).answer().found());
        assertEquals("high", routes.get(2).from());
    }

    /**
     * Test the arguments refused.
     */
    @Test
    void testUsage()
    {
        assertThrows(IllegalArgumentException.class, () -> ReachCheck.main(new String[0]));
    }
}
