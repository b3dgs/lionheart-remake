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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.audio.SilentAudioBackend;
import com.b3dgs.lionengine.graphics.PngDecoder;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.platform.DisplayMode;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.platform.SystemCursor;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.FrameSource;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.debug.Screenshots;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.DeviceSet;
import com.b3dgs.lionheart.menu.MenuScene;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the screenshots of the key F12 and the cursor of the window (owner, 2026-12-21): the logical frame written as a
 * PNG file named with the date, the time, the stage and the place of the hero; the cursor shown over the menus only.
 */
final class ScreenshotsTest
{
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** A silent log. */
    private static final Log LOG = new Log((level, message, error) ->
    {
        // Silent
    });
    /** The time of the tests. */
    private static final LocalDateTime TIME = LocalDateTime.of(2026, 12, 21, 9, 5, 7, 42_000_000);

    /**
     * Create a renderer whose capture of the logical frame fills it with a colour.
     * 
     * @param color The colour, opaque.
     * @param sources The sources captured, filled.
     * @return The renderer.
     */
    private static RenderBackend renderer(int color, List<FrameSource> sources)
    {
        return (RenderBackend) Proxy.newProxyInstance(ScreenshotsTest.class.getClassLoader(), new Class<?>[]
        {
            RenderBackend.class
        }, (proxy, method, args) ->
        {
            if ("capture".equals(method.getName()))
            {
                sources.add((FrameSource) args[0]);
                Arrays.fill((int[]) args[1], color);
            }
            return null;
        });
    }

    /**
     * Test F12: free in the actions of the original and of the cheat mode, bound by default.
     */
    @Test
    void testKey()
    {
        final var bindings = Actions.createDefaultBindings();
        for (final var action : Actions.LIST)
        {
            if (!Actions.SCREENSHOT.equals(action) && bindings.contains(action))
            {
                for (final int code : bindings.getCodes(action))
                {
                    assertNotEquals(Key.F12, code, action::name);
                }
            }
        }
        assertArrayEquals(new int[]
        {
            Key.F12
        }, bindings.getCodes(Actions.SCREENSHOT));
    }

    /**
     * Test the name of a file and its label in a play.
     */
    @Test
    void testName()
    {
        assertEquals("lionheart-remake_2026-12-21_09-05-07-042_1-1_x1234_y568.png",
                     Screenshots.name(TIME, Screenshots.label("1-1", 1234.4, 567.6)));
    }

    /**
     * Test a press: one screenshot of the logical frame after the next present, a PNG of the size of the frame at that
     * time, none while the key is held, none without a folder or a capture.
     * 
     * @throws IOException If the file cannot be read.
     */
    @Test
    void testTake() throws IOException
    {
        final MemoryProvider folder = new MemoryProvider();
        final List<FrameSource> sources = new ArrayList<>();
        final Screenshots screenshots = new Screenshots(renderer(0xFF102030, sources), folder, LOG);
        assertNull(screenshots.take(TIME, 32, 24));
        screenshots.follow(true, () -> "menu");
        assertTrue(screenshots.isRequested());
        final ResourceKey key = screenshots.take(TIME, 32, 24);
        assertEquals(new ResourceKey("lionheart-remake_2026-12-21_09-05-07-042_menu.png"), key);
        assertEquals(List.of(FrameSource.LOGICAL), sources);
        try (InputStream input = folder.open(key))
        {
            final var picture = new PngDecoder().decode(input);
            assertEquals(32, picture.getWidth());
            assertEquals(24, picture.getHeight());
            assertEquals(0xFF102030, picture.getPixel(31, 23));
        }
        screenshots.follow(true, () -> "held");
        assertFalse(screenshots.isRequested());
        screenshots.follow(false, () -> "released");
        screenshots.follow(true, () -> "again");
        final ResourceKey larger = screenshots.take(TIME.plusSeconds(1), 64, 48);
        try (InputStream input = folder.open(larger))
        {
            assertEquals(64, new PngDecoder().decode(input).getWidth(), "the frame of the menu is larger");
        }
        assertNull(new Screenshots(renderer(0, sources), null, LOG).take(TIME, 32, 24));
        final Screenshots none = new Screenshots(new RecordingBackend(), folder, LOG);
        none.request("menu");
        assertNull(none.take(TIME, 32, 24));
        assertFalse(none.isRequested());
    }

    /**
     * Test the label of a play: the folder of the stage, the middle and the feet of the hero in the map, from its top
     * left; the kind of the other scenes.
     */
    @Test
    void testDescribe()
    {
        final Saves saves = new Saves(new MemoryProvider(), LOG);
        final PlayServices services = new PlayServices(RESOURCES,
                                                       new RecordingBackend(),
                                                       Strings.load(RESOURCES, Strings.REFERENCE),
                                                       AudioSetup.createSilent(RESOURCES),
                                                       null,
                                                       null,
                                                       false,
                                                       saves);
        final ViewSize size = new ViewSize(320, 240);
        final PlayScene scene = (PlayScene) services.createPlay(new CommandBuffer(size.width(),
                                                                                  size.height(),
                                                                                  Game.COMMAND_CAPACITY),
                                                                size,
                                                                Actions.createPlayers(1),
                                                                false,
                                                                PlaySetup.ORIGINAL_STORY);
        scene.enter();
        try
        {
            assertEquals("play", FrameRender.describe(scene), "loading picture");
            final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST));
            for (int i = 0; i < 1000 && scene.isLoading(); i++)
            {
                inputs.get(0).clear();
                inputs.get(0).setDigital(Actions.ATTACK, i % 2 == 0, i % 2 == 0, false);
                scene.step(inputs);
            }
            final String label = FrameRender.describe(scene);
            assertTrue(label.matches("1-1_x\\d+_y\\d+"), label);
        }
        finally
        {
            scene.exit();
        }
        assertEquals("none", FrameRender.describe(null));
    }

    /**
     * Test the cursor: shown over a menu, hidden elsewhere, asked only on a change; none on a platform without cursor.
     */
    @Test
    void testCursor()
    {
        final boolean[] visible =
        {
            true
        };
        final int[] requests =
        {
            0
        };
        final SystemCursor cursor = new SystemCursor()
        {
            @Override
            public void setVisible(boolean shown)
            {
                visible[0] = shown;
                requests[0]++;
            }

            @Override
            public boolean isVisible()
            {
                return visible[0];
            }
        };
        FrameRender.showCursor(cursor, null);
        assertFalse(visible[0]);
        FrameRender.showCursor(cursor, null);
        assertEquals(1, requests[0]);
        final ViewSize size = new ViewSize(320, 240);
        final MenuScenes menus = new MenuScenes(new PlayServices(RESOURCES,
                                                                 new RecordingBackend(),
                                                                 Strings.load(RESOURCES, Strings.REFERENCE),
                                                                 AudioSetup.createSilent(RESOURCES),
                                                                 null,
                                                                 null,
                                                                 false,
                                                                 new Saves(new MemoryProvider(), LOG)),
                                                scene ->
                                                {
                                                    // Not switched
                                                },
                                                new CommandBuffer(size.width(), size.height(), 1024),
                                                size,
                                                Actions.createPlayers(1),
                                                false,
                                                filter -> true,
                                                60);
        final MenuScene menu = assertInstanceOf(MenuScene.class, menus.start());
        FrameRender.showCursor(cursor, menu);
        assertTrue(visible[0]);
        FrameRender.showCursor(null, null);
    }

    /**
     * Draw a frame of no scene, as the wiring of the engine calls it.
     * 
     * @param render The drawing of the frame.
     */
    private static void draw(FrameRender render)
    {
        render.beforeRender();
        render.beforePresent(0.0, 0.0);
        render.afterRender();
    }

    /**
     * Test a tap of F12 shorter than a frame: pressed and released inside one step, or inside the first of two steps
     * run between two renders, it still asks for one screenshot, and a held key asks for one only.
     */
    @Test
    void testTap()
    {
        final MemoryProvider folder = new MemoryProvider();
        final List<FrameSource> sources = new ArrayList<>();
        final RenderBackend renderer = renderer(0xFF102030, sources);
        final Platform platform = (Platform) Proxy.newProxyInstance(ScreenshotsTest.class.getClassLoader(),
                                                                    new Class<?>[]
                                                                    {
                                                                        Platform.class
                                                                    },
                                                                    (proxy, method, args) ->
                                                                    {
                                                                        final Class<?> type = method.getReturnType();
                                                                        return type == int.class ? Integer.valueOf(32)
                                                                                                 : null;
                                                                    });
        final InputState input = Actions.createPlayers(1).get(0).getState();
        final FrontEnd frontEnd = FrontEnd.of(platform,
                                              renderer,
                                              new Launch(inbox -> DeviceSet.of(),
                                                         inbox -> new SilentAudioBackend(),
                                                         new MemoryProvider(),
                                                         DeveloperMode.OFF,
                                                         null,
                                                         () -> 0L,
                                                         LoopDriver.UNCAPPED,
                                                         false,
                                                         folder,
                                                         DisplayMode.UNKNOWN,
                                                         LOG));
        final FrameRender render = new FrameRender(frontEnd, folder, input);
        input.advance();
        input.press(Key.F12);
        input.release(Key.F12);
        input.advance();
        render.afterStep();
        assertFalse(input.isDown(Actions.SCREENSHOT), "the tap is over before the render");
        draw(render);
        assertEquals(1, sources.size(), "a tap inside one step");
        input.advance();
        render.afterStep();
        draw(render);
        assertEquals(1, sources.size(), "no shot without a press");

        input.advance();
        input.press(Key.F12);
        input.advance();
        render.afterStep();
        input.release(Key.F12);
        input.advance();
        render.afterStep();
        draw(render);
        draw(render);
        assertEquals(2, sources.size(), "a tap over two steps of a frame");
    }
}
