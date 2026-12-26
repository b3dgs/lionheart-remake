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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.camera.CameraView;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.panel.PanelLayout;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.StageCamera;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Tests of the story of two players on a split screen, a view for each (docs/remake/coop.md, "Split screen").
 */
final class SplitScreenTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** The base view. */
    private static final ViewSize BASE = new ViewSize(320, 240);
    /** The wide view. */
    private static final ViewSize WIDE = new ViewSize(426, 240);
    /** The view of the original. */
    private static final ViewSize ORIGINAL = new ViewSize(PlayerView.ORIGINAL_WIDTH, PlayerView.ORIGINAL_HEIGHT);
    /** A place of 1-1 on the ground, far from its start, meters. */
    static final double FAR = 200.0;
    /** The feet there, over its ground, meters. */
    static final double FAR_FEET = 24.0;
    /** Most steps of a wait. */
    private static final int LONG = 1500;
    /** Columns of the box of a hero at each side of his middle. */
    private static final double SIDE = 8.0;
    /** No action. */
    private static final List<Action> NONE = List.of();

    /** The inputs of the players. */
    private final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST), new ActionFrame(Actions.LIST));
    /** The play. */
    private StagePlay play;

    /**
     * Close the play.
     */
    @AfterEach
    void close()
    {
        if (play != null)
        {
            play.close();
        }
    }

    /**
     * Start a stage for two players, each with his view.
     * 
     * @param start The start of the stage.
     * @param size The size of the frame.
     */
    private void start(StageStart start, ViewSize size)
    {
        close();
        play = new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             start,
                             Actions.createPlayers(2),
                             PlayTouch.split(size, 2),
                             Strings.load(RESOURCES, Strings.REFERENCE));
        assertTrue(play.getViews().isApart());
        assertFalse(play.getViews().isViewShared());
    }

    /**
     * Start a stage of the story for two players, each with his view.
     * 
     * @param id The id of the stage.
     */
    private void start(String id)
    {
        start(StageStart.ofStory(RESOURCES, id), BASE);
    }

    /**
     * Step the play with actions held.
     * 
     * @param steps The steps.
     * @param first The actions of the first player.
     * @param second Those of the second one.
     */
    private void hold(int steps, List<Action> first, List<Action> second)
    {
        final List<List<Action>> held = List.of(first, second);
        for (int step = 0; step < steps; step++)
        {
            for (int player = 0; player < held.size(); player++)
            {
                final ActionFrame input = inputs.get(player);
                for (final Action action : Actions.LIST)
                {
                    final boolean before = input.isDown(action);
                    final boolean now = held.get(player).contains(action);
                    input.setDigital(action, now, now && !before, before && !now);
                }
            }
            play.step(inputs);
        }
    }

    /**
     * Step the play until a condition is met.
     * 
     * @param met The condition.
     * @return The steps.
     */
    private int await(BooleanSupplier met)
    {
        int steps = 0;
        while (!met.getAsBoolean())
        {
            hold(1, NONE, NONE);
            steps++;
            assertTrue(steps < LONG, "Never met");
        }
        return steps;
    }

    /**
     * Get the hero of a player.
     * 
     * @param player The index of the player.
     * @return The hero.
     */
    private Hero hero(int player)
    {
        return play.getHeroes().get(play.getHero(player));
    }

    /**
     * Get the feet of a hero.
     * 
     * @param player The index of the player.
     * @return The feet, meters.
     */
    private double feet(int player)
    {
        final Transformable place = play.getPlace(player);
        return place.getY() - place.getHeight() / 2.0;
    }

    /**
     * Get the distance between the two heroes.
     * 
     * @return The distance, meters.
     */
    private double distance()
    {
        return Math.abs(play.getPlace(0).getX() - play.getPlace(1).getX());
    }

    /**
     * Tell if the body of a hero is whole in a view, from a side to the other, his feet in its lines. At the left of the
     * map, where no view shows the first columns, and in a hole under the map, he is as in the story.
     * 
     * @param view The index of the view.
     * @param player The index of the player.
     * @return {@code true} if it is.
     */
    private boolean isSeen(int view, int player)
    {
        final PlayerView seen = play.getView(view);
        final double x = Scale.toPixels(play.getPlace(player).getX());
        final double line = play.getStage().getHeightPixels() - Scale.toPixels(feet(player));
        final int left = seen.getPixelLeft(1.0);
        final int top = play.getStage().getHeightPixels() - seen.getPixelTop(1.0);
        final boolean edge = left <= StageCamera.MARGIN_TWO && x < left + SIDE;
        final boolean fallen = line > play.getStage().getHeightPixels();
        return (x - SIDE >= left || edge)
               && x + SIDE <= left + seen.getWidth()
               && (line >= top && line <= top + seen.getHeight() || fallen);
    }

    /**
     * Check that a view lies in its window of the logic, around which the actors are created out of sight.
     * 
     * @param player The index of the player.
     */
    private void assertInWindow(int player)
    {
        final CameraView window = play.getSimulation().getWindow(player);
        final PlayerView view = play.getView(player);
        final double left = view.getPixelLeft(1.0) - Scale.toPixels(window.getLeft());
        assertTrue(left >= -1.0, () -> "Left of the window by " + left);
        assertTrue(left + view.getWidth() <= Scale.toPixels(window.getWidth()) + 1.0, () -> "Right of it " + left);
    }

    /**
     * Count the actors alive near the middle of a view.
     * 
     * @param x The middle, meters.
     * @return The count.
     */
    private int countNear(double x)
    {
        int count = 0;
        for (final Placed placed : play.getStage().getObjects().records())
        {
            final long id = play.getActors().getSpawn().getObject(placed.getRecord());
            if (Math.abs(placed.getX() - x) < 12.0 && play.getActors().exists(id))
            {
                count++;
            }
        }
        return count;
    }

    /**
     * Test the views of a frame: of the same even width, inside it, no column in two of them, the line between them
     * over the columns that none draws; the panel of the story has its room in the narrowest.
     */
    @Test
    void testViews()
    {
        for (int width = ORIGINAL.width(); width <= WIDE.width(); width++)
        {
            for (int players = 1; players <= 4; players++)
            {
                final List<PlayerView> views = PlayTouch.split(new ViewSize(width, 240), players);
                int end = 0;
                for (final PlayerView view : views)
                {
                    final Viewport viewport = view.getView().getViewport();
                    assertTrue(viewport.x() >= end && viewport.x() - end <= 2 * players, () -> "Left " + viewport);
                    assertEquals(views.get(0).getWidth(), viewport.width());
                    assertTrue(players == 1 || viewport.width() % 2 == 0);
                    end = viewport.x() + viewport.width();
                }
                assertEquals(width, end);
            }
        }
        assertTrue(PanelLayout.STORY_WIDTH <= ORIGINAL.width() / 2);
    }

    /**
     * Test two heroes far apart: each in his view, whatever the distance, the actors alive near each of them and none
     * between them; nobody is stopped nor brought back.
     */
    @Test
    void testFar()
    {
        start("1-1");
        hold(5, NONE, NONE);
        assertTrue(distance() <= 1.0, "Side by side at the start");
        final double x = FAR;
        play.place(1, x, play.getStarts().getStartFeet(x, FAR_FEET));
        hold(1, NONE, NONE);
        final double middle = (x + play.getPlace(0).getX()) / 2.0;
        assertTrue(countNear(play.getPlace(0).getX()) > 0, "Actors of the first view");
        assertTrue(countNear(x) > 0, "Actors of the second view");
        assertEquals(0, countNear(middle), "None between them");
        for (int step = 0; step < 100; step++)
        {
            hold(1, List.of(Actions.RIGHT), List.of(Actions.LEFT));
            for (int player = 0; player < 2; player++)
            {
                assertTrue(isSeen(player, player), "Seen at " + step);
                assertInWindow(player);
                assertFalse(isSeen(1 - player, player));
            }
        }
        assertTrue(distance() > PlayCameras.SPAN * 2.0);
        assertNotEquals(play.getCamera(0).getScreenX(), play.getCamera(1).getScreenX());
    }

    /**
     * Test that no step depends on the size of the views: the same inputs in the three modes give the same places.
     * 
     * @param id The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "1-1", "5-1", "6-1"
    })
    void testSizes(String id)
    {
        final List<double[]> places = new ArrayList<>();
        for (final ViewSize size : List.of(BASE, WIDE, ORIGINAL))
        {
            start(StageStart.ofStory(RESOURCES, id), size);
            final double[] run = new double[4 * 600 + 1];
            for (int step = 0; step < 600; step++)
            {
                final List<Action> way = List.of(step / 100 % 3 == 2 ? Actions.LEFT : Actions.RIGHT);
                hold(1, step % 60 < 20 ? List.of(Actions.UP) : way, step % 90 < 30 ? List.of(Actions.ATTACK) : way);
                for (int player = 0; player < 2; player++)
                {
                    run[step * 4 + player * 2] = play.getPlace(player).getX();
                    run[step * 4 + player * 2 + 1] = play.getPlace(player).getY();
                }
            }
            run[run.length - 1] = play.getActors().getCount();
            places.add(run);
        }
        assertArrayEquals(places.get(0), places.get(1), "The wide view");
        assertArrayEquals(places.get(0), places.get(2), "The view of the original");
    }

    /**
     * Test the death of a hero far from the other one: his view goes to his companion, then he comes back at the
     * checkpoint and his view with him, while the other one plays.
     */
    @Test
    void testDeath()
    {
        start("1-1");
        final double x = FAR;
        play.place(0, x, play.getStarts().getStartFeet(x, FAR_FEET));
        hold(5, NONE, NONE);
        final int lives = play.getStock(1).getLives();
        play.getFights().kill(1);
        await(() -> !play.isIn(1));
        assertEquals(play.getCamera(0).getScreenX(), play.getCamera(1).getScreenX(), 1.0);
        assertTrue(isSeen(1, 0), "His view shows the other one");
        assertEquals(1, play.getTeam().getStarts(1));
        assertEquals(0, play.getTeam().getStarts(0));
        assertEquals(PlayTeam.RETURN - 1, await(() -> play.isIn(1)));
        assertEquals(play.getStarts().getRestartX(), play.getPlace(1).getX(), 0.5);
        assertTrue(isSeen(1, 1));
        assertTrue(play.getPlace(0).getX() > x - 5.0);
        assertEquals(lives - 1, play.getStock(1).getLives());

        play.getStock(1).setLives(0);
        play.getFights().kill(1);
        await(() -> !play.isIn(1));
        hold(200, NONE, NONE);
        assertTrue(play.getTeam().isOut(1), "He waits for the next stage");
        assertTrue(play.isIn(0) && isSeen(1, 0));
    }

    /**
     * Test a death in a stage whose lava rises: the checkpoint may be under it, the hero comes back beside the other.
     */
    @Test
    void testDeathOverLava()
    {
        start("7-1");
        final WaterLine water = WaterLine.get(play.getActors());
        await(water::isRising);
        final double x = play.getPlace(0).getX() + 6.0;
        play.place(0, x, play.getStarts().getStartFeet(x, feet(0) + 1.0));
        await(() -> hero(0).isStanding());
        play.getFights().kill(1);
        await(() -> !play.isIn(1));
        await(() -> play.isIn(1));
        assertTrue(distance() <= 1.0, () -> "Distance " + distance());
        assertTrue(isSeen(1, 1));
    }

    /**
     * Test the first player through a stage to its boss while the other one stays at the start: both end in the arena,
     * the second one beside the first, without a hit nor a try less, on the ground, free to walk, his view on it.
     * 
     * @param file The playtest of the stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "stage-1-3.json", "stage-swamp.json"
    })
    void testBoss(String file)
    {
        final PlaytestTrace trace = new PlaytestTrace(RESOURCES, file);
        start(StageStart.ofLevel(RESOURCES, trace.getStage()), WIDE);
        play.getStock(1).setHearts(6);
        final int lives = play.getStock(1).getLives();
        final double origin = play.getPlace(1).getX();
        final ActionFrame none = new ActionFrame(Actions.LIST);
        int hits = 0;
        for (int step = 0; step < trace.getSteps() && !play.getBossSwitch().isSwitched(); step++)
        {
            hits = play.getStock(1).getHitPoints();
            play.step(List.of(trace.input(step).get(0), none));
        }
        assertTrue(play.getBossSwitch().isSwitched(), "The boss");
        assertEquals(0, play.getRestarts(0), "The first one alive");
        assertTrue(play.getStock(1).getLives() == lives && play.getRestarts(1) == 0);
        assertFalse(play.getTeam().isOut(1));
        await(() -> play.isIn(1));
        final double x = play.getPlace(1).getX();
        assertTrue(x > origin + 100.0);
        assertTrue(distance() <= 1.5, () -> "Distance " + distance());
        assertEquals(hits, play.getStock(1).getHitPoints());
        assertTrue(Scale.toPixels(x) >= play.getBossSwitch().getCageLeft());
        assertTrue(isSeen(1, 1));
        await(() -> hero(1).isStanding());
        hold(30, NONE, List.of(Actions.LEFT));
        hold(30, NONE, List.of(Actions.RIGHT));
        assertTrue(play.isIn(0) && play.isIn(1));
        assertEquals(play.getCamera(0).getLeftLimit(), play.getCamera(1).getLeftLimit());
        for (int view = 0; view < 2; view++)
        {
            assertTrue(play.getCamera(view).getScreenX() >= play.getCamera(view).getLeftLimit());
        }
    }

    /**
     * Test that a hero called to a boss is not lost when the one in the arena dies before he stands: the stage starts
     * again at the boss for both.
     */
    @Test
    void testCallThenDeath()
    {
        start("1-3");
        final double x = Scale.toMeters(play.getStage().getWidthPixels()) - 30.0;
        play.place(0, x, play.getStarts().getStartFeet(x, 20.0) + 6.0);
        play.getBossSwitch().startPart();
        hold(1, NONE, NONE);
        assertFalse(play.isIn(1));
        final int lives = play.getStock(1).getLives();
        play.getFights().kill(0);
        await(() -> play.isIn(1));
        assertEquals(lives, play.getStock(1).getLives());
        assertTrue(play.isIn(0));
    }

    /**
     * Test the ride and the flight: one scrolling, the same column for both cameras at every step, each hero in his
     * view, held by the edges of the picture, each at his own height; one who dies comes back beside the other.
     * 
     * @param id The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "5-1", "6-1"
    })
    void testScrolling(String id)
    {
        start(id);
        final double apart = distance();
        assertTrue(apart <= 1.0);
        for (int step = 0; step < 500; step++)
        {
            final List<Action> up = play.isFlight() ? List.of(Actions.UP, Actions.LEFT) : List.of(Actions.LEFT);
            final List<Action> down = play.isFlight() ? List.of(Actions.DOWN, Actions.RIGHT) : List.of(Actions.RIGHT);
            hold(1, up, down);
            for (int player = 0; player < 2; player++)
            {
                play.getStock(player).setHitPoints(play.getStock(player).getHearts());
                assertTrue(!hero(player).isLiving() || isSeen(player, player), "Seen at " + step);
                final double column = Scale.toPixels(play.getPlace(player).getX()) - play.getView(player).getPixelLeft(1.0);
                assertInWindow(player);
                assertTrue(column <= play.getView(player).getWidth() / 2 + 1, "What comes is seen at " + step);
            }
            assertEquals(play.getCamera(0).getScreenX(), play.getCamera(1).getScreenX(), "Step " + step);
            assertEquals(play.getCamera(0).getForce(), play.getCamera(1).getForce());
        }
        assertTrue(play.getCamera(0).isForced() && play.getCamera(1).isForced());
        assertTrue(play.getCamera(0).getScreenX() > 100);
        if (play.isFlight())
        {
            assertTrue(feet(0) - feet(1) > PlayMounts.SPAN, () -> "Heights " + feet(0) + " " + feet(1));
            assertTrue(play.getCamera(0).getScreenY() < play.getCamera(1).getScreenY());
        }
        play.getFights().kill(1);
        await(() -> !play.isIn(1));
        play.getStock(0).setHitPoints(play.getStock(0).getHearts());
        await(() -> play.isIn(1));
        assertEquals(play.getCamera(0).getScreenX(), play.getCamera(1).getScreenX());
        assertTrue(distance() <= 1.0);
        hold(20, NONE, NONE);
        assertEquals(play.getCamera(0).getScreenX(), play.getCamera(1).getScreenX());
        assertTrue(!hero(1).isLiving() || isSeen(1, 1));
    }

    /**
     * Test the playtest of a stage with a second hero who does the same at the same place: the first exit ends the
     * stage for both, or they reach the boss together, the map of the airship included.
     * 
     * @param file The playtest.
     * @param x The least place of the first hero at the end, meters, 0 for the end of the stage or its boss.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "stage-1-1.json, 0",
        "stage-2-1.json, 0",
        "stage-3-1.json, 0",
        "stage-4-1-hard.json, 0",
        "stage-5-1.json, 0",
        "stage-7-1.json, 0",
        "stage-8-1.json, 270"
    })
    void testThrough(String file, double x)
    {
        final PlaytestTrace trace = new PlaytestTrace(RESOURCES, file);
        start(StageStart.ofLevel(RESOURCES, trace.getStage()), WIDE);
        play.place(1, play.getPlace(0).getX(), feet(0));
        for (int step = 0; step < trace.getSteps() && !play.isEnded(); step++)
        {
            final ActionFrame input = trace.input(step).get(0);
            play.step(List.of(input, input));
            assertFalse(play.isGameOver());
            for (int player = 0; player < 2; player++)
            {
                final int watched = play.getViews().getWatched(player);
                assertTrue(!play.isIn(watched) || !hero(watched).isLiving() || isSeen(player, watched),
                           "Player " + player + " at " + step);
            }
        }
        if (x > 0.0)
        {
            assertTrue(play.getPlace(0).getX() > x);
        }
        else
        {
            assertTrue(play.isEnded() || play.getBossSwitch().isSwitched(), "End or boss");
        }
    }

    /**
     * Test the switch to the map of a boss part: both heroes in it, their cameras at the same column.
     * 
     * @param id The boss part.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "5-e", "6-e"
    })
    void testOwnMap(String id)
    {
        start(id);
        await(() -> play.getBossSwitch().isSwitched());
        for (int step = 0; step < 200; step++)
        {
            hold(1, NONE, NONE);
            assertEquals(play.getCamera(0).getScreenX(), play.getCamera(1).getScreenX(), "Step " + step);
        }
        assertTrue(play.isIn(0) && play.isIn(1));
        assertTrue(distance() <= PlayCameras.SPAN);
        assertTrue(isSeen(0, 0) && isSeen(1, 1));
    }

    /**
     * Test the frame: the halves drawn, black between them, and nothing of a half in the other one: the view of the
     * second hero, at the same place, shows the same pixels as the one of the first but for the panel.
     * 
     * @param width The width of the frame.
     * @throws IOException If a frame cannot be written.
     */
    @ParameterizedTest
    @ValueSource(ints =
    {
        320, 426
    })
    void testDrawing(int width) throws IOException
    {
        final ViewSize size = new ViewSize(width, 240);
        final ResourceKey key = new ResourceKey("worlds/world-1/levels/1-1/stage.json");
        try (DrawnStage stage = new DrawnStage(key, size, UnaryOperator.identity(), 2, 2))
        {
            stage.step(60);
            final int[] pixels = stage.draw(1.0);
            stage.write(pixels, "split-1-1-" + width + ".png");
            final int black = 0xFF000000;
            int lit = 0;
            for (int line = 0; line < size.height(); line++)
            {
                assertEquals(black, pixels[line * width + width / 2 - 1], "Line " + line);
                assertEquals(black, pixels[line * width + width / 2], "Line " + line);
                lit += pixels[line * width + width / 2 - 10] == black ? 0 : 1;
                lit += pixels[line * width + width / 2 + 10] == black ? 0 : 1;
            }
            assertTrue(lit > size.height());
        }
    }

    /**
     * Test the choice of the launcher menu: the co-op with a view for each player from the option, on the save of the
     * co-op, and with one view without it.
     */
    @Test
    void testChoice()
    {
        for (final boolean split : new boolean[] { true, false })
        {
            final SpeedrunWalk walk = new SpeedrunWalk(BASE, false, 2);
            walk.setSplitScreen(split);
            walk.startCoop("lionheart", "normal", true);
            assertEquals(split, walk.getPlay().getPlay().getViews().isApart());
            assertEquals(split ? 2 : 1, walk.getPlay().getPlay().getViews().getViewCount());
            assertEquals(2, walk.getPlay().getPlay().getPlayerCount());
            walk.close();
        }
    }
}
