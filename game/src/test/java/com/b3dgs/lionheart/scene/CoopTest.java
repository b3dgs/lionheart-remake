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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.scroller.Mount;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.panel.PanelLayout;
import com.b3dgs.lionheart.panel.Piece;
import com.b3dgs.lionheart.panel.PieceKind;
import com.b3dgs.lionheart.panel.Prompt;
import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.StageCamera;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Tests of the story of two players on one screen (docs/remake/coop.md).
 */
final class CoopTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** The view of the play. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Most steps of a death and of the return after it. */
    private static final int DEATH = 1000;
    /** Steps of a hero who walks as far as the view lets him. */
    private static final int WALK = 200;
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
     * Start a stage of the story for two players.
     * 
     * @param id The id of the stage.
     * @param views The views, one that the players share, or one for each.
     * @return The play.
     */
    private StagePlay start(String id, int views)
    {
        return start(StageStart.ofStory(RESOURCES, id), views);
    }

    /**
     * Start a stage for two players.
     * 
     * @param start The start of the stage.
     * @param views The views, one that the players share, or one for each.
     * @return The play.
     */
    private StagePlay start(StageStart start, int views)
    {
        play = new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             start,
                             Actions.createPlayers(2),
                             PlayTouch.split(SIZE, views),
                             Strings.load(RESOURCES, Strings.REFERENCE));
        return play;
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
            assertTrue(steps < DEATH, "Never met");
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
     * @return The distance, meters, positive with the first one at the right.
     */
    private double distance()
    {
        return play.getPlace(0).getX() - play.getPlace(1).getX();
    }

    /**
     * Kill a hero.
     * 
     * @param player The index of his player.
     */
    private void kill(int player)
    {
        play.getFights().kill(player);
        assertTrue(hero(player).isDying());
    }

    /**
     * Get the object of each index of the stage.
     * 
     * @return The objects, those not alive as none.
     */
    private List<Long> objects()
    {
        final List<Long> objects = new ArrayList<>();
        for (int index = 0; index < play.getStage().getObjects().records().size(); index++)
        {
            final long id = play.getActors().getSpawn().getObject(index);
            final boolean alive = id != World.NO_OBJECT && play.getSimulation().getWorld().isAlive(id);
            objects.add(Long.valueOf(alive ? id : World.NO_OBJECT));
        }
        return objects;
    }

    /**
     * Check that no object alive at two times was created again between them.
     * 
     * @param before The objects at the first time.
     * @param after Those at the second one.
     */
    private static void assertKept(List<Long> before, List<Long> after)
    {
        int kept = 0;
        for (int index = 0; index < before.size(); index++)
        {
            final long first = before.get(index).longValue();
            final long second = after.get(index).longValue();
            if (first != World.NO_OBJECT && second != World.NO_OBJECT)
            {
                assertEquals(first, second, "Record " + index);
                kept++;
            }
        }
        assertTrue(kept > 0);
    }

    /**
     * Tell if a hero is in the picture of the original.
     * 
     * @param player The index of the player.
     * @return {@code true} if a part of him is.
     */
    private boolean isSeen(int player)
    {
        final StageCamera camera = play.getCamera(0);
        final double line = play.getStage().getHeightPixels() - Scale.toPixels(feet(player));
        final double column = Scale.toPixels(play.getPlace(player).getX());
        return line > camera.getScreenY() + StageCamera.TOP
               && line < camera.getScreenY() + StageCamera.BOTTOM + 48
               && column > camera.getScreenX()
               && column < camera.getScreenX() + StageCamera.RIGHT + 16;
    }

    /**
     * Get the count of dragons of the heroes.
     * 
     * @return The count.
     */
    private int countMounts()
    {
        int count = 0;
        for (int i = 0; i < play.getActors().getCount(); i++)
        {
            final long id = play.getActors().getOrdered(i);
            if (play.getSimulation().getWorld().isAlive(id)
                && play.getActors().get(id).getKind() == Mount.findKind(play.getActors().getSet()))
            {
                count++;
            }
        }
        return count;
    }

    /**
     * Test the start of a stage of each world: the heroes side by side on the same ground, each with his own stock, one
     * camera and one panel for each with his lives; they do not hurt each other.
     * 
     * @param id The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "1-1", "1-2", "1-3", "2-1", "2-2", "3-1", "3-2", "3-3", "4-1", "5-1", "6-1", "7-1", "7-2", "8-1"
    })
    void testStart(String id)
    {
        start(id, 1);
        assertEquals(1, play.getViews().getViewCount());
        assertEquals(2, play.getPlayerCount());
        assertNotEquals(play.getStock(0), play.getStock(1));
        assertTrue(Math.abs(distance()) <= 1.0, () -> "Distance " + distance());
        if (!play.isFlight())
        {
            assertEquals(feet(0), feet(1), 0.75);
        }
        hold(1, NONE, NONE);
        await(() -> hero(0).isStanding() && hero(1).isStanding());
        assertEquals(play.isFlight() ? 2 : 0, countMounts());
        for (int player = 0; player < 2; player++)
        {
            assertTrue(hero(player).isLiving());
            assertTrue(isSeen(player));
            assertEquals(play.getStock(player).getHearts(), play.getStock(player).getHitPoints());
        }
        final List<Piece> pieces = play.getPanel(1).getPieces(PanelLayout.ofStory(SIZE.width(), 1));
        assertTrue(pieces.stream().anyMatch(piece -> piece.kind() == PieceKind.LIVES_DIGIT));
    }

    /**
     * Test the places of the panels through a story: nothing of one meets the other in the narrowest view.
     */
    @Test
    void testPanels()
    {
        final PanelLayout first = PanelLayout.ofStory(PlayerView.ORIGINAL_WIDTH, 0);
        final PanelLayout second = PanelLayout.ofStory(PlayerView.ORIGINAL_WIDTH, 1);
        assertEquals(0, first.getLeft());
        assertEquals(PlayerView.ORIGINAL_WIDTH - PanelLayout.STORY_WIDTH, second.getLeft());
        assertTrue(PanelLayout.STORY_WIDTH <= second.getLeft());
        assertTrue(first.getFaceX() + 16 <= first.getLivesX());
        assertTrue(first.getLivesX() + 2 * PanelLayout.DIGIT_WIDTH <= first.getCrystalX());
        assertTrue(first.getCrystalX() + 16 <= first.getCrystalTensX());
        assertTrue(first.getCrystalTensX() + 2 * PanelLayout.DIGIT_WIDTH <= first.getSwordX());
        assertTrue(first.getSwordX() + PanelLayout.SWORD_SIZE <= first.getAmuletX());
        assertTrue(first.getAmuletX() + 16 <= PanelLayout.STORY_WIDTH);
        assertEquals(PanelLayout.SHARED_HEIGHT, PanelLayout.ofStory(PlayerView.ORIGINAL_WIDTH, 2).getTop());
    }

    /**
     * Test the pause and the question of the quit: they are the first player's, no button of the second one answers.
     * 
     * @param views The views, one that the players share, or one for each.
     */
    @ParameterizedTest
    @ValueSource(ints =
    {
        1, 2
    })
    void testPrompts(int views)
    {
        start("1-1", views);
        for (final Action asked : List.of(Actions.BACK, Actions.PAUSE))
        {
            hold(1, List.of(asked), NONE);
            final Prompt shown = play.getPrompt();
            assertNotEquals(Prompt.NONE, shown);
            for (final Action pressed : List.of(Actions.ATTACK, Actions.JUMP, Actions.PAUSE, Actions.BACK))
            {
                hold(1, NONE, List.of(pressed));
                hold(1, NONE, NONE);
                assertEquals(shown, play.getPrompt(), pressed.name());
                assertFalse(play.isQuitWanted(), pressed.name());
            }
            hold(1, List.of(asked), NONE);
            assertEquals(Prompt.NONE, play.getPrompt());
            hold(1, NONE, List.of(asked));
            assertEquals(Prompt.NONE, play.getPrompt(), "never asked by the second player");
            hold(1, NONE, NONE);
        }
        hold(1, List.of(Actions.BACK), NONE);
        hold(1, List.of(Actions.ATTACK), NONE);
        assertTrue(play.isQuitWanted());
    }

    /**
     * Test the death of one hero in a view they share and in views of their own: it does nothing to the other nor to
     * the actors; he comes back beside him, or at the start in his own view, with his hit points and a try less.
     * 
     * @param views The views.
     */
    @ParameterizedTest
    @ValueSource(ints =
    {
        1, 2
    })
    void testDeathOfOne(int views)
    {
        start("1-1", views);
        hold(WALK / 2, List.of(Actions.RIGHT), List.of(Actions.RIGHT));
        hold(50, NONE, NONE);
        final double x = play.getPlace(0).getX();
        final double origin = play.getStarts().getRestartX();
        assertTrue(x - origin > 2.0);
        play.getStock(1).setHitPoints(1);
        final int lives = play.getStock(1).getLives();
        final List<Long> before = objects();

        kill(1);
        await(() -> !play.isIn(1));
        assertEquals(World.NO_OBJECT, play.getSimulation().getHero(1));
        assertEquals(0, play.getRestarts(1));
        assertFalse(play.getTeam().isOut(1));
        assertEquals(PlayTeam.RETURN - 1, await(() -> play.isIn(1)));

        assertEquals(1, play.getRestarts(1));
        assertEquals(0, play.getRestarts(0));
        assertEquals(x, play.getPlace(0).getX());
        assertKept(before, objects());
        assertEquals(views == 1 ? x : origin, play.getPlace(1).getX(), 1.0);
        assertEquals(lives - 1, play.getStock(1).getLives());
        assertEquals(play.getStock(1).getHearts(), play.getStock(1).getHitPoints());
        assertTrue(hero(1).getPushed() > 0, "Safe at first");
        hold(2, NONE, NONE);
        assertTrue(hero(1).isStanding());
        assertFalse(play.isGameOver());
    }

    /**
     * Test a player without a try: he waits, the camera follows the other one as if he were alone, and the game is
     * over when both have none; after a continue both play again.
     */
    @Test
    void testWait()
    {
        start("1-1", 1);
        play.getStock(1).setLives(0);
        kill(1);
        await(() -> !play.isIn(1));
        assertTrue(play.getTeam().isOut(1));
        hold(WALK, List.of(Actions.RIGHT), List.of(Actions.LEFT));
        assertFalse(play.isIn(1), "He never comes back");
        assertTrue(distance() > PlayCameras.SPAN, "He holds back nobody");
        assertTrue(isSeen(0));
        assertFalse(play.isGameOver());

        play.getStock(0).setLives(1);
        kill(0);
        await(() -> play.getRestarts(0) == 1);
        assertFalse(play.isIn(1), "The stage starts again for the first one only");

        kill(0);
        await(() -> play.isGameOver());
        for (int player = 0; player < 2; player++)
        {
            play.getStock(player).setLives(2);
        }
        play.continueGame();
        assertFalse(play.isGameOver());
        assertTrue(play.isIn(0) && play.isIn(1));
        assertEquals(play.getStock(1).getHearts(), play.getStock(1).getHitPoints());
    }

    /**
     * Test the first player without a try: the stage starts again for the second one at the restart, not beside the
     * place where the first one died.
     */
    @Test
    void testRestartWithoutFirst()
    {
        start("1-1", 1);
        play.getStock(0).setLives(0);
        hold(WALK, List.of(Actions.RIGHT), List.of(Actions.RIGHT));
        kill(0);
        await(() -> !play.isIn(0));
        kill(1);
        await(() -> play.getRestarts(1) == 1);
        assertFalse(play.isIn(0));
        assertEquals(play.getStarts().getRestartX(), play.getPlace(1).getX(), 1.0);
        hold(WALK / 2, NONE, NONE);
        assertTrue(hero(1).isStanding());
        assertFalse(hero(1).isDying());
    }

    /**
     * Test two deaths at once: the stage starts again for both, once.
     */
    @Test
    void testDeathOfBoth()
    {
        start("1-1", 1);
        final double x = play.getPlace(1).getX();
        hold(WALK, List.of(Actions.RIGHT), List.of(Actions.RIGHT));
        kill(0);
        hold(20, NONE, NONE);
        kill(1);
        await(() -> play.getRestarts(1) == 1);
        assertEquals(1, play.getRestarts(0));
        assertEquals(1, play.getTeam().getStarts(0));
        assertEquals(play.getStarts().getRestartX(), play.getPlace(0).getX());
        assertEquals(x, play.getPlace(1).getX());
    }

    /**
     * Test the edges of the shared view: they stop the hero who walks away, then the one who stays is brought beside
     * him, without a hit nor a try less.
     */
    @Test
    void testEdge()
    {
        start("1-1", 1);
        double farthest = 0.0;
        double last = 0.0;
        boolean stopped = false;
        int brought = 0;
        for (int step = 0; step < 4 * WALK && brought == 0; step++)
        {
            hold(1, List.of(Actions.RIGHT), NONE);
            assertTrue(isSeen(0) && isSeen(1));
            farthest = Math.max(farthest, distance());
            stopped |= play.getPlace(0).getX() <= last;
            last = play.getPlace(0).getX();
            brought = distance() < 2.0 && farthest > PlayCameras.SPAN - 1.0 ? step : 0;
        }
        assertTrue(stopped, "Stopped at the edge");
        assertTrue(brought > 0, "Brought");
        assertEquals(PlayCameras.SPAN, farthest, PlayCameras.JUMP);
        assertTrue(hero(1).getPushed() > 0, "Safe at first");
        assertEquals(2, play.getStock(1).getLives());
        assertEquals(play.getStock(1).getHearts(), play.getStock(1).getHitPoints());
        assertEquals(0, play.getRestarts(1));

        final int screen = play.getCamera(0).getScreenX();
        hold(1, NONE, NONE);
        assertEquals(screen, play.getCamera(0).getScreenX(), 8.0, "The camera glides");
    }

    /**
     * Test a hero far under the other one: the camera keeps the one who plays, and brings the other one back beside
     * him once out of the picture for long.
     */
    @Test
    void testBelow()
    {
        start("1-2", 1);
        hold(10, NONE, NONE);
        final double feet = feet(0);
        final double x = play.getPlace(0).getX();
        play.place(1, x, feet);
        play.place(0, x, feet);
        final Transformable place = play.getPlace(1);
        place.setPosition(x, place.getY() + 30.0);
        place.setPreviousPosition(x, place.getY());
        assertFalse(isSeen(1));
        await(() -> hero(1).isStanding() && isSeen(1));
        assertTrue(hero(1).isLiving());
        assertTrue(isSeen(0));
    }

    /**
     * Test the playtest of a stage of each world with a second hero who does the same at the same place: the exit ends
     * the stage for both, or they reach the boss together.
     * 
     * @param file The playtest.
     * @param x The least place of the first hero at the end, meters, 0 for the end of the stage or its boss.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "stage-1-1.json, 0",
        "stage-2-1.json, 0",
        "stage-2-2.json, 0",
        "stage-3-1.json, 0",
        "stage-4-1-hard.json, 0",
        "stage-5-1.json, 0",
        "stage-6-1.json, 0",
        "stage-7-1.json, 0",
        "stage-8-1.json, 270"
    })
    void testThrough(String file, double x)
    {
        final PlaytestTrace trace = new PlaytestTrace(RESOURCES, file);
        start(StageStart.ofLevel(RESOURCES, trace.getStage()), 1);
        play.place(1, play.getPlace(0).getX(), feet(0));
        for (int step = 0; step < trace.getSteps() && !play.isEnded(); step++)
        {
            final ActionFrame input = trace.input(step).get(0);
            play.step(List.of(input, input));
            assertFalse(play.isGameOver());
        }
        if (x > 0.0)
        {
            assertTrue(play.getPlace(0).getX() > x);
        }
        else
        {
            assertTrue(play.isEnded() || play.getBossSwitch().isSwitched(), "End or boss");
        }
        assertFalse(play.getTeam().isOut(0) || play.getTeam().isOut(1));
        assertTrue(!play.isIn(0) || isSeen(0) || play.isEnded());
    }

    /**
     * Test that the first player finishes a stage alone while the other one waits without a try: he plays as in the
     * story.
     * 
     * @param file The playtest.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "stage-1-2.json", "stage-3-3.json", "stage-7-2.json", "stage-8-1.json"
    })
    void testThroughAlone(String file)
    {
        final PlaytestTrace trace = new PlaytestTrace(RESOURCES, file);
        start(StageStart.ofLevel(RESOURCES, trace.getStage()), 1);
        play.getStock(1).setLives(0);
        kill(1);
        final ActionFrame none = new ActionFrame(Actions.LIST);
        for (int step = 0; step < trace.getSteps() && !play.isEnded(); step++)
        {
            play.step(List.of(trace.input(step).get(0), none));
        }
        assertTrue(play.isEnded());
        assertTrue(play.getTeam().isOut(1));
        assertEquals(0, play.getRestarts(0));
    }

    /**
     * Test the boss of a stage started at its point: the heroes are together there, and one who dies there comes back beside the other while the fight goes on.
     * 
     * @param id The boss part.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "1-e", "5-e", "6-e"
    })
    void testBoss(String id)
    {
        start(id, 1);
        await(() -> play.getBossSwitch().isSwitched());
        hold(WALK, NONE, NONE);
        assertTrue(play.isIn(0) && play.isIn(1));
        assertTrue(Math.abs(distance()) <= PlayCameras.SPAN, () -> "Distance " + distance());
        assertEquals(play.isFlight() ? 2 : 0, countMounts());
        assertTrue(isSeen(0) && isSeen(1));

        if (!hero(1).isLiving() || !hero(0).isLiving())
        {
            return;
        }
        final int lives = play.getStock(1).getLives();
        kill(1);
        await(() -> !play.isIn(1));
        play.getStock(0).setHitPoints(play.getStock(0).getHearts());
        await(() -> play.isIn(1));
        assertEquals(lives - 1, play.getStock(1).getLives());
        assertEquals(0, play.getRestarts(0));
        assertTrue(play.getBossSwitch().isSwitched());
    }

    /**
     * Test the cage of the first boss: it closes once both are at its point, around both where they are.
     */
    @Test
    void testCage()
    {
        start("1-3", 1);
        final double x = Scale.toMeters(play.getStage().getWidthPixels()) - 27.0;
        play.place(0, x, play.getStarts().getStartFeet(x, 20.0));
        play.place(1, x - 8.0, play.getStarts().getStartFeet(x - 8.0, 20.0));
        hold(20, NONE, NONE);
        assertFalse(play.getBossSwitch().isSwitched());
        play.place(1, x + 2.0, play.getStarts().getStartFeet(x + 2.0, 20.0));
        await(() -> play.getBossSwitch().isSwitched());
        assertEquals(-2.0, distance(), 0.5);
        for (int player = 0; player < 2; player++)
        {
            assertTrue(Scale.toPixels(play.getPlace(player).getX()) > play.getBossSwitch().getCageLeft());
            assertEquals(2, play.getStock(player).getLives());
        }
    }

    /**
     * Test the flight: each hero has his dragon, which obeys him only and stays in the picture of both; it leaves with
     * him and he comes back on a new one.
     */
    @Test
    void testFlight()
    {
        start("6-1", 1);
        hold(20, NONE, NONE);
        assertEquals(2, countMounts());
        final double first = feet(0);
        final double second = feet(1);
        hold(20, NONE, List.of(Actions.DOWN));
        assertEquals(first, feet(0), 0.5);
        assertTrue(feet(1) < second - 0.5, () -> "Down " + second + " " + feet(1));
        assertTrue(hero(0).isFlying() && hero(1).isFlying());
        hold(WALK, List.of(Actions.UP), List.of(Actions.DOWN));
        assertTrue(feet(0) - feet(1) <= PlayMounts.SPAN + 0.5, () -> "Apart " + (feet(0) - feet(1)));
        assertTrue(isSeen(0) && isSeen(1));

        kill(1);
        await(() -> !play.isIn(1));
        hold(2, NONE, NONE);
        assertEquals(1, countMounts());
        final int screen = play.getCamera(0).getScreenX();
        play.getStock(0).setHitPoints(play.getStock(0).getHearts());
        await(() -> play.isIn(1));
        hold(20, NONE, NONE);
        assertTrue(play.getCamera(0).getScreenX() > screen, "The scrolling goes on");
        assertEquals(2, countMounts());
        assertTrue(hero(1).isFlying());
    }

    /**
     * Test the ride: a mount for each hero, one forced scrolling, which both keep up with.
     */
    @Test
    void testRide()
    {
        start("5-1", 1);
        hold(100, List.of(Actions.RIGHT), NONE);
        assertTrue(play.getCamera(0).isForced());
        assertTrue(hero(0).isRiding() && hero(1).isRiding());
        assertTrue(play.getCamera(0).getScreenX() > 100);
        assertTrue(isSeen(0) && isSeen(1));
    }

    /**
     * Test the co-op of the story from the menu: a scene of two players on one screen, its own save apart from the one
     * of the story of one player, each player with his stock after a stage and from the save, and one who waited in the
     * next stage again.
     */
    @Test
    void testStory()
    {
        final ResourceKey story = PlaySetup.ORIGINAL_STORY.story();
        final SpeedrunWalk walk = new SpeedrunWalk(SIZE, false, 2);
        walk.setExactJump();
        walk.startCoop("lionheart", "normal", true);
        assertTrue(walk.getPlay().getPlay().getViews().isViewShared());
        assertEquals(2, walk.getPlay().getPlay().getPlayerCount());
        final StagePlay stage = walk.getPlay().getPlay();
        final Stock second = stage.getStock(1);
        second.setCrystals(7);
        second.setHearts(5);
        second.setLives(0);
        for (int step = 0; step < StagePlay.LOAD_WAIT; step++)
        {
            walk.step();
        }
        stage.getFights().kill(1);
        walk.replay("1-1", step -> true);
        assertTrue(stage.isEnded());
        assertTrue(stage.getTeam().isOut(1));
        final int tries = stage.getStock(0).getLives() + 1;
        for (int steps = 0; walk.getPlay().getPlay() == stage && steps < DEATH * 5; steps++)
        {
            walk.step(Actions.ATTACK);
        }
        walk.step();
        check(walk.getPlay().getPlay(), tries);
        walk.close();

        final Progress saved = walk.createSaves()
                                   .loadProgress(StorySaves.getSaveName(story, 2), "normal")
                                   .orElseThrow();
        assertEquals(1, saved.others().size());
        assertEquals(1, saved.others().get(0).tries());
        assertTrue(walk.createSaves().loadProgress(StorySaves.getSaveName(story, 1), "normal").isEmpty());

        walk.startCoop("lionheart", "normal", false);
        check(walk.getPlay().getPlay(), tries);
        walk.close();
    }

    /**
     * Check the second stage of the story of {@link #testStory()}.
     * 
     * @param stage The play.
     * @param tries The tries of the first player.
     */
    private static void check(StagePlay stage, int tries)
    {
        assertTrue(stage.isIn(0) && stage.isIn(1), "He plays again");
        assertEquals(tries, stage.getStock(0).getLives() + 1);
        assertEquals(0, stage.getStock(1).getLives());
        assertEquals(7, stage.getStock(1).getCrystals());
        assertEquals(5, stage.getStock(1).getHearts());
        assertEquals(5, stage.getStock(1).getHitPoints());
    }
}
