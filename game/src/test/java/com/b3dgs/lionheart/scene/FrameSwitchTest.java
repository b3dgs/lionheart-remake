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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.memory.MemoryProvider;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionengine.runtime.SceneManager;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.menu.MenuScene;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link FrameSwitch} over the headless platform of the engine, through {@link MenuScenes} and the scene manager:
 * the menu asks for a logical frame twice the frame of the play and gets it on a screen large enough, the scene that
 * follows gets the frame of the play back before its first frame, and the menu stays at the frame of the play on a
 * screen smaller than the doubled frame (docs/game.md, "Menu in high resolution").
 */
final class FrameSwitchTest
{
    /** Resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Frame of the play, base view. */
    private static final ViewSize PLAY = new ViewSize(320, 240);
    /** Frame of the menu in high resolution. */
    private static final ViewSize MENU = new ViewSize(640, 480);
    /** Nanoseconds in a second. */
    private static final double NANOS = 1.0E9;

    /** The scenes. */
    private final SceneManager scenes = new SceneManager();
    /** The frame of the scenes. */
    private final CommandBuffer frame = new CommandBuffer(PLAY.width(), PLAY.height(), Game.COMMAND_CAPACITY);
    /** The platform. */
    private final HeadlessPlatform platform = new HeadlessPlatform(PLAY.width(),
                                                                   PLAY.height(),
                                                                   Game.display(),
                                                                   new Log().getSink());
    /** The sizes seen by the scene that follows the menu: at its entry, then at its first frame. */
    private final List<ViewSize> seen = new ArrayList<>();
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
     * Get the logical frame size of the platform.
     * 
     * @return The size.
     */
    private ViewSize logical()
    {
        return new ViewSize(platform.getLogicalWidth(), platform.getLogicalHeight());
    }

    /**
     * Create the menu scenes in the frame of the platform.
     * 
     * @return The menu scenes.
     */
    private MenuScenes menus()
    {
        final Saves saves = new Saves(new MemoryProvider(), new Log((level, message, error) ->
        {
            // Silent
        }));
        final PlayServices services = new PlayServices(RESOURCES,
                                                       new RecordingBackend(),
                                                       Strings.load(RESOURCES, Strings.REFERENCE),
                                                       null,
                                                       null,
                                                       null,
                                                       false,
                                                       saves);
        return new MenuScenes(services,
                              scenes::switchTo,
                              new MenuScenes.Frame(frame, PLAY, new FrameSwitch(platform, frame)),
                              Actions.createPlayers(1),
                              false,
                              filter -> true,
                              Scale.RATE);
    }

    /**
     * Create the scene that follows the menu, as the play or a cinematic: it notes the logical size at its entry and
     * at its first frame.
     * 
     * @return The scene.
     */
    private Scene following()
    {
        return new Scene()
        {
            @Override
            public void enter()
            {
                seen.add(logical());
            }

            @Override
            public void update(double stepSeconds)
            {
                // Nothing to update
            }

            @Override
            public void render(double alpha, double unscaledDeltaSeconds)
            {
                seen.add(logical());
            }

            @Override
            public void exit()
            {
                // Nothing to stop
            }

            @Override
            public void dispose()
            {
                // Nothing to release
            }
        };
    }

    /**
     * Start the platform with the loop of the scenes, then give it a screen.
     * 
     * @param width The width of the screen, device pixels.
     * @param height The height of the screen, device pixels.
     */
    private void start(int width, int height)
    {
        final GameLoop loop = new GameLoop(Game.loop(Scale.RATE, LoopDriver.UNCAPPED), () -> nanos, new Log(), scenes, (a, d) ->
        {
            frame.clear();
            scenes.render(a, d);
        });
        platform.start(loop, loop.getInbox());
        platform.resize(width, height);
        frame();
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
     * Test the menu at twice the frame of the play on a large screen, and the frame of the play given back to the
     * scene that follows before its first frame.
     */
    @Test
    void testMenuThenPlay()
    {
        start(1280, 960);
        final MenuScenes menus = menus();
        scenes.switchTo(menus.title());
        frame();
        assertInstanceOf(MenuScene.class, scenes.getActive());
        assertEquals(MENU, logical());

        scenes.switchTo(following());
        frame();
        assertEquals(List.of(PLAY, PLAY), seen);
        assertEquals(PLAY, logical());
    }

    /**
     * Test a menu screen that follows another: the doubled frame is kept.
     */
    @Test
    void testMenuThenMenu()
    {
        start(1280, 960);
        final MenuScenes menus = menus();
        scenes.switchTo(menus.title());
        frame();
        menus.gameOver();
        frame();
        assertEquals(MENU, logical());
    }

    /**
     * Test the fallback: on a screen smaller than the doubled frame, the platform refuses it and the menu stays at the
     * frame of the play.
     */
    @Test
    void testFallback()
    {
        start(600, 400);
        final MenuScenes menus = menus();
        scenes.switchTo(menus.title());
        frame();
        assertInstanceOf(MenuScene.class, scenes.getActive());
        assertEquals(PLAY, logical());

        scenes.switchTo(following());
        frame();
        assertEquals(List.of(PLAY, PLAY), seen);
    }

    /**
     * Test the switch alone: the size applied returned, the same size asked again left as it is.
     */
    @Test
    void testSwitch()
    {
        start(1280, 960);
        final FrameSwitch resize = new FrameSwitch(platform, frame);
        assertEquals(PLAY, resize.getSize());
        assertEquals(MENU, resize.resize(MENU));
        assertEquals(MENU, resize.resize(MENU));
        assertEquals(PLAY, resize.resize(PLAY));
        assertEquals(PLAY, logical());
    }
}
