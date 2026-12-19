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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.composition.ViewFrame;
import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.actor.ground.WaterLine;
import com.b3dgs.lionheart.theme.ThemeBand;
import com.b3dgs.lionheart.theme.ThemeColor;
import com.b3dgs.lionheart.theme.ThemeGround;
import com.b3dgs.lionheart.theme.ThemeLayer;
import com.b3dgs.lionheart.theme.ThemeLight;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.theme.ThemePlace;
import com.b3dgs.lionheart.theme.ThemeWater;

// CHECKSTYLE OFF: ClassFanOutComplexity
/**
 * The picture of a stage in the view of a player: the sky, the light, the layers and the 2.5D ground of the second
 * playfield, the tiles, the objects and the hero given by a {@link PictureHook}, the waves, the foreground of the ride
 * (docs/reference/specs/camera-display.md, "Layers, from front to back"). The colours of each line are those of the
 * copper list of the original ({@link Copper}), given to the renderer as a palette by line of the screen: the pictures
 * keep the index of each pixel and each line takes its colours.
 * 
 * <p>
 * Layers of the frame, from the back: {@link #LAYER_SKY}, {@link #LAYER_LIGHT}, {@link #LAYER_BACKGROUND},
 * {@link #LAYER_TILES}, {@link #LAYER_OBJECTS} and {@link #LAYER_HERO} (drawn by the hook, between the tiles and the
 * waves: the batches of the hero and of the actors plug their drawing there without changing this class),
 * {@link #LAYER_WAVES}, {@link #LAYER_FOREGROUND}. The objects drawn by the hook take the colours of the tiles of their
 * line with {@link #getForegroundPalette()}.
 * </p>
 * 
 * <p>
 * Under the surface of a water that wobbles ({@link ThemeWater#wobble()}), the lines of the playfields, the objects
 * and the hero included, are shifted to the right by groups of {@value WaterWobble#GROUP_LINES} ({@link WaterWobble}):
 * a line scroll after the layer {@link #LAYER_HERO}. Each line of a sprite under the surface moves with the wobble of
 * its own line, as the tiles, and its lines above the surface do not move; the waves are not shifted.
 * </p>
 * 
 * <p>
 * Each step: {@link #step()} after the logic (the counters of the clouds, the parity of the sky and of the waves, the
 * water). Each frame, inside the renderer of the view: {@link #render(CommandBuffer, ViewFrame, PictureHook)}.
 * </p>
 */
public final class StagePicture implements AutoCloseable
// CHECKSTYLE ON: ClassFanOutComplexity
{
    /** Layer of the sky, colour 0 behind everything. */
    public static final int LAYER_SKY = 0;
    /** Layer of the light, behind the playfields. */
    public static final int LAYER_LIGHT = 1;
    /** Layer of the second playfield: the layers of the background and the 2.5D ground. */
    public static final int LAYER_BACKGROUND = 2;
    /** Layer of the tiles, and of the layers of the ride on the playfield of the tiles. */
    public static final int LAYER_TILES = 3;
    /** Layer of the objects: actors and shots, part of the playfield of the tiles. */
    public static final int LAYER_OBJECTS = 4;
    /** Layer of the hero, in front of the tiles and the objects. */
    public static final int LAYER_HERO = 5;
    /** Layer of the waves, in front of the hero. */
    public static final int LAYER_WAVES = 6;
    /** Layer of the foreground of the ride, in front of everything. */
    public static final int LAYER_FOREGROUND = 7;
    /** Key of the pictures of the waves. */
    public static final ResourceKey WAVES_FILE = new ResourceKey("panel/waves.png");
    /**
     * Height of the lower part of the mount at the offset 0, lines: {@code s} = 42 - offset, 41 to 46 (copper.md,
     * "Parallax of the ride"). The table 5179-5190 is not in the specs: inferred from its range and the offsets of the
     * mount (hero.md, "Ride, world 5"), TO BE DEFINED by a frame of the original.
     */
    public static final int MOUNT_LOWER = 42;
    /** Columns from {@code heroX} of the original to the middle of the hero (collisions.md: {@code heroX + 16}). */
    private static final int HERO_MIDDLE = 16;
    /** Width of a picture of the waves: their period on the map (camera-display.md, "What is drawn"). */
    public static final int WAVE_WIDTH = 32;
    /** Height of a picture of the waves (copper.md, "Water", "Surface"). */
    public static final int WAVE_HEIGHT = 16;
    /** Number of pictures of the waves. */
    public static final int WAVE_PICTURES = 7;
    /**
     * Lines from the wave line of the map to the top of the waves: they start at {@code surface - 8}, the surface
     * counted from the camera of the original, {@value StageCamera#TOP} lines above the first line of the picture.
     */
    public static final int WAVE_TOP = 8;
    /** Colours 1 to 3 of the pictures of the waves as converted: 164, 043, 021 (copper.md, "Surface"). */
    private static final int[] WAVE_SOURCES =
    {
        0x116644, 0x004433, 0x002211
    };
    /** Opacity of what the original shows one step out of two, without the option "original flicker" (V4). */
    private static final float MEAN = 0.5F;
    /** Mask of the colour of a pixel. */
    static final int RGB = 0xFFFFFF;
    /** Shift of the alpha of a pixel. */
    static final int ALPHA = 24;

    /** What the picture is drawn from. */
    private final PictureSetup setup;
    /** The theme. */
    private final ThemeParts parts;
    /** The view. */
    private final PlayerView view;
    /** The options. */
    private final PictureOptions options;
    /** The store of the textures. */
    private final TextureStore textures;
    /** The lines of the picture. */
    private final Copper copper;
    /** The counters of the layers. */
    private final LayerCounters counters;
    /** The alternation of the sky. */
    private final SkyAlternation alternation;
    /** The water, {@code null} if none. */
    private final WaterLevel water;
    /** Height of the map, in pixels. */
    private final int mapHeight;
    /** The handles created, released at the end. */
    private final List<Integer> handles = new ArrayList<>();
    /** Colour of the sky by line of the frame. */
    private final int[] skyTable;
    /** Colours of the tiles by line of the frame. */
    private final int[] foregroundTable;
    /** Colours of the second playfield by line of the frame. */
    private final int[] backgroundTable;
    /** Texture of the sky and its index map: the size of the view, every pixel of slot 1. */
    private final IndexedPicture sky;
    /** Line palette of the sky. */
    private final int skyPalette;
    /** Line palette of the tiles. */
    private final int foregroundPalette;
    /** Line palette of the second playfield. */
    private final int backgroundPalette;
    /** Texture of the tileset, the colour 0 transparent, and its index map. */
    private final IndexedPicture tiles;
    /** Picture of each layer, {@code null} for a plain colour or a sprite. */
    private final IndexedPicture[] layerPictures;
    /** Texture of each plain colour, 0 for none. */
    private final int[] plainTextures;
    /** Picture of the ground, {@code null} if none. */
    private final IndexedPicture ground;
    /** Picture of the light, {@code null} if none. */
    private final Paletted light;
    /** Picture of the waves, {@code null} without water. */
    private final Paletted waves;
    /** The camera of the view. */
    private final StageCamera camera;

    /**
     * Create the picture of a stage for a view.
     * 
     * @param setup What the picture is drawn from.
     * @param view The view of the player.
     * @param camera The camera of the view.
     * @param frameHeight The height of the logical frame: the palettes are by line of the frame.
     * @param cache The images of the scene.
     * @param textures The texture store of the renderer.
     * @param options The options of the picture.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a picture cannot be read.
     */
    public StagePicture(PictureSetup setup,
                        PlayerView view,
                        StageCamera camera,
                        int frameHeight,
                        ImageCache cache,
                        TextureStore textures,
                        PictureOptions options)
    {
        this(setup, view, camera, frameHeight, cache, textures, options, null);
    }

    /**
     * Create the picture of a stage of a play for a view: the water is the line of the play, stepped by the play
     * ({@link WaterLine}).
     * 
     * @param setup What the picture is drawn from.
     * @param view The view of the player.
     * @param camera The camera of the view.
     * @param frameHeight The height of the logical frame: the palettes are by line of the frame.
     * @param cache The images of the scene.
     * @param textures The texture store of the renderer.
     * @param options The options of the picture.
     * @param line The line of the water of the play, {@code null} for a line of its own, stepped by the picture.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a picture cannot be read.
     */
    public StagePicture(PictureSetup setup,
                        PlayerView view,
                        StageCamera camera,
                        int frameHeight,
                        ImageCache cache,
                        TextureStore textures,
                        PictureOptions options,
                        WaterLine line)
    {
        super();

        this.setup = setup;
        parts = setup.parts();
        this.view = view;
        this.camera = camera;
        this.options = options;
        this.textures = textures;
        final TileMap map = setup.map();
        mapHeight = map.getHeight() * map.getTileHeight();
        copper = new Copper(parts,
                            map.getWidth() * map.getTileWidth(),
                            mapHeight,
                            view.getWidth(),
                            view.getHeight(),
                            setup.heroLine());
        counters = new LayerCounters(parts.layers());
        alternation = new SkyAlternation(parts.sky().interlace());
        water = createWater(line, view.getHeight(), frameHeight);

        skyTable = new int[frameHeight];
        foregroundTable = new int[frameHeight * Copper.FOREGROUND_COLORS];
        backgroundTable = new int[frameHeight * Copper.BACKGROUND_COLORS];
        sky = createSky(view.getWidth(), view.getHeight());
        skyPalette = keep(textures.createLinePalette(1, frameHeight, skyTable));
        foregroundPalette = keep(textures.createLinePalette(Copper.FOREGROUND_COLORS, frameHeight, foregroundTable));
        backgroundPalette = keep(textures.createLinePalette(Copper.BACKGROUND_COLORS, frameHeight, backgroundTable));
        tiles = createTiles(map.getTileset().getSheet().getImage(), setup.tileRegisters());

        final int count = parts.layers() == null ? 0 : parts.layers().list().size();
        layerPictures = new IndexedPicture[count];
        plainTextures = new int[count];
        loadLayers(cache);
        ground = parts.ground() == null ? null : loadGround(cache, parts.ground());
        light = parts.light() == null ? null : createLight(cache, parts.light(), frameHeight);
        waves = water == null ? null : createWaves(cache, frameHeight);
    }

    /**
     * Create the water of the picture, if the theme has some.
     * 
     * @param line The line of the water of the play, {@code null} for a line of its own.
     * @param lines The height of the view.
     * @param frameHeight The height of the logical frame.
     * @return The water, {@code null} without water in the theme.
     */
    private WaterLevel createWater(WaterLine line, int lines, int frameHeight)
    {
        final WaterLevel level;
        if (parts.water() == null)
        {
            level = null;
        }
        else if (line == null)
        {
            level = new WaterLevel(parts.water(), mapHeight, lines, frameHeight);
        }
        else
        {
            level = new WaterLevel(parts.water(), line, lines, frameHeight);
        }
        return level;
    }

    /**
     * Load the picture of the ground.
     * 
     * @param cache The images.
     * @param theme The ground of the theme.
     * @return The picture.
     */
    private IndexedPicture loadGround(ImageCache cache, ThemeGround theme)
    {
        return load(cache, setup.folder() + theme.image(), theme.colors());
    }

    /**
     * Load the picture of the light and create its line palette, written each frame.
     * 
     * @param cache The images.
     * @param source The light of the theme.
     * @param frameHeight The height of the logical frame.
     * @return The picture and its palette.
     */
    private Paletted createLight(ImageCache cache, ThemeLight source, int frameHeight)
    {
        final int colors = source.sources().length;
        final IndexedPicture picture = load(cache, new ResourceKey(source.image()), source.sources(), colors);
        final int[] table = new int[frameHeight * colors];
        return new Paletted(picture, keep(textures.createLinePalette(colors, frameHeight, table)), table);
    }

    /**
     * Create the texture of the sky: the size of the view, every pixel of the slot 1.
     * 
     * @param width The width of the view.
     * @param height The height of the view.
     * @return The texture and its index map.
     */
    private IndexedPicture createSky(int width, int height)
    {
        final int[] white = new int[width * height];
        final byte[] ones = new byte[white.length];
        Arrays.fill(white, ThemeColor.OPAQUE | RGB);
        Arrays.fill(ones, (byte) 1);
        final int texture = keep(textures.create(width, height, white));
        final int indexMap = keep(textures.createIndexMap(0, 0, width, height, 1, ones));
        return new IndexedPicture(texture, indexMap, width, height);
    }

    /**
     * Create the texture of the tileset and its index map by the registers it was drawn with.
     * 
     * @param tiles The picture of the tileset.
     * @param registers The registers the tileset was drawn with.
     * @return The texture and its index map.
     */
    private IndexedPicture createTiles(Image tiles, int[] registers)
    {
        final int width = tiles.getWidth();
        final int height = tiles.getHeight();
        final int[] pixels = tiles.copyToBuffer().copyPixels();
        final byte[] slots = slotsOfRegisters(pixels, registers);
        final int texture = keep(textures.create(width, height, pixels));
        final int indexMap = keep(textures.createIndexMap(0, 0, width, height, Copper.FOREGROUND_COLORS, slots));
        return new IndexedPicture(texture, indexMap, width, height);
    }

    /**
     * Load the pictures of the layers, and the textures of their plain colours.
     * 
     * @param cache The images.
     */
    private void loadLayers(ImageCache cache)
    {
        for (int i = 0; i < layerPictures.length; i++)
        {
            final ThemeLayer layer = parts.layers().list().get(i);
            if (layer.image() == null)
            {
                plainTextures[i] = keep(textures.create(1, 1, new int[]
                {
                    ThemeColor.OPAQUE | layer.color()
                }));
            }
            else
            {
                final int[] colors = layer.playfield() == ThemeLayer.BACKGROUND ? layer.colors() : null;
                layerPictures[i] = load(cache, setup.folder() + layer.image(), colors);
            }
        }
    }

    /**
     * Load the pictures of the waves and create their line palette, the colours of the surface on every line.
     * 
     * @param cache The images.
     * @param frameHeight The height of the logical frame.
     * @return The pictures and their palette.
     */
    private Paletted createWaves(ImageCache cache, int frameHeight)
    {
        final IndexedPicture picture = load(cache, WAVES_FILE, WAVE_SOURCES, ThemeWater.SURFACE_COLORS);
        final int[] surface = new int[frameHeight * ThemeWater.SURFACE_COLORS];
        for (int i = 0; i < surface.length; i++)
        {
            surface[i] = parts.water().surface()[i % ThemeWater.SURFACE_COLORS];
        }
        final int palette = keep(textures.createLinePalette(ThemeWater.SURFACE_COLORS, frameHeight, surface));
        return new Paletted(picture, palette, surface);
    }

    /**
     * Load a picture of the second playfield and give it to the renderer.
     * 
     * @param cache The images.
     * @param path The path of the picture.
     * @param colors The colours of its indexes 1 and up, {@code 0xRRGGBB}, {@code null} to draw it as it is.
     * @return The picture.
     */
    private IndexedPicture load(ImageCache cache, String path, int[] colors)
    {
        return load(cache, new ResourceKey(path), colors, Copper.BACKGROUND_COLORS);
    }

    /**
     * Load a picture and give it to the renderer.
     * 
     * @param cache The images.
     * @param key The key of the picture.
     * @param colors The colours of its indexes 1 and up, {@code 0xRRGGBB}, {@code null} to draw it as it is.
     * @param count The number of colours of the line palette it is drawn with.
     * @return The picture.
     */
    private IndexedPicture load(ImageCache cache, ResourceKey key, int[] colors, int count)
    {
        final Image image = cache.load(key);
        try
        {
            final int[] pixels = image.copyToBuffer().copyPixels();
            int indexMap = 0;
            if (colors != null)
            {
                indexMap = keep(textures.createIndexMap(0,
                                                        0,
                                                        image.getWidth(),
                                                        image.getHeight(),
                                                        count,
                                                        slotsOfColors(pixels, colors)));
            }
            final int texture = keep(textures.create(image.getWidth(), image.getHeight(), pixels));
            return new IndexedPicture(texture, indexMap, image.getWidth(), image.getHeight());
        }
        finally
        {
            image.release();
        }
    }

    /**
     * Get the slots of the pixels of the tiles: the register of the palette the tileset was drawn with, the lowest of
     * the equal ones; 0 for a colour of no register. A pixel of the register 0 is made transparent: the playfields and
     * the sky behind it are seen (camera-display.md, "Layers, from front to back").
     * 
     * @param pixels The pixels of the tileset, ARGB, changed.
     * @param registers The registers the tileset was drawn with.
     * @return The slots, by row.
     */
    private static byte[] slotsOfRegisters(int[] pixels, int[] registers)
    {
        final byte[] slots = new byte[pixels.length];
        for (int i = 0; i < pixels.length; i++)
        {
            final int register = pixels[i] >>> ALPHA == 0 ? -1 : lowest(registers, pixels[i] & RGB);
            if (register == 0)
            {
                pixels[i] = 0;
            }
            slots[i] = (byte) Math.max(0, register);
        }
        return slots;
    }

    /**
     * Get the lowest register of a colour.
     * 
     * @param registers The registers.
     * @param rgb The colour, {@code 0xRRGGBB}.
     * @return The register, -1 if none.
     */
    static int lowest(int[] registers, int rgb)
    {
        int found = -1;
        for (int register = registers.length - 1; register >= 0; register--)
        {
            if (registers[register] == rgb)
            {
                found = register;
            }
        }
        return found;
    }

    /**
     * Get the slots of the pixels of a picture by its colours: the colour {@code k} of the list is the slot
     * {@code k + 1}. Any other pixel is of the index 0 of the picture, made transparent: the playfields and the sky
     * behind it are seen.
     * 
     * @param pixels The pixels of the picture, ARGB, changed.
     * @param colors The colours of the slots 1 and up, {@code 0xRRGGBB}.
     * @return The slots, by row.
     */
    private static byte[] slotsOfColors(int[] pixels, int[] colors)
    {
        final byte[] slots = new byte[pixels.length];
        for (int i = 0; i < pixels.length; i++)
        {
            final int slot;
            if (pixels[i] >>> ALPHA != 0)
            {
                slot = slotOf(colors, pixels[i] & RGB);
            }
            else
            {
                slot = 0;
            }
            if (slot == 0)
            {
                pixels[i] = 0;
            }
            slots[i] = (byte) slot;
        }
        return slots;
    }

    /**
     * Get the slot of a colour: its first index in the colours plus one.
     * 
     * @param colors The colours, {@code 0xRRGGBB}.
     * @param rgb The colour, {@code 0xRRGGBB}.
     * @return The slot, 0 when the colour is not in the colours.
     */
    private static int slotOf(int[] colors, int rgb)
    {
        for (int i = 0; i < colors.length; i++)
        {
            if (colors[i] == rgb)
            {
                return i + 1;
            }
        }
        return 0;
    }

    /**
     * Keep a handle to release it at the end.
     * 
     * @param handle The handle.
     * @return The handle.
     */
    private int keep(int handle)
    {
        handles.add(Integer.valueOf(handle));
        return handle;
    }

    /**
     * Move the effects by one step: the counters of the layers, the alternation of the sky, the water and its wobble
     * (the line of the water of a play is taken as the play stepped it). They are one step ahead of the rest
     * (camera-display.md, "Order"), so call it in the step before the picture, after the step of the play.
     */
    public void step()
    {
        counters.step();
        alternation.step();
        if (water != null)
        {
            water.step();
        }
    }

    /**
     * Draw the picture, inside the renderer of the view. Between two steps the tiles, the layers and the water are
     * placed from the column and the line of the view rounded as the sprites are ({@link PlayerView#getPixelLeft}),
     * so an object at rest stays on its tiles at every part of a step.
     * 
     * @param commands The buffer of the frame, with the viewport of the view.
     * @param frame The frame of the view.
     * @param hook The drawing of the objects and of the hero.
     */
    public void render(CommandBuffer commands, ViewFrame frame, PictureHook hook)
    {
        final int width = view.getWidth();
        final int height = view.getHeight();
        final int left = view.getPixelLeft(frame.getAlpha());
        final int top = mapHeight - view.getPixelTop(frame.getAlpha());
        copper.compute(left,
                       top,
                       StageCamera.getOriginX(view),
                       camera.getOriginY(view),
                       alternation.getShown(options.flicker()),
                       counters,
                       water);
        final int frameLine = frame.getViewport().y();
        copper.copyTo(frameLine, skyTable, foregroundTable, backgroundTable);
        textures.update(skyPalette);
        textures.update(foregroundPalette);
        textures.update(backgroundPalette);

        commands.add(sky.texture(), 0, 0, width, height)
                .position(0, 0)
                .layer(LAYER_SKY)
                .raster(sky.indexMap(), skyPalette);
        renderLight(commands, frameLine, width);
        final boolean waveStep = water != null && (!options.flicker() || water.isWaveStep());
        final int wavesLine = water == null ? height : water.getLine() + WAVE_TOP - top;
        final int backgroundEnd = waveStep && options.flicker() ? Math.clamp(wavesLine, 0, height) : height;
        renderLayers(commands, backgroundEnd);
        renderGround(commands, backgroundEnd);
        if (waveStep && !options.flicker())
        {
            renderHalfBackground(commands, Math.clamp(wavesLine, 0, height));
        }
        renderTiles(commands, left, top);
        hook.draw(commands, frame, LAYER_OBJECTS);
        hook.draw(commands, frame, LAYER_HERO);
        renderWobble(commands, frameLine);
        if (waveStep)
        {
            renderWaves(commands, left, wavesLine);
        }
    }

    /**
     * Shift the lines under the surface drawn so far, up to the hero, by the wobble of the water.
     * 
     * @param commands The buffer.
     * @param frameLine The line of the frame of the first line of the view.
     */
    private void renderWobble(CommandBuffer commands, int frameLine)
    {
        if (hasWobble() && water.getWobble().fill(frameLine, copper.getWaterLine(), view.getHeight()))
        {
            water.getWobble().render(commands, LAYER_HERO);
        }
    }

    /**
     * Tell if the water wobbles.
     * 
     * @return {@code true} if the stage has water and it wobbles.
     */
    private boolean hasWobble()
    {
        return water != null && water.getWobble() != null;
    }

    /**
     * Get the shift of a line of the view by the wobble of the water, as computed by the last frame.
     * 
     * @param line The line of the view.
     * @return The shift to the right in pixels: 0 above the water or without wobble, else the value of the group of
     *         {@value WaterWobble#GROUP_LINES} lines of the line, counted from the first line under the surface.
     */
    public int getWobble(int line)
    {
        return hasWobble() ? water.getWobble().getShift(line, copper.getWaterLine()) : 0;
    }

    /**
     * Draw the light: its colours are those of the sky shifted down, the colour of the sky shown, the mean in the
     * modern mode (copper.md, "Moon"; camera-display.md, "Modern mode"). It is fixed on the screen: at the same
     * distance from the middle of the view as in the view of the original (copper.md, "Position": the middle of the
     * moon 45 pixels right of the middle), whatever the camera and its limits; vertically it follows the sky.
     * 
     * @param commands The buffer.
     * @param frameLine The line of the frame of the first line of the view.
     * @param width The width of the view.
     */
    private void renderLight(CommandBuffer commands, int frameLine, int width)
    {
        if (light == null)
        {
            return;
        }
        final ThemeLight source = parts.light();
        final int line = source.line() + copper.getShiftY();
        final int colors = source.sources().length;
        final int entry = Copper.SKY_LINE - copper.getHorizon();
        final IndexedPicture picture = light.picture();
        for (int j = 0; j < picture.height(); j++)
        {
            final int row = frameLine + line + j;
            if (row >= 0 && row < skyTable.length)
            {
                for (int k = 0; k < colors; k++)
                {
                    light.table()[row * colors + k] = parts.sky().color(entry + source.offsets()[k] + j,
                                                                     alternation.getShown(options.flicker()));
                }
            }
        }
        textures.update(light.palette());
        final int x = getLightX(source, width);
        commands.add(picture.texture(), 0, 0, picture.width(), picture.height())
                .position((float) x, (float) line)
                .layer(LAYER_LIGHT)
                .raster(picture.indexMap(), light.palette());
    }

    /**
     * Get the column of the view of the left side of the light, fixed on the screen: its column in the picture of the
     * original, moved by half the columns the view adds to the original (copper.md, "Position").
     * 
     * @param light The light of the theme.
     * @param width The width of the view.
     * @return The column of the view.
     */
    public static int getLightX(ThemeLight light, int width)
    {
        return light.x() + Math.floorDiv(width - PlayerView.ORIGINAL_WIDTH, 2);
    }

    /**
     * Draw the layers, from the farthest.
     * 
     * @param commands The buffer.
     * @param backgroundEnd The line of the view where the second playfield stops.
     */
    private void renderLayers(CommandBuffer commands, int backgroundEnd)
    {
        if (parts.layers() == null)
        {
            return;
        }
        final List<ThemeLayer> list = parts.layers().list();
        final int shiftY = copper.getShiftY();
        for (int i = 0; i < list.size(); i++)
        {
            final ThemeLayer layer = list.get(i);
            if (layer.playfield() != 0)
            {
                renderLayerOf(commands, layer, i, backgroundEnd, shiftY);
            }
        }
    }

    /**
     * Draw one layer of a playfield.
     * 
     * @param commands The buffer.
     * @param layer The layer.
     * @param i The index of the layer.
     * @param backgroundEnd The line of the view where the second playfield stops.
     * @param shiftY The vertical shift of the copper.
     */
    private void renderLayerOf(CommandBuffer commands, ThemeLayer layer, int i, int backgroundEnd, int shiftY)
    {
        final int depth = getLayer(layer);
        final int end = depth == LAYER_BACKGROUND ? backgroundEnd : view.getHeight();
        final int first = Math.max(0, copper.getFirst(i) + shiftY);
        final int last = Math.min(end, copper.getEnd(i) + shiftY);
        if (plainTextures[i] != 0)
        {
            if (last > first)
            {
                final int lines = last - first;
                commands.add(plainTextures[i], 0, 0, 1, 1)
                        .position(0, (float) first)
                        .scale((float) view.getWidth(), (float) lines)
                        .layer(depth);
            }
        }
        else if (layerPictures[i] != null)
        {
            if (layer.bands().isEmpty())
            {
                renderLayer(commands, i, first, last, depth);
            }
            else
            {
                renderBands(commands, i, end, depth);
            }
        }
    }

    /**
     * Draw the mount of the ride, the sprites of the layers of the playfield 0 (copper.md, "Parallax of the ride"),
     * on the layer of the hero: the part of each picture of the mount, placed from the hero by its {@code follow},
     * from the line of its layer minus the height {@code s} of the lower part ({@link #MOUNT_LOWER} minus the offset
     * of the mount), {@code s} lines at most. Call it from the hook before the hero.
     * 
     * @param commands The buffer of the frame, with the viewport of the view.
     * @param heroColumn The column of the view of the middle of the hero.
     * @param mount The picture of the mount, 0 to 13.
     * @param offset The vertical offset of the mount, pixels, y downwards.
     */
    public void renderMount(CommandBuffer commands, int heroColumn, int mount, int offset)
    {
        if (parts.layers() == null)
        {
            return;
        }
        final int lower = MOUNT_LOWER - offset;
        final List<ThemeLayer> list = parts.layers().list();
        for (int i = 0; i < list.size(); i++)
        {
            final ThemeLayer layer = list.get(i);
            final IndexedPicture image = layerPictures[i];
            if (layer.playfield() == 0 && layer.frames() > 0 && image != null)
            {
                final int width = image.width() / layer.frames();
                final int rows = Math.min(image.height(), lower);
                final int line = copper.getFirst(i) + copper.getShiftY() - lower;
                final int left = heroColumn - HERO_MIDDLE + layer.follow();
                commands.add(image.texture(), Math.floorMod(mount, layer.frames()) * width, 0, width, rows)
                        .position((float) left, (float) line)
                        .layer(LAYER_HERO);
            }
        }
    }

    /**
     * Tell whether the stage has a mount to draw: a layer of sprites with pictures (the ride).
     * 
     * @return {@code true} if a mount is drawn by {@link #renderMount(CommandBuffer, int, int, int)}.
     */
    public boolean hasMount()
    {
        boolean found = false;
        if (parts.layers() != null)
        {
            for (final ThemeLayer layer : parts.layers().list())
            {
                found |= layer.playfield() == 0 && layer.frames() > 0;
            }
        }
        return found;
    }

    /**
     * Get the layer of the frame of a layer of the theme.
     * 
     * @param layer The layer of the theme.
     * @return The layer of the frame.
     */
    private static int getLayer(ThemeLayer layer)
    {
        if (ThemePlace.RIDE_FOREGROUND.equals(layer.place().anchor()))
        {
            return LAYER_FOREGROUND;
        }
        return layer.playfield() == ThemeLayer.BACKGROUND ? LAYER_BACKGROUND : LAYER_TILES;
    }

    /**
     * Draw a layer moved by its scroll.
     * 
     * @param commands The buffer.
     * @param index The index of the layer.
     * @param first The first line of the view.
     * @param last The line of the view after the last one.
     * @param depth The layer of the frame.
     */
    private void renderLayer(CommandBuffer commands, int index, int first, int last, int depth)
    {
        final ThemeLayer layer = parts.layers().list().get(index);
        final IndexedPicture image = layerPictures[index];
        final int shiftY = copper.getShiftY();
        final int x = layer.scroll().position(copper.getLayersX()) + layer.scroll().origin();
        final int rowFirst;
        if (layer.place().bottom())
        {
            rowFirst = image.height() - (copper.getEnd(index) + shiftY - first);
        }
        else
        {
            rowFirst = first - (copper.getFirst(index) + shiftY);
        }
        final int start = Math.max(first, first - rowFirst);
        final int stop = Math.min(last, first - rowFirst + image.height());
        if (stop > start)
        {
            renderRows(commands, image, x, rowFirst + start - first, start, stop - start, depth);
        }
    }

    /**
     * Draw the bands of clouds, stacked upward from the first line of the layer.
     * 
     * @param commands The buffer.
     * @param index The index of the layer.
     * @param end The line of the view where the layer stops.
     * @param depth The layer of the frame.
     */
    private void renderBands(CommandBuffer commands, int index, int end, int depth)
    {
        final ThemeLayer layer = parts.layers().list().get(index);
        final IndexedPicture image = layerPictures[index];
        int bottom = copper.getEnd(index) + copper.getShiftY();
        for (int j = 0; j < layer.bands().size(); j++)
        {
            final ThemeBand band = layer.bands().get(j);
            final int bandTop = bottom - band.lines();
            final int start = Math.max(0, bandTop);
            final int stop = Math.min(end, bottom);
            if (stop > start)
            {
                final int x = counters.getBand(index, j) + band.origin();
                renderWrapped(commands,
                              image,
                              Math.floorMod(x - copper.getShiftX(), band.wrap()),
                              band.wrap(),
                              band.row() + start - bandTop,
                              start,
                              stop - start,
                              depth);
            }
            bottom = bandTop;
        }
    }

    /**
     * Draw the 2.5D ground: each line moved by its own period (copper.md, "Marsh and lava").
     * 
     * @param commands The buffer.
     * @param end The line of the view where the second playfield stops.
     */
    private void renderGround(CommandBuffer commands, int end)
    {
        if (ground == null)
        {
            return;
        }
        final ThemeGround theme = parts.ground();
        final int index = parts.layers() == null ? 0 : parts.layers().list().size();
        final int first = copper.getFirst(index) + copper.getShiftY();
        final int last = options.groundContinued() ? end : Math.min(end, copper.getEnd(index) + copper.getShiftY());
        final int d = theme.scroll().position(copper.getLayersX());
        final int width = ground.width();
        for (int line = Math.max(0, first); line < last; line++)
        {
            final int n = line - first;
            final int x = theme.period(n) * d / theme.divisor() + theme.scroll().origin();
            final int repeat = getGroundRepeat(theme.period(n), width);
            renderGroundLine(commands, x, repeat, Math.min(n, ground.height() - 1), line);
        }
    }

    /**
     * Get the columns after which a line of the 2.5D ground repeats: {@code period[n] / 2} (copper.md, "Marsh and
     * lava": "The picture repeats every period[n] / 2 pixels on the line n"), at least 1 and at most the width of the
     * picture.
     * 
     * @param period The period of the line, {@code period[n]}.
     * @param width The width of the picture.
     * @return The columns of the repetition.
     */
    public static int getGroundRepeat(int period, int width)
    {
        return Math.clamp(period / 2, 1, Math.max(1, width));
    }

    /**
     * Get the column of a line of the 2.5D ground shown at the column 0 of the view. The original shows the column
     * {@code x} at its column 0 and never reads left of the picture; a wider view starts {@code shiftX} columns left of
     * it, which is the same picture one or more repetitions of the line further right.
     * 
     * @param x The column of the picture at the column 0 of the picture of the original.
     * @param shiftX The columns of the view left of the picture of the original.
     * @param repeat The columns after which the line repeats ({@link #getGroundRepeat(int, int)}).
     * @return The column of the picture, {@code x - shiftX} when it is not negative.
     */
    public static int getGroundStart(int x, int shiftX, int repeat)
    {
        final int start = x - shiftX;
        return start >= 0 ? start : Math.floorMod(start, repeat);
    }

    /**
     * Draw rows of a picture across the view, repeated by its width.
     * 
     * @param commands The buffer.
     * @param image The picture.
     * @param x The column of the picture at the column 0 of the picture of the original.
     * @param row The first row of the picture.
     * @param line The first line of the view.
     * @param rows The number of rows.
     * @param depth The layer of the frame.
     */
    private void renderRows(CommandBuffer commands,
                            IndexedPicture image,
                            int x,
                            int row,
                            int line,
                            int rows,
                            int depth)
    {
        final int width = image.width();
        renderWrapped(commands,
                      image,
                      Math.floorMod(x - copper.getShiftX(), width),
                      width,
                      row,
                      line,
                      rows,
                      depth);
    }

    /**
     * Draw rows of the first columns of a picture across the view, repeated by a width.
     * 
     * @param commands The buffer.
     * @param image The picture.
     * @param start The column of the picture at the column 0 of the view, from 0 to the wrap excluded.
     * @param wrap The columns repeated.
     * @param row The first row of the picture.
     * @param line The first line of the view.
     * @param rows The number of rows.
     * @param depth The layer of the frame.
     */
    private void renderWrapped(CommandBuffer commands,
                               IndexedPicture image,
                               int start,
                               int wrap,
                               int row,
                               int line,
                               int rows,
                               int depth)
    {
        final int width = view.getWidth();
        int column = 0;
        int source = start;
        while (column < width)
        {
            final int length = Math.min(wrap - source, width - column);
            commands.add(image.texture(), source, row, length, rows)
                    .position((float) column, (float) line)
                    .layer(depth);
            if (image.indexMap() != 0)
            {
                commands.raster(image.indexMap(), backgroundPalette);
            }
            column += length;
            source = 0;
        }
    }

    /**
     * Draw one line of the 2.5D ground across the view. The columns of the picture of the original are drawn from
     * {@code x}, as the original does; the columns of a wider view left of them come from one or more repetitions of
     * the line further right ({@link #getGroundStart(int, int, int)}); after the last column of the picture, the line
     * goes on from the column one or more repetitions back.
     * 
     * @param commands The buffer.
     * @param x The column of the picture at the column 0 of the picture of the original.
     * @param repeat The columns after which the line repeats ({@link #getGroundRepeat(int, int)}).
     * @param row The row of the picture.
     * @param line The line of the view.
     */
    private void renderGroundLine(CommandBuffer commands, int x, int repeat, int row, int line)
    {
        final int width = view.getWidth();
        final int pictureWidth = ground.width();
        final int start = x - copper.getShiftX();
        int column = 0;
        int source = start;
        if (start < 0)
        {
            column = Math.min(-start, width);
            renderGroundSpan(commands, getGroundStart(x, copper.getShiftX(), repeat), row, 0, line, column);
            source = 0;
        }
        while (column < width)
        {
            final int length = Math.min(pictureWidth - source, width - column);
            if (length > 0)
            {
                renderGroundSpan(commands, source, row, column, line, length);
                column += length;
            }
            source = pictureWidth % repeat;
        }
    }

    /**
     * Draw columns of a row of the 2.5D ground at a place of the view.
     * 
     * @param commands The buffer.
     * @param source The first column of the picture.
     * @param row The row of the picture.
     * @param column The column of the view.
     * @param line The line of the view.
     * @param length The number of columns.
     */
    private void renderGroundSpan(CommandBuffer commands, int source, int row, int column, int line, int length)
    {
        commands.add(ground.texture(), source, row, length, 1)
                .position((float) column, (float) line)
                .layer(LAYER_BACKGROUND);
        if (ground.indexMap() != 0)
        {
            commands.raster(ground.indexMap(), backgroundPalette);
        }
    }

    /**
     * Draw the tiles in view, with the colours of their line.
     * 
     * @param commands The buffer.
     * @param left The left of the view, in pixels of the map.
     * @param top The top of the view, in pixels of the map.
     */
    private void renderTiles(CommandBuffer commands, int left, int top)
    {
        final TileMap map = setup.map();
        final SpriteSheet sheet = map.getTileset().getSheet();
        final int size = map.getTileWidth();
        final int columns = map.getWidth();
        final int rows = map.getHeight();
        final int firstColumn = Math.max(0, Math.floorDiv(left, size));
        final int lastColumn = Math.min(columns - 1, Math.floorDiv(left + view.getWidth() - 1, size));
        final int firstRow = Math.max(0, Math.floorDiv(top, size));
        final int lastRow = Math.min(rows - 1, Math.floorDiv(top + view.getHeight() - 1, size));
        for (int row = firstRow; row <= lastRow; row++)
        {
            final int ty = rows - 1 - row;
            for (int column = firstColumn; column <= lastColumn; column++)
            {
                final int tile = map.get(column, ty);
                if (tile != TileMap.EMPTY)
                {
                    final int x = column * size - left;
                    final int y = row * size - top;
                    commands.add(tiles.texture(),
                                 sheet.getCellX(tile),
                                 sheet.getCellY(tile),
                                 size,
                                 size)
                            .position((float) x, (float) y)
                            .layer(LAYER_TILES)
                            .raster(tiles.indexMap(), foregroundPalette);
                }
            }
        }
    }

    /**
     * Show the second playfield at half opacity from the top of the waves down, without the option "original flicker"
     * (camera-display.md, "Alternating effects": the mean of the step with the playfield and of the step without it):
     * the colour 0 of each line, the sky, drawn over it at half opacity, behind the tiles.
     * 
     * @param commands The buffer.
     * @param line The line of the view of the top of the waves.
     */
    private void renderHalfBackground(CommandBuffer commands, int line)
    {
        final int lines = view.getHeight() - line;
        if (lines > 0)
        {
            commands.add(sky.texture(), 0, line, view.getWidth(), lines)
                    .position(0, (float) line)
                    .alpha(MEAN)
                    .layer(LAYER_BACKGROUND)
                    .raster(sky.indexMap(), skyPalette);
        }
    }

    /**
     * Draw the waves: pictures fixed to the map, from {@code surface - 8} (copper.md, "Water").
     * 
     * @param commands The buffer.
     * @param left The left of the view, in pixels of the map.
     * @param line The line of the view of the top of the waves.
     */
    private void renderWaves(CommandBuffer commands, int left, int line)
    {
        if (line >= view.getHeight() || line + WAVE_HEIGHT <= 0)
        {
            return;
        }
        final int picture = water.getCounter() / WaterLevel.WAVE_SPEED / parts.water().steps() % WAVE_PICTURES;
        final float alpha = options.flicker() ? 1.0F : MEAN;
        for (int x = -Math.floorMod(left, WAVE_WIDTH); x < view.getWidth(); x += WAVE_WIDTH)
        {
            commands.add(waves.picture().texture(), 0, picture * WAVE_HEIGHT, WAVE_WIDTH, WAVE_HEIGHT)
                    .position((float) x, (float) line)
                    .alpha(alpha)
                    .layer(LAYER_WAVES)
                    .raster(waves.picture().indexMap(), waves.palette());
        }
    }

    /**
     * Set the first line of the hero in the picture of the original, from the next frame: the line of a boss part once
     * switched ({@link Copper#setHeroStart(int)}).
     * 
     * @param line The line, {@value Copper#HERO_LINE} by default.
     */
    public void setHeroLine(int line)
    {
        copper.setHeroStart(line);
    }

    /**
     * Get the lines of the picture.
     * 
     * @return The lines, as computed by the last frame.
     */
    public Copper getCopper()
    {
        return copper;
    }

    /**
     * Get the line palette of the tiles: the objects drawn by the hook take it with their own index map.
     * 
     * @return The handle of the line palette, {@value Copper#FOREGROUND_COLORS} colours by line.
     */
    public int getForegroundPalette()
    {
        return foregroundPalette;
    }

    /**
     * Get the alternation of the sky: the key I toggles it.
     * 
     * @return The alternation.
     */
    public SkyAlternation getAlternation()
    {
        return alternation;
    }

    /**
     * Get the counters of the layers: a play gives those of the clouds to the next stage.
     * 
     * @return The counters.
     */
    public LayerCounters getCounters()
    {
        return counters;
    }

    /**
     * Get the water.
     * 
     * @return The water, {@code null} if the stage has none.
     */
    public WaterLevel getWater()
    {
        return water;
    }

    @Override
    public void close()
    {
        for (final Integer handle : handles)
        {
            textures.release(handle.intValue());
        }
        handles.clear();
    }

    /**
     * A picture drawn with a line palette that the picture owns.
     * 
     * @param picture The picture.
     * @param palette The handle of the line palette.
     * @param table The colours of the palette, by line of the frame.
     */
    private record Paletted(IndexedPicture picture, int palette, int[] table)
    {
        @Override
        public boolean equals(Object object)
        {
            return object instanceof Paletted other && Arrays.deepEquals(components(), other.components());
        }

        @Override
        public int hashCode()
        {
            return Arrays.deepHashCode(components());
        }

        @Override
        public String toString()
        {
            return "Paletted[picture=" + picture + ", palette=" + palette + ", table=" + Arrays.toString(table) + "]";
        }

        /**
         * Get the components, compared and hashed with the content of their arrays.
         * 
         * @return The components.
         */
        private Object[] components()
        {
            return new Object[]
            {
                picture,
                Integer.valueOf(palette),
                table
            };
        }
    }
}
