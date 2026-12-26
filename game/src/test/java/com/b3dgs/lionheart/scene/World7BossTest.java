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
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.HeroLook;
import com.b3dgs.lionheart.actor.HeroSight;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.phased.PhasedBoss;
import com.b3dgs.lionheart.actor.boss.phased.PhasedFight;
import com.b3dgs.lionheart.actor.boss.phased.PhasedRegistry;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryRun;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the stage 7-2, the last fight (docs/reference/specs/bosses.md, "Boss 7: before the demon", "The hero dies",
 * "Death of boss 7"; hero.md, "4. Water and lava"; requirement P11): its actors with their type files, the statue in the
 * map and the lava at the bottom of the map at the start, the lava that hurts the hero without drowning him, the whole
 * fight that starts again after a death, and the victory by scripted hits that ends the story after the pose of 400
 * steps, no object hurting from the victory on.
 */
final class World7BossTest
{
    /** The stage file of 7-2. */
    private static final ResourceKey STAGE = new ResourceKey("worlds/world-7/levels/7-2/stage.json");
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Height of the map of 7-2: 33 rows. */
    private static final int MAP_HEIGHT = 528;
    /** Width of the map of 7-2: 27 columns (requirement V2: 432 pixels). */
    private static final int MAP_WIDTH = 432;
    /** Row from the bottom of the top of the statue (row 17 from the top). */
    private static final int STATUE_ROW = 32 - 17;

    /**
     * Create the play of 7-2.
     *
     * @return The play.
     */
    private static StagePlay play()
    {
        return play(StageStart.NORMAL);
    }

    /**
     * Create the play of 7-2 in a version of the levels.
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
     * Find the first object alive of a type.
     *
     * @param actors The actors.
     * @param type The type.
     * @return The object, {@link World#NO_OBJECT} for none.
     */
    private static long find(Actors actors, int type)
    {
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && !actors.get(id).isErased() && actors.get(id).getType() == type)
            {
                return id;
            }
        }
        return World.NO_OBJECT;
    }

    /**
     * Test the stage in both versions of the levels (one version for all, game-loop.md "Boss sets"): every actor of
     * its set has its type file and its behaviour, its boss and its 4 posts, a map of 432 by 528 pixels, the statue
     * written in the map, the lava at the bottom of the map, the fight of its boss from its first step without a cage
     * nor a music of its own; the hero plays 300 steps without ending it, the figure asleep.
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
            assertEquals(Integer.valueOf(4), counts.get(Integer.valueOf(PhasedRegistry.POST)));
            assertEquals(Integer.valueOf(1), counts.get(Integer.valueOf(PhasedRegistry.PHASED_BOSS)));
            assertEquals(MAP_WIDTH, play.getStage().getWidthPixels());
            assertEquals(MAP_HEIGHT, play.getStage().getHeightPixels());
            final Actors actors = play.getActors();
            assertEquals(563, actors.getCells().getTile(12, STATUE_ROW), "the statue in the map");
            final WaterLine lava = WaterLine.get(actors);
            assertTrue(lava.isLava());
            assertEquals(MAP_HEIGHT, lava.getRest());
            assertTrue(play.getBossSwitch().isWholeFight());
            step(play, 1);
            assertTrue(play.getBossSwitch().isSwitched());
            assertNull(play.getBossSwitch().getMusic(), "the music of the stage goes on");
            assertEquals(new Track("7-x", 1), PlaySetup.getMusic(play.getStage().getFile()));
            step(play, 300);
            assertFalse(play.isEnded());
            assertTrue(actors.exists(find(actors, PhasedRegistry.PHASED_BOSS)), "the boss created in the view");
            assertEquals(4, countType(actors, PhasedRegistry.POST));
        }
    }

    /**
     * Count the objects alive of a type.
     *
     * @param actors The actors.
     * @param type The type.
     * @return The count.
     */
    private static int countType(Actors actors, int type)
    {
        int count = 0;
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && !actors.get(id).isErased() && actors.get(id).getType() == type)
            {
                count++;
            }
        }
        return count;
    }

    /**
     * Test the lava on the hero: his feet 20 pixels under its line, he loses a heart and is thrown up, in the air,
     * without drowning; above it nothing.
     */
    @Test
    void testLava()
    {
        try (StagePlay play = play())
        {
            step(play, 100);
            final Hero hero = play.getHeroes().get(play.getHero(0));
            final Transformable feet = new Transformable(play);
            final int hearts = play.getStock(0).getHitPoints();
            final WaterLine lava = WaterLine.get(play.getActors());
            lava.setRest(feet.feetPixels() - 19);
            step(play, 2);
            assertEquals(hearts, play.getStock(0).getHitPoints(), "19 pixels under the line: nothing");
            lava.setRest(feet.feetPixels() - 30);
            step(play, 2);
            assertEquals(hearts - 1, play.getStock(0).getHitPoints(), "a heart less");
            assertTrue(hero.isInAir(), "thrown up");
            assertFalse(hero.isEaten(), "no drowning in the lava");
        }
    }

    /**
     * Test the lava after the victory (requirement P11): the hero 30 pixels under its line, or fallen in the pit beside
     * the ground, loses nothing and the pose ends the stage; a hero dying at the victory restarts without a life lost,
     * the beaten boss does not come back.
     */
    @Test
    void testAfterVictory()
    {
        for (final double x : new double[] {10.5, 21.0})
        {
            try (StagePlay play = play())
            {
                step(play, 100);
                BossPart.get(play.getActors()).win(PhasedBoss.HAPPY_STEPS);
                step(play, 1);
                play.place(0, x, 6.0);
                WaterLine.get(play.getActors()).setRest(MAP_HEIGHT - 6 * Scale.TILE_PIXELS - 30);
                checkVictory(play, 0);
            }
        }
        try (StagePlay play = play())
        {
            step(play, 100);
            play.getFights().kill(0);
            BossPart.get(play.getActors()).win(PhasedBoss.HAPPY_STEPS);
            step(play, 1);
            checkVictory(play, 1);
        }
    }

    /**
     * Run a won stage to its end, the hero without a heart nor a life lost.
     *
     * @param play The play.
     * @param restarts The restarts expected.
     */
    private static void checkVictory(StagePlay play, int restarts)
    {
        final Stock stock = play.getStock(0);
        final int lives = stock.getLives();
        final int hearts = stock.getHitPoints();
        int steps = 0;
        while (!play.isEnded() && steps < 1000)
        {
            step(play, 1);
            steps++;
            assertEquals(hearts, stock.getHitPoints());
            assertEquals(lives, stock.getLives());
        }
        assertTrue(play.getBossSwitch().isEnded(), "the pose taken, the stage ended");
        assertTrue(steps >= PhasedBoss.HAPPY_STEPS - 1);
        assertEquals(restarts, play.getRestarts(0));
        assertEquals(Stock.LIVES_NEW_GAME, stock.getLives());
    }

    /**
     * The feet of the hero of a play.
     *
     * @param play The play.
     */
    private record Transformable(StagePlay play)
    {
        /**
         * Get the feet.
         *
         * @return The feet, pixels from the top of the map.
         */
        int feetPixels()
        {
            final double feet = play.getPlace(0).getY() - play.getPlace(0).getHeight() / 2.0;
            return (int) Math.round(Scale.toPixelsY(feet, MAP_HEIGHT));
        }
    }

    /**
     * Test the restart after a death in the lava: the whole fight starts again, the statue back in the map, the lava at
     * the bottom of the map, every record back, the figure asleep again.
     */
    @Test
    void testWholeFight()
    {
        try (StagePlay play = play())
        {
            final Actors actors = play.getActors();
            step(play, 100);
            actors.getCells().setTile(12, STATUE_ROW, 199, false);
            final WaterLine lava = WaterLine.get(actors);
            int steps = 0;
            while (play.getRestarts(0) == 0 && steps < 3000)
            {
                lava.setRest(0);
                step(play, 1);
                steps++;
            }
            assertEquals(1, play.getRestarts(0));
            assertEquals(563, actors.getCells().getTile(12, STATUE_ROW), "the statue back in the map");
            assertEquals(MAP_HEIGHT, lava.getRest(), "the lava at the bottom of the map");
            step(play, 60);
            assertEquals(PhasedBoss.SLEEP, PhasedFight.get(actors).getState(), "the figure asleep again");
            assertEquals(4, countType(actors, PhasedRegistry.POST), "every record back");
        }
    }

    /**
     * Test the victory by scripted hits: the flyer struck, the statue given its 7 points, the demon struck by downward
     * strokes of 60; at the victory the jingle of world 7, no object hurts any more (requirement P11), the pose of 400
     * steps once the hero stands, then the stage ends and the story with it (the extro).
     */
    @Test
    void testVictory()
    {
        try (StagePlay play = play())
        {
            final Actors actors = play.getActors();
            HeroSight.get(actors).setLook(new Downward());
            final PhasedFight fight = PhasedFight.get(actors);
            final Stock stock = play.getStock(0);
            int steps = 0;
            while (!BossPart.get(actors).isVictory() && steps < 6000)
            {
                stock.setHitPoints(4);
                strike(actors, fight, steps);
                step(play, 1);
                steps++;
            }
            assertTrue(BossPart.get(actors).isVictory(), () -> "state " + fight.getState());
            assertEquals(PhasedBoss.DEAD, fight.getState());
            step(play, 2);
            for (int i = 0; i < actors.getCount(); i++)
            {
                final long id = actors.getOrdered(i);
                assertFalse(actors.exists(id) && actors.get(id).has(Actor.DAMAGING), "P11: nothing hurts");
            }
            int end = 0;
            while (!play.isEnded() && end < 1000)
            {
                step(play, 1);
                end++;
            }
            assertTrue(play.getBossSwitch().isEnded());
            final int pose = end + 2;
            assertTrue(pose >= PhasedBoss.HAPPY_STEPS && pose <= PhasedBoss.HAPPY_STEPS + 50,
                       () -> "the pose of 400 steps once the hero stands: " + pose);
        }
        final StoryFile story = StoryFile.load(RESOURCES, PlaySetup.ORIGINAL_STORY.story());
        final DifficultyFile difficulty = DifficultyFile.load(RESOURCES, PlaySetup.ORIGINAL_STORY.difficulty());
        final StoryRun run = StoryRun.resume(story, difficulty, "7-2", 0, new Stock(4, 4, 2, 4), 3, 3, 0L);
        run.followBossVictory();
        assertTrue(run.isEnded(), "the end of the story");
    }

    /**
     * Strike what the fight needs: the flyer by 200, the statue by a point each 20 steps, the demon by 60.
     *
     * @param actors The actors.
     * @param fight The fight.
     * @param steps The steps run.
     */
    private static void strike(Actors actors, PhasedFight fight, int steps)
    {
        final long flyer = fight.getFlyer();
        if (fight.getState() == PhasedBoss.RISE && actors.exists(flyer))
        {
            actors.get(flyer).strike(200, Actor.RIGHT);
        }
        else if (fight.getState() == PhasedBoss.WAITING && actors.exists(fight.getStatue()) && steps % 20 == 0)
        {
            fight.hitStatue();
        }
        else if (fight.getState() >= PhasedBoss.UP)
        {
            final long boss = BossPart.get(actors).getBoss();
            if (actors.exists(boss))
            {
                actors.get(boss).strike(60, Actor.RIGHT);
            }
        }
    }

    /**
     * A look of the heroes that always gives the downward stroke of a jump.
     */
    private static final class Downward implements HeroLook
    {
        /**
         * Create the look.
         */
        Downward()
        {
            super();
        }

        @Override
        public boolean isFacingRight(long hero)
        {
            return true;
        }

        @Override
        public int getFightType(long hero)
        {
            return PhasedBoss.DOWNWARD;
        }

        @Override
        public boolean isPushed(long hero)
        {
            return false;
        }
    }
}
