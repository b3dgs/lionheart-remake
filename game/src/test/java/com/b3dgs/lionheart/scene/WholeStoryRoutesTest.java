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

import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.resources.memory.MemoryProvider;
import com.b3dgs.lionheart.save.Progress;

/**
 * Play the whole story in its normal difficulty with the recorded routes of its stages ({@code playtests/}), chained
 * through the scenes of the game from the launcher menu to the victory of 7-2 and the ending without the amulet. The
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
 * of the boss part is played there. In 6-1 the save has to be moved from the checkpoint before to the boss point
 * ({@link #playToBoss(StoryWalk, String)}).
 * </p>
 */
final class WholeStoryRoutesTest
{
    /** The normal difficulty, the one of the routes. */
    private static final String NORMAL = "normal";
    /** The stage of the flight. */
    private static final String FLIGHT = "6-1";
    /** The order of the last checkpoint of 6-1 met by the dragon on its route, the one before the boss point. */
    private static final int LAST_MET = 13;
    /** Tolerance of a place, m. */
    private static final double EXACT = 1.0E-9;

    /**
     * Play the route of a stage to its switch to the boss part, then start the game again from its save at the boss point,
     * until the first step of the route of the boss part.
     * 
     * @param walk The game, at the first step of the stage.
     * @param id The id of the stage.
     */
    private static void playToBoss(StoryWalk walk, String id)
    {
        final Level level = walk.getPlay().getStage().getLevel();
        final int point = BossPoints.getBossPointOrder(walk.getPlay().getStage());
        walk.playRoute(id, play -> play.getBossSwitch().isSwitched());

        final StoryWalk.Kept kept = walk.getKept(walk.getPlay());
        final int reached = walk.getRun().getCheckpoint();
        walk.toBackground();
        assertEquals(kept.toProgress(id, reached), walk.readSave(NORMAL), "the save in the background");
        if (FLIGHT.equals(id))
        {
            // Fault of stage.StageProgress#update, reported by R7: the checkpoints of 6-1 are reached by the column of the
            // hero at any height (objects-common.md, "Type 12: revive point", 1; actor.device.Checkpoint, "column"), but
            // the progress asks the body to meet their area of 1 m, so the dragon flies over 8 of the 15, the boss point
            // included. Once repaired, the save is at the boss point as in the other stages: remove this branch.
            assertEquals(LAST_MET, reached);
            walk.resumeAt(id, point, kept);
        }
        else
        {
            assertEquals(getRestartX(level, point), getRestartX(level, reached), EXACT, "the save is at the boss point");
            walk.resume();
        }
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
     * @param id The id of the stage.
     * @param played The ids of the routes played, filled.
     * @return The stock at the end of the stage.
     */
    private static StoryWalk.Kept playStage(StoryWalk walk, String id, List<String> played)
    {
        walk.passLoading();
        walk.awaitFirstStep(0L);
        if (WholeStoryTest.PARTS.containsKey(id))
        {
            playToBoss(walk, id);
            played.add(id);
        }
        final StagePlay play = walk.getPlay();
        final PlayScene scene = walk.getScene();
        final int loads = scene.getLoads();
        final String route = WholeStoryTest.PARTS.getOrDefault(id, id);
        walk.playRoute(route, StagePlay::isEnded);
        played.add(route);
        if (walk.getActive() == scene && scene.getLoads() == loads)
        {
            walk.awaitNext(() -> assertEquals(0, play.getRestarts(0)));
        }
        assertFalse(play.isGameOver());
        return StoryWalk.getKept(play, scene.getRun());
    }

    /**
     * Test the chain of the routes: each stage of the story ends by its route with no death, the next one starts with the
     * stock it ends with, and the story ends with the extro.
     */
    @Test
    void testRoutes()
    {
        final List<String> played = new ArrayList<>();
        try (StoryWalk walk = new StoryWalk(new MemoryProvider(), NORMAL))
        {
            walk.start();
            StoryWalk.Kept kept = StoryWalk.NEW_GAME;
            for (final String id : WholeStoryTest.ORDER)
            {
                assertEquals(id, walk.getRun().getStage().id());
                if (!played.isEmpty())
                {
                    assertEquals(kept.toProgress(id, Progress.NO_CHECKPOINT), walk.readSave(NORMAL));
                }
                kept = playStage(walk, id, played);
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
     */
    @Test
    void testSecretRoute()
    {
        try (StoryWalk walk = new StoryWalk(new MemoryProvider(), NORMAL))
        {
            walk.resumeAt(WholeStoryTest.CAVE, Progress.NO_CHECKPOINT, StoryWalk.NEW_GAME);
            walk.passLoading();
            walk.passBlack();
            walk.takeExit(WholeStoryTest.SECRET);
            final List<String> played = new ArrayList<>();
            final StoryWalk.Kept kept = playStage(walk, WholeStoryTest.SECRET, played);
            assertEquals(List.of(WholeStoryTest.SECRET), played);
            assertTrue(kept.amulet());
            assertEquals(WholeStoryTest.CAVE, walk.getRun().getStage().id());
            assertFalse(walk.passLoading(), "no loading picture at the return");
            assertTrue(walk.getPlay().getProgress().isAtAmulet());
            assertEquals(kept, walk.getKept(walk.getPlay()));
        }
    }
}
