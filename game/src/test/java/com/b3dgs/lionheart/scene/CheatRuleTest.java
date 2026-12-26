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

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.PlayerBindings;
import com.b3dgs.lionheart.menu.GameMode;
import com.b3dgs.lionheart.panel.Prompt;
import com.b3dgs.lionheart.save.BestTimes;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Tests where the cheat mode can be used (requirement P13): each mode started as from the launcher menu, with and
 * without the debug view, and the real keys. The network is in {@link NetworkGameTest#testCheats}.
 */
final class CheatRuleTest
{
    /** The view. */
    private static final ViewSize SIZE = new ViewSize(426, 240);
    /** The steps to land and to kneel. */
    private static final int KNEEL = 60;
    /** The most steps played. */
    private static final int MOST = 4000;

    /** The game. */
    private SpeedrunWalk walk;

    /**
     * Create the test.
     */
    CheatRuleTest()
    {
        super();
    }

    /**
     * Close the game.
     */
    @AfterEach
    void close()
    {
        if (walk != null)
        {
            walk.close();
        }
    }

    /**
     * Start a mode in the first stage it plays.
     * 
     * @param mode The mode.
     * @param developer What is added for a developer.
     * @param split {@code true} for a view for each player of the co-op.
     * @return The play.
     */
    private PlayScene start(GameMode mode, DeveloperMode developer, boolean split)
    {
        final int players = mode.getPlayers();
        walk = new SpeedrunWalk(SIZE, false, players, developer);
        final PlayScene play;
        if (mode == GameMode.COOP)
        {
            walk.setSplitScreen(split);
            play = walk.startCoop("lionheart", "normal", true);
        }
        else if (mode == GameMode.STORY)
        {
            play = walk.startStory();
        }
        else
        {
            play = walk.start(mode, "lionheart", "1-1", "normal");
        }
        hold(KNEEL, List.of());
        return play;
    }

    /**
     * Run steps where the first player holds actions and the others none.
     * 
     * @param steps The steps.
     * @param first The actions of the first player.
     */
    private void hold(int steps, List<Action> first)
    {
        final int players = walk.getPlay().getPlay().getPlayerCount();
        for (int step = 0; step < steps; step++)
        {
            walk.hold(players == 1 ? List.of(first) : List.of(first, List.of()));
        }
    }

    /**
     * Press the keys of the switch: a pause while the hero kneels, then CTRL held and HELP.
     */
    private void press()
    {
        hold(KNEEL, List.of(Actions.DOWN));
        final StagePlay play = walk.getPlay().getPlay();
        assertTrue(play.getHeroes().get(play.getHero(0)).isKneeling());
        hold(1, List.of(Actions.DOWN, Actions.PAUSE));
        assertEquals(Prompt.PAUSE, play.getPrompt());
        hold(1, List.of(Actions.CONTROL));
        hold(1, List.of(Actions.CONTROL, Actions.HELP));
        hold(1, List.of());
    }

    /**
     * Test the modes that a single player plays for himself: they have the mode, with and without the debug view.
     * 
     * @param mode The mode.
     */
    @ParameterizedTest
    @EnumSource(value = GameMode.class, names =
    {
        "STORY", "TRAINING", "RANDOM"
    })
    void testAllowed(GameMode mode)
    {
        for (final DeveloperMode developer : List.of(DeveloperMode.OFF, DeveloperMode.DEBUG))
        {
            final PlayScene play = start(mode, developer, false);
            press();
            assertTrue(play.getPlay().getCheats().isOn(), developer.name());
            walk.close();
        }
        walk = null;
    }

    /**
     * Test the other modes without the debug view: the keys of the switch leave the pause as it is, and none of the
     * keys of the mode does anything, even when a cheat mode was on.
     * 
     * @param mode The mode.
     * @param split {@code true} for a view for each player.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "SPEEDRUN, false", "BATTLE, false", "VERSUS, false", "COOP, false", "COOP, true"
    })
    void testRefused(GameMode mode, boolean split)
    {
        final PlayScene scene = start(mode, DeveloperMode.OFF, split);
        final StagePlay play = scene.getPlay();
        press();
        assertEquals(Prompt.PAUSE, play.getPrompt());
        assertFalse(play.getCheats().isOn());
        hold(1, List.of(Actions.PAUSE));
        play.getCheats().toggle(play);
        assertFalse(play.getCheats().isOn());

        hold(KNEEL, List.of());
        final Hero hero = play.getHeroes().get(play.getHero(0));
        final boolean withUp = hero.getStick().isJumpWithUp();
        final double x = play.getPlace(0).getX();
        final int lives = play.getStock(0).getLives();
        final Object song = play.getMusic().getPlayed();
        for (final Action action : Actions.LIST)
        {
            if (!PlayerBindings.PLAYED.contains(action) && !List.of(Actions.PAUSE, Actions.BACK).contains(action))
            {
                final long steps = play.getSteps();
                hold(1, List.of(action));
                hold(1, List.of());
                assertEquals(steps + 2, play.getSteps(), action.name());
                assertEquals(1, scene.getLoads(), action.name());
                assertFalse(play.getCheats().getFlight().isFlying(0), action.name());
            }
        }
        assertEquals(withUp, hero.getStick().isJumpWithUp());
        assertEquals(x, play.getPlace(0).getX());
        assertEquals(lives, play.getStock(0).getLives());
        assertEquals(song, play.getMusic().getPlayed());
        assertTrue(play.isIn(0));
        assertFalse(play.getCheats().isStepping() || play.getCheats().isMusicOff() || play.getCheats().isExtro());
    }

    /**
     * Test the other modes with the debug view: they have the mode, for the first player.
     * 
     * @param mode The mode.
     * @param split {@code true} for a view for each player.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "SPEEDRUN, false", "BATTLE, false", "VERSUS, false", "COOP, false", "COOP, true"
    })
    void testDebug(GameMode mode, boolean split)
    {
        final StagePlay play = start(mode, DeveloperMode.DEBUG, split).getPlay();
        press();
        assertTrue(play.getCheats().isOn());
        hold(1, List.of(Actions.CONTROL));
        assertTrue(play.getCheats().getFlight().isFlying(0));
    }

    /**
     * Test the time of a speedrun: the keys of the mode pressed without the debug view leave it, and the best one is
     * kept.
     */
    @Test
    void testTimeKept()
    {
        walk = new SpeedrunWalk(SIZE, false);
        final PlayScene play = walk.start(GameMode.SPEEDRUN, "custom", "dusk", "normal");
        press();
        hold(1, List.of(Actions.PAUSE));
        walk.close();
        walk = new SpeedrunWalk(SIZE, false);
        final PlayScene run = walk.start(GameMode.SPEEDRUN, "custom", "dusk", "normal");
        walk.replay("dusk", step ->
        {
            if (step < 2)
            {
                run.getPlay().getCheats().toggle(run.getPlay());
            }
            return true;
        });
        assertTrue(play.getResult() > 0L);
        assertTrue(run.getPlay().isEnded());
        assertTrue(run.getResult() > 0L && run.getResult() < MOST);
        assertEquals(run.getResult(), walk.createSaves().getBestTimes().get("custom", "dusk", "normal"));
        assertNotEquals(BestTimes.NO_TIME, run.getResult());
    }

    /**
     * Test a cheat mode that was on when the play cannot have it any more: it goes off.
     */
    @Test
    void testTurnedOff()
    {
        final StagePlay play = start(GameMode.STORY, DeveloperMode.OFF, false).getPlay();
        play.getCheats().toggle(play);
        hold(1, List.of(Actions.CONTROL));
        assertTrue(play.getCheats().isOn() && play.getCheats().getFlight().isFlying(0));
        play.getCheats().allow(play, false);
        assertFalse(play.getCheats().isOn() || play.getCheats().getFlight().isFlying(0));
        assertFalse(play.getCheats().isAllowed());
    }
}
