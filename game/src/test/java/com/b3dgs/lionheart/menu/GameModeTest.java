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
package com.b3dgs.lionheart.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.strings.Strings;

/**
 * Test {@link GameMode}.
 */
final class GameModeTest
{
    /**
     * Test the ids of the options: each mode is found by its id, an unknown id is the story, the mode of a first start
     * is the story.
     */
    @Test
    void testIds()
    {
        for (final GameMode mode : GameMode.values())
        {
            assertEquals(mode, GameMode.of(mode.getId()));
        }
        assertEquals("speedrun", GameMode.SPEEDRUN.getId());
        assertEquals(GameMode.STORY, GameMode.of("unknown"));
        assertEquals(GameMode.STORY, GameMode.of(null));
        assertEquals(GameMode.STORY, GameMode.of(Options.DEFAULT_MODE));
    }

    /**
     * Test the stage modes, and those with a stage of their own: the training, the random mode and the arenas.
     */
    @Test
    void testStages()
    {
        assertFalse(GameMode.STORY.isStage());
        assertTrue(GameMode.SPEEDRUN.isStage());
        assertFalse(GameMode.SPEEDRUN.hasOwnStage());
        assertTrue(GameMode.TRAINING.isStage());
        assertTrue(GameMode.TRAINING.hasOwnStage());
        assertTrue(GameMode.RANDOM.isStage());
        assertTrue(GameMode.RANDOM.hasOwnStage());
        assertFalse(GameMode.STORY.hasOwnStage());
        assertTrue(GameMode.BATTLE.isStage());
        assertTrue(GameMode.BATTLE.hasOwnStage());
        assertTrue(GameMode.VERSUS.isStage());
        assertTrue(GameMode.VERSUS.hasOwnStage());
        assertFalse(GameMode.COOP.isStage());
        assertFalse(GameMode.NETWORK.isStage());
    }

    /**
     * Test what is asked before the start and what is measured: the time of a run, the time held, the seed, the
     * difficulty.
     */
    @Test
    void testRules()
    {
        assertTrue(GameMode.SPEEDRUN.isTimed());
        assertFalse(GameMode.TRAINING.isTimed());
        assertFalse(GameMode.RANDOM.isTimed());
        assertFalse(GameMode.STORY.isTimed());
        assertFalse(GameMode.TRAINING.hasSeed());
        assertTrue(GameMode.RANDOM.hasSeed());
        assertTrue(GameMode.BATTLE.isHeld());
        assertFalse(GameMode.BATTLE.isTimed());
        assertFalse(GameMode.BATTLE.hasSeed());
        assertFalse(GameMode.SPEEDRUN.isHeld());
        assertFalse(GameMode.TRAINING.isHeld());
        assertFalse(GameMode.VERSUS.isHeld());
        assertFalse(GameMode.VERSUS.isTimed());
        assertFalse(GameMode.VERSUS.hasDifficulty());
        assertTrue(GameMode.BATTLE.hasDifficulty());
        assertTrue(GameMode.COOP.hasDifficulty());
    }

    /**
     * Test the players: the co-op, the duel and the network are for two.
     */
    @Test
    void testPlayers()
    {
        assertTrue(GameMode.VERSUS.isDuel());
        assertEquals(2, GameMode.VERSUS.getPlayers());
        assertFalse(GameMode.BATTLE.isDuel());
        assertEquals(1, GameMode.BATTLE.getPlayers());
        assertTrue(GameMode.COOP.isCoop());
        assertFalse(GameMode.COOP.isDuel());
        assertEquals(2, GameMode.COOP.getPlayers());
        assertFalse(GameMode.STORY.isCoop());
        assertEquals(1, GameMode.STORY.getPlayers());
        assertTrue(GameMode.NETWORK.isNetwork());
        assertFalse(GameMode.STORY.isNetwork());
        assertFalse(GameMode.COOP.isNetwork());
    }

    /**
     * Test that each mode has its name in the strings.
     */
    @Test
    void testNames()
    {
        final StringTable strings = Strings.load(LauncherFixture.RESOURCES, Strings.REFERENCE);
        for (final GameMode mode : GameMode.values())
        {
            assertTrue(strings.has(mode.getKey()), mode.getKey());
        }
        assertEquals("launcher.mode.coop", GameMode.COOP.getKey());
    }
}
