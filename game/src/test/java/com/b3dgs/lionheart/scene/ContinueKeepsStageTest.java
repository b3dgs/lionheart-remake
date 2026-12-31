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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionengine.runtime.RenderCallback;
import com.b3dgs.lionengine.runtime.SceneManager;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorSpawn;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.brood.BroodBoss;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.TouchLayout;
import com.b3dgs.lionheart.menu.MenuFade;
import com.b3dgs.lionheart.menu.MenuScene;
import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.stage.StoryRun;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test that a continue answered in the menu keeps the stage (requirement S7; docs/reference/specs/game-loop.md, "Game
 * over and continue"), with the loop, the scenes and the switch of the frame size of a start: the same play goes on
 * after a YES, its enemies, pickups and boss as they were; a NO releases it.
 */
final class ContinueKeepsStageTest
{
    /** Resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Frame of the play. */
    private static final ViewSize PLAY = new ViewSize(320, 240);
    /** Frame of the menu in high resolution. */
    private static final ViewSize MENU = new ViewSize(640, 480);
    /** Nanoseconds in a second. */
    private static final double NANOS = 1.0E9;
    /** Most frames of a wait. */
    private static final int LIMIT = 2000;
    /** Continues left at the start. */
    private static final int CONTINUES = 2;
    /** Record of an enemy of 1-1, a jumper near the start. */
    private static final int ENEMY = 136;
    /** Place of a hero who sees the enemy, m. */
    private static final double ENEMY_X = 28.0;
    /** Record of a crystal of 1-1. */
    private static final int CRYSTAL = 9;
    /** Place of the crystal, m. */
    private static final double CRYSTAL_X = 80.5;
    /** Feet of a hero on the crystal, m. */
    private static final double CRYSTAL_Y = 57.5;
    /** Order of the boss point of 1-3. */
    private static final int BOSS_POINT = 15;

    /** The scenes. */
    private final SceneManager scenes = new SceneManager();
    /** The frame of the scenes. */
    private final CommandBuffer frame = new CommandBuffer(PLAY.width(), PLAY.height(), Game.COMMAND_CAPACITY);
    /** The platform. */
    private final HeadlessPlatform platform = new HeadlessPlatform(PLAY.width(),
                                                                   PLAY.height(),
                                                                   Game.display(),
                                                                   new Log().getSink());
    /** The players. */
    private final List<Player> players = Actions.createPlayers(1);
    /** The storage of the saves. */
    private final MemoryProvider storage = new MemoryProvider();
    /** The scene of the play. */
    private PlayScene scene;
    /** The time of the clock, nanoseconds. */
    private long nanos;

    /**
     * Release the scenes.
     */
    @AfterEach
    void close()
    {
        scenes.clear();
    }

    /**
     * Create the saves of the storage.
     * 
     * @return The saves.
     */
    private Saves saves()
    {
        return new Saves(storage, new Log((level, message, error) ->
        {
            // Silent
        }));
    }

    /**
     * Start the loop on the play of a stage of the story, reached with 7 crystals, until it is drawn.
     * 
     * @param stage The id of the stage.
     * @param checkpoint The order of the farthest checkpoint.
     */
    private void start(String stage, int checkpoint)
    {
        final Saves first = saves();
        first.setProgress("lionheart", "normal", new Progress(stage, checkpoint, 4, 4, 1, CONTINUES, 7, 1, 0L, false));
        first.write();
        final RenderCallback render = (alpha, delta) ->
        {
            frame.clear();
            scenes.render(alpha, delta);
        };
        final GameLoop loop = new GameLoop(Game.loop(Scale.RATE, LoopDriver.UNCAPPED),
                                           () -> nanos,
                                           new Log(),
                                           scenes,
                                           render);
        final PlayServices services = new PlayServices(RESOURCES,
                                                       new RecordingBackend(),
                                                       Strings.load(RESOURCES, Strings.REFERENCE),
                                                       AudioSetup.create(new FakeAudioBackend(loop.getInbox()),
                                                                         RESOURCES,
                                                                         new Log()),
                                                       null,
                                                       TouchLayout.DEFAULT,
                                                       false,
                                                       saves());
        final MenuScenes menus = new MenuScenes(services,
                                                scenes::switchTo,
                                                FrameSwitch.frame(platform, frame, PLAY),
                                                players,
                                                false,
                                                filter -> true,
                                                Scale.RATE);
        menus.setOverlay(scenes::push, scenes::pop);
        platform.start(loop, loop.getInbox());
        platform.resize(1280, 960);
        frame();
        scene = (PlayScene) menus.play();
        scenes.switchTo(scene);
        frame();
        int frames = 0;
        while ((scene.isLoading() || scene.getPlay().isBlack()) && frames < LIMIT)
        {
            tap(frames % 2 == 0);
            frame();
            frames++;
        }
        tap(false);
        assertFalse(scene.isLoading());
        assertEquals(PLAY, logical());
    }

    /**
     * Get the logical frame size of the platform.
     * 
     * @return The size.
     */
    private ViewSize logical()
    {
        return new ViewSize(platform.getLogicalWidth(), platform.getLogicalHeight());
    }

    /**
     * Run a frame: a step then the drawing.
     */
    private void frame()
    {
        nanos += Math.round(Scale.STEP_SECONDS * NANOS);
        platform.iterate();
    }

    /**
     * Run frames until a condition holds.
     * 
     * @param condition The condition.
     */
    private void until(BooleanSupplier condition)
    {
        int frames = 0;
        while (!condition.getAsBoolean() && frames < LIMIT)
        {
            frame();
            frames++;
        }
        assertTrue(condition.getAsBoolean());
    }

    /**
     * Press or release the key that confirms.
     * 
     * @param down {@code true} to press it.
     */
    private void tap(boolean down)
    {
        if (down)
        {
            players.get(0).getState().press(Key.SPACE);
        }
        else
        {
            players.get(0).getState().release(Key.SPACE);
        }
    }

    /**
     * Lose the last life, until the question of the continue is shown over the play.
     */
    private void loseLastLife()
    {
        final StagePlay play = scene.getPlay();
        play.getStock(0).setLives(-1);
        assertTrue(play.getHeroes().get(play.getHero(0)).die(play.getPlace(0)));
        until(() -> scenes.getActive() instanceof MenuScene);
        assertEquals(2, scenes.getSceneCount());
        assertSame(scene, scenes.getScene(0));
        assertSame(play, scene.getPlay());
        assertNull(scene.getSounds().getPlaying(), "the music off during the question");
        assertEquals(MENU, logical());
        frame.clear();
        scene.render(0.0, 0.0);
        assertEquals(0, frame.size(), "the play is not drawn under the question");
    }

    /**
     * Wait for the question, then answer it with the keys: YES is the choice of the cursor at the start.
     * 
     * @param yes {@code true} for YES, {@code false} to move the cursor to NO first.
     */
    private void answer(boolean yes)
    {
        until(() -> ((MenuScene) scenes.getActive()).getPage() != null);
        while (scenes.getActive() instanceof final MenuScene menu
               && menu.getFade().getState() != MenuFade.State.SHOWN)
        {
            frame();
        }
        if (!yes)
        {
            players.get(0).getState().press(Key.RIGHT);
            frame();
            players.get(0).getState().release(Key.RIGHT);
            frame();
        }
        tap(true);
        frame();
        tap(false);
    }

    /**
     * Answer YES and come back to the play.
     */
    private void answerYes()
    {
        answer(true);
        until(() -> scenes.getActive() == scene);
        assertEquals(1, scenes.getSceneCount());
    }

    /**
     * Tell if a record of the placement is used and its object gone: killed or taken.
     * 
     * @param number The number of the record.
     * @return {@code true} if it is gone for good.
     */
    private boolean isGone(int number)
    {
        final StagePlay play = scene.getPlay();
        final ActorSpawn spawn = play.getActors().getSpawn();
        return spawn.isInitialized(number) && !play.getSimulation().getWorld().isAlive(spawn.getObject(number));
    }

    /**
     * Kill the enemy with the stroke of a sword, take the crystal and pass the first checkpoint.
     */
    private void playStage()
    {
        final StagePlay play = scene.getPlay();
        final double feet = play.getProgress().getRestartY();
        play.place(0, ENEMY_X, feet);
        until(() -> play.getActors().exists(play.getActors().getSpawn().getObject(ENEMY)));
        until(() ->
        {
            final long id = play.getActors().getSpawn().getObject(ENEMY);
            if (play.getActors().exists(id))
            {
                play.getActors().get(id).strike(100, Actor.RIGHT);
            }
            return isGone(ENEMY);
        });
        play.place(0, CRYSTAL_X - 24.0, CRYSTAL_Y);
        frame();
        until(() ->
        {
            play.place(0, CRYSTAL_X, CRYSTAL_Y);
            return isGone(CRYSTAL);
        });
        play.place(0, 79.5, 14.0);
        until(() -> play.getProgress().getOrder() == 0);
        until(() -> scene.getRun().getCheckpoint() == 0);
    }

    /**
     * Check what a continue of 1-1 gives: one continue spent and saved, the stock of a restart, the music asked again.
     * 
     * @param hearts The hearts of the game before the game over.
     */
    private void checkContinueSpent(int hearts)
    {
        final StagePlay play = scene.getPlay();
        assertEquals(CONTINUES - 1, scene.getRun().getContinues());
        assertEquals(0, play.getStock(0).getCrystals());
        assertEquals(2, play.getStock(0).getLives());
        assertEquals(hearts, play.getStock(0).getHearts());
        assertEquals(new Track("1-x", 0), scene.getSounds().getPlaying(), "asked again after the stop");
        final Progress saved = saves().loadProgress("lionheart", "normal").orElseThrow();
        assertEquals(CONTINUES - 1, saved.continues());
        assertEquals(Progress.NO_CHECKPOINT, saved.checkpoint());
    }

    /**
     * Test a YES in 1-1: the same play without a load, the enemy dead and the crystal taken, the stock and the restart
     * of a continue at the start of the stage, the music from its start, the frame of the play and the touch controls
     * back, the play going on at once, without the wait of the original; the checkpoint passed before stays used, the
     * next one still works (game-loop.md, "Game over and continue").
     */
    @Test
    void testYesKeepsStage()
    {
        start("1-1", Progress.NO_CHECKPOINT);
        playStage();
        final StagePlay play = scene.getPlay();
        final StoryRun run = scene.getRun();
        final Object touch = scene.getTouch();
        final int pickups = play.getStock(0).getCrystals();
        assertTrue(pickups > 0);
        final int hearts = run.getHearts();

        loseLastLife();
        assertEquals(CONTINUES, run.getContinues(), "asked, not yet spent");
        final long steps = play.getSimulation().getStepCount();
        answerYes();

        assertSame(play, scene.getPlay());
        assertEquals(1, scene.getLoads());
        assertFalse(scene.isLoading());
        assertTrue(play.getSimulation().getStepCount() - steps <= 1, "frozen under the question");
        assertEquals(PLAY, logical());
        assertNotNull(touch);
        assertSame(touch, scene.getTouch());

        checkContinueSpent(hearts);

        assertEquals(1, play.getRestarts(0));
        assertFalse(play.isGameOver());
        assertFalse(play.isBlack(), "no black steps after a continue (owner, 2026-12-24)");
        assertEquals(LevelProgress.NO_ORDER, play.getProgress().getOrder(), "from the start of the stage");
        assertEquals(play.getProgress().getRestartX() + Scale.toMeters(StageLevel.HERO_MIDDLE),
                     play.getPlace(0).getX(),
                     1.0E-9);
        final long before = play.getSimulation().getStepCount();
        frame();
        assertEquals(before + 1, play.getSimulation().getStepCount());

        play.place(0, ENEMY_X, play.getProgress().getRestartY());
        for (int i = 0; i < 10; i++)
        {
            frame();
        }
        assertTrue(isGone(ENEMY), "still dead");
        play.place(0, CRYSTAL_X, CRYSTAL_Y);
        for (int i = 0; i < 10; i++)
        {
            frame();
        }
        assertTrue(isGone(CRYSTAL), "still taken");

        play.place(0, 79.5, 14.0);
        for (int i = 0; i < 10; i++)
        {
            frame();
        }
        assertEquals(LevelProgress.NO_ORDER, play.getProgress().getOrder(), "the passed checkpoint stays used");
        play.place(0, 147.5, 7.0);
        until(() -> play.getProgress().getOrder() == 1);
    }

    /**
     * Test that a YES keeps the most hearts, the sword and the amulet taken since the last checkpoint (game-loop.md,
     * "What is kept"), whose pickups stay taken.
     */
    @Test
    void testYesKeepsStock()
    {
        start("1-1", Progress.NO_CHECKPOINT);
        final Stock stock = scene.getPlay().getStock(0);
        final int hearts = stock.getHearts() + 1;
        stock.setHearts(hearts);
        stock.setSword(2);
        stock.setAmulet(true);
        loseLastLife();
        answerYes();
        assertEquals(hearts, stock.getHearts());
        assertEquals(hearts, stock.getHitPoints());
        assertEquals(2, stock.getSword());
        assertTrue(stock.hasAmulet());
        final Progress saved = saves().loadProgress("lionheart", "normal").orElseThrow();
        assertEquals(hearts, saved.hearts());
        assertEquals(2, saved.sword());
    }

    /**
     * Test a second game over after a YES: the question is asked again, then the last continue spent.
     */
    @Test
    void testYesTwice()
    {
        start("1-1", Progress.NO_CHECKPOINT);
        final StagePlay play = scene.getPlay();
        loseLastLife();
        answerYes();
        until(() -> !play.isBlack());
        loseLastLife();
        answerYes();
        assertSame(play, scene.getPlay());
        assertEquals(0, scene.getRun().getContinues());
        assertEquals(2, play.getRestarts(0));
        assertEquals(1, scene.getLoads());
    }

    /**
     * Test a NO: the play is released, the game over shown and a new game saved from the first stage.
     */
    @Test
    void testNoReleasesPlay()
    {
        start("1-3", 0);
        final StoryRun run = scene.getRun();
        loseLastLife();
        final Object question = scenes.getActive();
        answer(false);
        until(() -> scenes.getActive() != question);

        assertInstanceOf(MenuScene.class, scenes.getActive());
        assertNotSame(question, scenes.getActive());
        assertEquals(1, scenes.getSceneCount());
        assertNull(scene.getPlay(), "released");
        assertNull(scene.getSounds());
        assertNull(scene.getTouch());
        assertEquals(MENU, logical());
        assertEquals("1-1", run.getStage().id());
        final Progress saved = saves().loadProgress("lionheart", "normal").orElseThrow();
        assertEquals("1-1", saved.stage());
        assertEquals(6, saved.continues());
        assertEquals(0, saved.crystals());
    }

    /**
     * Test the game left during the question: the play is released with it.
     */
    @Test
    void testLeftDuringQuestion()
    {
        start("1-1", Progress.NO_CHECKPOINT);
        loseLastLife();
        scenes.clear();
        assertNull(scene.getPlay());
        assertNull(scene.getSounds());
        assertEquals(PLAY, logical());
    }

    /**
     * Test a YES in the boss part of 1-3: the boss keeps its hit points, the hero restarts at the boss point, where the
     * start is not searched again (game-loop.md, "Start position and checkpoints"), the music is the one of the boss.
     */
    @Test
    void testYesKeepsBoss()
    {
        start("1-3", BOSS_POINT);
        final StagePlay play = scene.getPlay();
        until(play.getBossSwitch()::isSwitched);
        final BossPart part = BossPart.get(play.getActors());
        until(() ->
        {
            play.getStock(0).setHitPoints(play.getStock(0).getHearts());
            strikeBoss(play.getActors());
            return play.getActors().exists(part.getBoss()) && getBossHits(play) < BroodBoss.HIT_POINTS;
        });

        loseLastLife();
        final int hits = part.getKept();
        assertTrue(hits > 0 && hits < BroodBoss.HIT_POINTS, () -> "kept " + hits);
        answerYes();
        assertSame(play, scene.getPlay());
        assertEquals(1, scene.getLoads());
        assertTrue(play.getBossSwitch().isSwitched());
        assertEquals(new Track("1-e", 0), scene.getSounds().getPlaying());
        assertEquals(BOSS_POINT, play.getProgress().getOrder());
        until(() -> !play.isBlack());
        assertEquals(hits, getBossHits(play));
        final double x = Scale.toPixels(play.getPlace(0).getX());
        assertTrue(x >= play.getBossSwitch().getCageLeft() && x <= play.getBossSwitch().getCageRight() + 32.0,
                   () -> "in the cage: " + x);
    }

    /**
     * Get the hit points of the boss of world 1.
     * 
     * @param play The play.
     * @return The hit points.
     */
    private static int getBossHits(StagePlay play)
    {
        final long id = BossPart.get(play.getActors()).getBoss();
        return ((BroodBoss) play.getActors().get(id).getBehaviour()).getHitPoints();
    }

    /**
     * Strike the boss when it can be hit, and the segments of its trunk so that it goes on to its other attacks, as the
     * sword of the hero would.
     * 
     * @param actors The actors.
     */
    private static void strikeBoss(Actors actors)
    {
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            final boolean part = id == BossPart.get(actors).getBoss() || actors.exists(id) && actors.get(id).getType() == 25;
            if (part && actors.exists(id) && actors.get(id).has(Actor.HITABLE))
            {
                actors.get(id).strike(10, Actor.RIGHT);
            }
        }
    }
}
