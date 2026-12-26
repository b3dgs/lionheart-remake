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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.menu.GameMode;
import com.b3dgs.lionheart.menu.LauncherScene;
import com.b3dgs.lionheart.menu.LauncherValues;
import com.b3dgs.lionheart.save.BestTimes;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the speedrun from the launcher menu ({@link Speedrun}, {@link SpeedrunClock}, docs/remake/speedrun.md): the
 * time of recorded routes, what counts in it, the best time kept and what the end of a run tells.
 */
final class SpeedrunTest
{
    /** The short stage of the story set of the tests. */
    private static final String DUSK = "dusk";
    /** Its story set. */
    private static final String CUSTOM = "custom";
    /** The story of the game. */
    private static final String STORY = "lionheart";
    /** The difficulty. */
    private static final String NORMAL = "normal";

    /** The game. */
    private final SpeedrunWalk walk = new SpeedrunWalk(new ViewSize(320, 240), false);

    /**
     * Get the best time written.
     * 
     * @param story The story set.
     * @param stage The stage.
     * @param difficulty The difficulty.
     * @return The steps, {@link BestTimes#NO_TIME} for none.
     */
    private long getWritten(String story, String stage, String difficulty)
    {
        return walk.createSaves().getBestTimes().get(story, stage, difficulty);
    }

    /**
     * Get what the end of a run tells.
     * 
     * @param saves The saves before the end of the run.
     * @param steps The time.
     * @return The lines.
     */
    private static String tell(Saves saves, long steps)
    {
        final Speedrun run = new Speedrun(saves,
                                          Strings.load(SpeedrunWalk.RESOURCES, Strings.REFERENCE),
                                          CUSTOM,
                                          DUSK,
                                          NORMAL);
        assertFalse(run.isEnded());
        assertNull(run.getText());
        run.end(steps, true);
        assertTrue(run.isEnded());
        return run.getText();
    }

    /**
     * Test the time of the route of the short stage: the number of its steps to the exit, the last one included; the
     * scene waits for a button, not for the one of the exit, then the launcher menu shows the best time.
     */
    @Test
    void testRoute()
    {
        final PlayScene play = walk.start(GameMode.SPEEDRUN, CUSTOM, DUSK, NORMAL);
        assertEquals(0L, play.getResult(), "no step played yet");
        final int steps = walk.replay(DUSK, step -> play.getResult() == step);
        assertTrue(play.getPlay().isEnded(), "the exit, a step counted for each step played");
        assertEquals(steps, play.getResult());
        assertEquals(steps, play.getPlay().getSimulation().getStepCount());
        assertEquals(steps, getWritten(CUSTOM, DUSK, NORMAL), "written before a button is pressed");

        walk.step(Actions.JUMP);
        for (int i = 1; i < Speedrun.DELAY; i++)
        {
            walk.step();
        }
        assertTrue(walk.switched.isEmpty(), "the end of the run is shown");
        walk.step();
        assertTrue(walk.switched.isEmpty(), "until a button");
        walk.step(Actions.BACK);
        walk.step(Actions.BACK);
        assertEquals(1, walk.switched.size(), "left once");
        assertInstanceOf(LauncherScene.class, walk.switched.get(0));
        assertEquals(steps, play.getResult(), "the time stops at the end of the stage");
        walk.close();
        assertEquals("Best time " + LauncherValues.formatTime(steps), walk.getModel().getBestText());
    }

    /**
     * Test the time of the route of a stage of the story, the same at each replay; a time that is not better writes
     * nothing.
     */
    @Test
    void testSameRouteSameTime()
    {
        final PlayScene first = walk.start(GameMode.SPEEDRUN, STORY, "1-1", NORMAL);
        final int steps = walk.replay("1-1", step -> true);
        assertTrue(first.getPlay().isEnded());
        assertEquals(steps, first.getResult());
        walk.leave();
        assertTrue(walk.storage.delete(Saves.TIMES_KEY));

        final PlayScene second = walk.start(GameMode.SPEEDRUN, STORY, "1-1", NORMAL);
        walk.replay("1-1", step -> true);
        assertEquals(steps, second.getResult());
        walk.leave();
        assertFalse(walk.storage.has(Saves.TIMES_KEY), "the same time is no new best");
        assertEquals("Best time " + LauncherValues.formatTime(steps), walk.getModel().getBestText());
    }

    /**
     * Test a pause in the middle of the route: none of its steps counts, the time of the route is the same.
     */
    @Test
    void testPause()
    {
        walk.start(GameMode.SPEEDRUN, CUSTOM, DUSK, NORMAL);
        final int steps = walk.replay(DUSK, step -> true);
        walk.close();

        final PlayScene play = walk.start(GameMode.SPEEDRUN, CUSTOM, DUSK, NORMAL);
        walk.replay(DUSK, step ->
        {
            if (step == 280)
            {
                walk.pause(500);
                assertEquals(280L, play.getResult(), "nothing counts in the pause");
            }
            return true;
        });
        assertTrue(play.getPlay().isEnded());
        assertEquals(steps, play.getResult());
        walk.close();
    }

    /**
     * Test the question of the quit: nothing counts until the player goes back to the play.
     */
    @Test
    void testQuestion()
    {
        final PlayScene play = walk.start(GameMode.SPEEDRUN, CUSTOM, DUSK, NORMAL);
        walk.step();
        walk.step(Actions.BACK);
        for (int i = 0; i < 100; i++)
        {
            walk.step();
        }
        assertEquals(1L, play.getResult());
        walk.step(Actions.JUMP);
        assertEquals(2L, play.getResult(), "the step that ends the question is played");
        assertEquals(2L, play.getPlay().getSimulation().getStepCount(), "a step of the time is one of the play");
        walk.close();
    }

    /**
     * Test a death and a game over: the hero is back at the checkpoint or at the start, and every step counts.
     */
    @Test
    void testDeath()
    {
        final PlayScene play = walk.start(GameMode.SPEEDRUN, STORY, "1-1", NORMAL);
        final int route = walk.replay("1-1", step -> play.getPlay().getProgress().getOrder() < 0);
        final int order = play.getPlay().getProgress().getOrder();
        assertTrue(order >= 0, "a checkpoint is passed");
        int steps = route;
        for (int death = 1; death <= 2; death++)
        {
            play.getPlay().getStock(0).setLives(death == 1 ? 2 : 0);
            play.getPlay().getFights().kill(0);
            while (play.getPlay().getRestarts(0) < death)
            {
                walk.step();
                steps++;
            }
            assertTrue(steps < 5000);
            assertEquals(steps, play.getResult(), "the time goes on");
        }
        assertEquals(Stock.LIVES_NEW_GAME, play.getPlay().getStock(0).getLives(), "the lives of the game over");
        assertTrue(walk.switched.isEmpty());
        walk.close();
    }

    /**
     * Test the last stage of the story, ended by the victory over its boss: its time, then the launcher menu, without
     * the extro.
     */
    @Test
    void testLastStage()
    {
        final PlayScene play = walk.start(GameMode.SPEEDRUN, STORY, "7-2", NORMAL);
        final int steps = walk.replay("7-2", step -> true);
        assertTrue(play.getPlay().getBossSwitch().isEnded());
        assertEquals(steps, play.getResult());
        assertEquals(steps, getWritten(STORY, "7-2", NORMAL));
        walk.leave();
        assertEquals(1, walk.switched.size());
        assertInstanceOf(LauncherScene.class, walk.switched.get(0));
    }

    /**
     * Test the cheat mode, with the debug view: once it was on, for one step here, the run keeps no best time and tells nothing at its end.
     */
    @Test
    void testCheats()
    {
        final PlayScene play = walk.start(GameMode.SPEEDRUN, CUSTOM, DUSK, NORMAL);
        play.getPlay().getCheats().allow(play.getPlay(), true);
        walk.replay(DUSK, step ->
        {
            if (step == 0 || step == 1)
            {
                play.getPlay().getCheats().toggle(play.getPlay());
            }
            return true;
        });
        assertTrue(play.getPlay().isEnded());
        assertEquals(PlayScene.NOT_ENDED, play.getResult());
        assertEquals(1, walk.switched.size(), "the launcher menu at once");
        walk.close();
        assertFalse(walk.storage.has(Saves.TIMES_KEY));
        assertEquals("No best time yet", walk.getModel().getBestText());
    }

    /**
     * Test the quit: no time.
     */
    @Test
    void testQuit()
    {
        final PlayScene play = walk.start(GameMode.SPEEDRUN, CUSTOM, DUSK, NORMAL);
        walk.step();
        walk.step(Actions.BACK);
        walk.step(Actions.ATTACK);
        walk.step();
        assertEquals(1, walk.switched.size());
        assertEquals(PlayScene.NOT_ENDED, play.getResult());
        walk.close();
        assertFalse(walk.storage.has(Saves.TIMES_KEY));
    }

    /**
     * Test what the end of a run tells and keeps: the first time, a worse one, a better one.
     */
    @Test
    void testBest()
    {
        final Saves saves = walk.createSaves();
        assertEquals("Time 0:12.84\nNew best time!\nNo best time before\nPush button", tell(saves, 642L));
        assertEquals(642L, getWritten(CUSTOM, DUSK, NORMAL));

        assertEquals("Time 0:14.00\nBest time 0:12.84\nPush button", tell(saves, 700L));
        assertEquals(642L, getWritten(CUSTOM, DUSK, NORMAL), "a worse time replaces nothing");

        assertEquals("Time 0:12.00\nNew best time!\nBest time before 0:12.84\nPush button", tell(saves, 600L));
        assertEquals(600L, getWritten(CUSTOM, DUSK, NORMAL));
        assertEquals(BestTimes.NO_TIME, getWritten(CUSTOM, DUSK, "hard"));
    }
}
