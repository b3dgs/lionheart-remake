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
     * Test what the game can play: the story, the speedrun as a stage mode, the training as a stage mode with a stage
     * of its own, the random mode with a stage of its own made from a seed, the battle with an arena of its own; the
     * other modes are listed and cannot be started.
     */
    @Test
    void testFlows()
    {
        assertTrue(GameMode.STORY.isAvailable());
        assertFalse(GameMode.STORY.isStage());
        assertTrue(GameMode.SPEEDRUN.isAvailable());
        assertTrue(GameMode.SPEEDRUN.isStage());
        assertFalse(GameMode.SPEEDRUN.hasOwnStage());
        assertTrue(GameMode.SPEEDRUN.isTimed());
        assertFalse(GameMode.TRAINING.isTimed());
        assertFalse(GameMode.RANDOM.isTimed());
        assertFalse(GameMode.STORY.isTimed());
        assertTrue(GameMode.TRAINING.isAvailable());
        assertTrue(GameMode.TRAINING.isStage());
        assertTrue(GameMode.TRAINING.hasOwnStage());
        assertFalse(GameMode.TRAINING.hasSeed());
        assertTrue(GameMode.RANDOM.isAvailable());
        assertTrue(GameMode.RANDOM.isStage());
        assertTrue(GameMode.RANDOM.hasOwnStage());
        assertTrue(GameMode.RANDOM.hasSeed());
        assertFalse(GameMode.STORY.hasOwnStage());
        assertTrue(GameMode.BATTLE.isAvailable());
        assertTrue(GameMode.BATTLE.isStage());
        assertTrue(GameMode.BATTLE.hasOwnStage());
        assertTrue(GameMode.BATTLE.isHeld());
        assertFalse(GameMode.BATTLE.isTimed());
        assertFalse(GameMode.BATTLE.hasSeed());
        assertFalse(GameMode.SPEEDRUN.isHeld());
        assertFalse(GameMode.TRAINING.isHeld());
        assertTrue(GameMode.VERSUS.isAvailable());
        assertTrue(GameMode.VERSUS.isStage());
        assertTrue(GameMode.VERSUS.hasOwnStage());
        assertTrue(GameMode.VERSUS.isDuel());
        assertFalse(GameMode.VERSUS.isHeld());
        assertFalse(GameMode.VERSUS.isTimed());
        assertFalse(GameMode.VERSUS.hasDifficulty());
        assertEquals(2, GameMode.VERSUS.getPlayers());
        assertFalse(GameMode.BATTLE.isDuel());
        assertTrue(GameMode.BATTLE.hasDifficulty());
        assertEquals(1, GameMode.BATTLE.getPlayers());
        assertTrue(GameMode.COOP.isAvailable());
        assertTrue(GameMode.COOP.isCoop());
        assertFalse(GameMode.COOP.isStage());
        assertFalse(GameMode.COOP.isDuel());
        assertTrue(GameMode.COOP.hasDifficulty());
        assertEquals(2, GameMode.COOP.getPlayers());
        assertFalse(GameMode.STORY.isCoop());
        assertEquals(1, GameMode.STORY.getPlayers());
        assertFalse(GameMode.NETWORK.isAvailable());
        assertFalse(GameMode.NETWORK.isStage());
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
