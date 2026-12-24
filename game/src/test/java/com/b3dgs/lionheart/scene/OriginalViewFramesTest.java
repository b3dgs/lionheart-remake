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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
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
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.TouchLayout;
import com.b3dgs.lionheart.menu.MenuScene;
import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.OriginalScreen;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the frames of the view of the original (owner 2026-12-24, docs/remake/views.md, "Decisions"), with the loop, the
 * scenes and the switch of the frame size of a start: the play has its 280 x 208, every other scene the 320 x 240 of
 * the original display: the menus (doubled, 640 x 480), the intro and the extro, the loading picture, the continue
 * shown over the play, which gets its frame back after a YES, and the game over after a NO. The original mode keeps
 * every wait of the original: the black steps of the intro, the button of the loading picture.
 */
final class OriginalViewFramesTest
{
    /** Resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Frame of the play, the view of the original. */
    private static final ViewSize PLAY = ViewMode.ORIGINAL.size(1280, 960);
    /** Frame of the other scenes. */
    private static final ViewSize SCENES = OriginalScreen.FRAME;
    /** Frame of the menu in high resolution. */
    private static final ViewSize MENU = new ViewSize(640, 480);
    /** Nanoseconds in a second. */
    private static final double NANOS = 1.0E9;
    /** Most frames of a wait. */
    private static final int LIMIT = 2000;
    /** Frames given to the fade up of a page of the menu, more than it lasts. */
    private static final int FADE_FRAMES = 100;

    /** The scenes. */
    private final SceneManager scenes = new SceneManager();
    /** The frame of the scenes. */
    private final CommandBuffer frame = new CommandBuffer(PLAY.width(), PLAY.height(), Game.COMMAND_CAPACITY);
    /** The platform, created for the frame of the play as the launchers do. */
    private final HeadlessPlatform platform = new HeadlessPlatform(PLAY.width(),
                                                                   PLAY.height(),
                                                                   Game.display(),
                                                                   new Log().getSink());
    /** The players. */
    private final Player player = Actions.createPlayers(1).get(0);
    /** The storage of the saves. */
    private final MemoryProvider storage = new MemoryProvider();
    /** The scenes of the menu. */
    private MenuScenes menus;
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
     * Start the loop and the scenes of the menu in the frame of the play of the view of the original, on a large
     * screen, with the intro and the extro created for the frame of the scenes as the launchers wire them.
     */
    private void start()
    {
        start(1280, 960);
    }

    /**
     * Start the loop and the scenes of the menu in the frame of the play of the view of the original, with the intro
     * and the extro created for the frame of the scenes as the launchers wire them.
     * 
     * @param width The width of the screen, device pixels.
     * @param height The height of the screen, device pixels.
     */
    private void start(int width, int height)
    {
        final Saves first = saves();
        first.setProgress("lionheart", "normal", new Progress("1-1", 0, 4, 4, 1, 1, 0, 1, 0L, false));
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
        menus = new MenuScenes(services,
                               scenes::switchTo,
                               FrameSwitch.frame(platform, frame, PLAY),
                               List.of(player),
                               false,
                               filter -> true,
                               Scale.RATE);
        menus.setOverlay(scenes::push, scenes::pop);
        final ViewSize size = menus.getSceneSize();
        menus.setIntro(CinematicScene.intro(menus::getServices, frame, size, player.getState(), scenes::switchTo));
        menus.setExtro(CinematicScene.extro(menus, frame, size, player.getState(), scenes::switchTo));
        platform.start(loop, loop.getInbox());
        platform.resize(width, height);
        frame();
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
            player.getState().press(Key.SPACE);
        }
        else
        {
            player.getState().release(Key.SPACE);
        }
    }

    /**
     * Start the story on its loading picture, then play once the picture is left.
     * 
     * @return The play.
     */
    private PlayScene play()
    {
        final PlayScene scene = (PlayScene) menus.play();
        scenes.switchTo(scene);
        frame();
        assertTrue(scene.isLoading(), "the loading picture of 1-1");
        assertEquals(SCENES, logical(), "the loading picture in 320 x 240");
        assertEquals(SCENES.width(), frame.getLogicalWidth());
        int frames = 0;
        while ((scene.isLoading() || scene.getPlay().isBlack()) && frames < LIMIT)
        {
            tap(frames % 2 == 0);
            frame();
            frames++;
        }
        tap(false);
        assertFalse(scene.isLoading());
        assertEquals(PLAY, logical(), "the play in 280 x 208");
        assertEquals(PLAY.height(), frame.getLogicalHeight());
        return scene;
    }

    /**
     * Wait for the question of the continue and the end of its fade up, then answer it with the keys: YES is the
     * choice of the cursor at the start.
     * 
     * @param yes {@code true} for YES, {@code false} to move the cursor to NO first.
     */
    private void answer(boolean yes)
    {
        until(() -> scenes.getActive() instanceof final MenuScene menu && menu.getPage() != null);
        for (int i = 0; i < FADE_FRAMES; i++)
        {
            frame();
        }
        if (!yes)
        {
            player.getState().press(Key.RIGHT);
            frame();
            player.getState().release(Key.RIGHT);
            frame();
        }
        tap(true);
        frame();
        tap(false);
    }

    /**
     * Lose the last life, until the question of the continue is shown over the play, in the doubled frame of the
     * scenes.
     * 
     * @param scene The play.
     */
    private void loseLastLife(PlayScene scene)
    {
        final StagePlay play = scene.getPlay();
        play.getStock(0).setLives(-1);
        assertTrue(play.getHeroes().get(play.getHero(0)).die(play.getPlace(0)));
        until(() -> scenes.getActive() instanceof MenuScene);
        assertEquals(2, scenes.getSceneCount(), "the continue over the play");
        assertEquals(MENU, logical(), "the continue in 640 x 480");
    }

    /**
     * Test the frame of each scene: the scene size of each view, the intro, the main menu and the game over.
     */
    @Test
    void testScenes()
    {
        assertEquals(SCENES, MenuScenes.getSceneSize(new ViewSize(280, 208)), "the view of the original");
        assertEquals(SCENES, MenuScenes.getSceneSize(SCENES), "the base view");
        assertEquals(new ViewSize(426, 240), MenuScenes.getSceneSize(new ViewSize(426, 240)), "a wide view");
        start();
        assertEquals(PLAY, logical(), "the frame of the creation");
        scenes.switchTo(menus.story());
        frame();
        final CinematicScene intro = assertInstanceOf(CinematicScene.class, scenes.getActive());
        assertEquals(SCENES, logical(), "the intro in 320 x 240");
        assertTrue(menus.isOriginalMode());
        assertEquals(0, intro.getPlayer().getStep(), "the original mode keeps the black steps before the music");
        scenes.switchTo(menus.title());
        frame();
        assertEquals(MENU, logical(), "the main menu in 640 x 480");
        menus.gameOver();
        frame();
        assertEquals(MENU, logical(), "the game over in 640 x 480");
    }

    /**
     * Test the loading picture then the play, the continue over the play and the play given back its frame after a
     * YES; then the extro from the play.
     */
    @Test
    void testContinueYes()
    {
        start();
        final PlayScene scene = play();
        loseLastLife(scene);
        answer(true);
        until(() -> scenes.getActive() == scene);
        frame();
        assertEquals(1, scenes.getSceneCount());
        assertEquals(PLAY, logical(), "the play gets its 280 x 208 back");
        scenes.switchTo(menus.ending());
        frame();
        assertInstanceOf(CinematicScene.class, scenes.getActive());
        assertEquals(SCENES, logical(), "the extro in 320 x 240");
    }

    /**
     * Test a NO to the continue: the game over in the doubled frame of the scenes.
     */
    @Test
    void testContinueNo()
    {
        start();
        final PlayScene scene = play();
        loseLastLife(scene);
        answer(false);
        until(() -> scenes.getSceneCount() == 1 && scenes.getActive() instanceof MenuScene);
        assertEquals(MENU, logical(), "the game over in 640 x 480");
    }

    /**
     * Test a screen smaller than the doubled frame of the scenes: the menu is refused its 640 x 480 and takes the 320 x
     * 240 of the scenes, not the 280 x 208 the play left.
     */
    @Test
    void testSmallScreen()
    {
        start(600, 400);
        scenes.switchTo(menus.title());
        frame();
        assertInstanceOf(MenuScene.class, scenes.getActive());
        assertEquals(SCENES, logical(), "the main menu in 320 x 240");
    }
}
