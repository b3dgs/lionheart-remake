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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.sound.AudioSetup;

import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.menu.MenuScene;
import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.stage.StoryRun;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ScreenFade;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the game over of a story with the menu: the continue page, its answers and the save (requirement P1, P2).
 */
final class MenuContinueTest
{
    /** Resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Frame size. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Steps to wait at most. */
    private static final int LIMIT = 1500;

    /** Scenes switched to. */
    private final List<Scene> switched = new ArrayList<>();
    /** Times the question was closed over the play. */
    private int popped;
    /** Inputs. */
    private final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
    /** Storage. */
    private final MemoryProvider storage = new MemoryProvider();
    /** The players. */
    private final List<Player> players = Actions.createPlayers(1);
    /** Menu scenes. */
    private MenuScenes menus;
    /** Play scene. */
    private PlayScene scene;

    /**
     * Dispose the scene.
     */
    @AfterEach
    void close()
    {
        if (scene != null)
        {
            scene.exit();
        }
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
     * Create the play scene of the story, resumed from a progress with the continues.
     * 
     * @param continues The continues left.
     */
    private void create(int continues)
    {
        final Saves first = saves();
        first.setProgress("lionheart", "normal", new Progress("1-1", 2, 4, 4, 1, continues, 7, 1, 0L, false));
        first.write();
        final PlayServices base = new PlayServices(RESOURCES,
                                                   new RecordingBackend(),
                                                   Strings.load(RESOURCES, Strings.REFERENCE),
                                                   AudioSetup.createSilent(RESOURCES),
                                                   null,
                                                   null,
                                                   false,
                                                   saves());
        menus = new MenuScenes(base,
                               switched::add,
                               new CommandBuffer(SIZE.width(), SIZE.height(), 1024),
                               SIZE,
                               players,
                               false,
                               filter -> true,
                               60);
        menus.setOverlay(switched::add, () -> popped++);
        scene = (PlayScene) menus.play();
        scene.enter();
        int steps = 0;
        while ((scene.isLoading() || scene.getPlay().isBlack()) && steps < LIMIT)
        {
            step(steps % 2 == 0 ? Actions.ATTACK : null);
            steps++;
        }
        assertFalse(scene.isLoading());
    }

    /**
     * Step the scene.
     * 
     * @param pressed The action pressed, {@code null} for none.
     */
    private void step(Action pressed)
    {
        final ActionFrame input = inputs.get(0);
        input.clear();
        if (pressed != null)
        {
            input.setDigital(pressed, true, true, false);
        }
        scene.step(inputs);
    }

    /**
     * Kill the hero with no try left, then step until the scene switches.
     */
    private void kill()
    {
        final var play = scene.getPlay();
        final Hero hero = play.getHeroes().get(play.getHero(0));
        play.getStock(0).setLives(-1);
        hero.die(play.getPlace(0));
        int steps = 0;
        while (switched.isEmpty() && steps < LIMIT)
        {
            step(null);
            steps++;
        }
        assertFalse(switched.isEmpty());
    }

    /**
     * Run a menu scene until the next scene is switched to, or the play comes back.
     * 
     * @param confirm {@code true} to press the confirmation at the start.
     */
    private void runMenu(boolean confirm)
    {
        final MenuScene menu = (MenuScene) switched.get(0);
        final int count = switched.size() + popped;
        menu.enter();
        for (int i = 0; i < ScreenFade.LEVELS; i++)
        {
            menu.update(Scale.STEP_SECONDS);
        }
        if (confirm)
        {
            players.get(0).getState().press(Key.SPACE);
            menu.update(Scale.STEP_SECONDS);
            players.get(0).getState().release(Key.SPACE);
        }
        int steps = 0;
        while (switched.size() + popped == count && steps < LIMIT)
        {
            menu.update(Scale.STEP_SECONDS);
            steps++;
        }
        assertEquals(count + 1, switched.size() + popped);
    }

    /**
     * Test that the game over asks the continue with the credits left, and a YES spends one and plays on in the same
     * scene and the same stage, without a load (game-loop.md, "Game over and continue": a restart without load; owner
     * 2026-12-20).
     */
    @Test
    void testYes()
    {
        create(2);
        final StoryRun run = scene.getRun();
        final StagePlay play = scene.getPlay();
        kill();
        assertInstanceOf(MenuScene.class, switched.get(0));
        assertEquals(2, run.getContinues(), "asked, not yet spent");
        step(null);
        assertTrue(play.isGameOver(), "stopped during the question");

        runMenu(true);
        assertEquals(1, run.getContinues());
        assertEquals(1, switched.size(), "no other scene");
        assertEquals(1, popped);
        assertEquals(1, saves().loadProgress("lionheart", "normal").orElseThrow().continues());
        assertSame(play, scene.getPlay());
        assertSame(run, scene.getRun());
        assertEquals(1, scene.getLoads());
        assertFalse(scene.isLoading(), "No loading picture after a continue");
        assertFalse(play.isGameOver());
        assertEquals("1-1", run.getStage().id());
    }

    /**
     * Test that the time out of the continue answers NO: the game over, the main menu and a new game saved.
     */
    @Test
    void testTimeOut()
    {
        create(1);
        final StoryRun run = scene.getRun();
        kill();
        runMenu(false);
        assertInstanceOf(MenuScene.class, switched.get(1));
        assertTrue(run.getContinues() > 1, "a new game gives the continues of the difficulty back");
        runMenu(true);
        assertInstanceOf(MenuScene.class, switched.get(2));
    }

    /**
     * Test that no credit left goes to the game over and the main menu without question, with a new game saved.
     */
    @Test
    void testNoCredit()
    {
        create(0);
        final StoryRun run = scene.getRun();
        kill();
        assertInstanceOf(MenuScene.class, switched.get(0));
        assertTrue(run.getContinues() > 0);
        final Progress progress = saves().loadProgress("lionheart", "normal").orElseThrow();
        assertEquals("1-1", progress.stage());
        assertEquals(run.getContinues(), progress.continues());
    }
}
