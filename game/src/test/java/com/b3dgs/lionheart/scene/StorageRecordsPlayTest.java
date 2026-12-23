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

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.ActorSpawn;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.stage.StageDifficulty;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test of the stages without the storage records of the original (docs/levels.md, "Objects of a level"; the table
 * {@code convert.level.StorageRecords}): each stage loads in each difficulty and creates its objects, the storage
 * records are gone, their neighbours and the gaps between them are kept with their numbers, and each attachment still
 * finds its record.
 */
final class StorageRecordsPlayTest
{
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** The stages of the original. */
    private static final List<String> STAGES = List.of("1-1",
                                                       "1-2",
                                                       "1-3",
                                                       "1-e",
                                                       "2-1",
                                                       "2-2",
                                                       "3-1",
                                                       "3-2",
                                                       "3-3",
                                                       "4-1",
                                                       "5-1",
                                                       "5-e",
                                                       "6-1",
                                                       "6-e",
                                                       "7-1",
                                                       "7-2",
                                                       "8-1");
    /** The difficulties. */
    private static final List<String> LEVELS = List.of(StageStart.NORMAL, "hard");
    /** Steps played after the load. */
    private static final int STEPS = 2;
    /** Highest record number searched. */
    private static final int LAST = 700;

    // CHECKSTYLE OFF: MagicNumber
    /**
     * The bounds of the ranges of the removed records, by stage and played level: {@code stage/levels}, for the hard
     * levels of their own and those made of differences.
     */
    private static final Map<String, int[]> REMOVED = Map.ofEntries(Map.entry("1-1/normal", new int[]
    {
        1, 8
    }), Map.entry("1-1/hard", new int[]
    {
        1, 8
    }), Map.entry("1-2/normal", new int[]
    {
        52, 59
    }), Map.entry("1-2/hard", new int[]
    {
        55, 62
    }), Map.entry("1-3/normal", new int[]
    {
        1, 8
    }), Map.entry("1-3/hard", new int[]
    {
        1, 8
    }), Map.entry("2-1/normal", new int[]
    {
        45, 49
    }), Map.entry("2-1/hard", new int[]
    {
        57, 61
    }), Map.entry("2-2/normal", new int[]
    {
        96, 99
    }), Map.entry("2-2/hard", new int[]
    {
        116, 120
    }), Map.entry("3-1/normal", new int[]
    {
        74, 75, 107, 117
    }), Map.entry("3-1/hard", new int[]
    {
        105, 106, 139, 149
    }), Map.entry("3-2/normal", new int[]
    {
        10, 15, 17, 19, 21, 24
    }), Map.entry("3-2/hard", new int[]
    {
        11, 16, 18, 20, 22, 25
    }), Map.entry("3-3/normal", new int[]
    {
        67, 79
    }), Map.entry("3-3/hard", new int[]
    {
        76, 88
    }), Map.entry("4-1/normal", new int[]
    {
        28, 31, 34, 35, 125, 130
    }), Map.entry("4-1/hard", new int[]
    {
        29, 32, 36, 37, 128, 133
    }), Map.entry("7-1/normal", new int[]
    {
        1, 9
    }), Map.entry("7-1/hard", new int[]
    {
        1, 9
    }), Map.entry("8-1/normal", new int[]
    {
        1, 9
    }), Map.entry("8-1/hard", new int[]
    {
        1, 9
    }));
    // CHECKSTYLE ON: MagicNumber

    /**
     * Get the key of a stage file.
     *
     * @param stage The stage, as {@code 1-1}.
     * @return The key.
     */
    private static ResourceKey key(String stage)
    {
        return new ResourceKey("worlds/world-" + stage.charAt(0) + "/levels/" + stage + "/stage.json");
    }

    /**
     * Get the level played by a difficulty: the hard one for a hard level of its own or made of differences.
     *
     * @param stage The stage, as {@code 1-1}.
     * @param levels The difficulty.
     * @return The stage and the played level, {@code stage/levels}.
     */
    private static String played(String stage, String levels)
    {
        final StageDifficulty difficulty = StageFile.load(RESOURCES, key(stage)).getDifficulty(levels);
        final boolean own = difficulty != null && !difficulty.isSameLevel();
        return stage + "/" + (own ? levels : StageStart.NORMAL);
    }

    /**
     * Create the play of a stage from its start.
     *
     * @param stage The stage, as {@code 1-1}.
     * @param levels The difficulty.
     * @return The play.
     */
    private static StagePlay create(String stage, String levels)
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             new StageStart(key(stage), levels, 1.0, LevelProgress.NO_ORDER, false),
                             Actions.createPlayers(1),
                             PlayTouch.split(new ViewSize(320, 240), 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Get the removed records of a stage.
     *
     * @param key The stage and its difficulty, {@code stage/levels}.
     * @return The numbers, empty for none.
     */
    private static Set<Integer> removed(String key)
    {
        final Set<Integer> numbers = new TreeSet<>();
        final int[] bounds = REMOVED.getOrDefault(key, new int[0]);
        for (int i = 0; i < bounds.length; i += 2)
        {
            for (int number = bounds[i]; number <= bounds[i + 1]; number++)
            {
                numbers.add(Integer.valueOf(number));
            }
        }
        return numbers;
    }

    /**
     * Test each stage in each difficulty: it loads and creates objects, the storage records are gone, the records
     * around and between them are kept, each attachment finds its record.
     */
    @Test
    void testStages()
    {
        final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
        for (final String stage : STAGES)
        {
            for (final String levels : LEVELS)
            {
                final String key = played(stage, levels);
                try (StagePlay play = create(stage, levels))
                {
                    for (int i = 0; i < STEPS; i++)
                    {
                        play.step(inputs);
                    }
                    assertTrue(play.getActors().getCount() > 0, key + " creates its objects");
                    final ActorSpawn spawn = play.getActors().getSpawn();
                    final Set<Integer> removed = removed(key);
                    for (final Integer number : removed)
                    {
                        assertNull(spawn.find(number.intValue()), key + " storage record " + number);
                    }
                    if (!removed.isEmpty())
                    {
                        final int first = ((TreeSet<Integer>) removed).first().intValue();
                        final int last = ((TreeSet<Integer>) removed).last().intValue();
                        for (int number = Math.max(1, first - 1); number <= last + 1; number++)
                        {
                            if (!removed.contains(Integer.valueOf(number)))
                            {
                                assertNotNull(spawn.find(number), key + " kept record " + number);
                            }
                        }
                    }
                    for (int number = 1; number <= LAST; number++)
                    {
                        final Placed placed = spawn.find(number);
                        if (placed != null && placed.getAttached() != Placed.NO_RECORD)
                        {
                            assertNotNull(spawn.find(placed.getAttached()), key + " attachment of " + number);
                        }
                    }
                }
            }
        }
    }
}
