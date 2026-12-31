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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.ShotField;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.brood.BroodBoss;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryRun;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.Copper;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test of the switch of 1_3 to its boss part 1_e in the same play (docs/reference/specs/bosses.md, "Start of the
 * fight of boss 1", "The hero dies", "Death of boss 1"; docs/game.md, "Display of the boss parts"): the boss part alone
 * starts at the boss point of 1_3, the switch waits for the hero on the ground, loads the set and the music of 1_e,
 * creates the boss at 9276, 1238 and keeps the hero in the cage; its victory protects the hero (P11) and ends the stage
 * after the pose of 200 steps; the story then goes to 3_1.
 */
final class BossSwitchTest
{
    /** The boss part of world 1. */
    static final ResourceKey BOSS_PART = new ResourceKey("worlds/world-1/levels/1-e/stage.json");
    /** The stage of the boss part. */
    static final ResourceKey HOST = new ResourceKey("worlds/world-1/levels/1-3/stage.json");
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** The stage of boss 4, switched in place. */
    private static final ResourceKey IN_PLACE = new ResourceKey("worlds/world-4/levels/4-1/stage.json");
    /** The point 7777 of 1_3, m. */
    private static final double BOSS_POINT_X = 583.5;
    /** Row the ground of this point is searched from. */
    private static final double BOSS_POINT_ROW = 9.0;
    /** A point 5555 of 4_1, m. */
    private static final double IN_PLACE_X = 867.0;
    /** The feet at the point 5555 of 4_1, m. */
    private static final double IN_PLACE_FEET = 19.0;
    /** The secret stage, ended by the amulet. */
    private static final ResourceKey SECRET = new ResourceKey("worlds/world-8/levels/8-1/stage.json");
    /** The x of the amulet of 8_1, m. */
    private static final double AMULET_X = 287.5;
    /** The feet on the amulet of 8_1, m. */
    private static final double AMULET_FEET = 45.0;
    /** A place of 8_1 under the water, which has no bottom there, m. */
    private static final double DEEP_X = 100.5;
    /** Capacity of the commands of a frame. */
    private static final int CAPACITY = 8192;
    /** Most steps before the switch. */
    private static final int SWITCH_STEPS = 200;
    /** Left limit of the camera in the arena of 1_e, pixels. */
    private static final int ARENA_LEFT = 9136;
    /** Steps of the walk to the left of the arena. */
    private static final int WALK_LEFT = 300;

    /**
     * Create the play of a stage alone.
     * 
     * @param stage The stage file.
     * @return The play.
     */
    private static StagePlay play(ResourceKey stage)
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             StageStart.of(stage),
                             Actions.createPlayers(1),
                             PlayTouch.split(new ViewSize(320, 240), 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Run steps without input until the switch.
     * 
     * @param play The play.
     * @return The steps run.
     */
    private static int untilSwitch(StagePlay play)
    {
        final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
        int steps = 0;
        while (!play.getBossSwitch().isSwitched() && steps < SWITCH_STEPS)
        {
            play.step(inputs);
            steps++;
        }
        return steps;
    }

    /**
     * Run steps without input.
     * 
     * @param play The play.
     * @param count The steps.
     */
    private static void step(StagePlay play, int count)
    {
        final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
        for (int i = 0; i < count; i++)
        {
            play.step(inputs);
        }
    }

    /**
     * Get the boss.
     * 
     * @param play The play.
     * @return Its behaviour.
     */
    private static BroodBoss boss(StagePlay play)
    {
        final long id = BossPart.get(play.getActors()).getBoss();
        return (BroodBoss) play.getActors().get(id).getBehaviour();
    }

    /**
     * Test that 1_3 names its boss part and plays its display, and that 1_e alone is played in 1_3 from its boss point.
     */
    @Test
    void testBossPartAlone()
    {
        try (StagePlay play = play(BOSS_PART))
        {
            assertEquals("worlds/world-1/theme/1-3.json", play.getStage().getFile().theme().path(), "the display of 1_3");
            assertEquals(BOSS_PART, play.getBossSwitch().getBossPart());
            assertEquals(15, play.getProgress().getOrder(), "the checkpoint of the boss point 7777, record 248");
            assertTrue(untilSwitch(play) < SWITCH_STEPS);

            final BossPart part = BossPart.get(play.getActors());
            assertTrue(part.isStarted());
            assertTrue(ShotField.get(play.getActors()).isBoss());
            assertEquals(new Track("1-e", 0), play.getBossSwitch().getMusic());
            step(play, 3);
            final Transformable place = play.getActors().getTransformable(part.getBoss());
            assertEquals(9276, Scale.toPixels(place.getX()), 3.0, "created at 9276, 1238, it follows the hero");
            assertEquals(1248 - 1238, Scale.toPixels(place.getY()), 3.0);
            assertEquals(BroodBoss.TRUNK, boss(play).getAttack());
            assertEquals(59, boss(play).getHitPoints());
            final ActorSet set = part.getSet();
            assertSame(set.getRole(ActorSet.EXPLOSION_SMALL),
                       play.getActors().getSet().getRole(ActorSet.EXPLOSION_SMALL),
                       "both explosions become enemy 3 of the set of the boss: drawn in its colours");
            assertSame(set.getRole(ActorSet.EXPLOSION_BIG), play.getActors().getSet().getRole(ActorSet.EXPLOSION_BIG));
            assertTrue(set.getEnemies().containsValue(play.getActors().getSet().getRole(ActorSet.EXPLOSION_SMALL)));
        }
        try (StagePlay play = play(HOST))
        {
            assertEquals(BOSS_PART, play.getBossSwitch().getBossPart());
            assertEquals(-1, play.getProgress().getOrder(), "1_3 from its start");
            assertFalse(play.getBossSwitch().isSwitched());
        }
    }

    /**
     * Test a death between the boss point of 1_3 and the start of the boss, for want of a hero on the ground: the boss
     * part keeps the restart at its point after a continue, since the boss starts there.
     */
    @Test
    void testContinueAtBossPoint()
    {
        try (StagePlay play = play(HOST))
        {
            final double feet = play.getStarts().getStartFeet(BOSS_POINT_X, BOSS_POINT_ROW);
            play.getStock(0).setLives(0);
            play.place(0, BOSS_POINT_X, feet + 1.0);
            int steps = 0;
            while (!play.getBossSwitch().isReached() && steps < SWITCH_STEPS)
            {
                step(play, 1);
                steps++;
            }
            assertTrue(play.getBossSwitch().isReached());
            assertFalse(play.getBossSwitch().isSwitched(), "he falls");
            play.getFights().kill(0);
            step(play, SWITCH_STEPS);
            assertTrue(play.isGameOver());
            play.getStock(0).setLives(2);
            play.continueGame();
            step(play, 1);
            assertEquals(BOSS_POINT_X, play.getPlace(0).getX(), 1.0);
            assertTrue(untilSwitch(play) < SWITCH_STEPS);
            step(play, WALK_LEFT);
            assertFalse(play.getHeroes().get(play.getHero(0)).isDying());
            assertEquals(0, play.getRestarts(0) - 1, "no fall in the hole under the cage");
        }
    }

    /**
     * Test the cage: a hero out of 9152 to 9728 ({@code heroX}) is put on the limit with no speed.
     */
    @Test
    void testCage()
    {
        try (StagePlay play = play(BOSS_PART))
        {
            untilSwitch(play);
            final Transformable place = play.getPlace(0);
            place.setPosition(Scale.toMeters(9000), place.getY());
            step(play, 1);
            assertEquals(9152 + 16, Scale.toPixels(play.getPlace(0).getX()), 1.0);
            place.setPosition(Scale.toMeters(9900), place.getY());
            step(play, 1);
            assertEquals(9728 + 16, Scale.toPixels(play.getPlace(0).getX()), 1.0);
        }
    }

    /**
     * Test the victory: with its hit points at 0 it dies at the end of its ground attack (P12), the objects no longer
     * hurt (P11), the stage ends 200 steps after the hero stands, the hero in his end pose (picture 108), and the story
     * goes on from 1_3 to 3_1 through 1_e.
     */
    @Test
    void testVictory()
    {
        try (StagePlay play = play(BOSS_PART))
        {
            untilSwitch(play);
            BossPart.get(play.getActors()).keep(0);
            final long first = BossPart.get(play.getActors()).getBoss();
            play.getActors().erase(first);
            play.getBossSwitch().restart();
            step(play, 2);
            assertEquals(0, boss(play).getHitPoints(), "the hit points kept, 0 included");
            int steps = 0;
            while (!BossPart.get(play.getActors()).isVictory() && steps < 5000)
            {
                keepHero(play);
                strikeTrunk(play);
                step(play, 1);
                steps++;
            }
            assertTrue(BossPart.get(play.getActors()).isVictory(), "dead at the end of its ground attack");
            step(play, 2);
            final Actors actors = play.getActors();
            for (int i = 0; i < actors.getCount(); i++)
            {
                final long id = actors.getOrdered(i);
                if (actors.exists(id))
                {
                    assertFalse(actors.get(id).has(Actor.DAMAGING), "nothing hurts after the victory");
                }
            }
            final Hero hero = play.getHeroes().get(play.getHero(0));
            int end = 0;
            int pose = 0;
            while (!play.isEnded() && end < 400)
            {
                step(play, 1);
                end++;
                if (pose > 0 || hero.getPicture() == 108)
                {
                    assertEquals(108, hero.getPicture(), "the hero end pose, picture 108");
                    pose++;
                }
            }
            assertTrue(play.getBossSwitch().isEnded());
            assertTrue(end <= 200, () -> "the pose of 200 steps once the hero stands: " + play.isEnded());
            final int poseSteps = pose;
            assertTrue(poseSteps > 0 && poseSteps <= 200, () -> "the picture 108 to the end: " + poseSteps);
            assertFalse(Heroes.isHappy(hero), "the control given back at the end of the pose");
            assertNull(play.getExit());
            assertEquals(0, play.getRestarts(0));
        }

        final StoryFile story = StoryFile.load(RESOURCES, PlaySetup.ORIGINAL_STORY.story());
        final DifficultyFile difficulty = DifficultyFile.load(RESOURCES, PlaySetup.ORIGINAL_STORY.difficulty());
        final StoryRun at13 = StoryRun.resume(story, difficulty, "1-3", 21, new Stock(4, 4, 2, 1), 3, 3, 0L);
        at13.followBossVictory();
        assertEquals("3-1", at13.getStage().id());
    }

    /**
     * Test the protection from the amulet (requirement P11): under the water of 8_1 a hero drowns before it, and loses
     * nothing during 200 steps after it.
     */
    @Test
    void testAmuletProtects()
    {
        try (StagePlay play = play(SECRET))
        {
            final Hero hero = play.getHeroes().get(play.getHero(0));
            final int lives = play.getStock(0).getLives();
            play.place(0, DEEP_X, -2.0);
            step(play, 60);
            assertEquals(1, play.getRestarts(0), "drowned");
            assertEquals(lives - 1, play.getStock(0).getLives());

            play.place(0, AMULET_X, AMULET_FEET);
            for (int steps = 0; steps < 100 && !play.getStock(0).hasAmulet(); steps++)
            {
                keepHero(play);
                step(play, 1);
            }
            assertTrue(play.getStock(0).hasAmulet());
            assertTrue(hero.isProtected());
            play.place(0, DEEP_X, -2.0);
            final int hearts = play.getStock(0).getHitPoints();
            step(play, SWITCH_STEPS);
            assertFalse(hero.isEaten());
            assertFalse(hero.isInAir(), "he stands for the pose");
            assertEquals(hearts, play.getStock(0).getHitPoints());
            assertEquals(lives - 1, play.getStock(0).getLives());
            assertEquals(1, play.getRestarts(0));
        }
    }

    /**
     * Strike the segments of the trunk, as the sword of the hero would, so that the trunk leaves.
     * 
     * @param play The play.
     */
    private static void strikeTrunk(StagePlay play)
    {
        final Actors actors = play.getActors();
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && actors.get(id).getType() == 25 && actors.get(id).has(Actor.HITABLE))
            {
                actors.get(id).strike(10, Actor.RIGHT);
            }
        }
    }

    /**
     * Keep the hero of a play alive: his hit points full.
     * 
     * @param play The play.
     */
    private static void keepHero(StagePlay play)
    {
        play.getStock(0).setHitPoints(play.getStock(0).getHearts());
    }

    /**
     * Test the left limit of the cameras in the arena of 1_e (camera-display.md, "Limits of the camera": 9136, the
     * left of the camera of the placement of 1-e; bosses.md, "Start of the fight of boss 1", 3): none before the
     * switch, then the hero who walks to the left of the cage no longer brings the camera left of it.
     */
    @Test
    void testLeftLimit()
    {
        try (StagePlay play = play(BOSS_PART))
        {
            assertEquals(0, play.getCamera(0).getLeftLimit());
            untilSwitch(play);
            step(play, 1);
            assertEquals(ARENA_LEFT, play.getCamera(0).getLeftLimit());
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            for (int i = 0; i < WALK_LEFT; i++)
            {
                keepHero(play);
                inputs.get(0).clear();
                inputs.get(0).setDigital(Actions.LEFT, true, i == 0, false);
                play.step(inputs);
            }
            assertEquals(ARENA_LEFT, play.getCamera(0).getScreenX());
        }
    }

    /**
     * Test that the picture takes the hero line of the boss part once switched: 51 in 4_1, 17 after its point 5555
     * (copper.md; docs/game.md, "Hero line and camera rules"), moved by at most 6 lines by the requests near it.
     */
    @Test
    void testHeroLineDrawn()
    {
        final RecordingBackend backend = new RecordingBackend();
        final ImageCache cache = new ImageCache(RESOURCES, backend);
        final ViewSize size = new ViewSize(320, 240);
        try (StagePlay play = new StagePlay(RESOURCES,
                                            new SheetGroup(cache),
                                            new StageStart(IN_PLACE, StageStart.NORMAL, 1.0, -1, false),
                                            Actions.createPlayers(1),
                                            PlayTouch.split(size, 1),
                                            Strings.load(RESOURCES, Strings.REFERENCE));
             PlayDrawing drawing = new PlayDrawing(play, RESOURCES, cache, new SheetGroup(cache), backend, size.height()))
        {
            final CommandBuffer commands = new CommandBuffer(size.width(), size.height(), CAPACITY);
            drawing.step();
            drawing.render(commands, 0.0);
            assertTrue(drawing.getPicture(0).getCopper().getHeroLine() >= Copper.HERO_LINE + Copper.HERO_FIRST);
            play.place(0, IN_PLACE_X, IN_PLACE_FEET);
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            int steps = 0;
            while (!play.getBossSwitch().isSwitched() && steps < SWITCH_STEPS)
            {
                play.step(inputs);
                drawing.step();
                steps++;
            }
            assertTrue(play.getBossSwitch().isSwitched());
            commands.clear();
            drawing.render(commands, 0.0);
            final int line = drawing.getPicture(0).getCopper().getHeroLine();
            assertTrue(line >= 17 && line <= 17 + Copper.HERO_LAST + Copper.HERO_MOVE, () -> "line " + line);
        }
    }
}
