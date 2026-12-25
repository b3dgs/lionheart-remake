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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Canvas;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngEncoder;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.platform.awt.AwtSurface;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.FrameSource;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.catalog.ActorCatalog;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.stage.StageDifficulty;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test of the stages 1_2, 1_3 and 1_e: each type placed in their levels has its behaviour written, every difficulty
 * loads (the differences of the hard levels read, each operation on a member of the level or of the placement), each
 * stage plays, and the frames of the start of 1_2 and 1_3 and of the boss of 1_e (in the three views) are drawn (written with the property
 * {@value StageFramesTest#FRAMES}, to put beside {@code original/screens/1_2.png} and {@code 1_3.png}).
 */
final class World1StagesTest
{
    /** The stages of world 1 tested here. */
    private static final List<String> STAGES = List.of("1-2", "1-3");
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Most bytes of a file read. */
    private static final int MAX_BYTES = 1 << 24;
    /** Operations of a difference. */
    private static final Set<String> OPERATIONS = Set.of("add", "remove", "replace");
    /** Width of the view of the original. */
    private static final int ORIGINAL_WIDTH = 280;
    /** Height of the view of the original. */
    private static final int ORIGINAL_HEIGHT = 208;
    /** Width of the screen of the wide view. */
    private static final int WIDE_WIDTH = 1280;
    /** Height of the screen of the wide view. */
    private static final int WIDE_HEIGHT = 720;
    /** Capacity of the buffer of the frame. */
    private static final int CAPACITY = 8192;
    /** Most black share of a frame. */
    private static final double MOST_BLACK = 0.9;

    /**
     * Get the key of a stage file.
     * 
     * @param stage The stage, as {@code 1-2}.
     * @return The key.
     */
    private static ResourceKey stage(String stage)
    {
        return new ResourceKey("worlds/world-1/levels/" + stage + "/stage.json");
    }

    /**
     * Read a JSON file of the resources.
     * 
     * @param key The key.
     * @return The root.
     */
    private static JsonValue read(ResourceKey key)
    {
        return new JsonReader().read(RESOURCES.readBytes(key, MAX_BYTES), key.path());
    }

    /**
     * Test that every object placed in 1_2 and 1_3 has a type file and a written behaviour, in every difficulty.
     */
    @Test
    void testPlacedTypes()
    {
        final ActorCatalog catalog = new ActorCatalog();
        for (final String name : STAGES)
        {
            final StageFile file = StageFile.load(RESOURCES, stage(name));
            final ActorSet set = ActorSet.load(RESOURCES,
                                               StageActors.existing(RESOURCES, file.actors()),
                                               StageActors.existing(RESOURCES, file.objects()),
                                               catalog::getFactory);
            assertEquals(file.actors().size(), set.getEnemies().size(), name + ": every type file exists");
            final PlacementFile placement = PlacementFile.load(RESOURCES, file.getPlacement(null));
            for (final Placed placed : placement.records())
            {
                if (placed.hasObject())
                {
                    final ActorKind kind = set.getEnemy(placed.getEnemy());
                    assertNotNull(kind, () -> name + " record " + placed.getRecord());
                    assertNotNull(kind.getFactory().create(), () -> name + " type " + kind.getType());
                    assertEquals(placed.getType(), kind.getType(), () -> name + " record " + placed.getRecord());
                }
            }
        }
    }

    /**
     * Test that the differences of the hard levels of 1_2 and 1_3 are read: format, version, and each operation on a
     * member of the level or of the placement of the stage.
     */
    @Test
    void testHardDifferences()
    {
        for (final String name : STAGES)
        {
            final StageFile file = StageFile.load(RESOURCES, stage(name));
            final StageDifficulty hard = file.getDifficulty("hard");
            assertNotNull(hard);
            assertNotNull(hard.differences());
            final JsonObject root = read(hard.differences()).asObject();
            assertEquals("lionheart.differences", root.get("format").asString());
            final JsonValue level = read(file.level());
            final JsonValue placement = read(file.getPlacement(null));
            int operations = 0;
            for (final String member : List.of("level", "placement"))
            {
                final JsonValue target = "level".equals(member) ? level : placement;
                final JsonValue list = root.get(member);
                for (int i = 0; list != null && i < list.asArray().size(); i++)
                {
                    final JsonObject operation = list.asArray().get(i).asObject();
                    assertTrue(OPERATIONS.contains(operation.get("op").asString()));
                    final String path = operation.get("path").asString();
                    if (!"add".equals(operation.get("op").asString()))
                    {
                        assertTrue(exists(target, path), () -> name + " " + path);
                    }
                    operations++;
                }
            }
            assertTrue(operations > 0, name);
        }
    }

    /**
     * Tell if a JSON Pointer names a value of a document.
     * 
     * @param root The document.
     * @param pointer The pointer, {@code /a/0/b}.
     * @return {@code true} if the value exists.
     */
    private static boolean exists(JsonValue root, String pointer)
    {
        JsonValue value = root;
        for (final String token : pointer.substring(1).split("/"))
        {
            if (value instanceof final JsonObject object)
            {
                value = object.get(token);
            }
            else if (value != null && value.getKind() == JsonValue.Kind.ARRAY)
            {
                final int index = Integer.parseInt(token);
                value = index < value.asArray().size() ? value.asArray().get(index) : null;
            }
            else
            {
                value = null;
            }
            if (value == null)
            {
                return false;
            }
        }
        return true;
    }

    /**
     * Test that 1_2 and 1_3 play in their normal and hard levels: 300 steps without input, no game over.
     */
    @Test
    void testStagesPlay()
    {
        for (final String name : STAGES)
        {
            for (final String levels : List.of("normal", "hard"))
            {
                try (StagePlay play = new StagePlay(RESOURCES,
                                                    new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                                                    new StageStart(stage(name), levels, 1.0, -1, false),
                                                    Actions.createPlayers(1),
                                                    PlayTouch.split(new ViewSize(320, 240), 1),
                                                    Strings.load(RESOURCES, Strings.REFERENCE)))
                {
                    final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
                    for (int i = 0; i < 300; i++)
                    {
                        play.step(inputs);
                    }
                    assertFalse(play.isGameOver(), name + " " + levels);
                    assertEquals(300, play.getSimulation().getStepCount(), name + " " + levels);
                }
            }
        }
    }

    /**
     * Test the frames of the start of 1_2 and 1_3 and of the boss of 1_e in the view of the original.
     * 
     * @throws IOException If a frame cannot be written.
     */
    @Test
    void testFrames() throws IOException
    {
        final ViewSize original = ViewMode.ORIGINAL.size(ORIGINAL_WIDTH, ORIGINAL_HEIGHT);
        frame(stage("1-2"), original, 50, "1-2-start.png");
        frame(stage("1-3"), original, 50, "1-3-start.png");
        frame(BossSwitchTest.BOSS_PART, original, 360, "1-e-boss.png");
        frame(BossSwitchTest.BOSS_PART, ViewMode.BASE.size(WIDE_WIDTH, WIDE_HEIGHT), 360, "1-e-boss-base.png");
        frame(BossSwitchTest.BOSS_PART, ViewMode.WIDE.size(WIDE_WIDTH, WIDE_HEIGHT), 360, "1-e-boss-wide.png");
    }

    /**
     * Draw a frame of a stage after steps without input.
     * 
     * @param key The stage file.
     * @param size The size of the frame.
     * @param steps The steps.
     * @param name The name of the file written.
     * @throws IOException If it cannot be written.
     */
    private static void frame(ResourceKey key, ViewSize size, int steps, String name) throws IOException
    {
        final HeadlessPlatform platform = new HeadlessPlatform(size.width(),
                                                               size.height(),
                                                               Game.display(),
                                                               new Log().getSink());
        final Canvas canvas = new Canvas();
        platform.setCapability(AwtSurface.class, () -> canvas);
        final AwtRenderBackend backend = new AwtRenderBackend(platform);
        platform.attach(backend);
        final ImageCache cache = new ImageCache(RESOURCES, backend.getTextureStore());
        final SheetGroup group = new SheetGroup(cache);
        try (StagePlay play = new StagePlay(RESOURCES,
                                            group,
                                            StageStart.of(key),
                                            Actions.createPlayers(1),
                                            PlayTouch.split(size, 1),
                                            Strings.load(RESOURCES, Strings.REFERENCE));
             PlayDrawing drawing = new PlayDrawing(play,
                                                   RESOURCES,
                                                   cache,
                                                   group,
                                                   backend.getTextureStore(),
                                                   size.height()))
        {
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            for (int i = 0; i < steps; i++)
            {
                if (play.step(inputs))
                {
                    drawing.step();
                }
            }
            final CommandBuffer commands = new CommandBuffer(size.width(), size.height(), CAPACITY);
            drawing.render(commands, 1.0);
            backend.present(commands);
            final int[] pixels = new int[size.width() * size.height()];
            backend.capture(FrameSource.LOGICAL, pixels);
            write(pixels, size, name);
            int black = 0;
            for (final int pixel : pixels)
            {
                black += (pixel & 0xFFFFFF) == 0 ? 1 : 0;
            }
            final double share = black / (double) pixels.length;
            assertTrue(share < MOST_BLACK, () -> name + " black " + share);
        }
    }

    /**
     * Write a frame if the property names a folder.
     * 
     * @param pixels The pixels.
     * @param size The size of the frame.
     * @param name The name of the file.
     * @throws IOException If it cannot be written.
     */
    private static void write(int[] pixels, ViewSize size, String name) throws IOException
    {
        final String folder = System.getProperty(StageFramesTest.FRAMES);
        if (folder != null)
        {
            final PixelBuffer buffer = new PixelBuffer(size.width(), size.height());
            buffer.setPixels(pixels);
            Files.createDirectories(Path.of(folder));
            try (OutputStream output = Files.newOutputStream(Path.of(folder, name)))
            {
                new PngEncoder().encode(buffer, output);
            }
        }
    }
}
