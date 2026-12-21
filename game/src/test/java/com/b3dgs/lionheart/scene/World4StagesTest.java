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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.composition.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.segmented.SegmentedBoss;
import com.b3dgs.lionheart.actor.boss.segmented.SegmentedRegistry;
import com.b3dgs.lionheart.actor.drifter.DrifterRegistry;
import com.b3dgs.lionheart.actor.eruption.EruptionRegistry;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.sound.Tracks;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.stage.LinkKind;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryRun;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the stage of world 4 (4-1) and its boss part (docs/reference/specs/bosses.md, "Boss 4", "Death of boss 4";
 * game-loop.md, "Order of the stages"; docs/game.md, "Display of the boss parts"): its types with their type files and
 * numbers, the switch in place at a point 5555 or when the boss is created, without a load and without a cage, the
 * music of the boss, the hero line 17, and the victory that leads to 5-1 after the pose of 200 steps.
 */
final class World4StagesTest
{
    /** The stage file of 4-1. */
    static final ResourceKey STAGE = new ResourceKey("worlds/world-4/levels/4-1/stage.json");
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Most steps of a wait. */
    private static final int WAIT = 200;
    /** The x of the first point 5555, meters (record 100, 13856 pixels). */
    private static final double VOLCANO_X = 867.0;
    /** The feet on the points 5555, meters. */
    private static final double VOLCANO_FEET = 19.0;
    /** The x of the hero left of the boss, meters (the boss record at 860, 13760 pixels). */
    private static final double BOSS_X = 850.0;
    /** The feet of the hero left of the boss, meters. */
    private static final double BOSS_FEET = 7.0;

    /**
     * Create the play of 4-1.
     *
     * @param levels The version of the levels.
     * @return The play.
     */
    static StagePlay play(String levels)
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             new StageStart(STAGE, levels, 1.0, LevelProgress.NO_ORDER, false),
                             Actions.createPlayers(1),
                             PlayTouch.split(SIZE, 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Run steps without input, the hero kept alive.
     *
     * @param play The play.
     * @param count The steps.
     */
    static void step(StagePlay play, int count)
    {
        final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
        for (int i = 0; i < count; i++)
        {
            play.getStock(0).setHitPoints(play.getStock(0).getHearts());
            play.step(inputs);
        }
    }

    /**
     * Run steps until the switch.
     *
     * @param play The play.
     * @return The steps run.
     */
    private static int untilSwitch(StagePlay play)
    {
        int steps = 0;
        while (!play.getBossSwitch().isSwitched() && steps < WAIT)
        {
            step(play, 1);
            steps++;
        }
        return steps;
    }

    /**
     * Test the place of 4-1 in the story: after 3-3; its secret link to 8-1, which comes back to it; its boss victory
     * to 5-1.
     */
    @Test
    void testStory()
    {
        final StoryFile story = StoryFile.load(RESOURCES, PlaySetup.ORIGINAL_STORY.story());
        assertEquals("4-1", story.getStage("3-3").links().get(0).to());
        assertEquals(STAGE, story.getStage("4-1").stage());
        final Map<LinkKind, String> links = new EnumMap<>(LinkKind.class);
        story.getStage("4-1").links().forEach(link -> links.put(link.kind(), link.to()));
        assertEquals(Map.of(LinkKind.SECRET, "8-1", LinkKind.BOSS_VICTORY, "5-1"), links);
        assertEquals(LinkKind.RETURN, story.getStage("8-1").links().get(0).kind());
        assertEquals("4-1", story.getStage("8-1").links().get(0).to());
    }

    /**
     * Test a difficulty of 4-1: every actor of its set has its type file and its behaviour, the numbers of each type
     * of world 4 placed, the lava line 46, and the hero plays without ending it.
     *
     * @param levels The version of the levels.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "normal", "hard"
    })
    void testStage(String levels)
    {
        try (StagePlay play = play(levels))
        {
            assertEquals(46, play.getStage().getFile().rules().water());
            assertEquals(play.getStage().getFile().actors().size(), play.getActors().getSet().getEnemies().size());
            for (final ActorKind kind : play.getActors().getSet().getEnemies().values())
            {
                assertTrue(kind.getFactory().isAvailable(), kind::toString);
            }
            final Map<Integer, Integer> counts = new HashMap<>();
            for (final Placed placed : PlacementFile.load(RESOURCES, play.getStage().getPlacement()).records())
            {
                counts.merge(Integer.valueOf(placed.getType()), Integer.valueOf(1), Integer::sum);
            }
            assertEquals(Integer.valueOf(11), counts.get(Integer.valueOf(EruptionRegistry.FOUNTAIN)));
            assertEquals(Integer.valueOf(70), counts.get(Integer.valueOf(DrifterRegistry.BURNING_PLATFORM)));
            // 26 in the original, less the fire arc of the storage records (convert.level.StorageRecords)
            assertEquals(Integer.valueOf(25), counts.get(Integer.valueOf(EruptionRegistry.FIRE_ARC)));
            assertEquals(Integer.valueOf(6), counts.get(Integer.valueOf(DrifterRegistry.FLOATING_STONE)));
            assertEquals(Integer.valueOf(1), counts.get(Integer.valueOf(SegmentedRegistry.SEGMENTED_BOSS)));
            assertTrue(play.getBossSwitch().isVolcano());
            step(play, WAIT);
            assertFalse(play.isEnded());
            assertFalse(play.getBossSwitch().isSwitched(), "far from the boss");
            assertEquals(51, play.getBossSwitch().getHeroLine(51));
        }
    }

    /**
     * Test the switch at the first point 5555 touched: no load, the music of boss 4, the hero line 17, the burning
     * stones silent; no cage.
     */
    @Test
    void testVolcanoPoint()
    {
        try (StagePlay play = play(StageStart.NORMAL))
        {
            play.place(0, VOLCANO_X, VOLCANO_FEET);
            assertTrue(untilSwitch(play) < WAIT);
            assertEquals(Tracks.boss4(), play.getBossSwitch().getMusic());
            assertEquals(17, play.getBossSwitch().getHeroLine(51));
            assertTrue(BossPart.get(play.getActors()).isStarted(), "the burning stones go silent");
            assertEquals("worlds/world-4/theme/4-1.json", play.getStage().getFile().theme().path(), "no load");
            play.place(0, 700.0, 8.0);
            step(play, 1);
            assertEquals(700.0, play.getPlace(0).getX(), 1.0, "no cage");
        }
    }

    /**
     * Test the switch when the boss is created, and the victory: with few hit points kept, one hit kills it, its death
     * lasts 300 steps, the pose 200 once the hero stands, then the story goes to 5-1.
     */
    @Test
    void testBossVictory()
    {
        try (StagePlay play = play(StageStart.NORMAL))
        {
            BossPart.get(play.getActors()).keep(10);
            play.place(0, BOSS_X, BOSS_FEET);
            assertTrue(untilSwitch(play) < WAIT, "the boss created");
            final Actors actors = play.getActors();
            final long boss = BossPart.get(actors).getBoss();
            assertTrue(actors.exists(boss));
            assertEquals(10, ((SegmentedBoss) actors.get(boss).getBehaviour()).getHitPoints());
            int steps = 0;
            while (!BossPart.get(actors).isVictory() && steps < 1000)
            {
                if (actors.exists(boss))
                {
                    actors.get(boss).strike(20, Actor.RIGHT);
                }
                play.place(0, BOSS_X, BOSS_FEET);
                step(play, 1);
                steps++;
            }
            assertTrue(BossPart.get(actors).isVictory());
            assertTrue(steps >= 300, "the death lasts 300 steps");
            int end = 0;
            while (!play.isEnded() && end < 600)
            {
                step(play, 1);
                end++;
            }
            assertTrue(play.isBossVictory());
            assertTrue(end >= 200 - 1 && end <= 400, () -> "the pose of 200 steps once the hero stands");
            assertTrue(Scale.toPixels(play.getPlace(0).getX()) > 0.0);
        }
        final StoryFile story = StoryFile.load(RESOURCES, PlaySetup.ORIGINAL_STORY.story());
        final DifficultyFile difficulty = DifficultyFile.load(RESOURCES, PlaySetup.ORIGINAL_STORY.difficulty());
        final StoryRun run = StoryRun.resume(story, difficulty, "4-1", 22, new Stock(4, 4, 2, 1), 3, 3, 0L);
        run.followBossVictory();
        assertEquals("5-1", run.getStage().id());
    }
}
