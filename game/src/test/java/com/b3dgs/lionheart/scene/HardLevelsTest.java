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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.edit.Operation;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.stage.DifferencesFile;
import com.b3dgs.lionheart.stage.StageDifficulty;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test of the six hard levels made of differences (requirements P1 and E5; docs/levels.md, "Hard levels"): 1_2, 1_3,
 * 3_3, 4_1, 7_1 and 8_1 play their level and their placement with the operations of {@code hard.json}, and the normal
 * ones as they are.
 */
final class HardLevelsTest
{
    /** Version of the hard levels. */
    private static final String HARD = "hard";
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Steps played. */
    private static final int STEPS = 200;

    /**
     * Get the key of a stage file.
     * 
     * @param stage The stage, as {@code 1-2}.
     * @return The key.
     */
    private static ResourceKey key(String stage)
    {
        return new ResourceKey("worlds/world-" + stage.charAt(0) + "/levels/" + stage + "/stage.json");
    }

    /**
     * Create the play of a stage from its start.
     * 
     * @param stage The stage, as {@code 1-2}.
     * @param levels The version of the levels.
     * @return The play.
     */
    private static StagePlay play(String stage, String levels)
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             new StageStart(key(stage), levels, 1.0, LevelProgress.NO_ORDER, false),
                             Actions.createPlayers(1),
                             PlayTouch.split(new ViewSize(320, 240), 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Load the level of a stage.
     * 
     * @param stage The stage, as {@code 1-2}.
     * @param levels The version of the levels.
     * @return The level.
     */
    private static Level level(String stage, String levels)
    {
        final StageFile file = StageFile.load(RESOURCES, key(stage));
        return file.loadLevel(RESOURCES, file.getDifficulty(levels));
    }

    /**
     * Load the placement of a stage.
     * 
     * @param stage The stage, as {@code 1-2}.
     * @param levels The version of the levels.
     * @return The placement.
     */
    private static PlacementFile placement(String stage, String levels)
    {
        final StageFile file = StageFile.load(RESOURCES, key(stage));
        return file.loadPlacement(RESOURCES, file.getDifficulty(levels));
    }

    /**
     * Find a record.
     * 
     * @param placement The placement.
     * @param number The number of the record.
     * @return The record.
     */
    private static Placed find(PlacementFile placement, int number)
    {
        return placement.records().stream().filter(placed -> placed.getRecord() == number).findFirst().orElseThrow();
    }

    /**
     * Count the operations of a level on the rows of a member of its tile layers.
     * 
     * @param operations The operations.
     * @param member The member, {@code rows} or {@code marks}.
     * @return The count of the {@code replace} operations.
     */
    private static long count(List<Operation> operations, String member)
    {
        return operations.stream()
                         .filter(operation -> operation.getKind() == Operation.Kind.REPLACE)
                         .filter(operation -> operation.getPath().getText().matches("/layers/\\d+/" + member + "/\\d+"))
                         .count();
    }

    /**
     * Test the level of each stage: as many rows of tiles and of marks changed as {@code replace} operations on rows,
     * and a cell whose tile differs.
     * 
     * @param stage The stage.
     * @param rows The rows of tiles changed.
     * @param marks The rows of marks changed.
     * @param tx The column of the cell.
     * @param ty The row of the cell, from the bottom.
     * @param normalTile The tile of the normal level.
     * @param hardTile The tile of the hard level.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "1-2, 61, 0, 361, 0, 60, 512", "1-3, 42, 1, 156, 0, 88, 527", "3-3, 10, 0, 8, 45, 630, 702",
        "4-1, 12, 2, 19, 0, 168, 554", "7-1, 10, 0, 28, 11, 326, 107", "8-1, 1, 0, 231, 39, 0, 79"
    })
    void testLevel(String stage, int rows, int marks, int tx, int ty, int normalTile, int hardTile)
    {
        final StageDifficulty difficulty = StageFile.load(RESOURCES, key(stage)).getDifficulty(HARD);
        final DifferencesFile differences = DifferencesFile.load(RESOURCES, difficulty.differences());
        assertEquals(rows, count(differences.level(), "rows"));
        assertEquals(marks, count(differences.level(), "marks"));

        final Level normal = level(stage, StageStart.NORMAL);
        final Level hard = level(stage, HARD);
        assertEquals(normal.width(), hard.width());
        assertEquals(normal.height(), hard.height());
        assertEquals(normal.layers().size(), hard.layers().size());
        final TileLayer before = (TileLayer) normal.layers().get(0);
        final TileLayer after = (TileLayer) hard.layers().get(0);
        int changedRows = 0;
        int changedMarks = 0;
        for (int y = 0; y < normal.height(); y++)
        {
            boolean tile = false;
            boolean mark = false;
            for (int x = 0; x < normal.width(); x++)
            {
                tile |= before.getTile(x, y) != after.getTile(x, y);
                mark |= before.hasMarks() && before.getMarks(x, y) != after.getMarks(x, y);
            }
            changedRows += tile ? 1 : 0;
            changedMarks += mark ? 1 : 0;
        }
        assertEquals(rows, changedRows);
        assertEquals(marks, changedMarks);
        assertEquals(normalTile, before.getTile(tx, ty));
        assertEquals(hardTile, after.getTile(tx, ty));
    }

    /**
     * Test the placement of each stage: its count of records, and a record that differs.
     * 
     * @param stage The stage.
     * @param normalCount The records of the normal placement.
     * @param hardCount The records of the hard placement.
     * @param number The number of the record.
     * @param normalX The left of its area in the normal placement, m.
     * @param hardX The left of its area in the hard placement, m.
     * @param normalParam The parameter 1 of the normal record.
     * @param hardParam The parameter 1 of the hard record.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "1-2, 204, 234, 117, 89, 40, 0, 31", "1-3, 241, 277, 136, 243, 168, 0, 161", "3-3, 133, 156, 92, 118, 105, 25, 25",
        "4-1, 197, 197, 179, 627, 628, 5, 5", "7-1, 76, 76, 57, 11, 11, 250, 200", "8-1, 210, 216, 52, 244, 242, 0, 0"
    })
    void testPlacement(String stage,
                       int normalCount,
                       int hardCount,
                       int number,
                       double normalX,
                       double hardX,
                       int normalParam,
                       int hardParam)
    {
        final PlacementFile normal = placement(stage, StageStart.NORMAL);
        final PlacementFile hard = placement(stage, HARD);
        assertEquals(normalCount, normal.records().size());
        assertEquals(hardCount, hard.records().size());
        assertEquals(normalX, find(normal, number).getX());
        assertEquals(hardX, find(hard, number).getX());
        assertEquals(normalParam, find(normal, number).getParam(1));
        assertEquals(hardParam, find(hard, number).getParam(1));
    }

    /**
     * Test the 805 operations on the placement of 4_1: the flags of record 24, the place of the in-place point 102 and of
     * record 179.
     */
    @Test
    void testCave()
    {
        final StageFile file = StageFile.load(RESOURCES, key("4-1"));
        assertEquals(805,
                     DifferencesFile.load(RESOURCES, file.getDifficulty(HARD).differences()).placement().size());

        final PlacementFile normal = placement("4-1", StageStart.NORMAL);
        final PlacementFile hard = placement("4-1", HARD);
        assertTrue(find(normal, 24).hasFlag(Placed.ALREADY_INITIALIZED));
        assertFalse(find(hard, 24).hasFlag(Placed.ALREADY_INITIALIZED));
        assertEquals(870.0, find(normal, 102).getX());
        assertEquals(866.0, find(hard, 102).getX());
        assertEquals(5555, find(hard, 102).getParam(1));
        assertEquals(628.0, find(hard, 179).getX());

    }

    /**
     * Test the boss points of the hard levels: the in-place points of 4_1, and the point 284 of 1_3 (248 in the normal
     * one).
     */
    @Test
    void testBossPoints()
    {
        try (StagePlay cave = play("4-1", HARD);
             StagePlay normal = play("1-3", StageStart.NORMAL);
             StagePlay hard = play("1-3", HARD))
        {
            assertTrue(BossPoints.hasInPlacePoint(cave.getStage()));
            assertEquals(BossCheckpoints.findOrder(normal.getStage(), "checkpoint-248"),
                         BossPoints.getBossPointOrder(normal.getStage()));
            assertEquals(BossCheckpoints.findOrder(hard.getStage(), "checkpoint-284"),
                         BossPoints.getBossPointOrder(hard.getStage()));
        }
    }

    /**
     * Test the start of each hard stage: its actors are those of the hard placement, its cells those of the hard level,
     * and the hero stands on the start.
     * 
     * @param stage The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "1-2", "1-3", "3-3", "4-1", "7-1", "8-1"
    })
    void testPlayHard(String stage)
    {
        try (StagePlay play = play(stage, HARD))
        {
            assertPlayed(play, stage, HARD);
        }
    }

    /**
     * Test that the normal stages play the files as they are.
     * 
     * @param stage The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "1-2", "1-3", "3-3", "4-1", "7-1", "8-1"
    })
    void testPlayNormal(String stage)
    {
        try (StagePlay play = play(stage, StageStart.NORMAL))
        {
            assertPlayed(play, stage, StageStart.NORMAL);
            final PlacementFile file = PlacementFile.load(RESOURCES, play.getStage().getPlacement());
            assertEquals(file.records().toString(), play.getStage().getObjects().records().toString());
        }
    }

    /**
     * Check the level and the placement of a play, then play it without input.
     * 
     * @param play The play.
     * @param stage The stage.
     * @param levels The version of the levels.
     */
    private static void assertPlayed(StagePlay play, String stage, String levels)
    {
        final StageLevel played = play.getStage();
        assertEquals(levels, played.getDifficulty().levels());
        final TileLayer ground = (TileLayer) level(stage, levels).layers().get(0);
        for (int y = 0; y < ground.height(); y++)
        {
            for (int x = 0; x < ground.width(); x++)
            {
                assertEquals(ground.getTile(x, y), played.getMap().get(x, y));
            }
        }
        for (final Placed placed : placement(stage, levels).records())
        {
            final Placed spawned = play.getActors().getSpawn().find(placed.getRecord());
            assertNotNull(spawned);
            assertEquals(placed.toString(), spawned.toString());
        }
        final double feet = play.getPlace(0).getY();
        final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
        for (int i = 0; i < STEPS; i++)
        {
            play.step(inputs);
        }
        assertFalse(play.isEnded());
        assertEquals(0, play.getRestarts(0));
        assertEquals(played.getStartX(), play.getPlace(0).getX(), 1.0E-9);
        assertEquals(feet, play.getPlace(0).getY(), 1.0E-9, "He stands on the ground under the start");
        assertFalse(play.getHeroes().get(play.getSimulation().getHero(0)).isInAir());
    }
}
