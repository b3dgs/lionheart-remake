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
import static org.junit.jupiter.api.Assertions.assertNull;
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

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.platform.PlatformRegistry;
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
 * Test the Underworld in play (docs/remake/underworld.md): its three stages, their tide, their objects, their places
 * and the story set.
 */
final class UnderworldStageTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Steps of a landing. */
    private static final int LAND = 30;
    /** Steps of a walk: more than two ways of a climber. */
    private static final int WALK = 250;
    /** Feet of a hero who does not drown at the highest tide of the first stage, tiles. */
    private static final double DRY = 21.0;
    /** Type of the climber. */
    private static final int CLIMBER = 27;
    /** Tolerance of a position, m. */
    private static final double TOLERANCE = 0.1;

    /** The input of the player, no key pressed. */
    private final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));

    /**
     * Get the folder of a stage.
     * 
     * @param stage The name of the stage.
     * @return The folder.
     */
    private static String getFolder(String stage)
    {
        return "worlds/underworld/levels/" + stage + "/";
    }

    /**
     * Get the key of the file of a stage.
     * 
     * @param stage The name of the stage.
     * @return The key.
     */
    private static ResourceKey getKey(String stage)
    {
        return new ResourceKey(getFolder(stage) + "stage.json");
    }

    /**
     * Create the play of a stage.
     * 
     * @param stage The name of the stage.
     * @param levels The levels.
     * @return The play.
     */
    private static StagePlay create(String stage, String levels)
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             new StageStart(getKey(stage), levels, 1.0, LevelProgress.NO_ORDER, false),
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
     * Count the live actors of each type.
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
     * Test that each stage loads in each difficulty with the same level, and that the hero stands on his start.
     * 
     * @param stage The stage.
     * @param levels The levels.
     * @param x His middle at the start.
     * @param y The floor of the start.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "u-1, normal, 6, 26.5", "u-1, hard, 6, 26.5", "u-2, normal, 4, 7", "u-2, hard, 4, 7", "u-e, normal, 20, 0.5",
        "u-e, hard, 20, 0.5"
    })
    void testStart(String stage, String levels, double x, double y)
    {
        try (StagePlay play = create(stage, levels))
        {
            assertEquals(new ResourceKey(getFolder(stage) + "level.json"), play.getStage().getFile().level());
            step(play, LAND);
            final Transformable place = play.getPlace(0);
            assertEquals(x, place.getX(), TOLERANCE, "middle of the hero");
            assertEquals(y, place.getY() - place.getHeight() / 2.0, TOLERANCE, "his feet");
            assertFalse(play.isEnded());
        }
    }

    /**
     * Test the records of each stage, by type.
     */
    @Test
    void testRecords()
    {
        assertEquals(Map.of(5, 25, 27, 27, 38, 3, 39, 1, 40, 2, 102, 2), getRecords("u-1"));
        assertEquals(Map.of(5, 8, 22, 25, 27, 3, 38, 1, 102, 5), getRecords("u-2"));
        assertEquals(Map.of(103, 1), getRecords("u-e"));
    }

    /**
     * Count the records of a stage by type.
     * 
     * @param stage The stage.
     * @return The number, by type.
     */
    private static Map<Integer, Integer> getRecords(String stage)
    {
        final Map<Integer, Integer> counts = new TreeMap<>();
        for (final Placed placed : getPlacement(stage).records())
        {
            counts.merge(Integer.valueOf(placed.getType()), Integer.valueOf(1), Integer::sum);
        }
        return counts;
    }

    /**
     * Load the placement of a stage.
     * 
     * @param stage The stage.
     * @return The placement.
     */
    private static PlacementFile getPlacement(String stage)
    {
        return PlacementFile.load(RESOURCES, new ResourceKey(getFolder(stage) + "placement.json"));
    }

    /**
     * Test the line of the tide in the play, pixels over the bottom of the map: at its highest place after the first
     * step, at its lowest one half a period later; the arena fills in 267 steps.
     * 
     * @param stage The stage.
     * @param steps The steps.
     * @param level The level.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "u-1, 1, 384", "u-1, 393, 224", "u-1, 785, 64", "u-1, 1571, 384", "u-2, 1, 128", "u-2, 242, 32",
        "u-2, 483, 128", "u-e, 1, -48", "u-e, 100, -4", "u-e, 267, 55", "u-e, 524, 32", "u-e, 1047, 80"
    })
    void testTide(String stage, int steps, int level)
    {
        try (StagePlay play = create(stage, StageStart.NORMAL))
        {
            final Transformable place = play.getPlace(0);
            final double y = 26.0;
            for (int i = 0; i < steps; i++)
            {
                place.setPosition(place.getX(), y);
                step(play, 1);
            }
            assertEquals(level, Scale.toPixels(WaterLine.get(play.getActors()).getLine()), 1.0);
        }
    }

    /**
     * Test the objects created around the hero, by type.
     * 
     * @param stage The stage.
     * @param x The place of the hero, tiles.
     * @param y The floor there.
     * @param type The type.
     * @param count The least number of objects of the type.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "u-1, 36, 26.5, 102, 2", "u-1, 20, 26.5, 27, 1", "u-1, 20, 26.5, 5, 4", "u-1, 104, 16.5, 27, 1",
        "u-1, 110, 26, 39, 1", "u-1, 110, 26, 40, 1", "u-1, 172, 31, 38, 1", "u-2, 34, 7, 22, 4", "u-2, 34, 7, 27, 1",
        "u-2, 26, 9, 102, 1", "u-2, 52, 9, 38, 1", "u-2, 85, 7, 5, 2"
    })
    void testObjects(String stage, double x, double y, int type, int count)
    {
        try (StagePlay play = create(stage, StageStart.NORMAL))
        {
            step(play, 1);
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
     * Test the walks: each climber of a ceiling goes as far as the one of the old remake on both sides of its start,
     * without falling, as its cells have a floor; those of the ground too.
     */
    @Test
    void testWalks()
    {
        int ceilings = 0;
        int grounds = 0;
        for (final Placed placed : getPlacement("u-1").records())
        {
            if (placed.getType() == CLIMBER && placed.getParam(2) == 0)
            {
                final boolean ceiling = (placed.getFlags() & 1) != 0;
                assertWalk(placed, ceiling);
                ceilings += ceiling ? 1 : 0;
                grounds += ceiling ? 0 : 1;
            }
        }
        assertEquals(10, ceilings);
        assertEquals(5, grounds);
    }

    /**
     * Check the walk of a climber, the hero on its left.
     * 
     * @param placed Its record.
     * @param ceiling {@code true} if it stays at its height.
     */
    private void assertWalk(Placed placed, boolean ceiling)
    {
        final String name = "record " + placed.getRecord();
        try (StagePlay play = create("u-1", StageStart.NORMAL))
        {
            step(play, 1);
            for (int i = 0; i < LAND; i++)
            {
                put(play, placed.getX() - 4.0, Math.max(DRY, placed.getY() - 2.0));
                step(play, 1);
            }
            final long id = find(play, placed.getRecord());
            final Transformable place = play.getActors().getTransformable(id);
            final double y = place.getY();
            double left = place.getX();
            double right = left;
            for (int i = 0; i < WALK; i++)
            {
                put(play, placed.getX() - 4.0, Math.max(DRY, placed.getY() - 2.0));
                step(play, 1);
                if (ceiling)
                {
                    assertEquals(y, place.getY(), 0.0, name + " on the ceiling");
                }
                left = Math.min(left, place.getX());
                right = Math.max(right, place.getX());
            }
            final double half = Scale.toMeters(placed.getParam(3));
            assertEquals(placed.getX() - half, left, TOLERANCE, name);
            assertEquals(placed.getX() + half, right, TOLERANCE, name);
        }
    }

    /**
     * Test the exits: the hero whose feet are near enough ends the stage, to the next level; on the last ledge under
     * the opening of the ceiling he has to jump.
     * 
     * @param stage The stage.
     * @param x The place of the hero.
     * @param y His feet.
     * @param next The next stage, empty if he is not at the exit.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "u-1, 242, 26.5, u-2", "u-1, 238, 26.5, ''", "u-2, 122.5, 12.5, u-e", "u-2, 122.5, 10, ''"
    })
    void testExit(String stage, double x, double y, String next)
    {
        try (StagePlay play = create(stage, StageStart.NORMAL))
        {
            step(play, 1);
            put(play, x, y);
            step(play, 1);
            assertEquals(!next.isEmpty(), play.isEnded());
            if (next.isEmpty())
            {
                assertNull(play.getExit());
            }
            else
            {
                assertEquals(new ResourceKey(getFolder(next) + "level.json"), play.getExit().level());
            }
        }
    }

    /**
     * Test the platform of the bridge that the boss leaves (floater 3 of the old remake): the type 0 without
     * waypoint stays at its place and holds the hero over the pit.
     */
    @Test
    void testBridge()
    {
        try (StagePlay play = create("u-e", StageStart.NORMAL))
        {
            step(play, 1);
            final ActorKind kind = play.getActors().getSet().getEnemy(5);
            assertEquals(PlatformRegistry.PATH_PLATFORM, kind.getType());
            final double top = 1.0;
            final long id = play.getActors()
                                .create(kind, Placed.at(kind.getType(), 12.0, top, 0), 12.0, top, 0, false);
            step(play, 2);
            put(play, 13.5, top - Scale.toMeters(9.0));
            step(play, 100);
            assertEquals(12.0, play.getActors().getTransformable(id).getX());
            assertEquals(top, play.getActors().getTransformable(id).getY());
            final Transformable hero = play.getPlace(0);
            assertEquals(top - Scale.toMeters(9.0), hero.getY() - hero.getHeight() / 2.0, TOLERANCE);
        }
    }

    /**
     * Test the story set: second of the launcher, its stages in their order, its end without the ending of the game.
     */
    @Test
    void testStory()
    {
        assertEquals("underworld", StoryIndex.load(RESOURCES).getNames().get(1));
        final StoryFile original = StoryFile.load(RESOURCES, StoryIndex.getKey("lionheart"));
        assertTrue(original.ending());
        final StoryFile story = StoryFile.load(RESOURCES, StoryIndex.getKey("underworld"));
        assertFalse(story.ending());
        assertEquals(original.difficulties(), story.difficulties());

        final StoryRun run = new StoryRun(story, DifficultyFile.load(RESOURCES, story.difficulties().get(1)));
        assertEquals(getKey("u-1"), run.getStage().stage());
        run.follow(run.chooseLink(new ResourceKey(getFolder("u-2") + "level.json"), id -> getLevel(story, id)));
        assertEquals(getKey("u-2"), run.getStage().stage());
        run.follow(run.chooseLink(new ResourceKey(getFolder("u-e") + "level.json"), id -> getLevel(story, id)));
        assertEquals(getKey("u-e"), run.getStage().stage());
        assertFalse(run.isEnded());
        run.followBossVictory();
        assertTrue(run.isEnded());
        assertEquals(List.of("u-1", "u-2", "u-e"), story.cheats());
    }

    /**
     * Get the level of a stage of a story.
     * 
     * @param story The story.
     * @param id The id of the stage.
     * @return The key of its level.
     */
    private static ResourceKey getLevel(StoryFile story, String id)
    {
        return StageFile.load(RESOURCES, story.getStage(id).stage()).level();
    }

    /**
     * Test the frames of the play at high and at low tide: many colours, those of the gradation and those of the water
     * under it. With the system property {@value StageFramesTest#FRAMES} naming a folder, they are written there.
     * 
     * @param stage The stage.
     * @param x The place of the hero, tiles.
     * @param y The floor there.
     * @param wait The height where he waits for the tide.
     * @param steps The steps before the frame.
     * @param name The end of the name of the file.
     * @throws IOException If a frame cannot be written.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "u-1, 36, 26.5, 26.5, 60, high", "u-1, 36, 26.5, 26.5, 785, low", "u-1, 127, 16.5, 25, 80, valley-high",
        "u-1, 127, 16.5, 25, 785, valley-low", "u-1, 118, 4.5, 25, 785, cave-low", "u-2, 32, 10, 10, 50, high",
        "u-2, 32, 10, 10, 242, low", "u-2, 122.5, 10, 10, 242, exit", "u-e, 27.5, 7, 7, 60, dry",
        "u-e, 27.5, 7, 7, 524, low", "u-e, 27.5, 7, 7, 1047, high"
    })
    void testFrames(String stage, double x, double y, double wait, int steps, String name) throws IOException
    {
        try (DrawnStage drawn = new DrawnStage(getKey(stage), SIZE, UnaryOperator.identity()))
        {
            drawn.step(1);
            for (int i = 0; i < steps; i++)
            {
                put(drawn.getPlay(), x, i < steps - LAND ? wait : y);
                drawn.step(1);
            }
            final int[] pixels = drawn.draw(1.0);
            drawn.write(pixels, stage + "-" + name + ".png");
            final Set<Integer> colors = new HashSet<>();
            for (final int pixel : pixels)
            {
                colors.add(Integer.valueOf(pixel & 0xFFFFFF));
            }
            assertTrue(colors.size() > 8, colors.size() + " colours");
        }
    }
}
