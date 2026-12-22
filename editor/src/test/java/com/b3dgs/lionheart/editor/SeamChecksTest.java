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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.editor.DataFile;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelArea;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.level.LevelWriter;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.level.Transition;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.file.FileProvider;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.core.MemoryFiles;

/**
 * Test {@link SeamChecks} (docs/remake/passage.md, "The two stages"): the edges of the stages that meet of the custom
 * story, a cell that differs, too few common columns, no exit.
 */
final class SeamChecksTest
{
    /** The resources of the data folder. */
    private static final Resources RESOURCES = new Resources(new FileProvider(new File("../game/src/main/resources")));
    /** The custom story. */
    private static final ResourceKey STORY = new ResourceKey("stories/custom/story.json");
    /** The level of the first stage. */
    private static final ResourceKey FIRST = new ResourceKey(MeetStages.FIRST + MeetStages.LEVEL);
    /** The level of the second stage. */
    private static final ResourceKey SECOND = new ResourceKey(MeetStages.SECOND + MeetStages.LEVEL);

    /**
     * Read a level.
     * 
     * @param key The key of the level.
     * @return The level.
     */
    private static Level load(ResourceKey key)
    {
        return LevelReader.load(RESOURCES, key, null, null);
    }

    /**
     * Change a tile of a level.
     * 
     * @param level The level.
     * @param tx The column.
     * @param ty The row.
     * @return The level with another tile there.
     */
    private static Level change(Level level, int tx, int ty)
    {
        final TileLayer ground = BrushMeasure.ground(level);
        final int width = ground.width();
        final int[] tiles = new int[width * ground.height()];
        for (int i = 0; i < tiles.length; i++)
        {
            tiles[i] = ground.getTile(i % width, i / width);
        }
        tiles[ty * width + tx] = tiles[ty * width + tx] == 0 ? 1 : 0;
        return with(level, new TileLayer(ground.name(), ground.tileset(), width, ground.height(), tiles, null), null);
    }

    /**
     * Replace the ground of a level, or its exits.
     * 
     * @param level The level.
     * @param ground The ground, {@code null} to keep it.
     * @param exits The exits, {@code null} to keep them.
     * @return The level.
     */
    private static Level with(Level level, TileLayer ground, List<LevelExit> exits)
    {
        final List<LevelLayer> layers = new ArrayList<>();
        for (final LevelLayer layer : level.layers())
        {
            if (layer instanceof final ObjectLayer objects && exits != null)
            {
                layers.add(new ObjectLayer(objects.name(),
                                           objects.objects(),
                                           objects.shapes(),
                                           objects.entries(),
                                           objects.checkpoints(),
                                           exits));
            }
            else
            {
                layers.add(layer instanceof TileLayer && ground != null ? ground : layer);
            }
        }
        return new Level(level.width(),
                         level.height(),
                         level.tileSize(),
                         layers,
                         level.properties(),
                         level.references());
    }

    /**
     * Check a story file as the editor does.
     * 
     * @param resources The resources.
     * @param key The key of the story file.
     */
    private static void check(Resources resources, ResourceKey key)
    {
        SeamChecks.check(new DataFile(key.path(), DataFiles.read(resources, key), resources, key));
    }

    /**
     * Test the stories of the game: the edges of the stages that meet are the same.
     */
    @Test
    void testStories()
    {
        assertTrue(SeamChecks.isStory(RESOURCES, STORY));
        assertFalse(SeamChecks.isStory(RESOURCES, DuskStage.STAGE));
        assertEquals(List.of(), SeamChecks.seams(RESOURCES, STORY));
        assertDoesNotThrow(() -> check(RESOURCES, STORY));
        assertDoesNotThrow(() -> check(RESOURCES, new ResourceKey("stories/lionheart/story.json")));
    }

    /**
     * Test a cell of the common columns that differs: the first one is named, in both levels, and the story is refused.
     */
    @Test
    void testCell()
    {
        final Level changed = change(change(load(SECOND), 20, 7), 5, 3);
        assertEquals("Cell 85 3 differs from 5 3", SeamChecks.compareEdges(load(FIRST), changed, SECOND));
        final Level apart = change(load(SECOND), MeetStages.OVERLAP, 3);
        assertNull(SeamChecks.compareEdges(load(FIRST), apart, SECOND), "out of the common columns");

        final MemoryFiles files = new MemoryFiles(RESOURCES);
        files.keep(SECOND, LevelWriter.write(changed));
        final Resources resources = new Resources(files);
        final DefinitionException refused = assertThrows(DefinitionException.class, () -> check(resources, STORY));
        assertTrue(refused.getMessage().contains("normal: Cell 85 3 differs from 5 3"), refused.getMessage());
    }

    /**
     * Test the places that do not meet: no exit to the next level, an exit too near the end of the first one, an entry
     * between two cells.
     */
    @Test
    void testPlaces()
    {
        final Level first = load(FIRST);
        assertEquals("No exit to " + FIRST.path(), SeamChecks.compareEdges(first, first, FIRST));

        assertEquals("Too few common columns around the exit: 26", compareAt(first, 107.0, 6.875));
        assertTrue(compareAt(first, 97.5, 6.875).startsWith("The entry is not on whole cells"));
        assertTrue(compareAt(first, 97.0, 7.0).startsWith("The entry is not on whole cells"));
    }

    /**
     * Compare the edges with the exit moved.
     * 
     * @param first The first level.
     * @param x The left of the exit.
     * @param y The bottom of the exit.
     * @return What refuses the levels to meet.
     */
    private static String compareAt(Level first, double x, double y)
    {
        final LevelExit exit = new LevelExit("seam",
                                             new LevelArea(x, y, 1.0, 1.0),
                                             SECOND,
                                             DuskStage.START,
                                             Transition.FADE);
        return SeamChecks.compareEdges(with(first, null, List.of(exit)), load(SECOND), SECOND);
    }
}
