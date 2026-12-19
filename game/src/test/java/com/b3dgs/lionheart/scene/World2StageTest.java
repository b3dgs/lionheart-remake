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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.climber.ClimberRegistry;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the stages 2_1 and 2_2: they load in their normal and their hard levels, with their climbers written, and the
 * hard level is a level of its own.
 */
final class World2StageTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Steps played. */
    private static final int STEPS = 20;
    /** The stages. */
    private static final String[] STAGES =
    {
        "worlds/world-2/levels/2-1/stage.json", "worlds/world-2/levels/2-2/stage.json"
    };

    /**
     * Play a few steps of a stage.
     * 
     * @param stage The stage.
     * @param levels The levels.
     * @return The kinds of the types 27 and 28 of its set.
     */
    private static List<ActorKind> play(String stage, String levels)
    {
        final List<ActorKind> kinds = new ArrayList<>();
        try (StagePlay play = new StagePlay(RESOURCES,
                                            new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                                            new StageStart(new ResourceKey(stage), levels, 1.0, -1, false),
                                            Actions.createPlayers(1),
                                            PlayTouch.split(SIZE, 1),
                                            Strings.load(RESOURCES, Strings.REFERENCE)))
        {
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            for (int i = 0; i < STEPS; i++)
            {
                play.step(inputs);
            }
            for (final ActorKind kind : play.getActors().getSet().getEnemies().values())
            {
                if (kind.getType() == ClimberRegistry.DROPPING_CLIMBER || kind.getType() == ClimberRegistry.HUNTING_CLIMBER)
                {
                    kinds.add(kind);
                }
            }
        }
        return kinds;
    }

    /**
     * Test that each stage loads in its normal and hard levels with both climbers written.
     */
    @Test
    void testStagesLoad()
    {
        for (final String stage : STAGES)
        {
            for (final String levels : new String[]
            {
                StageStart.NORMAL, "hard"
            })
            {
                final List<ActorKind> kinds = play(stage, levels);
                assertEquals(2, kinds.size(), stage + " " + levels);
                for (final ActorKind kind : kinds)
                {
                    assertNotNull(kind.getFactory());
                    assertTrue(kind.getFactory().isAvailable(), stage + " type " + kind.getType());
                }
            }
        }
    }

    /**
     * Test that the hard level is a file of its own.
     */
    @Test
    void testHardLevelOfItsOwn()
    {
        for (final String stage : STAGES)
        {
            final String folder = stage.substring(0, stage.lastIndexOf('/') + 1);
            assertNotSame(new ResourceKey(folder + "level.json"), new ResourceKey(folder + "hard/level.json"));
            assertTrue(RESOURCES.readBytes(new ResourceKey(folder + "hard/level.json"), 1 << 24).length > 0);
            assertTrue(RESOURCES.readBytes(new ResourceKey(folder + "hard/placement.json"), 1 << 24).length > 0);
        }
    }
}
