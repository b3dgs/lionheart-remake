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

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.input.ActionFrame;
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
 * Test the battle (docs/remake/battle.md): from the launcher menu to its victory by the recorded playtest and to its
 * defeat, with the time held, the pause, the quit and the cheat mode.
 */
final class BattleTest
{
    /** Name of the mode, its story and its stage. */
    private static final String BATTLE = "battle";
    /** The difficulty. */
    private static final String NORMAL = "normal";
    /** Hearts of the hero. */
    private static final int HEARTS = 8;
    /** Steps of the waves. */
    private static final int END = 8835;
    /** Height of the flat ground, m. */
    private static final double FLAT = 5.0;
    /** Steps under a slope, less than the time of the first enemies to come. */
    private static final int UNDER = 200;
    /** Most steps of a hero who does nothing. */
    private static final int IDLE = 4000;

    /** The game at the launcher menu. */
    private final SpeedrunWalk walk = new SpeedrunWalk(new ViewSize(320, 240), false);

    /**
     * Start the battle.
     * 
     * @return The play.
     */
    private PlayScene start()
    {
        return walk.start(GameMode.BATTLE, "lionheart", "1-1", NORMAL);
    }

    /**
     * Get the best time written.
     * 
     * @return The time, {@link BestTimes#NO_TIME} for none.
     */
    private long getWritten()
    {
        return walk.createSaves().getBestTimes().get(BATTLE, BATTLE, NORMAL);
    }

    /**
     * Play without a key until the end of the run.
     * 
     * @param play The play.
     * @return The steps played.
     */
    private int stand(PlayScene play)
    {
        int steps = 0;
        while (!play.getPlay().isGameOver() && steps < IDLE)
        {
            walk.step();
            steps++;
        }
        return steps;
    }

    /**
     * Test the start: 8 full hearts, no life, no face in the panel, the hero on the flat ground, no enemy.
     */
    @Test
    void testStart()
    {
        final StagePlay play = start().getPlay();
        final Stock stock = play.getStock(0);
        assertEquals(HEARTS, stock.getHearts());
        assertEquals(HEARTS, stock.getHitPoints());
        assertEquals(0, stock.getLives());
        assertEquals(1, stock.getSword());
        walk.step();
        assertEquals(5.0, play.getPlace(0).getY() - play.getPlace(0).getHeight() / 2.0, 1.0E-6);
        assertFalse(play.isEnded());
        assertFalse(play.getArena().isDecided());
        walk.close();
    }

    /**
     * Test the victory: the recorded playtest holds until the last wave without the cheat mode nor a death, the clock
     * stops at the end of the waves, then the hero poses and the time held is kept; a button leads to the launcher menu,
     * which shows it.
     */
    @Test
    void testVictory()
    {
        walk.setExactJump();
        final PlayScene play = start();
        final int[] waiting = new int[1];
        walk.replay(BATTLE, step ->
        {
            waiting[0] = play.getPlay().getArena().getWaves().getWaiting();
            return true;
        });
        assertTrue(play.getPlay().isEnded());
        assertTrue(play.getPlay().getBossSwitch().isEnded());
        assertEquals(0, play.getPlay().getRestarts(0));
        assertEquals(0, waiting[0], "nothing comes any more");
        assertEquals(END, play.getPlay().getArena().getWaves().getSteps());
        assertEquals(END, getWritten());
        assertEquals(END, play.getResult());

        walk.leave();
        assertEquals(1, walk.switched.size());
        assertInstanceOf(LauncherScene.class, walk.switched.get(0));
        assertEquals("Best time 2:56.70", walk.getModel().getBestText());
    }

    /**
     * Test the defeat of a hero who does nothing: he loses his 8 hearts, no life is given back, the clock stops at his
     * death; the time held is kept, a shorter one after it is not.
     */
    @Test
    void testDefeat()
    {
        final PlayScene play = start();
        final int steps = stand(play);
        assertTrue(steps < IDLE);
        assertFalse(play.getPlay().isEnded());
        assertEquals(0, play.getPlay().getRestarts(0));
        final long held = play.getResult();
        assertTrue(held > 0 && held < steps, "held " + held + " of " + steps + ", less the steps of the death");
        assertEquals(held, getWritten());
        assertTrue(walk.switched.isEmpty(), "the end of the run is shown");
        walk.leave();
        assertInstanceOf(LauncherScene.class, walk.switched.get(0));
        assertEquals("Best time " + LauncherValues.formatTime(held), walk.getModel().getBestText());

        final PlayScene second = start();
        walk.step();
        second.getPlay().getFights().kill(0);
        stand(second);
        assertEquals(2L, second.getResult());
        assertEquals(held, getWritten());
        walk.close();
    }

    /**
     * Test a hero under the slope of a trunk: he neither falls in the water nor stays stuck.
     */
    @Test
    void testUnderSlopes()
    {
        for (final boolean right : new boolean[]
        {
            false, true
        })
        {
            final StagePlay play = start().getPlay();
            final ActionFrame input = new ActionFrame(Actions.LIST);
            final List<ActionFrame> inputs = List.of(input);
            play.place(0, right ? 48.5 : 12.5, FLAT);
            for (int i = 0; i < UNDER; i++)
            {
                input.clear();
                input.setDigital(right ? Actions.RIGHT : Actions.LEFT, true, i == 0, false);
                input.setDigital(Actions.JUMP, i % 50 < 10, i % 50 == 0, i % 50 == 10);
                play.step(inputs);
                assertTrue(getFeet(play) >= FLAT - 0.1, () -> "he falls: " + getFeet(play));
            }
            for (int i = 0; i < UNDER; i++)
            {
                input.clear();
                input.setDigital(right ? Actions.LEFT : Actions.RIGHT, true, i == 0, false);
                play.step(inputs);
            }
            final double x = play.getPlace(0).getX();
            assertTrue(right ? x < 47.0 : x > 14.0, () -> "stuck at " + x);
            walk.close();
        }
    }

    /**
     * Get the feet of the hero.
     * 
     * @param play The play.
     * @return The feet, m.
     */
    private static double getFeet(StagePlay play)
    {
        return play.getPlace(0).getY() - play.getPlace(0).getHeight() / 2.0;
    }

    /**
     * Test the pause: neither the clock nor the waves count, the battle goes on after it.
     */
    @Test
    void testPause()
    {
        final PlayScene play = start();
        for (int i = 0; i < 100; i++)
        {
            walk.step();
        }
        walk.step(Actions.PAUSE);
        for (int i = 0; i < 200; i++)
        {
            walk.step();
        }
        assertEquals(100L, play.getResult());
        assertEquals(100, play.getPlay().getArena().getWaves().getSteps());
        walk.step(Actions.PAUSE);
        walk.step();
        assertTrue(play.getResult() > 100L);
        assertEquals(play.getResult(), play.getPlay().getArena().getWaves().getSteps());
        walk.close();
    }

    /**
     * Test the quit: the question, then the launcher menu, no time kept.
     */
    @Test
    void testQuit()
    {
        final PlayScene play = start();
        walk.step();
        walk.step(Actions.BACK);
        walk.step(Actions.ATTACK);
        walk.step();
        assertEquals(1, walk.switched.size());
        assertInstanceOf(LauncherScene.class, walk.switched.get(0));
        assertEquals(PlayScene.NOT_ENDED, play.getResult());
        walk.close();
        assertEquals(BestTimes.NO_TIME, getWritten());
        assertEquals("Stay alive until the last wave", walk.getModel().getBestText());
    }

    /**
     * Test the cheat mode, with the debug view: once it was on, a defeat keeps no time and leads to the launcher menu at once.
     */
    @Test
    void testCheats()
    {
        final PlayScene play = start();
        play.getPlay().getCheats().allow(play.getPlay(), true);
        play.getPlay().getCheats().toggle(play.getPlay());
        walk.step();
        play.getPlay().getCheats().toggle(play.getPlay());
        play.getPlay().getFights().kill(0);
        stand(play);
        assertEquals(1, walk.switched.size());
        assertInstanceOf(LauncherScene.class, walk.switched.get(0));
        assertEquals(PlayScene.NOT_ENDED, play.getResult());
        walk.close();
        assertEquals(BestTimes.NO_TIME, getWritten());
    }

    /**
     * Test what the end of a run tells: won or lost, the time held, a new best or the best time.
     */
    @Test
    void testText()
    {
        final Saves saves = walk.createSaves();
        assertEquals("You lost\nTime 0:38.00\nNew best time!\nPush button", tell(saves, 1900L, false));
        assertEquals("You lost\nTime 0:20.00\nBest time 0:38.00\nPush button", tell(saves, 1000L, false));
        assertEquals("You won!\nTime 2:56.70\nNew best time!\nPush button", tell(saves, END, true));
        assertEquals("You won!\nTime 2:56.70\nBest time 2:56.70\nPush button", tell(saves, END, true));
        assertEquals(END, getWritten());
    }

    /**
     * End a run and get what its end tells.
     * 
     * @param saves The saves before the end of the run.
     * @param steps The time held.
     * @param won {@code true} for a victory.
     * @return The lines.
     */
    private static String tell(Saves saves, long steps, boolean won)
    {
        final Battle run = new Battle(saves,
                                      Strings.load(SpeedrunWalk.RESOURCES, Strings.REFERENCE),
                                      BATTLE,
                                      BATTLE,
                                      NORMAL);
        assertNull(run.getText());
        run.end(steps, won);
        assertTrue(run.isEnded());
        return run.getText();
    }
}
