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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.StageUploads;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the load of the boss parts with their stage (owner's playtest: "the little lag when reaching boss area (1_e,
 * world-5 with boat)"): the switch reads no file and makes no texture, and all that was made is released with the play.
 */
final class BossPreloadTest
{
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Most steps before the switch. */
    private static final int SWITCH_STEPS = 600;
    /** Steps played after the switch. */
    private static final int AFTER = 100;
    /** The height of the frame. */
    private static final int HEIGHT = 240;

    /** Most commands of a frame. */
    private static final int CAPACITY = 16384;

    /** The files read. */
    private final List<String> read = new ArrayList<>();
    /** The textures alive. */
    private final List<Object> alive = new ArrayList<>();
    /** The calls that made a texture. */
    private final List<String> made = new ArrayList<>();
    /** The textures sent ahead. */
    private final List<Object> sent = new ArrayList<>();

    /**
     * Create a store that notes the textures.
     * 
     * @return The store.
     */
    private TextureStore createStore()
    {
        final TextureStore store = new RecordingBackend();
        return (TextureStore) Proxy.newProxyInstance(TextureStore.class.getClassLoader(), new Class<?>[]
        {
            TextureStore.class
        }, (proxy, method, arguments) ->
        {
            final Object result;
            try
            {
                result = method.invoke(store, arguments);
            }
            catch (final InvocationTargetException exception)
            {
                throw exception.getCause();
            }
            if (method.getName().startsWith("create"))
            {
                made.add(method.getName());
                alive.add(result);
            }
            else if ("release".equals(method.getName()))
            {
                alive.remove(arguments[0]);
            }
            else if ("prepare".equals(method.getName()))
            {
                sent.add(arguments[0]);
            }
            return result;
        });
    }

    /**
     * Create resources that note the files read.
     * 
     * @return The resources.
     */
    private Resources createResources()
    {
        return new Resources(new ResourceProvider()
        {
            @Override
            public boolean has(ResourceKey key)
            {
                return RESOURCES.exists(key);
            }

            @Override
            public InputStream open(ResourceKey key)
            {
                read.add(key.path());
                return RESOURCES.open(key);
            }

            @Override
            public List<ResourceKey> list(String folder)
            {
                return RESOURCES.list(folder);
            }
        });
    }

    /**
     * Test that the switch to a boss part waits for nothing, with one view and two, and that nothing stays after.
     * 
     * @param part The boss part.
     * @param players The players.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "worlds/world-1/levels/1-e/stage.json, 1",
        "worlds/world-1/levels/1-e/stage.json, 2",
        "worlds/world-5/levels/5-e/stage.json, 1",
        "worlds/world-5/levels/5-e/stage.json, 2",
        "worlds/world-6/levels/6-e/stage.json, 1"
    })
    void testSwitchLoadsNothing(String part, int players)
    {
        final Resources resources = createResources();
        final TextureStore textures = createStore();
        final ImageCache cache = new ImageCache(resources, textures);
        final SheetGroup group = new SheetGroup(cache);
        try (StagePlay play = new StagePlay(resources,
                                            group,
                                            StageStart.of(new ResourceKey(part)),
                                            Actions.createPlayers(players),
                                            PlayTouch.split(new ViewSize(320, HEIGHT), players),
                                            Strings.load(RESOURCES, Strings.REFERENCE));
             PlayDrawing drawing = new PlayDrawing(play, resources, cache, group, textures, HEIGHT))
        {
            final List<ActionFrame> inputs = new ArrayList<>(Collections.nCopies(players,
                                                                                 new ActionFrame(Actions.LIST)));
            final CommandBuffer frame = new CommandBuffer(320, HEIGHT, CAPACITY);
            int steps = 0;
            while (!play.getBossSwitch().isSwitched() && steps < SWITCH_STEPS)
            {
                read.clear();
                made.clear();
                step(play, drawing, inputs, frame);
                steps++;
            }
            assertTrue(steps < SWITCH_STEPS, "switched at the boss point");
            for (int i = 0; i < AFTER; i++)
            {
                step(play, drawing, inputs, frame);
            }
            assertEquals(List.of(), read, "files read from the switch on");
            assertEquals(List.of(), made, "textures made from the switch on");
        }
        group.release();
        assertEquals(List.of(), alive, "textures left after the play");
    }

    /**
     * Test that a play left before its boss part releases what was made for it.
     */
    @Test
    void testLeftBefore()
    {
        final TextureStore textures = createStore();
        final ImageCache cache = new ImageCache(RESOURCES, textures);
        final SheetGroup group = new SheetGroup(cache);
        try (StagePlay play = new StagePlay(RESOURCES,
                                            group,
                                            StageStart.of(World5AirshipTest.AIRSHIP),
                                            Actions.createPlayers(1),
                                            PlayTouch.split(new ViewSize(320, HEIGHT), 1),
                                            Strings.load(RESOURCES, Strings.REFERENCE));
             PlayDrawing drawing = new PlayDrawing(play, RESOURCES, cache, group, textures, HEIGHT))
        {
            drawing.step();
        }
        group.release();
        assertEquals(List.of(), alive);
    }

    /**
     * Test that the textures made by a load are sent once at its end, not those released before nor those made later,
     * and that one the graphics card refuses does not stop the load.
     */
    @Test
    void testUploads()
    {
        final StageUploads uploads = new StageUploads(createStore());
        final int first = uploads.create(1, 1, new int[1]);
        final int released = uploads.create(1, 1, new int[1]);
        final int palette = uploads.createLinePalette(1, 1, new int[1]);
        uploads.release(released);
        uploads.prepareAll();
        uploads.create(1, 1, new int[1]);
        uploads.prepareAll();
        assertEquals(List.of(first, palette), sent);
        assertNull(uploads.getRefused());

        final StageUploads refused = new StageUploads(new RefusingStore());
        refused.create(1, 1, new int[1]);
        refused.prepareAll();
        assertEquals("Too large: 1", refused.getRefused().getMessage());
    }

    /**
     * Play and draw a step.
     * 
     * @param play The play.
     * @param drawing Its drawing.
     * @param inputs The inputs of the players.
     * @param frame The commands of the frame.
     */
    private static void step(StagePlay play, PlayDrawing drawing, List<ActionFrame> inputs, CommandBuffer frame)
    {
        play.step(inputs);
        drawing.step();
        drawing.takeLeft().forEach(Runnable::run);
        frame.clear();
        drawing.render(frame, 1.0);
    }

    /**
     * A store whose graphics card holds no texture.
     */
    private static final class RefusingStore implements TextureStore
    {
        /**
         * Create the store.
         */
        private RefusingStore()
        {
            super();
        }

        @Override
        public int create(int width, int height, int[] argb)
        {
            return 1;
        }

        @Override
        public void prepare(int texture)
        {
            throw new IllegalArgumentException("Too large: " + texture);
        }

        @Override
        public void release(int texture)
        {
            // Nothing held
        }
    }
}
