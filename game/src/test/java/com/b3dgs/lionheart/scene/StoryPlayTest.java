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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.physics.Box;
import com.b3dgs.lionengine.physics.SidedBox;
import com.b3dgs.lionengine.physics.Slope;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Cells;
import com.b3dgs.lionheart.actor.LevelHeight;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.ShotField;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.shooter.TimedShooter;
import com.b3dgs.lionheart.core.Event;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.panel.LoadingFade;
import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.stage.StoryRun;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the flow of a story on the stage 1_1 (docs/reference/specs/game-loop.md, "Events", "Edge cases"; requirements
 * P1 to P3, B1): the loading picture, the start, the checkpoints, the deaths and their restart, the game over and the
 * continues, the exit and the save at each stage.
 */
final class StoryPlayTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** The stage 1_1. */
    static final ResourceKey STAGE = new ResourceKey("worlds/world-1/levels/1-1/stage.json");
    /** Size of the frame. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Most steps of a death and its restart. */
    private static final int DEATH = 1000;
    /** Steps of the loading picture at most. */
    private static final int LOADING = 500;

    /** The play of the test, closed after it. */
    private StagePlay play;
    /** The scene of the test, left after it. */
    private PlayScene scene;
    /** The players of the scene. */
    private List<Player> players;
    /** The input of the player. */
    private final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));

    /**
     * Close the play and the scene.
     */
    @AfterEach
    void close()
    {
        if (play != null)
        {
            play.close();
        }
        if (scene != null)
        {
            scene.exit();
        }
    }

    /**
     * Create the play of 1_1.
     * 
     * @param start How it starts.
     * @return The play.
     */
    private StagePlay create(StageStart start)
    {
        return create(start, SIZE);
    }

    /**
     * Create the play of 1_1 in a view.
     * 
     * @param start How it starts.
     * @param size The size of the view.
     * @return The play.
     */
    private StagePlay create(StageStart start, ViewSize size)
    {
        play = new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             start,
                             Actions.createPlayers(1),
                             PlayTouch.split(size, 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
        return play;
    }

    /**
     * Create the scene of the story on saves.
     * 
     * @param saves The saves.
     * @return The scene, entered.
     */
    private PlayScene createScene(Saves saves)
    {
        return createScene(saves, SIZE);
    }

    /**
     * Create the scene of the story in a frame, entered.
     * 
     * @param saves The saves.
     * @param size The frame of the play.
     * @return The scene.
     */
    private PlayScene createScene(Saves saves, ViewSize size)
    {
        final PlayServices services = new PlayServices(RESOURCES,
                                                       new RecordingBackend(),
                                                       Strings.load(RESOURCES, Strings.REFERENCE),
                                                       AudioSetup.createSilent(RESOURCES),
                                                       null,
                                                       null,
                                                       false,
                                                       saves);
        players = Actions.createPlayers(1);
        scene = (PlayScene) services.createPlay(new CommandBuffer(size.width(), size.height(), 1024),
                                                size,
                                                players, false);
        scene.enter();
        return scene;
    }

    /**
     * Create saves in memory.
     * 
     * @param storage The storage.
     * @return The saves.
     */
    private static Saves saves(MemoryProvider storage)
    {
        return new Saves(storage, new Log((level, message, error) ->
        {
            // Silent
        }));
    }

    /**
     * Set the input of the player.
     * 
     * @param pressed The actions pressed in this step, held in none other.
     */
    private void input(Action... pressed)
    {
        final ActionFrame input = inputs.get(0);
        input.clear();
        for (final Action action : pressed)
        {
            input.setDigital(action, true, true, false);
        }
    }

    /**
     * Run steps of the play without action.
     * 
     * @param steps The steps.
     */
    private void step(int steps)
    {
        input();
        for (int i = 0; i < steps; i++)
        {
            play.step(inputs);
        }
    }

    /**
     * Put the hero of the first player in an area of the level, his feet at its bottom.
     * 
     * @param x The left of the area, m.
     * @param y The bottom of the area, m.
     */
    private void put(double x, double y)
    {
        final Transformable place = play.getPlace(0);
        final double middle = y + place.getHeight() / 2.0 + Scale.toMeters(1.0);
        place.setPosition(x + 0.5, middle);
        place.setPreviousPosition(x + 0.5, middle);
    }

    /**
     * Get the checkpoints of the level played.
     * 
     * @return The checkpoints, by order.
     */
    private List<LevelCheckpoint> checkpoints()
    {
        for (final LevelLayer layer : play.getStage().getLevel().layers())
        {
            if (layer instanceof final ObjectLayer objects && !objects.checkpoints().isEmpty())
            {
                return objects.checkpoints();
            }
        }
        throw new AssertionError("No checkpoint");
    }

    /**
     * Kill the hero and wait for his restart.
     */
    private void die()
    {
        final Hero hero = play.getHeroes().get(play.getHero(0));
        assertTrue(hero.die(play.getPlace(0)));
        waitRestart();
    }

    /**
     * Step until the hero restarts or the game is over.
     */
    private void waitRestart()
    {
        final int restarts = play.getRestarts(0);
        int steps = 0;
        while (play.getRestarts(0) == restarts && !play.isGameOver() && steps < DEATH)
        {
            step(1);
            steps++;
        }
    }

    /**
     * Test the data of 1_1: its actors of the type files written, its music, its water line (game-loop.md, "Load of
     * a stage": 48 pixels above the bottom of the map), its start.
     */
    @Test
    void testStage()
    {
        create(StageStart.of(STAGE));
        assertEquals(new Track("1-x", 0), PlaySetup.getMusic(play.getStage().getFile()));
        assertEquals(Scale.toMeters(48.0), play.getStage().getWaterLine(), 1.0E-9);
        assertEquals(LevelProgress.NO_ORDER, play.getProgress().getOrder());
        assertNotNull(play.getActors().getSet().getEnemy(15), "Checkpoint type");
        assertEquals(1, play.getStage().getFile().rules().world());
        assertEquals("normal", play.getStage().getDifficulty().levels());
        assertEquals(new ResourceKey("worlds/world-1/levels/1-1/placement.json"), play.getStage().getPlacement());
        assertEquals(11.625 + 1.0, play.getPlace(0).getX(), 1.0E-9);
        assertFalse(play.isBlack());
    }

    /**
     * Test the values of its stage that the actors read after a load (objects-swamp-tower.md, types 19, 22 and 23):
     * no automatic scrolling ({@code forceX}) and no boss set ({@code monster}) in 1_1, {@code realWaterLine} 48 pixels
     * above the bottom of the map, the height of the map.
     */
    @Test
    void testStageValues()
    {
        create(StageStart.of(STAGE));
        final Actors actors = play.getActors();
        assertEquals(0, ShotField.get(actors).getForceX());
        assertFalse(ShotField.get(actors).isBoss());
        assertEquals(Scale.toMeters(48.0), WaterLine.get(actors).getLine(), 1.0E-9);
        assertEquals(Scale.toMeters(play.getStage().getHeightPixels()),
                     LevelHeight.get(actors).getHeight(play.getSimulation()),
                     1.0E-9);
    }

    /**
     * Test that a pod killed stays a stump until the stage starts again, a restart included (objects-swamp-tower.md,
     * "Type 18", {@code DEAD} cleared).
     */
    @Test
    void testStumpsRevivedAtRestart()
    {
        create(StageStart.of(STAGE));
        final Actors actors = play.getActors();
        final Placed placed = new Placed(7, 21, 18, new PlacedArea(40.0, 20.0, 2.0, 2.0), 0, 0, 0, new int[]
        {
            150, 100, 15
        });
        final long pod = createPod(actors, placed);
        assertTrue(actors.get(pod).strike(15, Actor.RIGHT));
        step(7);
        assertTrue(isStump(actors, pod));
        assertTrue(isStump(actors, createPod(actors, placed)), "its record stays dead");

        play.getHeroes().get(play.getHero(0)).die(play.getPlace(0));
        waitRestart();
        assertEquals(1, play.getRestarts(0));
        assertFalse(isStump(actors, createPod(actors, placed)), "the stage restarted");
    }

    /**
     * Tell if a pod is a stump.
     * 
     * @param actors The actors of the play.
     * @param id The pod.
     * @return {@code true} if it is a stump.
     */
    private static boolean isStump(Actors actors, long id)
    {
        return ((TimedShooter) actors.get(id).getBehaviour()).isStump();
    }

    /**
     * Create a pod of 1_1 (enemy index 21) in the view of the hero.
     * 
     * @param actors The actors of the play.
     * @param placed Its record.
     * @return Its id.
     */
    private long createPod(Actors actors, Placed placed)
    {
        final Transformable hero = play.getPlace(0);
        final long id = actors.create(actors.getSet().getEnemy(21),
                                      placed,
                                      hero.getX() + 4.0,
                                      hero.getY() + 2.0,
                                      0,
                                      false);
        play.getSimulation().getWorld().flush();
        return id;
    }

    /**
     * Test the hard levels of 1_1: a level and a placement of their own.
     */
    @Test
    void testHard()
    {
        create(new StageStart(STAGE, "hard", 0.5, LevelProgress.NO_ORDER, false));
        assertEquals(new ResourceKey("worlds/world-1/levels/1-1/hard/placement.json"), play.getStage().getPlacement());
        assertEquals("hard", play.getStage().getDifficulty().levels());
        step(10);
        assertFalse(play.isEnded());
    }

    /**
     * Test the restart at the farthest checkpoint, not at the last touched (requirement P3), and the event of each new
     * farthest one.
     */
    @Test
    void testCheckpoints()
    {
        create(StageStart.of(STAGE));
        final List<Event> reached = new ArrayList<>();
        play.getSimulation().getEvents().addListener(event ->
        {
            if (event.getKind() == EventKind.CHECKPOINT)
            {
                reached.add(event);
            }
        });
        final List<LevelCheckpoint> checkpoints = checkpoints();
        final LevelCheckpoint third = checkpoints.get(2);
        put(third.area().x(), third.area().y());
        step(1);
        assertEquals(third.order(), play.getProgress().getOrder());
        assertEquals(1, reached.size());
        assertEquals(third.order(), reached.get(0).getValue());
        final LevelCheckpoint first = checkpoints.get(0);
        put(first.area().x(), first.area().y());
        step(1);
        assertEquals(third.order(), play.getProgress().getOrder());
        assertEquals(1, reached.size());
        die();
        assertEquals(1, play.getRestarts(0));
        assertEquals(third.restartX() + Scale.toMeters(StageLevel.HERO_MIDDLE), play.getPlace(0).getX(), 1.0E-9);
    }

    /**
     * Test the start at a saved checkpoint.
     */
    @Test
    void testStartAtCheckpoint()
    {
        create(new StageStart(STAGE, StageStart.NORMAL, 1.0, 3, false));
        final LevelCheckpoint fourth = checkpoints().get(3);
        assertEquals(3, play.getProgress().getOrder());
        assertEquals(fourth.restartX() + Scale.toMeters(StageLevel.HERO_MIDDLE), play.getPlace(0).getX(), 1.0E-9);
    }

    /**
     * Test the exit: it ends the stage once, with the event of the end; a dying hero does not take it, he dies and
     * restarts (requirement B1).
     */
    @Test
    void testExit()
    {
        create(StageStart.of(STAGE));
        final List<Event> ends = new ArrayList<>();
        play.getSimulation().getEvents().addListener(event ->
        {
            if (event.getKind() == EventKind.STAGE_END)
            {
                ends.add(event);
            }
        });
        final Hero hero = play.getHeroes().get(play.getHero(0));
        hero.die(play.getPlace(0));
        step(1);
        put(326.0, 27.0);
        step(1);
        assertFalse(play.isEnded());
        waitRestart();
        assertEquals(1, play.getRestarts(0));
        assertTrue(ends.isEmpty());
        put(326.0, 27.0);
        step(1);
        assertTrue(play.isEnded());
        assertEquals(1, ends.size());
        assertEquals(0, ends.get(0).getValue());
        assertEquals(0, play.getProgress().getExitPlayer());
        assertEquals(new ResourceKey("worlds/world-2/levels/2-1/level.json"), play.getExit().level());
        final long steps = play.getSimulation().getStepCount();
        step(1);
        assertEquals(steps, play.getSimulation().getStepCount());
    }

    /**
     * Test the waits of the original after a load: 3 steps without the game, then 10 steps of the game drawn black
     * (game-loop.md, "The 43 black frames of a lost life"); after a death none in the base view (owner, 2026-12-24):
     * the hero is back in play, not drawn black, at the step after the end of his death, and the game steps from there.
     */
    @Test
    void testWaits()
    {
        create(new StageStart(STAGE, StageStart.NORMAL, 1.0, LevelProgress.NO_ORDER, true));
        assertTrue(play.isBlack());
        step(StagePlay.LOAD_WAIT);
        assertEquals(0, play.getSimulation().getStepCount());
        step(StagePlay.BLACK_STEPS - 1);
        assertTrue(play.isBlack());
        step(1);
        assertFalse(play.isBlack());
        assertEquals(StagePlay.BLACK_STEPS, play.getSimulation().getStepCount());
        die();
        assertEquals(1, play.getRestarts(0));
        assertFalse(play.isBlack(), "no black after the death");
        final long restart = play.getSimulation().getStepCount();
        step(1);
        assertEquals(restart + 1, play.getSimulation().getStepCount(), "no wait after the death");
        assertFalse(play.getHeroes().get(play.getHero(0)).isDying(), "the hero back in play");
    }

    /**
     * Test the game over of a stage alone: the play stops at the end of the last death, then goes on.
     */
    @Test
    void testGameOver()
    {
        create(StageStart.of(STAGE));
        play.getStock(0).setLives(-1);
        die();
        assertTrue(play.isGameOver());
        assertEquals(0, play.getRestarts(0));
        final long steps = play.getSimulation().getStepCount();
        step(1);
        assertEquals(steps, play.getSimulation().getStepCount());
        play.getStock(0).setLives(Stock.LIVES_NEW_GAME);
        play.continueGame();
        assertFalse(play.isGameOver());
        assertEquals(1, play.getRestarts(0));
        assertEquals(LevelProgress.NO_ORDER, play.getProgress().getOrder());
    }

    /**
     * Test the cells the actors change: a tile set and its marks cleared, the ground of a cell removed from the
     * collision.
     */
    @Test
    void testCells()
    {
        create(StageStart.of(STAGE));
        final Cells cells = play.getStage().getCells();
        final TileMap map = play.getStage().getMap();
        int column = -1;
        int row = -1;
        final SidedBox[] boxes =
        {
            new SidedBox()
        };
        for (int y = 0; y < map.getHeight() && column < 0; y++)
        {
            for (int x = 0; x < map.getWidth() && column < 0; x++)
            {
                if (map.querySides(new Box(x + 0.25, y + 0.25, 0.5, 0.5), boxes) > 0)
                {
                    column = x;
                    row = y;
                }
            }
        }
        final StageCells stage = (StageCells) cells;
        final Box cell = new Box(column + 0.25, row + 0.25, 0.5, 0.5);
        assertTrue(column >= 0);
        assertEquals(1, stage.querySides(cell, boxes));
        assertFalse(stage.isGroundCleared(column, row));
        cells.clearGround(column, row);
        assertTrue(stage.isGroundCleared(column, row));
        assertEquals(0, stage.querySides(cell, boxes));
        assertEquals(0, stage.query(cell, new Box[1]));
        assertEquals(0, stage.queryPlatforms(cell, new Box[1]));
        assertEquals(0, stage.querySlopes(cell, new Slope[1]));
        assertEquals(Cells.NO_TILE, cells.getTile(-1, 0));
        cells.setTile(column, row, Cells.NO_TILE, false);
        assertEquals(Cells.NO_TILE, cells.getTile(column, row));
        cells.setTile(column, row, 0, true);
        assertEquals(0, cells.getTile(column, row));
        cells.clearGround(-1, -1);
        cells.setTile(-1, -1, 0, false);
    }

    /**
     * Test the start of the story: the loading picture of 1_1 until the fire button, then the play of 1_1 with the
     * values of the normal difficulty; nothing written until the end of a stage.
     */
    @Test
    void testStoryStart()
    {
        final MemoryProvider storage = new MemoryProvider();
        final Saves saves = saves(storage);
        createScene(saves);
        assertNotNull(scene.getRun());
        assertEquals("1-1", scene.getRun().getStage().id());
        assertTrue(scene.isLoading());
        assertEquals(1, scene.getLoads());
        play = null;
        int steps = 0;
        while (scene.isLoading() && steps < LOADING)
        {
            input(steps % 2 == 0 ? new Action[]
            {
                Actions.ATTACK
            } : new Action[0]);
            scene.step(inputs);
            steps++;
        }
        assertFalse(scene.isLoading());
        assertEquals(4, scene.getPlay().getStock(0).getHearts());
        assertEquals(2, scene.getPlay().getStock(0).getLives());
        assertTrue(storage.list("saves").isEmpty(), () -> storage.list("saves").toString());
        assertEquals("1-1", saves.getProgress().orElseThrow().stage());
    }

    /**
     * Test the order of the loading picture (game-loop.md, "Load of a stage", step 3.2, owner 2026-12-21): the picture
     * and its text fade in, 30 steps each, before the stage is loaded; the stage is loaded at the end of the fade in of
     * the text.
     */
    @Test
    void testStoryLoadsAfterPicture()
    {
        createScene(saves(new MemoryProvider()));
        play = null;
        assertTrue(scene.isLoading());
        for (int i = 0; i < LoadingFade.FADE_STEPS * 2 - 1; i++)
        {
            input(Actions.ATTACK);
            scene.step(inputs);
            assertNull(scene.getPlay(), () -> String.valueOf(scene.getLoads()));
        }
        input();
        scene.step(inputs);
        assertNotNull(scene.getPlay());
        assertTrue(scene.isLoading());
        assertEquals(1, scene.getLoads());
        passLoading();
        assertEquals(4, scene.getPlay().getStock(0).getHearts());
    }

    /**
     * Test that the loading picture waits for the button in the base view as in the original: without a button the
     * picture stays, "Push button" blinking, whatever the time; the button then fades the text and the picture out.
     */
    @Test
    void testLoadingWaitsInTheBaseView()
    {
        createScene(saves(new MemoryProvider()));
        input();
        for (int i = 0; i < LoadingFade.FADE_STEPS * 6; i++)
        {
            scene.step(inputs);
        }
        assertTrue(scene.isLoading(), "the button awaited");
        assertEquals(1, scene.getLoads());
        input(Actions.JUMP);
        scene.step(inputs);
        input();
        int steps = 1;
        while (scene.isLoading() && steps < LOADING)
        {
            scene.step(inputs);
            steps++;
        }
        assertEquals(LoadingFade.FADE_STEPS * 2 + 1, steps, "the step of the button, then the fades out");
    }

    /**
     * Test that a tap or a click anywhere is the button of the loading picture, where the touch controls are not drawn,
     * once it waits only.
     */
    @Test
    void testLoadingTap()
    {
        createScene(saves(new MemoryProvider()));
        for (int i = 0; i < LoadingFade.FADE_STEPS * 6; i++)
        {
            if (i == LoadingFade.FADE_STEPS)
            {
                tap();
            }
            scene.update(Scale.STEP_SECONDS);
        }
        assertTrue(scene.isLoading(), "the tap during the fade in does not count");
        tap();
        int steps = 0;
        while (scene.isLoading() && steps < LOADING)
        {
            scene.update(Scale.STEP_SECONDS);
            steps++;
        }
        assertEquals(LoadingFade.FADE_STEPS * 2 + 1, steps, "the step of the tap, then the fades out");
    }

    /**
     * Tap in the middle of the frame, for less than a step.
     */
    private void tap()
    {
        final InputState state = players.get(0).getState();
        state.setPointer(0, SIZE.width() / 2.0, SIZE.height() / 2.0, true);
        state.press(PointerButton.LEFT);
        state.release(PointerButton.LEFT);
        state.setPointer(0, SIZE.width() / 2.0, SIZE.height() / 2.0, false);
    }

    /**
     * Test the original mode (owner 2026-12-24): in the view of the original the loading picture waits for the button
     * as the original, whatever the time, then {@value StagePlay#LOAD_WAIT} steps without the game follow the load.
     */
    @Test
    void testLoadingWaitsInTheOriginalView()
    {
        createScene(saves(new MemoryProvider()), ViewMode.ORIGINAL.size(1920, 1080));
        input();
        for (int i = 0; i < LoadingFade.FADE_STEPS * 6; i++)
        {
            scene.step(inputs);
        }
        assertTrue(scene.isLoading(), "the button awaited");
        assertEquals(1, scene.getLoads());
        input(Actions.ATTACK);
        scene.step(inputs);
        input();
        int steps = 1;
        while (scene.isLoading() && steps < LOADING)
        {
            scene.step(inputs);
            steps++;
        }
        assertEquals(LoadingFade.FADE_STEPS * 2 + 1, steps, "the step of the button, then the fades out");
        for (int i = 0; i < StagePlay.LOAD_WAIT; i++)
        {
            scene.step(inputs);
        }
        assertEquals(0L, scene.getPlay().getSimulation().getStepCount(), "the steps without the game");
        scene.step(inputs);
        assertEquals(1L, scene.getPlay().getSimulation().getStepCount());
    }

    /**
     * Test the end of the stage in the story: the link to 2_1 followed, the progress written (requirement P2) with the
     * stock kept, 2_1 loaded.
     */
    @Test
    void testStoryStageEnd()
    {
        final MemoryProvider storage = new MemoryProvider();
        final Saves saves = saves(storage);
        createScene(saves);
        passLoading();
        play = scene.getPlay();
        play.getStock(0).setCrystals(12);
        put(326.0, 27.0);
        int steps = 0;
        while (scene.getLoads() == 1 && steps < LOADING)
        {
            input();
            scene.step(inputs);
            steps++;
        }
        play = null;
        assertEquals(2, scene.getLoads());
        assertEquals("2-1", scene.getRun().getStage().id());
        assertFalse(storage.list("saves").isEmpty());
        final Progress progress = saves.loadProgress("lionheart", "normal").orElseThrow();
        assertEquals("2-1", progress.stage());
        assertEquals(12, progress.crystals());
        assertEquals(Progress.NO_CHECKPOINT, progress.checkpoint());
        assertEquals(12, scene.getPlay().getStock(0).getCrystals());
    }

    /**
     * Test a story started from its save: the stage and the checkpoint saved.
     */
    @Test
    void testStoryResume()
    {
        final MemoryProvider storage = new MemoryProvider();
        final Saves saves = saves(storage);
        saves.setProgress("lionheart", "normal", new Progress("1-1", 2, 4, 5, 2, 4, 7, 2, 0L, false));
        saves.write();
        createScene(saves(storage));
        assertNull(scene.getPlay(), "the stage is loaded once its picture is shown");
        passLoading();
        assertEquals(2, scene.getPlay().getProgress().getOrder());
        assertEquals(5, scene.getPlay().getStock(0).getHearts());
        assertEquals(1, scene.getPlay().getStock(0).getLives());
        assertEquals(4, scene.getRun().getContinues());
    }

    /**
     * Test the game over of the story: a continue spent, the tries back, the stage from its start; without continue,
     * a new game from the first stage.
     */
    @Test
    void testStoryContinue()
    {
        final MemoryProvider storage = new MemoryProvider();
        final Saves saves = saves(storage);
        saves.setProgress("lionheart", "normal", new Progress("1-1", 2, 4, 4, 1, 1, 7, 1, 0L, false));
        saves.write();
        createScene(saves(storage));
        passLoading();
        play = scene.getPlay();
        final StoryRun run = scene.getRun();
        assertEquals(1, run.getContinues());
        killInScene();
        assertEquals(0, run.getContinues());
        assertEquals(2, scene.getPlay().getStock(0).getLives());
        assertEquals(0, scene.getPlay().getStock(0).getCrystals());
        assertEquals(LevelProgress.NO_ORDER, scene.getPlay().getProgress().getOrder());
        assertEquals(1, scene.getLoads());
        scene.getPlay().getStock(0).setLives(0);
        killInScene();
        assertEquals(2, scene.getLoads());
        assertEquals("1-1", run.getStage().id());
        assertEquals(6, run.getContinues());
        play = null;
    }

    /**
     * Step the scene through its loading picture, pressing the fire button, then through its black steps.
     */
    private void passLoading()
    {
        int steps = 0;
        while ((scene.isLoading() || scene.getPlay().isBlack()) && steps < LOADING)
        {
            input(steps % 2 == 0 ? new Action[]
            {
                Actions.ATTACK
            } : new Action[0]);
            scene.step(inputs);
            steps++;
        }
        assertFalse(scene.isLoading());
    }

    /**
     * Kill the hero with no try left in the scene and step until the game over is answered.
     */
    private void killInScene()
    {
        final StagePlay current = scene.getPlay();
        final Hero hero = current.getHeroes().get(current.getHero(0));
        current.getStock(0).setLives(-1);
        hero.die(current.getPlace(0));
        final int loads = scene.getLoads();
        final int restarts = current.getRestarts(0);
        int steps = 0;
        while (current.getRestarts(0) == restarts && scene.getLoads() == loads && steps < DEATH)
        {
            input();
            scene.step(inputs);
            steps++;
        }
        if (scene.isLoading())
        {
            passLoading();
        }
        assertFalse(scene.getPlay().isGameOver());
        assertNull(scene.getTouch());
    }

    /**
     * Test the waits of the original in the view of the original mode (owner, 2026-12-24: nothing breaks the original
     * mode): 3 steps without the game after a load, 29 after a death, then 10 steps of the game drawn black
     * (game-loop.md, "The 43 black frames of a lost life").
     */
    @Test
    void testWaitsOriginal()
    {
        create(new StageStart(STAGE, StageStart.NORMAL, 1.0, LevelProgress.NO_ORDER, true), new ViewSize(280, 208));
        step(StagePlay.LOAD_WAIT);
        assertEquals(0, play.getSimulation().getStepCount());
        step(StagePlay.BLACK_STEPS);
        assertFalse(play.isBlack());
        die();
        final long restart = play.getSimulation().getStepCount();
        assertTrue(play.isBlack(), "the waits of a restart");
        step(StagePlay.RESTART_WAIT);
        assertEquals(restart, play.getSimulation().getStepCount());
        step(StagePlay.BLACK_STEPS - 1);
        assertTrue(play.isBlack());
        step(1);
        assertFalse(play.isBlack());
    }
}
