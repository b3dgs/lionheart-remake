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
import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import javax.imageio.ImageIO;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngEncoder;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelEntry;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.level.LevelReader;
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
import com.b3dgs.lionheart.theme.ThemeGround;
import com.b3dgs.lionheart.theme.ThemeLayer;
import com.b3dgs.lionheart.theme.ThemeLayers;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Draw the start of a stage of the game in a view, with the renderer of the desktop, and capture the frame. The hero
 * stands at the entry {@code start} of the level; the camera starts as the original does.
 * 
 * <p>
 * Until the converter writes them in the theme files, the colours of the layers and of the ground are read here from
 * the palettes of their pictures (the colours of the indexes 1 and up).
 * </p>
 */
final class PictureRig implements AutoCloseable
{
    /** The resources of the game, in the folder of the module. */
    static final Path RESOURCES = Path.of("src", "main", "resources");
    /** Capacity of the buffer of the frame. */
    private static final int CAPACITY = 8192;
    /** Lines before their first line where the mountains of world 1 write their colours. */
    static final int WRITTEN_MOUNTAINS = 0;
    /** Lines before their first line where the far mountains of world 4 write their colours. */
    static final int WRITTEN_FAR = 2;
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
        super();

        this.hook = hook;

        final String world = "worlds/world-" + stage.charAt(0);
        final StageFile file = StageFile.load(resources, new ResourceKey(world + "/levels/" + stage + "/stage.json"));
        platform = new HeadlessPlatform(size.width(), size.height(), Game.display(), new Log().getSink());
        final Canvas canvas = new Canvas();
        platform.setCapability(AwtSurface.class, () -> canvas);
        backend = new AwtRenderBackend(platform);
        platform.attach(backend);
        cache = new ImageCache(resources, backend.getTextureStore());
        group = new SheetGroup(cache);
        final Level level = LevelReader.load(resources, file.level(), null, null);
        maps = LevelMaps.create(level, group, resources);
        final TileMap map = maps.getMaps().get(0);
        final ThemeParts parts = change.apply(withColors(ThemeParts.load(resources, file.theme()), world + "/theme/"));
        final int[] registers = PictureSetup.getTileRegisters(resources, tileset(level));
        view = new PlayerView(0, size);
        camera = new StageCamera(map.getWidth() * map.getTileWidth(), map.getHeight() * map.getTileHeight());
        final LevelEntry start = start(level);
        camera.startAtHero((int) Math.round(Scale.toPixels(start.x())),
                           (int) Math.round(Scale.toPixels(map.getHeight() - start.y())));
        camera.place(view, parts.hasTwoPlayfields() ? StageCamera.MARGIN_TWO : StageCamera.MARGIN_ONE, true);
        picture = new StagePicture(new PictureSetup(parts, world + "/theme/", map, registers, heroLine),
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
     * Give the layers and the ground the colours of the palettes of their pictures.
     * 
     * @param parts The theme.
     * @param folder The folder of the theme.
     * @return The theme with the colours.
     */
    static ThemeParts withColors(ThemeParts parts, String folder)
    {
        ThemeLayers layers = parts.layers();
        if (layers != null)
        {
            final List<ThemeLayer> list = new ArrayList<>();
            for (final ThemeLayer layer : layers.list())
            {
                if (layer.image() != null && layer.colors() == null && layer.playfield() == ThemeLayer.BACKGROUND)
                {
                    list.add(new ThemeLayer(layer.name(),
                                            layer.image(),
                                            layer.color(),
                                            layer.order(),
                                            layer.playfield(),
                                            layer.planes(),
                                            layer.place(),
                                            layer.bands(),
                                            layer.scroll(),
                                            palette(folder + layer.image(), layer.getColorCount()),
                                            written(layer.name()),
                                            layer.frames(),
                                            layer.follow()));
                }
                else
                {
                    list.add(layer);
                }
            }
            layers = new ThemeLayers(layers.horizon(), layers.counter(), List.copyOf(list));
        }
        ThemeGround ground = parts.ground();
        if (ground != null && ground.colors() == null)
        {
            ground = new ThemeGround(ground.image(),
                                     palette(folder + ground.image(), 3),
                                     0,
                                     ground.place(),
                                     ground.scroll(),
                                     ground.divisor(),
                                     ground.periods());
        }
        return new ThemeParts(parts.sky(),
                              parts.foreground(),
                              parts.background(),
                              parts.palette(),
                              layers,
                              ground,
                              parts.water(),
                              parts.light());
    }

    /**
     * Get the lines before its first line where a layer writes its colours (copper.md, "Second playfield: colours
     * and planes": the mountains of world 1 and the far mountains of world 4, the latter at the interrupt of
     * {@code h - 2}).
     * 
     * @param name The name of the layer.
     * @return The lines, -1 if it does not write them.
     */
    private static int written(String name)
    {
        if ("mountains".equals(name))
        {
            return WRITTEN_MOUNTAINS;
        }
        if ("mountains-far".equals(name))
        {
            return WRITTEN_FAR;
        }
        return -1;
    }

    /**
     * Read the colours of the indexes 1 and up of an indexed picture.
     * 
     * @param key The key of the picture.
     * @param count The number of colours.
     * @return The colours, {@code 0xRRGGBB}.
     */
    private static int[] palette(String key, int count)
    {
        try
        {
            final BufferedImage image = ImageIO.read(RESOURCES.resolve(key).toFile());
            final IndexColorModel model = (IndexColorModel) image.getColorModel();
            final int[] colors = new int[count];
            for (int i = 0; i < count; i++)
            {
                colors[i] = model.getRGB(i + 1) & 0xFFFFFF;
            }
            return colors;
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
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
     * Get the picture.
     * 
     * @return The picture.
     */
    StagePicture getPicture()
    {
        return picture;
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
        maps.close();
        group.release();
    }
}
