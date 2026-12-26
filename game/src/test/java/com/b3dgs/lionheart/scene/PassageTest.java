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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.FrameComparison;
import com.b3dgs.lionengine.graphics.FrameDifference;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.traits.Movable;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.core.MemoryFiles;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.StageCamera;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the passage without interruption from {@code meet-1} to {@code meet-2} (requirement T5, docs/remake/passage.md)
 * with the route of the playtest of the first stage: the load spread over the steps, the change in one step, the wait
 * for a load slower than the hero, the death after the seam, the wall and the save.
 */
final class PassageTest
{
    /** First column of the second stage in the first one, in meters: 80 cells. */
    private static final double OFFSET = 80.0;
    /** Column of the seam in the second stage, in meters. */
    private static final double SEAM = 17.0;
    /** The order of the checkpoint of each stage. */
    private static final int CHECKPOINT = 0;
    /** Most steps to the seam. */
    private static final int ROUTE = 900;
    /** Steps in which the slide ends, with the leaves of the stage left, and what they held is released. */
    private static final int RELEASE = 140;
    /** Most steps of a death and its restart. */
    private static final int DEATH = 1000;
    /** The folder of the second stage. */
    private static final String NEXT = "worlds/custom/levels/meet-2/";
    /** The tile of the hard version of the second stage. */
    private static final int HARD_TILE = 226;
    /** Precision of the places. */
    private static final double EPSILON = 1.0E-9;

    /**
     * Give the second stage the theme of the first one, without its leaves, which move in front of the tiles: its
     * picture is then the same around the seam, colours included.
     * 
     * @return The resources of the game with this stage file.
     */
    private static Resources sameTheme()
    {
        final Resources resources = Game.createResources();
        final ResourceKey stage = new ResourceKey("worlds/custom/levels/meet-2/stage.json");
        final MemoryFiles files = new MemoryFiles(resources);
        final String text = new String(files.keep(stage), StandardCharsets.UTF_8);
        files.keep(stage,
                   text.replace("worlds/custom/theme/dusk.json", "worlds/world-1/theme/1-1.json")
                       .getBytes(StandardCharsets.UTF_8));
        final ResourceKey theme = new ResourceKey(ChangedFiles.SWAMP);
        final String colours = new String(files.keep(theme), StandardCharsets.UTF_8);
        files.keep(theme, colours.replaceFirst(ChangedFiles.AMBIENCE, "").getBytes(StandardCharsets.UTF_8));
        return new Resources(files);
    }

    /**
     * Get the hero of a play.
     * 
     * @param play The play.
     * @return The hero.
     */
    private static Hero hero(StagePlay play)
    {
        return play.getHeroes().get(play.getHero(0));
    }

    /**
     * Test the route across the seam: the load starts at the last checkpoint of the first stage and is ended before the
     * hero is at the seam; from its start to the last release no step reads a file, gives the renderer more than one
     * piece nor releases more than one; the hero goes on at the same speed, in the same pose; the save names the second
     * stage, without checkpoint, and no stage was loaded but the first.
     */
    @Test
    void testRoute()
    {
        try (PassagePlay test = new PassagePlay(PassagePlay.WIDE))
        {
            final PlayScene scene = test.getScene();
            final StagePlay play = test.getPlay();
            final int held = test.getTextures().getAlive();
            boolean started = false;
            double x = 0.0;
            String pose = "";
            while (!test.isCrossed() && test.getStep() < ROUTE)
            {
                x = play.getPlace(0).getX();
                pose = play.getHeroes().getPose(hero(play));
                final boolean passed = play.getProgress().getOrder() == CHECKPOINT;
                test.getFiles().start();
                test.step();
                started = scene.getStage().getPassage() != null && scene.getStage().getPassage().getLoad() != null || started;
                assertEquals(started, passed || play.getProgress().getOrder() == CHECKPOINT || test.isCrossed());
                assertStep(test);
            }
            assertTrue(test.isCrossed());
            assertSame(play, test.getPlay());
            assertEquals(0, play.getRestarts(0));
            assertTrue(test.getLogged().isEmpty(), () -> test.getLogged().toString());
            assertEquals(Scale.toMeters(2.0), play.getPlace(0).getX() + OFFSET - x, EPSILON);
            assertEquals(pose, play.getHeroes().getPose(hero(play)));
            assertEquals(1, scene.getLoads());
            assertNull(scene.getStage().getPassage(), "the second stage leads to none");
            assertEquals(new Progress("meet-2", LevelProgress.NO_ORDER, 4, 4, 3, 2, 3, 1, 0L, false),
                         test.getProgress());

            for (int i = 0; i < RELEASE; i++)
            {
                test.getFiles().start();
                test.step();
                assertStep(test);
            }
            assertFalse(scene.getStage().release(), "everything is released");
            final int maps = scene.getStage().getDrawing().getActorSheets().size();
            assertEquals(held + maps, test.getTextures().getAlive(), "as the first stage, its index maps made before");
        }
    }

    /**
     * Check what a step of a passage does: no file read, one piece given to the renderer or released at most.
     * 
     * @param test The play.
     */
    private static void assertStep(PassagePlay test)
    {
        final int step = test.getStep();
        assertEquals(List.of(), test.getFiles().getRead(), () -> "step " + step);
        final int pieces = test.getTextures().getGiven() + test.getTextures().getReleased();
        assertTrue(pieces <= 1, () -> pieces + " pieces in the step " + step);
    }

    /**
     * Test a hero faster than the load: the play waits on its last picture, told once by the log, then changes the
     * stage without a step of the world. The hero has the same place from the seam, speed and pose on both sides, the
     * stock, the time and the randomness are kept, and the picture of the ground and of its background is the same.
     */
    @Test
    void testWait()
    {
        try (PassagePlay test = new PassagePlay(PassagePlay.WIDE, sameTheme()))
        {
            final StagePlay play = test.getPlay();
            while (!play.isEnded() && test.getStep() < ROUTE)
            {
                test.stepAlone();
            }
            assertTrue(play.isEnded());
            final long steps = play.getSimulation().getStepCount();
            final PixelBuffer last = test.draw(1.0);
            for (int i = 0; i < 50; i++)
            {
                test.stepAlone();
            }
            assertFalse(test.isCrossed());
            assertEquals(List.of(PassageRun.WAIT + "worlds/custom/levels/meet-2/stage.json"), test.getLogged());
            assertPicture(test, last, test.draw(0.5));

            final Transformable place = play.getPlace(0);
            final Movable movable = play.getSimulation().getMovables().get(play.getHero(0));
            final StageCamera camera = play.getCamera(0);
            final double[] before = state(play);
            final double x = place.getX();
            final int screen = camera.getScreenX();
            test.cross(RELEASE);

            assertTrue(test.isCrossed());
            assertEquals(steps, play.getSimulation().getStepCount());
            assertEquals(x - OFFSET, place.getX(), EPSILON);
            assertEquals(screen - (int) Scale.toPixels(OFFSET), camera.getScreenX());
            assertEquals(play.getStage().getWidthPixels(), camera.getMapWidth());
            assertEquals(before.length, state(play).length);
            for (int i = 0; i < before.length; i++)
            {
                assertEquals(before[i], state(play)[i], EPSILON, "value " + i);
            }
            assertTrue(movable.getVelocityX() > 0.0);
            assertPicture(test, last, test.draw(1.0));
        }
    }

    /**
     * Get what the change of the stage keeps.
     * 
     * @param play The play.
     * @return The height, the speed, the picture and the stock of the hero.
     */
    private static double[] state(StagePlay play)
    {
        final Movable movable = play.getSimulation().getMovables().get(play.getHero(0));
        final Hero hero = hero(play);
        return new double[]
        {
            play.getPlace(0).getY(),
            movable.getVelocityX(),
            movable.getVelocityY(),
            hero.getSpeedX(),
            hero.getSpeedY(),
            hero.getPicture(),
            play.getStock(0).getHitPoints(),
            play.getStock(0).getHearts(),
            play.getStock(0).getLives(),
            play.getStock(0).getCrystals(),
            play.getActors().getSteps()
        };
    }

    /**
     * Check that two pictures are the same above the water, whose wave goes on.
     * 
     * @param test The play.
     * @param expected The first picture.
     * @param actual The second picture.
     */
    private static void assertPicture(PassagePlay test, PixelBuffer expected, PixelBuffer actual)
    {
        final int water = test.getScene().getStage().getDrawing().getPicture(0).getCopper().getWaterLine() - 1;
        assertTrue(water > expected.getHeight() / 2, () -> "water at " + water);
        final PixelBuffer mask = new PixelBuffer(expected.getWidth(), expected.getHeight());
        for (int i = 0; i < expected.getWidth() * Math.min(water, expected.getHeight()); i++)
        {
            mask.setPixel(i % expected.getWidth(), i / expected.getWidth(), 0xFF00_0000);
        }
        final FrameDifference difference = new FrameComparison().compare(actual, expected, mask);
        assertTrue(difference.passed(), difference.toString());
    }

    /**
     * Test the tiles across the seam of a hero who does not wait: those of the step before the change and of the step
     * of the change are the same pixels, moved by the camera.
     */
    @Test
    void testTiles()
    {
        for (final ViewSize size : List.of(PassagePlay.WIDE, new ViewSize(320, 240)))
        {
            try (PassagePlay test = new PassagePlay(size, sameTheme()))
            {
                final StagePlay play = test.getPlay();
                PixelBuffer before = test.draw(1.0);
                PixelBuffer now = before;
                int left = 0;
                int leftBefore = 0;
                while (!test.isCrossed() && test.getStep() < ROUTE)
                {
                    test.step();
                    before = now;
                    leftBefore = left;
                    now = test.draw(1.0);
                    left = play.getView(0).getPixelLeft(1.0);
                }
                final int moved = left + (int) Scale.toPixels(OFFSET) - leftBefore;
                assertEquals(2, moved);
                assertTiles(test, before, now, left, moved);
            }
        }
    }

    /**
     * Check the pixels of the tiles above the water and away from the hero.
     * 
     * @param test The play, in the second stage.
     * @param before The picture of the step before.
     * @param now The picture of the step of the change.
     * @param left The column of the left of the picture in the second stage.
     * @param moved The columns the camera moved by in the step.
     */
    private static void assertTiles(PassagePlay test, PixelBuffer before, PixelBuffer now, int left, int moved)
    {
        final StagePlay play = test.getPlay();
        final int top = play.getStage().getHeightPixels() - play.getView(0).getPixelTop(1.0);
        final int water = test.getScene().getStage().getDrawing().getPicture(0).getCopper().getWaterLine() - 1;
        final int floor = play.getStage().getHeightPixels() - 6 * Scale.TILE_PIXELS - top;
        final PixelBuffer shifted = new PixelBuffer(now.getWidth(), now.getHeight());
        final PixelBuffer mask = new PixelBuffer(now.getWidth(), now.getHeight());
        int compared = 0;
        for (int y = floor + 2; y < Math.min(water, now.getHeight()); y++)
        {
            for (int x = 0; x < now.getWidth() - moved; x++)
            {
                shifted.setPixel(x, y, before.getPixel(x + moved, y));
                if (isOpaque(play.getStage(), left + x, top + y))
                {
                    mask.setPixel(x, y, 0xFF00_0000);
                    compared++;
                }
            }
        }
        final int count = compared;
        assertTrue(count > now.getWidth() * Scale.TILE_PIXELS, () -> count + " pixels of tiles");
        final FrameDifference difference = new FrameComparison().compare(now, shifted, mask);
        assertTrue(difference.passed(), difference.toString());
    }

    /**
     * Tell if a tile has a pixel at a place of the map.
     * 
     * @param stage The stage.
     * @param x The column of the map.
     * @param y The line of the map, downwards.
     * @return {@code true} if it is not transparent.
     */
    private static boolean isOpaque(StageLevel stage, int x, int y)
    {
        final int size = Scale.TILE_PIXELS;
        final int tile = stage.getCells().getTile(x / size, stage.getMap().getHeight() - 1 - y / size);
        if (tile < 0)
        {
            return false;
        }
        final var sheet = stage.getMap().getTileset().getSheet();
        return sheet.getImage().getPixel(sheet.getCellX(tile) + x % size, sheet.getCellY(tile) + y % size) >>> 24 != 0;
    }

    /**
     * Test the stage after the change: its file, its level, its actors and its rules are those of the second stage, as
     * at its start; the wave of its water goes on.
     */
    @Test
    void testNextStage()
    {
        try (PassagePlay test = new PassagePlay(PassagePlay.WIDE))
        {
            final StagePlay play = test.getPlay();
            final WaterLine water = WaterLine.get(play.getActors());
            test.cross(ROUTE);

            assertSame(water, WaterLine.get(play.getActors()));
            assertEquals(new ResourceKey("worlds/custom/theme/dusk.json"), play.getStage().getFile().theme());
            assertEquals(100, play.getStage().getLevel().width());
            assertEquals(LevelProgress.NO_ORDER, play.getProgress().getOrder());
            assertNull(play.getExit());
            assertEquals(0, play.getActors().getCount());
            assertNotNull(play.getActors().getSet().getEnemy(1));
            assertEquals(new ResourceKey("worlds/world-1/sprites/pickup.json"),
                         play.getActors().getSet().getEnemy(1).getSheet().key());
            assertEquals(play.getStage().getHeightPixels() - 48, water.getRest());
            test.step();
            test.step();
            assertEquals(LevelProgress.NO_ORDER, play.getProgress().getOrder());
            assertEquals(StageFile.load(Game.createResources(), new ResourceKey("worlds/custom/levels/meet-2/stage.json")),
                         play.getStage().getFile());
        }
    }

    /**
     * Give a stage file other versions of its level.
     * 
     * @param files The files.
     * @param stage The key of the stage file.
     * @param versions The versions, as the member {@code difficulties} of the file.
     */
    private static void setVersions(MemoryFiles files, ResourceKey stage, String versions)
    {
        final String text = new String(files.keep(stage), StandardCharsets.UTF_8);
        final int start = text.indexOf('[', text.indexOf("\"difficulties\""));
        final String changed = text.substring(0, start) + versions + text.substring(text.indexOf(']', start) + 1);
        files.keep(stage, changed.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Give the two stages a hard version: the level of the first one is the same, one tile of the second one is another
     * one, far from the seam.
     * 
     * @param row The first row of the ground of the hard version, the bottom of the level.
     * @return The resources of the game with these versions.
     */
    private static Resources harder(String row)
    {
        final MemoryFiles files = new MemoryFiles(Game.createResources());
        setVersions(files,
                    new ResourceKey("worlds/custom/levels/meet-1/stage.json"),
                    "[{\"levels\": \"normal\"}, {\"levels\": \"hard\"}]");
        setVersions(files, new ResourceKey(NEXT + "stage.json"), """
                [{"levels": "normal"}, {"levels": "hard", "differences": "%shard.json"}]""".formatted(NEXT));
        final String differences = """
                {"format": "lionheart.differences", "version": 1,
                 "level": [{"op": "replace", "path": "/layers/0/rows/0", "value": "%s"}],
                 "placement": []}""".formatted(row);
        files.keep(new ResourceKey(NEXT + "hard.json"), differences.getBytes(StandardCharsets.UTF_8));
        return new Resources(files);
    }

    /**
     * Test the passage to a stage whose hard version is made of differences: the level kept by the load, which the maps
     * are made from, is the one with the differences, not the file of the normal version.
     */
    @Test
    void testHardVersion()
    {
        final Resources game = Game.createResources();
        final ResourceKey level = new ResourceKey(NEXT + "level.json");
        final String[] row = DataFiles.read(game, level)
                                      .asObject()
                                      .get("layers")
                                      .asArray()
                                      .get(0)
                                      .asObject()
                                      .get("rows")
                                      .asArray()
                                      .get(0)
                                      .asString()
                                      .split(" ");
        final int last = row.length - 1;
        final int normal = Integer.parseInt(row[last]);
        final int hard = normal == HARD_TILE ? HARD_TILE + 1 : HARD_TILE;
        row[last] = String.valueOf(hard);
        try (PassagePlay test = new PassagePlay(PassagePlay.WIDE, harder(String.join(" ", row)), "hard"))
        {
            test.cross(ROUTE);

            assertTrue(test.isCrossed());
            assertEquals(1, test.getScene().getLoads(), "by the passage, not by a load");
            assertTrue(test.getLogged().isEmpty(), () -> test.getLogged().toString());
            final StageLevel stage = test.getPlay().getStage();
            assertEquals("hard", stage.getDifficulty().levels());
            assertEquals(hard, ((TileLayer) stage.getLevel().layers().get(0)).getTile(last, 0), "the level read");
            assertEquals(hard, stage.getCells().getTile(last, 0), "the map made from the file kept");
        }
    }

    /**
     * Test a death after the seam: the hero restarts at the entry of the second stage, on the seam, and the stage goes
     * on to its exit, the end of the story set.
     */
    @Test
    void testDeath()
    {
        try (PassagePlay test = new PassagePlay(PassagePlay.WIDE))
        {
            final StagePlay play = test.getPlay();
            test.cross(ROUTE);
            for (int i = 0; i < 230; i++)
            {
                test.step();
            }
            assertTrue(play.getRules().getWall().isClosed());
            assertTrue(hero(play).die(play.getPlace(0)));
            test.hold(Actions.RIGHT, false);
            for (int i = 0; i < DEATH && play.getRestarts(0) == 0; i++)
            {
                test.step();
            }
            assertEquals(1, play.getRestarts(0));
            assertTrue(test.isCrossed());
            assertSame(play, test.getPlay());
            assertEquals(SEAM + Scale.toMeters(StageLevel.HERO_MIDDLE), play.getPlace(0).getX(), EPSILON);
            assertFalse(play.getRules().getWall().isClosed());
            assertEquals("meet-2", test.getProgress().stage());

            test.hold(Actions.RIGHT, true);
            for (int i = 0; i < ROUTE && test.isCrossed(); i++)
            {
                final double x = play.getPlace(0).getX();
                test.hold(Actions.JUMP, x > 59.5 && x < 62.0);
                test.step();
            }
            assertEquals("dusk", test.getScene().getRun().getStage().id(), "a new game after the end of the set");
        }
    }

    /**
     * Test the wall: the hero goes back over the seam until he is past it by the width of the view, not after, and the
     * view does not show what is behind it.
     */
    @Test
    void testWall()
    {
        try (PassagePlay test = new PassagePlay(PassagePlay.WIDE))
        {
            final StagePlay play = test.getPlay();
            test.cross(ROUTE);
            for (int i = 0; i < 20; i++)
            {
                test.step();
            }
            test.hold(Actions.RIGHT, false);
            test.hold(Actions.LEFT, true);
            for (int i = 0; i < 100; i++)
            {
                test.step();
            }
            assertTrue(play.getPlace(0).getX() < SEAM - 1.0, () -> "x " + play.getPlace(0).getX());
            assertFalse(play.getRules().getWall().isClosed());
            assertEquals((int) Scale.toPixels(SEAM), play.getRules().getWall().getSeam());

            test.hold(Actions.LEFT, false);
            test.hold(Actions.RIGHT, true);
            for (int i = 0; i < ROUTE && !play.getRules().getWall().isClosed(); i++)
            {
                test.step();
            }
            test.hold(Actions.RIGHT, false);
            test.hold(Actions.LEFT, true);
            double least = play.getPlace(0).getX();
            int left = Integer.MAX_VALUE;
            for (int i = 0; i < ROUTE; i++)
            {
                test.step();
                least = Math.min(least, play.getPlace(0).getX());
                left = Math.min(left, play.getView(0).getPixelLeft(1.0));
            }
            assertEquals(SEAM + Scale.toMeters(PassageWall.HALF), least, EPSILON);
            assertEquals((int) Scale.toPixels(SEAM), left);
        }
    }

    /**
     * Test a play left during the load: nothing of the next stage stays with the renderer.
     */
    @Test
    void testClosed()
    {
        final int[] left = new int[3];
        final int[] steps =
        {
            1, 330, 400
        };
        for (int i = 0; i < steps.length; i++)
        {
            final PassagePlay test = new PassagePlay(PassagePlay.WIDE);
            while (test.getStep() < steps[i])
            {
                test.step();
            }
            assertEquals(i == 2, i > 0 && test.getScene().getStage().getPassage().getLoad().isReady());
            test.close();
            left[i] = test.getTextures().getAlive();
        }
        assertEquals(left[0], left[1]);
        assertEquals(left[0], left[2]);
    }

    /**
     * Test the debug view of a development build after another load: its font leaves with the sheets of the stage it was
     * loaded with, so each stage has its own.
     */
    @Test
    void testDebugAfterLoad()
    {
        final Resources resources = Game.createResources();
        final PlayServices services = new PlayServices(resources,
                                                       new RecordingBackend(),
                                                       Strings.load(resources, Strings.REFERENCE),
                                                       AudioSetup.createSilent(resources),
                                                       null,
                                                       null,
                                                       true);
        final CommandBuffer frame = new CommandBuffer(PassagePlay.WIDE.width(), PassagePlay.WIDE.height(), 8192);
        final PlayScene scene = new PlayScene(frame,
                                              PassagePlay.WIDE,
                                              Actions.createPlayers(1),
                                              services,
                                              new PlaySetup(new ResourceKey("worlds/custom/levels/dusk/stage.json"),
                                                            null,
                                                            null));
        scene.enter();
        try
        {
            final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST));
            scene.step(inputs);
            scene.render(1.0, 0.0);
            final int commands = frame.size();
            assertTrue(commands > 0);
            scene.getPlay().place(0, 76.5, 6.0);
            for (int i = 0; i < 5 && scene.getLoads() == 1; i++)
            {
                scene.step(inputs);
            }
            assertEquals(2, scene.getLoads(), "the stage alone starts again at its exit");
            scene.step(inputs);
            frame.clear();
            scene.render(1.0, 0.0);
            assertEquals(commands, frame.size());
        }
        finally
        {
            scene.exit();
        }
    }
}
