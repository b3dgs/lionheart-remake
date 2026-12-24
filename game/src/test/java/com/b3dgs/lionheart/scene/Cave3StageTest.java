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

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryIndex;
import com.b3dgs.lionheart.stage.StoryRun;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the third spider cave in play (docs/remake/third-cave.md): the stage 2-3 in its two levels, its objects, its
 * start, its exit and its story set.
 */
final class Cave3StageTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Folder of the stage. */
    private static final String FOLDER = "worlds/world-2/levels/2-3/";
    /** The stage file. */
    private static final ResourceKey STAGE = new ResourceKey(FOLDER + "stage.json");
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Steps of the landing at the start. */
    private static final int LAND = 30;
    /** Steps played without action. */
    private static final int STEPS = 500;
    /** Steps of a walk: more than two ways of a spider. */
    private static final int WALK = 200;
    /** Type of the small spider. */
    private static final int SMALL_SPIDER = 27;
    /** Number of small spiders on the ceiling. */
    private static final int CEILINGS = 15;
    /** The column of the start, tiles. */
    private static final int START_X = 56;
    /** The floor of the start, tiles from the bottom. */
    private static final int START_Y = 31;
    /** The exit, tiles. */
    private static final int EXIT_X = 260;
    /** The floor of the exit, tiles from the bottom. */
    private static final int EXIT_Y = 8;
    /** Colour of the stones: 765 of 2-2, 657 here. */
    private static final int STONE = 0x665577;
    /** A colour that the objects alone have: 373 of 2-2, 357 for them and 369 for the tiles. */
    private static final int SPIDER = 0x335577;
    /** Tolerance of a position, m. */
    private static final double TOLERANCE = 0.1;

    /** The input of the player, no key pressed. */
    private final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));

    /**
     * Create the play.
     * 
     * @param levels The levels.
     * @return The play.
     */
    private static StagePlay create(String levels)
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             new StageStart(STAGE, levels, 1.0, LevelProgress.NO_ORDER, false),
                             Actions.createPlayers(1),
                             PlayTouch.split(SIZE, 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Run steps without action.
     * 
     * @param play The play.
     * @param count The steps.
     */
    private void step(StagePlay play, int count)
    {
        for (int i = 0; i < count; i++)
        {
            inputs.get(0).clear();
            play.step(inputs);
        }
    }

    /**
     * Put the hero on a floor.
     * 
     * @param play The play.
     * @param x His middle, m.
     * @param y The floor, m.
     */
    private static void put(StagePlay play, double x, double y)
    {
        final Transformable place = play.getPlace(0);
        final double middle = y + place.getHeight() / 2.0 + Scale.toMeters(1.0);
        place.setPosition(x, middle);
        place.setPreviousPosition(x, middle);
    }

    /**
     * Count the live actors of each record type.
     * 
     * @param play The play.
     * @return The number, by type.
     */
    private static Map<Integer, Integer> count(StagePlay play)
    {
        final Map<Integer, Integer> counts = new TreeMap<>();
        for (int i = 0; i < play.getActors().getCount(); i++)
        {
            final long id = play.getActors().getOrdered(i);
            counts.merge(Integer.valueOf(play.getActors().get(id).getKind().getType()), Integer.valueOf(1), Integer::sum);
        }
        return counts;
    }

    /**
     * Test that the stage loads in each difficulty with the same level, and that the hero stands on his start.
     * 
     * @param levels The levels.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "normal", "hard"
    })
    void testStart(String levels)
    {
        try (StagePlay play = create(levels))
        {
            assertEquals(new ResourceKey(FOLDER + "level.json"), play.getStage().getFile().level());
            step(play, LAND);
            final Transformable place = play.getPlace(0);
            assertEquals(START_X, place.getX(), TOLERANCE, "middle of the hero");
            assertEquals(START_Y, place.getY() - place.getHeight() / 2.0, TOLERANCE, "his feet");

            step(play, STEPS);
            assertFalse(play.isEnded());
        }
    }

    /**
     * Test the records: each object of the old stage file is one of a kind of world 2.
     */
    @Test
    void testRecords()
    {
        final PlacementFile placement = PlacementFile.load(RESOURCES, new ResourceKey(FOLDER + "placement.json"));
        final Map<Integer, Integer> counts = new TreeMap<>();
        for (final Placed placed : placement.records())
        {
            counts.merge(Integer.valueOf(placed.getType()), Integer.valueOf(1), Integer::sum);
        }

        assertEquals(Map.of(5, 46, 12, 5, 27, 60, 28, 3, 38, 5, 39, 1, 40, 3), counts);
    }

    /**
     * Test the objects created around the hero, by type: the big spider of the start with its three spiders of the
     * ceiling, the spiders that walk on the floor of the big hall, the last big spider with the six before the exit.
     * 
     * @param x The place of the hero, tiles.
     * @param y The floor there.
     * @param type The type.
     * @param count The least number of objects of the type.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "64, 31, 28, 1", "64, 31, 27, 3", "128, 30, 27, 7", "244, 8, 28, 1", "240, 8, 27, 6", "12, 32, 5, 7",
        "195, 37, 39, 1", "195, 37, 40, 1", "209, 20, 38, 1"
    })
    void testObjects(double x, double y, int type, int count)
    {
        try (StagePlay play = create(StageStart.NORMAL))
        {
            step(play, 1);
            put(play, x, y);
            step(play, 2);
            for (int i = 0; i < LAND; i++)
            {
                put(play, x, y);
                step(play, 1);
            }
            final Map<Integer, Integer> counts = count(play);
            assertTrue(counts.getOrDefault(Integer.valueOf(type), Integer.valueOf(0)).intValue() >= count,
                       type + ": " + counts);
        }
    }

    /**
     * Find the live actor of a record.
     * 
     * @param play The play.
     * @param number The number of the record.
     * @return The actor.
     */
    private static long find(StagePlay play, int number)
    {
        for (int i = 0; i < play.getActors().getCount(); i++)
        {
            final long id = play.getActors().getOrdered(i);
            final Placed placed = play.getActors().get(id).getRecord();
            if (placed != null && placed.getRecord() == number)
            {
                return id;
            }
        }
        throw new AssertionError("No actor of the record " + number);
    }

    /**
     * Test the walks: each spider with a walk goes as far as the one of the old remake on both sides of its start, the
     * ones of the ceiling without falling from it, as their cells have a floor.
     */
    @Test
    void testWalks()
    {
        final PlacementFile placement = PlacementFile.load(RESOURCES, new ResourceKey(FOLDER + "placement.json"));
        int ceilings = 0;
        for (final Placed placed : placement.records())
        {
            if (placed.getType() == SMALL_SPIDER && (placed.getFlags() & 1) != 0)
            {
                ceilings++;
                assertWalk(placed);
            }
        }
        assertEquals(CEILINGS, ceilings);
    }

    /**
     * Check the walk of a spider of the ceiling, the hero under it on its left.
     * 
     * @param placed Its record.
     */
    private void assertWalk(Placed placed)
    {
        final String name = "record " + placed.getRecord();
        try (StagePlay play = create(StageStart.NORMAL))
        {
            step(play, 1);
            for (int i = 0; i < LAND; i++)
            {
                put(play, placed.getX() - 4.0, placed.getY() - 4.0);
                step(play, 1);
            }
            final long id = find(play, placed.getRecord());
            final Transformable place = play.getActors().getTransformable(id);
            final double y = place.getY();
            double left = place.getX();
            double right = left;
            for (int i = 0; i < WALK; i++)
            {
                put(play, placed.getX() - 4.0, placed.getY() - 4.0);
                step(play, 1);
                assertEquals(y, place.getY(), 0.0, name + " on the ceiling");
                left = Math.min(left, place.getX());
                right = Math.max(right, place.getX());
            }
            assertEquals(placed.getX() - 1.5, left, TOLERANCE, name);
            assertEquals(placed.getX() + 1.5, right, TOLERANCE, name);
        }
    }

    /**
     * Test the left end of the cave: the hero who walks to it stays in the map.
     */
    @Test
    void testLeftBorder()
    {
        try (StagePlay play = create(StageStart.NORMAL))
        {
            step(play, 1);
            put(play, 4.0, 32.0);
            for (int i = 0; i < WALK; i++)
            {
                inputs.get(0).clear();
                inputs.get(0).setDigital(Actions.LEFT, true, i == 0, false);
                play.step(inputs);
            }
            final Transformable place = play.getPlace(0);
            assertTrue(place.getX() > 0.0 && place.getY() > 20.0, place.getX() + ", " + place.getY());
        }
    }

    /**
     * Test the exit: the hero in its area ends the stage, and the story with it.
     */
    @Test
    void testExit()
    {
        try (StagePlay play = create(StageStart.NORMAL))
        {
            step(play, 1);
            put(play, EXIT_X, EXIT_Y);
            step(play, 1);

            assertTrue(play.isEnded());
            assertEquals(new ResourceKey(FOLDER + "level.json"), play.getExit().level());
        }
    }

    /**
     * Test the story set: the launcher finds it, it starts on the stage and ends at its exit.
     */
    @Test
    void testStory()
    {
        final StoryIndex index = StoryIndex.load(RESOURCES);
        assertTrue(index.getNames().contains("third-cave"), index.getNames().toString());
        final StoryFile story = StoryFile.load(RESOURCES, StoryIndex.getKey("third-cave"));
        assertEquals(StoryFile.load(RESOURCES, StoryIndex.getKey("lionheart")).difficulties(), story.difficulties());
        assertTrue(Strings.load(RESOURCES, Strings.REFERENCE).has(story.title()));
        assertEquals(1, story.stages().size());
        assertEquals(STAGE, story.getStage(story.start()).stage());
        assertNotNull(StageFile.load(RESOURCES, STAGE));

        final StoryRun run = new StoryRun(story, DifficultyFile.load(RESOURCES, story.difficulties().get(1)));
        run.follow(run.chooseLink(new ResourceKey(FOLDER + "level.json"),
                                  id -> StageFile.load(RESOURCES, story.getStage(id).stage()).level()));
        assertTrue(run.isEnded());
    }

    /**
     * Test the frames of the play at the start and at two other places: the tiles are drawn. With the system property
     * {@value StageFramesTest#FRAMES} naming a folder, they are written there.
     * 
     * @param x The place of the hero, tiles.
     * @param y The floor there.
     * @param guard {@code true} if a big spider is in the frame: at 56 one walks in from the right, created by the window
     *            of the logic, wider than the view (docs/remake/views.md, "Decisions", 1).
     * @throws IOException If a frame cannot be written.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "56, 31, true", "128, 30, false", "246, 8, true"
    })
    void testFrames(double x, double y, boolean guard) throws IOException
    {
        try (DrawnStage stage = new DrawnStage("2-3", SIZE, UnaryOperator.identity()))
        {
            stage.step(1);
            for (int i = 0; i < 4 * LAND; i++)
            {
                put(stage.getPlay(), x, y);
                stage.step(1);
            }
            final int[] pixels = stage.draw(1.0);
            stage.write(pixels, "2-3-" + (int) x + ".png");
            final Set<Integer> colors = new HashSet<>();
            for (final int pixel : pixels)
            {
                colors.add(Integer.valueOf(pixel & 0xFFFFFF));
            }
            assertTrue(colors.contains(Integer.valueOf(STONE)), "the stones in the colours of the cave");
            assertEquals(guard, colors.contains(Integer.valueOf(SPIDER)), "the colours of the big spider alone");
        }
    }
}
