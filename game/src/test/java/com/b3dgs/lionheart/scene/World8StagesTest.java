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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.drifter.DrifterRegistry;
import com.b3dgs.lionheart.actor.pickup.PickupRegistry;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.stage.LinkKind;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryLink;
import com.b3dgs.lionheart.stage.StoryRun;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the secret stage 8-1 and the secret way 4-1, 8-1, 4-1 (game-loop.md, "Order of the stages"; objects-common.md,
 * "Type 60: amulet"): its types with their type files, the secret exit of 4-1 that leads to it, the amulet that ends
 * it after the pose of 350 steps, nothing hurting the hero meanwhile, and the way back to 4-1.
 */
final class World8StagesTest
{
    /** The stage file of 8-1. */
    private static final ResourceKey STAGE = new ResourceKey("worlds/world-8/levels/8-1/stage.json");
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** The x of the amulet, meters (4592 pixels). */
    private static final double AMULET_X = 287.5;
    /** The feet on the amulet, meters (864 pixels from the top of a map of 100 rows). */
    private static final double AMULET_FEET = 45.0;
    /** Picture of the pose of the victory (hero.md, "20. End"). */
    private static final int HAPPY = 108;
    /** Steps of the pose at the amulet (objects-common.md, "Type 60: amulet": {@code happyRequest} 350). */
    private static final int AMULET_POSE = 350;
    /** Tolerance. */
    private static final double EXACT = 1e-9;

    /**
     * Create the play of 8-1.
     *
     * @param levels The version of the levels.
     * @return The play.
     */
    private static StagePlay play(String levels)
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             new StageStart(STAGE, levels, 1.0, LevelProgress.NO_ORDER, false),
                             Actions.createPlayers(1),
                             PlayTouch.split(SIZE, 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Load the story of the original in its normal difficulty at a stage.
     *
     * @param stage The id of the stage.
     * @return The run.
     */
    private static StoryRun run(String stage)
    {
        final StoryFile story = StoryFile.load(RESOURCES, PlaySetup.ORIGINAL_STORY.story());
        final DifficultyFile difficulty = DifficultyFile.load(RESOURCES, PlaySetup.ORIGINAL_STORY.difficulty());
        return StoryRun.resume(story, difficulty, stage, LevelProgress.NO_ORDER, new Stock(4, 4, 2, 1), 3, 3, 0L);
    }

    /**
     * Test a difficulty of 8-1: every actor of its set has its type file and its behaviour, its seven ghosts and its
     * amulet, and the hero plays without ending it.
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
            assertEquals(play.getStage().getFile().actors().size(), play.getActors().getSet().getEnemies().size());
            for (final ActorKind kind : play.getActors().getSet().getEnemies().values())
            {
                assertNotNull(kind.getFactory().create(), kind::toString);
            }
            final Map<Integer, Integer> counts = new HashMap<>();
            for (final Placed placed : PlacementFile.load(RESOURCES, play.getStage().getPlacement()).records())
            {
                counts.merge(Integer.valueOf(placed.getType()), Integer.valueOf(1), Integer::sum);
            }
            assertTrue(counts.get(Integer.valueOf(DrifterRegistry.CHARGER)).intValue() >= 7, "7, hard 8");
            assertEquals(Integer.valueOf(1), counts.get(Integer.valueOf(PickupRegistry.AMULET)));
            World4StagesTest.step(play, 200);
            assertFalse(play.isEnded());
        }
    }

    /**
     * Test the secret way: the exit of 4-1 to 8-1 takes the secret link; the amulet taken in 8-1 ends it after the
     * pose of 350 steps, nothing hurting meanwhile; then the story goes back to 4-1.
     */
    @Test
    void testSecretWay()
    {
        final StoryRun run = run("4-1");
        try (StagePlay host = World4StagesTest.play(StageStart.NORMAL))
        {
            LevelExit secret = null;
            for (final LevelLayer layer : host.getStage().getLevel().layers())
            {
                if (layer instanceof final ObjectLayer objects)
                {
                    for (final LevelExit exit : objects.exits())
                    {
                        secret = exit;
                    }
                }
            }
            assertEquals(StageFile.load(RESOURCES, STAGE).level(), secret.level());
            final StoryLink link = run.chooseLink(secret.level(),
                                                  id -> StageFile.load(RESOURCES, run.getStory().getStage(id).stage())
                                                                 .level());
            assertEquals(LinkKind.SECRET, link.kind());
            run.follow(link);
            assertEquals("8-1", run.getStage().id());
        }
        try (StagePlay play = play(StageStart.NORMAL))
        {
            play.place(0, AMULET_X, AMULET_FEET);
            int steps = 0;
            while (!play.getStock(0).hasAmulet() && steps < 100)
            {
                World4StagesTest.step(play, 1);
                steps++;
            }
            assertTrue(play.getStock(0).hasAmulet(), "the amulet taken");
            int pose = 0;
            final int hitPoints = play.getStock(0).getHitPoints();
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            boolean hurting = false;
            while (!play.isEnded() && pose < 600)
            {
                play.step(inputs);
                pose++;
                hurting |= play.getStock(0).getHitPoints() < hitPoints;
            }
            assertTrue(play.getBossSwitch().isEnded(), "ended by the amulet");
            assertNull(play.getExit());
            assertTrue(pose >= 350, () -> "the pose of 350 steps once the hero stands");
            assertFalse(hurting, "nothing hurts the hero after the amulet");
        }
        run.take(new Stock(4, 4, 2, 1));
        run.followBossVictory();
        assertEquals("4-1", run.getStage().id(), "back to 4-1");
    }

    /**
     * Test the pose at the amulet (hero.md, "6. Victory" and "20. End"; objects-common.md, "Type 60: amulet"): once
     * the hero stands, he shows the picture 108 to the right for 350 steps and does not move with the stick held to the
     * right, up and fire; then the story loads 4-1 again at its entry {@code amulet}.
     */
    @Test
    void testAmuletPose()
    {
        final StoryRun run = run("8-1");
        try (StagePlay play = play(StageStart.NORMAL))
        {
            play.place(0, AMULET_X, AMULET_FEET);
            final Hero hero = play.getHeroes().get(play.getHero(0));
            int steps = 0;
            while (!Heroes.isHappy(hero) && steps < 300)
            {
                World4StagesTest.step(play, 1);
                steps++;
            }
            assertTrue(play.getStock(0).hasAmulet(), "the amulet taken");
            assertTrue(Heroes.isHappy(hero), "the pose once he stands");
            final Transformable place = play.getPlace(0);
            final double x = place.getX();
            final double y = place.getY();
            final ActionFrame held = new ActionFrame(Actions.LIST);
            held.setDigital(Actions.RIGHT, true, true, false);
            held.setDigital(Actions.JUMP, true, true, false);
            held.setDigital(Actions.ATTACK, true, true, false);
            final List<ActionFrame> inputs = new ArrayList<>(List.of(held));
            int pose = 0;
            while (!play.isEnded() && pose < 2 * AMULET_POSE)
            {
                play.step(inputs);
                held.setDigital(Actions.RIGHT, true, false, false);
                held.setDigital(Actions.JUMP, true, false, false);
                held.setDigital(Actions.ATTACK, true, false, false);
                pose++;
                final int step = pose;
                assertEquals(HAPPY, hero.getPicture(), () -> "the picture of the pose at step " + step);
                assertTrue(hero.isFacingRight(), () -> "to the right at step " + step);
                assertEquals("happy", play.getHeroes().getPose(hero));
                assertEquals(x, place.getX(), EXACT, () -> "no move at step " + step);
                assertEquals(y, place.getY(), EXACT, () -> "no jump at step " + step);
            }
            assertTrue(play.getBossSwitch().isEnded(), "ended by the amulet");
            assertEquals(AMULET_POSE, pose, "the steps of the pose");
            assertFalse(Heroes.isHappy(hero), "the control given back at the end of the pose");
            run.take(play.getStock(0));
        }
        run.followBossVictory();
        assertEquals("4-1", run.getStage().id(), "back to 4-1");
        assertTrue(run.hasAmulet());
        try (StagePlay back = new StagePlay(RESOURCES,
                                            new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                                            new StageStart(run.getStage().stage(),
                                                           StageStart.NORMAL,
                                                           1.0,
                                                           run.getCheckpoint(),
                                                           false,
                                                           null,
                                                           run.hasAmulet()),
                                            Actions.createPlayers(1),
                                            PlayTouch.split(SIZE, 1),
                                            Strings.load(RESOURCES, Strings.REFERENCE)))
        {
            assertTrue(back.getProgress().isAtAmulet(), "4-1 at its entry amulet");
            assertEquals(578.625, back.getProgress().getRestartX(), EXACT);
            assertEquals(578.625, back.getPlace(0).getX(), 1.0, "the hero at the entry amulet");
        }
    }
}
