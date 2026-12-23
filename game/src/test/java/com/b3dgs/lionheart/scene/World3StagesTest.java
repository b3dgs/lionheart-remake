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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.chain.ChainRegistry;
import com.b3dgs.lionheart.actor.chain.SwingingPlatform;
import com.b3dgs.lionheart.actor.duel.DuelRegistry;
import com.b3dgs.lionheart.actor.launcher.LauncherRegistry;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.stage.LinkKind;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryStage;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the stages of world 3 (3-1, 3-2, 3-3): in the story after the boss of world 1 and before 4-1, deep water at
 * the line 128, each type of the world written with its type file, and the normal and hard levels playing.
 */
final class World3StagesTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Steps played in each difficulty. */
    private static final int STEPS = 200;
    /** Line of the water of world 3, pixels above the bottom of the map. */
    private static final int WATER = 128;
    /** A column of 3-1 without ground down to the bottom of the map, meters. */
    private static final double DROWN_X = 5.5;
    /** A height under the water of 3-1, meters. */
    private static final double DROWN_Y = 3.0;

    /**
     * Get the key of a stage of world 3.
     *
     * @param stage The stage.
     * @return The key of its stage file.
     */
    private static ResourceKey key(String stage)
    {
        return new ResourceKey("worlds/world-3/levels/" + stage + "/stage.json");
    }

    /**
     * Test the place of world 3 in the story: after the boss of world 1, 3-1 to 3-3 in turn, then 4-1.
     */
    @Test
    void testStory()
    {
        final StoryFile story = StoryFile.load(RESOURCES, new ResourceKey("stories/lionheart/story.json"));
        final StoryStage boss = story.getStage("1-e");
        assertEquals(LinkKind.BOSS_VICTORY, boss.links().get(0).kind());
        assertEquals("3-1", boss.links().get(0).to());
        assertEquals("3-2", story.getStage("3-1").links().get(0).to());
        assertEquals("3-3", story.getStage("3-2").links().get(0).to());
        assertEquals("4-1", story.getStage("3-3").links().get(0).to());
        for (final String stage : List.of("3-1", "3-2", "3-3"))
        {
            assertEquals(key(stage), story.getStage(stage).stage());
        }
    }

    /**
     * Test a difficulty of a stage: it loads, its actors are those of the world with their type files, the deep water
     * is at the line 128, and the hero plays without ending it or losing.
     *
     * @param stage The stage.
     * @param levels The version of its levels.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "3-1, normal", "3-1, hard", "3-2, normal", "3-2, hard", "3-3, normal", "3-3, hard"
    })
    void testStage(String stage, String levels)
    {
        try (StagePlay play = new StagePlay(RESOURCES,
                                            new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                                            new StageStart(key(stage), levels, 1.0, LevelProgress.NO_ORDER, false),
                                            Actions.createPlayers(1),
                                            PlayTouch.split(SIZE, 1),
                                            Strings.load(RESOURCES, Strings.REFERENCE)))
        {
            assertEquals(levels, play.getStage().getDifficulty().levels());
            assertEquals(WATER, play.getStage().getFile().rules().water());
            final List<Integer> types = new ArrayList<>();
            for (final ActorKind kind : play.getActors().getSet().getEnemies().values())
            {
                types.add(Integer.valueOf(kind.getType()));
                assertNotNull(kind.getFactory().create(), kind::toString);
            }
            for (final int type : new int[]
            {
                LauncherRegistry.BALL_LAUNCHER, LauncherRegistry.BOUNCING_BALL, LauncherRegistry.LID_SHOOTER,
                LauncherRegistry.ARC_SHOT, LauncherRegistry.WALL_CANNON, LauncherRegistry.HIDING_THROWER,
                LauncherRegistry.THROWN_STONE, ChainRegistry.ROTATING_CHAIN, ChainRegistry.CHAIN_BALL,
                ChainRegistry.SWINGING_PLATFORM, ChainRegistry.CHAIN_END, DuelRegistry.DUELIST, DuelRegistry.BARRIER
            })
            {
                assertTrue(types.contains(Integer.valueOf(type)), () -> "type " + type);
            }
            for (final String role : new String[]
            {
                SwingingPlatform.ROLE_CHAIN, SwingingPlatform.ROLE_BALL, SwingingPlatform.ROLE_END,
                SwingingPlatform.ROLE_PLATFORM
            })
            {
                assertEquals(ChainRegistry.CHAIN_END, play.getActors().getSet().getRole(role).getType(), role);
            }
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            for (int i = 0; i < STEPS; i++)
            {
                play.step(inputs);
            }
            assertFalse(play.isEnded());
            assertFalse(play.isGameOver());
            assertEquals(0, play.getRestarts(0));
        }
    }

    /**
     * Test the deep water of world 3 across the hero and the actors: the actors float on the line 128, and a hero
     * under it drowns and the stage starts again.
     */
    @Test
    void testDeepWater()
    {
        try (StagePlay play = new StagePlay(RESOURCES,
                                            new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                                            StageStart.of(key("3-1")),
                                            Actions.createPlayers(1),
                                            PlayTouch.split(SIZE, 1),
                                            Strings.load(RESOURCES, Strings.REFERENCE)))
        {
            assertEquals(Scale.toMeters(WATER), WaterLine.get(play.getActors()).getLine(), 1.0E-9);
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            play.step(inputs);
            play.getPlace(0).setPosition(DROWN_X, DROWN_Y);
            play.getPlace(0).setPreviousPosition(DROWN_X, DROWN_Y);
            for (int i = 0; i < STEPS * 2 && play.getRestarts(0) == 0; i++)
            {
                play.step(inputs);
            }
            assertEquals(1, play.getRestarts(0), "drowned under the line 128");
        }
    }
}
