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
package com.b3dgs.lionheart.view;

import java.awt.Canvas;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.UnaryOperator;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngEncoder;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelEntry;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.platform.awt.AwtSurface;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.FrameSource;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.ThemeChange;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Draw the start of a stage of the game in a view, with the renderer of the desktop, and capture the frame. The hero
 * stands at the entry {@code start} of the level; the camera starts as the original does. The theme is the one of
 * the stage, as the converter writes it.
 */
final class PictureRig implements AutoCloseable
{
    /** Capacity of the buffer of the frame. */
    private static final int CAPACITY = 8192;
    /** Name of the entry of the start. */
    private static final String START = "start";

    /** The resources. */
    private final Resources resources = Game.createResources();
    /** The platform. */
    private final HeadlessPlatform platform;
    /** The renderer. */
    private final AwtRenderBackend backend;
    /** The images. */
    private final ImageCache cache;
    /** The sheets of the tilesets. */
    private final SheetGroup group;
    /** The maps of the level. */
    private final LevelMaps maps;
    /** The view. */
    private final PlayerView view;
    /** The camera. */
    private final StageCamera camera;
    /** The columns of the map left of the picture of the original, for the camera. */
    private final int margin;
    /** The picture. */
    private final StagePicture picture;
    /** The buffer of the frame. */
    private final CommandBuffer commands;
    /** The pixels of the frame. */
    private final int[] pixels;
    /** The drawing of the objects and of the hero. */
    private final PictureHook hook;

    /**
     * Load a stage and draw its start.
     * 
     * @param stage The stage, {@code 1-1} for example.
     * @param size The size of the view.
     * @param options The options of the picture.
     * @param heroLine The first line of the hero.
     */
    PictureRig(String stage, ViewSize size, PictureOptions options, int heroLine)
    {
        this(stage, size, options, heroLine, UnaryOperator.identity(), PictureHook.NONE);
    }

    /**
     * Load a stage with a change of its theme and draw its start.
     * 
     * @param stage The stage, {@code 1-1} for example.
     * @param size The size of the view.
     * @param options The options of the picture.
     * @param heroLine The first line of the hero.
     * @param change The change of the theme.
     * @param hook The drawing of the objects and of the hero.
     */
    PictureRig(String stage,
               ViewSize size,
               PictureOptions options,
               int heroLine,
               UnaryOperator<ThemeParts> change,
               PictureHook hook)
    {
        this(stage, size, options, heroLine, change, hook, null);
    }

    /**
     * Load a stage with a change of its theme, and another theme in a part of it, and draw its start.
     * 
     * @param stage The stage, {@code 1-1} for example.
     * @param size The size of the view.
     * @param options The options of the picture.
     * @param heroLine The first line of the hero.
     * @param change The change of the theme.
     * @param hook The drawing of the objects and of the hero.
     * @param other The other theme of a part of the stage, {@code null} for none.
     */
    PictureRig(String stage,
               ViewSize size,
               PictureOptions options,
               int heroLine,
               UnaryOperator<ThemeParts> change,
               PictureHook hook,
               ThemeChange other)
    {
        super();

        this.hook = hook;

        final String world = folder(stage);
        final StageFile file = StageFile.load(resources, new ResourceKey(world + "/levels/" + stage + "/stage.json"));
        platform = new HeadlessPlatform(size.width(), size.height(), Game.display(), new Log().getSink());
        final Canvas canvas = new Canvas();
        platform.setCapability(AwtSurface.class, () -> canvas);
        backend = new AwtRenderBackend(platform);
        platform.attach(backend);
        cache = new ImageCache(resources, backend.getTextureStore());
        group = new SheetGroup(cache);
        final Level level = new LevelLoader(resources).load(file.level());
        maps = LevelMaps.create(level, group, resources);
        final TileMap map = maps.getLayers().getMaps().get(0);
        final ThemeParts parts = change.apply(ThemeParts.load(resources, file.theme()));
        final int[] registers = PictureSetup.getTileRegisters(resources, tileset(level));
        view = new PlayerView(0, size);
        camera = new StageCamera(map.getWidth() * map.getTileWidth(), map.getHeight() * map.getTileHeight());
        final LevelEntry start = start(level);
        camera.startAtHero((int) Math.round(Scale.toPixels(start.x())),
                           (int) Math.round(Scale.toPixels(map.getHeight() - start.y())));
        margin = parts.hasTwoPlayfields() ? StageCamera.MARGIN_TWO : StageCamera.MARGIN_ONE;
        camera.snap(view, margin);
        picture = new StagePicture(new PictureSetup(parts, world + "/theme/", map, registers, heroLine)
                                       .withChange(PictureChange.load(resources, other)),
                                   view,
                                   camera,
                                   size.height(),
                                   cache,
                                   backend.getTextureStore(),
                                   options);
        commands = new CommandBuffer(size.width(), size.height(), CAPACITY);
        pixels = new int[size.width() * size.height()];
    }

    /**
     * Get the folder of the world of a stage: {@code world-N} for the worlds of the original, {@code desert} and
     * {@code underworld} for those of the remake.
     * 
     * @param stage The stage, as {@code 4-1} or {@code d-1}.
     * @return The folder of its world.
     */
    static String folder(String stage)
    {
        return switch (stage.charAt(0))
        {
            case 'd' -> "worlds/desert";
            case 'u' -> "worlds/underworld";
            default -> "worlds/world-" + stage.charAt(0);
        };
    }

    /**
     * Get the key of the tileset of the first layer of tiles.
     * 
     * @param level The level.
     * @return The key.
     */
    private static ResourceKey tileset(Level level)
    {
        for (final LevelLayer layer : level.layers())
        {
            if (layer instanceof final TileLayer tiles)
            {
                return tiles.tileset();
            }
        }
        throw new IllegalStateException("No tiles");
    }

    /**
     * Get the entry of the start.
     * 
     * @param level The level.
     * @return The entry.
     */
    private static LevelEntry start(Level level)
    {
        for (final LevelLayer layer : level.layers())
        {
            if (layer instanceof final ObjectLayer objects)
            {
                for (final LevelEntry entry : objects.entries())
                {
                    if (START.equals(entry.name()))
                    {
                        return entry;
                    }
                }
            }
        }
        throw new IllegalStateException("No start");
    }

    /**
     * Move the camera to a hero at another place, at once.
     * 
     * @param heroX The horizontal place of the hero, in pixels.
     * @param heroY The vertical place of the hero, in pixels from the top of the map.
     */
    void lookAt(int heroX, int heroY)
    {
        camera.startAtHero(heroX, heroY);
        camera.snap(view, margin);
    }

    /**
     * Draw a frame.
     * 
     * @return The pixels of the frame, ARGB.
     */
    int[] draw()
    {
        present();
        backend.capture(FrameSource.LOGICAL, pixels);
        return pixels;
    }

    /**
     * Measure the time of drawing a frame: the picture of the stage given to the renderer and presented, one step of
     * the effects between two frames.
     * 
     * @param frames The number of frames measured, after as many to warm up.
     * @return The mean time of a frame, in milliseconds.
     */
    double time(int frames)
    {
        for (int i = 0; i < frames; i++)
        {
            picture.step();
            present();
        }
        final long start = System.nanoTime();
        for (int i = 0; i < frames; i++)
        {
            picture.step();
            present();
        }
        return (System.nanoTime() - start) / 1.0E6 / frames;
    }

    /**
     * Draw a frame and present it.
     */
    private void present()
    {
        commands.clear();
        view.getView().render(commands, 1.0, (buffer, frame) -> picture.render(buffer, frame, hook));
        backend.present(commands);
    }

    /**
     * Get the view.
     * 
     * @return The view.
     */
    PlayerView getView()
    {
        return view;
    }

    /**
     * Write the last frame as a PNG file.
     * 
     * @param file The file.
     */
    void write(Path file)
    {
        final PixelBuffer buffer = new PixelBuffer(view.getWidth(), view.getHeight());
        buffer.setPixels(pixels);
        try (OutputStream output = Files.newOutputStream(file))
        {
            new PngEncoder().encode(buffer, output);
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    /**
     * Get the entries of the last frame.
     * 
     * @return The buffer.
     */
    CommandBuffer getCommands()
    {
        return commands;
    }

    /**
     * Get the picture.
     * 
     * @return The picture.
     */
    StagePicture getPicture()
    {
        return picture;
    }

    /**
     * Get the tiles of the stage.
     * 
     * @return The first map of the level.
     */
    TileMap getMap()
    {
        return maps.getLayers().getMaps().get(0);
    }

    /**
     * Get the resources.
     * 
     * @return The resources.
     */
    Resources getResources()
    {
        return resources;
    }

    /**
     * Get the images.
     * 
     * @return The images.
     */
    ImageCache getCache()
    {
        return cache;
    }

    /**
     * Get the sheets.
     * 
     * @return The sheets.
     */
    SheetGroup getGroup()
    {
        return group;
    }

    /**
     * Get the camera.
     * 
     * @return The camera.
     */
    StageCamera getCamera()
    {
        return camera;
    }

    @Override
    public void close()
    {
        picture.close();
        maps.getLayers().close();
        group.release();
    }
}
