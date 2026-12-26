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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionheart.save.Progress;

/**
 * Play the whole story in its normal and its hard difficulty with the recorded routes of its stages ({@code playtests/}),
 * chained through the scenes of the game from the launcher menu to the victory of 7-2 and the ending without the amulet. The
 * stock goes from a stage to the next as in a play: hearts, lives, crystals, sword and continues are never set.
 * 
 * <p>
 * The routes were recorded on a stage alone, which is played at once: the first step of a route is given at the first
 * step the game plays, {@link StagePlay#LOAD_WAIT} steps after the load, while the picture is still black
 * ({@link StagePlay#BLACK_STEPS}). Ten steps later, once the picture is shown, 2-1 and 2-2 are already lost: the enemies
 * have moved.
 * </p>
 * 
 * <p>
 * The routes of the boss parts 1-e, 5-e and 6-e were recorded from the boss point of their stage, loaded there. In the
 * play that reaches the boss point by its route the hero is elsewhere at the switch (up to 6 m) and the steps already
 * played are others: played on at once, these routes lose the hero, also when they start at the step of their own
 * switch or up to 10 steps around it (5 in 6-e; tried on 2026-12-22). So once the route of the stage has switched to
 * its boss part, the game is started again from its save, which is at the boss point with the same stock, and the route
 * of the boss part is played there.
 * </p>
 */
final class WholeStoryRoutesTest
{
    /** The normal difficulty, the one of the routes. */
    private static final String NORMAL = "normal";
    /** The hard difficulty, whose stages have routes of their own where their levels are not the normal ones. */
    private static final String HARD = "hard";
    /** The stock of a new game in the hard difficulty. */
    private static final StoryWalk.Kept NEW_HARD = new StoryWalk.Kept(3, 2, 0, 1, 3, false);
    /** The last stage, the same level in the normal and the hard difficulty. */
    private static final String LAST = "7-2";
    /** The stage of the flight. */
    private static final String FLIGHT = "6-1";
    /** The order of the boss point of 6-1, reached by the column of the hero as every checkpoint of the flight. */
    private static final int FLIGHT_BOSS = 14;
    /** Tolerance of a place, m. */
    private static final double EXACT = 1.0E-9;

    /**
     * Get the name of the route of a stage in a difficulty.
     * 
     * @param difficulty The difficulty.
     * @param id The id of the stage, or of its boss part.
     * @return The id, followed by {@code -hard} for the hard level of a stage that has one, and for the last stage, whose
     *         normal route is hurt too often for the hearts of the hard difficulty.
     */
    private static String getRoute(String difficulty, String id)
    {
        final boolean hard = WholeStoryTest.HARDER.contains(id) || LAST.equals(id);
        return HARD.equals(difficulty) && hard ? id + "-hard" : id;
    }

    /**
     * Play the route of a stage to its switch to the boss part, then start the game again from its save at the boss point,
     * until the first step of the route of the boss part.
     * 
     * @param walk The game, at the first step of the stage.
     * @param difficulty The difficulty.
     * @param id The id of the stage.
     */
    private static void playToBoss(StoryWalk walk, String difficulty, String id)
    {
        final Level level = walk.getPlay().getStage().getLevel();
        final int point = BossPoints.getBossPointOrder(walk.getPlay().getStage());
        walk.playRoute(getRoute(difficulty, id), play -> play.getBossSwitch().isSwitched());

        final StoryWalk.Kept kept = walk.getKept(walk.getPlay());
        final int reached = walk.getRun().getCheckpoint();
        walk.toBackground();
        assertEquals(kept.toProgress(id, reached), walk.readSave(difficulty), "the save in the background");
        assertEquals(getRestartX(level, point), getRestartX(level, reached), EXACT, "the save is at the boss point");
        if (FLIGHT.equals(id))
        {
            assertEquals(FLIGHT_BOSS, reached, "the last of the 15 checkpoints");
        }
        walk.resume();
        assertEquals(id, walk.getRun().getStage().id());
        walk.passLoading();
        assertEquals(kept, walk.getKept(walk.getPlay()), "the stock of the save");
        walk.awaitFirstStep(walk.getScene().getResult());
    }

    /**
     * Get the column of the restart of a checkpoint: 5-1 has two boss points, one over the other.
     * 
     * @param level The level.
     * @param order The order of the checkpoint.
     * @return The x, m.
     */
    private static double getRestartX(Level level, int order)
    {
        for (final LevelLayer layer : level.layers())
        {
            if (layer instanceof final ObjectLayer objects)
            {
                for (final LevelCheckpoint checkpoint : objects.checkpoints())
                {
                    if (checkpoint.order() == order)
                    {
                        return checkpoint.restartX();
                    }
                }
            }
        }
        throw new AssertionError("No checkpoint " + order);
    }

    /**
     * Play the route of the stage loaded, then the one of its boss part if it switches to one, until the load of the next
     * stage or the end of the story.
     * 
     * @param walk The game, at the load of the stage.
     * @param difficulty The difficulty.
     * @param id The id of the stage.
     * @param start The stock it starts with.
     * @param played The ids of the routes played, filled.
     * @return The stock at the end of the stage.
     */
    private static StoryWalk.Kept playStage(StoryWalk walk,
                                            String difficulty,
                                            String id,
                                            StoryWalk.Kept start,
                                            List<String> played)
    {
        walk.passLoading();
        walk.awaitFirstStep(0L);
        assertEquals(start, walk.getKept(walk.getPlay()));
        if (WholeStoryTest.PARTS.containsKey(id))
        {
            playToBoss(walk, difficulty, id);
            played.add(id);
        }
        final StagePlay play = walk.getPlay();
        final PlayScene scene = walk.getScene();
        final int loads = scene.getLoads();
        final String route = WholeStoryTest.PARTS.getOrDefault(id, id);
        walk.playRoute(getRoute(difficulty, route), StagePlay::isEnded);
        played.add(route);
        if (walk.getActive() == scene && scene.getLoads() == loads)
        {
            walk.awaitNext(() -> assertEquals(0, play.getRestarts(0)));
        }
        assertFalse(play.isGameOver());
        return StoryWalk.getKept(play, scene.getRun());
    }

    /**
     * Test the chain of the routes in the normal difficulty.
     */
    @Test
    void testRoutes()
    {
        assertRoutes(NORMAL, StoryWalk.NEW_GAME);
    }

    /**
     * Test the chain of the routes in the hard difficulty: those of the hard levels, that of 7-2 found with the
     * hearts of the hard difficulty, and the normal ones of the other stages, whose levels are the same.
     */
    @Test
    void testHardRoutes()
    {
        assertRoutes(HARD, NEW_HARD);
    }

    /**
     * Check the chain of the routes: each stage of the story ends by its route with no death, the next one starts with
     * the stock it ends with, and the story ends with the extro.
     * 
     * @param difficulty The difficulty.
     * @param start The stock of a new game.
     */
    private static void assertRoutes(String difficulty, StoryWalk.Kept start)
    {
        final List<String> played = new ArrayList<>();
        try (StoryWalk walk = new StoryWalk(new MemoryProvider(), difficulty))
        {
            walk.start();
            StoryWalk.Kept kept = start;
            for (final String id : WholeStoryTest.ORDER)
            {
                assertEquals(id, walk.getRun().getStage().id());
                if (!played.isEmpty())
                {
                    assertEquals(kept.toProgress(id, Progress.NO_CHECKPOINT), walk.readSave(difficulty));
                }
                kept = playStage(walk, difficulty, id, kept, played);
            }
            assertInstanceOf(CinematicScene.class, walk.getActive(), "the extro");
            assertFalse(walk.getMenus().hasAmulet());
            assertTrue(kept.crystals() > 0, "crystals taken on the way");
        }
        assertEquals(List.of("1-1", "2-1", "1-2", "2-2", "1-3", "1-e", "3-1", "3-2", "3-3", "4-1", "5-1", "5-e", "6-1", "6-e",
                             "7-1", "7-2"),
                     played);
    }

    /**
     * Test the route of the secret stage in the story: the secret exit of 4-1 taken by the hero put in it, the route of
     * 8-1 played to the amulet with the stock of the game, then 4-1 again with the amulet. The route of 4-1 starts at the
     * start of the stage and goes to its boss without the secret exit, so it is not played from the entry of the amulet.
     * 
     * @param difficulty The difficulty.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        NORMAL, HARD
    })
    void testSecretRoute(String difficulty)
    {
        try (StoryWalk walk = new StoryWalk(new MemoryProvider(), difficulty))
        {
            final StoryWalk.Kept start = HARD.equals(difficulty) ? NEW_HARD : StoryWalk.NEW_GAME;
            walk.resumeAt(WholeStoryTest.CAVE, Progress.NO_CHECKPOINT, start);
            walk.passLoading();
            walk.passBlack();
            walk.takeExit(WholeStoryTest.SECRET);
            final List<String> played = new ArrayList<>();
            final StoryWalk.Kept kept = playStage(walk, difficulty, WholeStoryTest.SECRET, start, played);
            assertEquals(List.of(WholeStoryTest.SECRET), played);
            assertTrue(kept.amulet());
            assertEquals(WholeStoryTest.CAVE, walk.getRun().getStage().id());
            assertFalse(walk.passLoading(), "no loading picture at the return");
            assertTrue(walk.getPlay().getProgress().isAtAmulet());
            assertEquals(kept, walk.getKept(walk.getPlay()));
        }
    }
}
