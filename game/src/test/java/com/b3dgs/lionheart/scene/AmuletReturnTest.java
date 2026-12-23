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

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Slots;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.stage.StageProgress;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the start of 4-1 with the amulet (game-loop.md, "Order of the stages": 8-1, amulet taken, then 4-1 loaded
 * again): the start at the entry {@code amulet}, its secret exit as a plain checkpoint, no loading picture.
 */
final class AmuletReturnTest
{
    /** The stage file of 4-1. */
    private static final ResourceKey STAGE = new ResourceKey("worlds/world-4/levels/4-1/stage.json");
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Tolerance. */
    private static final double EXACT = 1e-9;

    /**
     * Create the play of 4-1.
     *
     * @return The play.
     */
    private static StagePlay play()
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             new StageStart(STAGE, StageStart.NORMAL, 1.0, LevelProgress.NO_ORDER, false),
                             Actions.createPlayers(1),
                             PlayTouch.split(SIZE, 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Test that the amulet owned starts 4-1 at its entry amulet and that without it the start is the entry start.
     */
    @Test
    void testEntry()
    {
        try (StagePlay play = play())
        {
            final StageProgress start = new StageProgress(play.getSimulation(),
                                                           play.getHeroes(),
                                                           play.getFights().getHeroBody(),
                                                           play.getStage().getLevel());
            assertFalse(start.isAtAmulet());
            assertEquals(9.625, start.getRestartX(), EXACT);
            assertEquals(6.875, start.getRestartY(), EXACT);

            final StageProgress amulet = new StageProgress(play.getSimulation(),
                                                           play.getHeroes(),
                                                           play.getFights().getHeroBody(),
                                                           play.getStage().getLevel(),
                                                           true);
            assertTrue(amulet.isAtAmulet());
            assertEquals(578.625, amulet.getRestartX(), EXACT);
            assertEquals(6.875, amulet.getRestartY(), EXACT);
        }
    }

    /**
     * Test that the secret exit ends 4-1 without the amulet and ends nothing with it.
     */
    @Test
    void testSecretExitIsCheckpoint()
    {
        for (final boolean amulet : new boolean[]
        {
            false, true
        })
        {
            try (StagePlay play = play())
            {
                final StageProgress progress = new StageProgress(play.getSimulation(),
                                                                 play.getHeroes(),
                                                                 play.getFights().getHeroBody(),
                                                                 play.getStage().getLevel(),
                                                                 amulet);
                play.getSimulation().getWorld().addSystem(progress, Slots.STAGE);
                play.getPlace(0).setPosition(580.0, 6.0);
                World4StagesTest.step(play, 5);
                if (amulet)
                {
                    assertNull(progress.getExit());
                    assertEquals(578.625, progress.getRestartX(), EXACT);
                }
                else
                {
                    assertNotNull(progress.getExit());
                }
            }
        }
    }
}
