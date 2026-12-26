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
package com.b3dgs.lionheart.gallery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the gallery over the real data of the game, headless: every picture, sprite sheet with its animations, level,
 * theme, sound and music of the lists of the converters is shown without a warning.
 */
final class GalleryContentsTest
{
    /**
     * Number of stages, with the hard version of five of them, the third cave, three of the Underworld and three of the
     * Desert: levels shown, with the ten of the beginner, the three small ones of the
     * Underworld and the arena.
     */
    private static final int LEVELS = 43;
    /**
     * Number of themes: one per stage, the third cave, the three of the Underworld, and the nine of the Desert with the
     * colours its tiles were drawn with, and the three of the small levels of the Underworld.
     */
    private static final int THEMES = 34;
    /** Number of worlds, those of the original, the Underworld, the Desert and the arena. */
    private static final int WORLDS = 11;
    /** Size of the frame. */
    private static final ViewSize SIZE = new ViewSize(426, 240);

    /** The resources of the game. */
    private final Resources resources = Game.createResources();
    /** The renderer. */
    private final RecordingBackend backend = new RecordingBackend();
    /** The frame. */
    private final CommandBuffer frame = new CommandBuffer(SIZE.width(), SIZE.height(), Game.COMMAND_CAPACITY);
    /** The warnings logged. */
    private final List<String> warnings = new ArrayList<>();
    /** The log. */
    private final Log log = new Log((level, message, error) ->
    {
        if (level == LogLevel.WARNING || level == LogLevel.ERROR)
        {
            warnings.add(message.toString());
        }
    });
    /** The inputs. */
    private final InputState input = new InputState(Actions.createDefaultBindings());
    /** What plays. */
    private final List<ResourceKey> played = new ArrayList<>();
    /** The jukebox that records what it is asked to play. */
    private final Jukebox jukebox = new Jukebox()
    {
        @Override
        public void play(ResourceKey file)
        {
            played.add(file);
        }

        @Override
        public void stop()
        {
            // Nothing plays.
        }

        @Override
        public boolean isPlaying(ResourceKey file)
        {
            return false;
        }
    };

    /**
     * Create a canvas, with the font of the panel.
     * 
     * @return The canvas, open.
     */
    private Canvas canvas()
    {
        final Canvas canvas = new Canvas(frame, SIZE, backend, new ImageCache(resources, backend), resources, log);
        canvas.open();
        return canvas;
    }

    /**
     * Get the files of the lists of a kind.
     * 
     * @param scene The scene entered.
     * @param kind The kind.
     * @return The files, in the order of the gallery.
     */
    private static List<ResourceKey> of(GalleryScene scene, Kind kind)
    {
        final List<ResourceKey> files = new ArrayList<>();
        for (final ResourceKey file : scene.getFiles())
        {
            if (Kind.of(file) == kind)
            {
                files.add(file);
            }
        }
        return files;
    }

    /**
     * Create the gallery and enter it.
     * 
     * @return The scene.
     */
    private GalleryScene enter()
    {
        final GalleryScene scene = new GalleryScene(frame, SIZE, input, resources, backend, log, () ->
        {
        }, jukebox);
        scene.enter();
        return scene;
    }

    /**
     * Press then release a key, one step each.
     * 
     * @param scene The scene.
     * @param key The key.
     */
    private void tap(GalleryScene scene, int key)
    {
        input.press(key);
        scene.update(Scale.STEP_SECONDS);
        input.release(key);
        scene.update(Scale.STEP_SECONDS);
    }

    /**
     * Draw a view and give the number of commands.
     * 
     * @param view The view.
     * @param canvas The canvas.
     * @return The number of commands of the frame.
     */
    private int draw(View view, Canvas canvas)
    {
        frame.clear();
        view.render(canvas);
        return frame.size();
    }

    /**
     * Test that the camera of a level moves in the update only: drawn twice without a step, it stays where it is.
     */
    @Test
    void testLevelCamera()
    {
        final Canvas canvas = canvas();
        final LevelView view = new LevelView(canvas,
                                             new ResourceKey("worlds/world-1/levels/1-1/level.json"),
                                             List.of());
        for (int i = 0; i < 100; i++)
        {
            view.update(Scale.STEP_SECONDS);
        }
        final double x = view.getCameraX();
        final double y = view.getCameraY();

        draw(view, canvas);
        draw(view, canvas);

        assertTrue(x > 0.0);
        assertEquals(x, view.getCameraX());
        assertEquals(y, view.getCameraY());
        view.close();
    }

    /**
     * Test that every file of a list has a kind, and the number of each.
     */
    @Test
    void testKinds()
    {
        final GalleryScene scene = enter();
        final Map<Kind, Integer> counts = new EnumMap<>(Kind.class);
        for (final ResourceKey file : scene.getFiles())
        {
            counts.merge(Kind.of(file), 1, Integer::sum);
        }

        assertEquals(LEVELS, counts.get(Kind.LEVEL));
        assertEquals(THEMES, counts.get(Kind.THEME));
        assertEquals(14, counts.get(Kind.MUSIC), "One module per stage or boss, and the desert");
        assertTrue(counts.get(Kind.SOUND) > 100);
        assertTrue(counts.get(Kind.SPRITE) > 250);
        assertTrue(counts.get(Kind.PICTURE) > 250);
        assertTrue(warnings.isEmpty(), warnings.toString());
        scene.exit();
    }

    /**
     * Test every sprite sheet: it loads, plays each of its animations, and draws a cell.
     */
    @Test
    void testSprites()
    {
        final GalleryScene scene = enter();
        final Canvas canvas = canvas();
        int animations = 0;
        for (final ResourceKey file : of(scene, Kind.SPRITE))
        {
            final SpriteView view = new SpriteView(canvas, file);
            animations += view.getAnimations().size();
            final List<String> seen = new ArrayList<>();
            final int count = Math.max(1, view.getAnimations().size());
            for (int i = 0; i < count; i++)
            {
                seen.add(view.getPlayed());
                assertTrue(draw(view, canvas) >= 1, file.path());
                for (double time = 0.0; time < SpriteView.SHOWN; time += Scale.STEP_SECONDS)
                {
                    view.update(Scale.STEP_SECONDS);
                }
            }
            assertEquals(view.getAnimations().isEmpty() ? 1 : view.getAnimations().size(),
                         seen.stream().distinct().count(),
                         file.path() + ": every animation played once");
            assertTrue(view.label().startsWith(file.path()));
            view.close();
        }

        assertTrue(animations > 400, "Animations of the sheets: " + animations);
        assertTrue(warnings.isEmpty(), warnings.toString());
        canvas.close();
        scene.exit();
    }

    /**
     * Test that an animation moves the cell shown with the time.
     */
    @Test
    void testSpriteAnimates()
    {
        final Canvas canvas = canvas();
        final SpriteView view = new SpriteView(canvas, new ResourceKey("worlds/world-1/sprites/block-crawler.json"));

        assertEquals("move", view.getPlayed());
        assertEquals(0, view.getFrame());
        view.update(0.17);
        assertEquals(1, view.getFrame(), "The second cell after 0.16 s");
        for (double time = 0.17; time < SpriteView.SHOWN; time += Scale.STEP_SECONDS)
        {
            view.update(Scale.STEP_SECONDS);
        }
        assertEquals("move-2", view.getPlayed(), "The next animation after the time shown");
        assertTrue(view.getFrame() >= 5 && view.getFrame() <= 7, "A cell of the second animation");
        view.close();
        canvas.close();
    }

    /**
     * Test that the sheet of an actor shows the hit box of its type file, a frame of four lines over the sprite, and a
     * sheet without type file none.
     */
    @Test
    void testSpriteBox()
    {
        final Canvas canvas = canvas();
        final SpriteView spike = new SpriteView(canvas, new ResourceKey("worlds/world-1/sprites/spike.json"));
        assertNotNull(spike.getBox());
        assertEquals(16.0, Scale.toPixels(spike.getBox().width()), 1.0E-9);
        assertEquals(32.0, Scale.toPixels(spike.getBox().height()), 1.0E-9);
        final int withBox = draw(spike, canvas);
        spike.close();
        final SpriteView egg = new SpriteView(canvas, new ResourceKey("gallery/sheet-without-type.json"));
        assertNull(egg.getBox());
        assertEquals(draw(egg, canvas) + 4, withBox);
        egg.close();
        canvas.close();
    }

    /**
     * Test every level: its tile layers, its sky, some sprites of its world, a camera that scrolls.
     */
    @Test
    void testLevels()
    {
        final GalleryScene scene = enter();
        final Canvas canvas = canvas();
        final List<ResourceKey> sheets = of(scene, Kind.SPRITE);
        final List<ResourceKey> levels = of(scene, Kind.LEVEL);
        for (final ResourceKey file : levels)
        {
            final LevelView view = new LevelView(canvas, file, sheets);
            assertTrue(view.getLayers() > 0, file.path());
            assertNotNull(view.getSky(), file.path());
            assertTrue(view.getSky().getBands() > 0, file.path());
            final String world = file.path().substring(0, file.path().indexOf("/levels/")) + "/sprites/";
            assertEquals(sheets.stream().anyMatch(sheet -> sheet.path().startsWith(world)),
                         view.getSprites() > 0,
                         file.path() + ": sprites of its world");
            final int first = draw(view, canvas);
            assertTrue(first > view.getSprites() + view.getSky().getBands(), file.path());
            assertTrue(first <= Game.COMMAND_CAPACITY, file.path());
            for (int i = 0; i < Scale.RATE * 4; i++)
            {
                view.update(Scale.STEP_SECONDS);
            }
            assertTrue(draw(view, canvas) > view.getSprites(), file.path());
            view.close();
        }

        assertEquals(LEVELS, levels.size());
        assertTrue(warnings.isEmpty(), warnings.toString());
        canvas.close();
        scene.exit();
    }

    /**
     * Test every theme: its sky in bands of colour, and the pictures of its layers.
     */
    @Test
    void testThemes()
    {
        final GalleryScene scene = enter();
        final Canvas canvas = canvas();
        int layers = 0;
        for (final ResourceKey file : of(scene, Kind.THEME))
        {
            final ThemeView view = new ThemeView(canvas, file);
            assertTrue(view.getSky().getBands() > 0, file.path());
            layers += view.getLayers();
            assertTrue(draw(view, canvas) >= view.getSky().getBands() + view.getLayers(), file.path());
            view.update(1.0);
            assertTrue(draw(view, canvas) >= view.getSky().getBands(), file.path());
            view.close();
        }

        assertTrue(layers > 0, "Some theme has layers");
        assertTrue(warnings.isEmpty(), warnings.toString());
        canvas.close();
        scene.exit();
    }

    /**
     * Test every sound and music: a sound draws its wave, a music its size, and the action plays them.
     */
    @Test
    void testSounds()
    {
        final GalleryScene scene = enter();
        final Canvas canvas = canvas();
        for (final ResourceKey file : of(scene, Kind.SOUND))
        {
            final AudioView view = new AudioView(canvas, file, Kind.SOUND, jukebox);
            assertEquals(AudioView.COLUMNS, view.getWave().length, file.path());
            double peak = 0.0;
            for (final double column : view.getWave())
            {
                peak = Math.max(peak, column);
            }
            assertTrue(peak > 0.0 && peak <= 1.0, file.path() + " is not silent: " + peak);
            assertTrue(draw(view, canvas) > AudioView.COLUMNS, file.path());
            assertTrue(view.label().contains(" Hz"), view.label());
        }
        for (final ResourceKey file : of(scene, Kind.MUSIC))
        {
            final AudioView view = new AudioView(canvas, file, Kind.MUSIC, jukebox);
            assertEquals(0, view.getWave().length);
            assertTrue(view.label().endsWith(" bytes"), view.label());
        }

        assertTrue(warnings.isEmpty(), warnings.toString());
        canvas.close();
        scene.exit();
    }

    /**
     * Test the keys: right and left one file, down and up one section, jump plays a sound and not a picture.
     */
    @Test
    void testNavigation()
    {
        final GalleryScene scene = enter();
        assertEquals(Kind.LEVEL, Kind.of(scene.getFiles().get(0)), "The levels come first");

        tap(scene, Key.SPACE);
        assertTrue(played.isEmpty(), "A level is not played");

        tap(scene, Key.DOWN);
        final int second = scene.getIndex();
        assertTrue(second > 1, "The first file of the next section");
        assertTrue(scene.getFiles().get(second).path().contains("tilesets"), "The tilesets of the world, pictures");
        tap(scene, Key.DOWN);
        assertTrue(scene.getIndex() > second);
        tap(scene, Key.UP);
        assertEquals(second, scene.getIndex(), "The first file of the section before");
        tap(scene, Key.UP);
        assertEquals(0, scene.getIndex());
        tap(scene, Key.UP);
        assertTrue(scene.getIndex() > second, "Wrapped to the last section");

        int sound = 0;
        while (Kind.of(scene.getFiles().get(sound)) != Kind.SOUND)
        {
            sound++;
        }
        while (scene.getIndex() != sound)
        {
            tap(scene, Key.RIGHT);
        }
        tap(scene, Key.SPACE);
        assertEquals(scene.getFiles().get(sound), played.get(played.size() - 1));

        scene.exit();
    }

    /**
     * Test one world picture: the first level of each world shows tiles over its sky.
     */
    @Test
    void testWorldPictures()
    {
        final GalleryScene scene = enter();
        final Canvas canvas = canvas();
        final List<ResourceKey> sheets = of(scene, Kind.SPRITE);
        final List<String> worlds = new ArrayList<>();
        for (final ResourceKey file : of(scene, Kind.LEVEL))
        {
            final String world = file.path().split("/")[1];
            if (!worlds.contains(world))
            {
                worlds.add(world);
                final LevelView view = new LevelView(canvas, file, sheets);
                assertTrue(draw(view, canvas) > view.getSky().getBands(), world);
                view.close();
            }
        }

        assertEquals(WORLDS, worlds.size());
        canvas.close();
        scene.exit();
    }
}
