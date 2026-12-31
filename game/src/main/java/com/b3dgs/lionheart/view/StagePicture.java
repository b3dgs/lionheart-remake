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
import java.util.List;

import com.b3dgs.lionengine.composition.view.ViewFrame;
import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.theme.ThemeGroups;
import com.b3dgs.lionheart.theme.ThemeWater;
import com.b3dgs.lionheart.view.ambience.AmbienceDrawing;
import com.b3dgs.lionheart.view.ambience.AmbienceEar;

// CHECKSTYLE OFF: ClassFanOutComplexity|ClassDataAbstractionCoupling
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
 * waves: {@code scene.PlayDrawing} plugs the drawing of the hero and of the actors there),
 * {@link #LAYER_WAVES}, {@link #LAYER_FOREGROUND}, {@link #LAYER_AMBIENCE}. The ambience of the theme
 * (docs/remake/themes.md, "Ambience") is over the actors, the heroes and the waves, but for what it has behind the
 * tiles, after the second playfield. The objects drawn by the hook take the colours of the tiles of their line with
 * {@link #getObjectsPalette()}, in the tint of the actors if the theme has one.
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
 * A water of the remake may name its own pictures of waves ({@link ThemeWater#waves()}) and have bubbles
 * ({@link SurfaceBubbles}), drawn opaque at every step in the layer of the waves, after them.
 * </p>
 * 
 * <p>
 * The colours can slide to or from another theme (docs/remake/themes.md, "Slide between two themes"): from the picture
 * of a stage left ({@link #slideFrom(StagePicture, int, int)}), or to the theme of a part of the stage and back
 * ({@link PictureSetup#change()}, {@link #followHero(double)}).
 * </p>
 * 
 * <p>
 * Each step: {@link #step()} after the logic (the counters of the clouds, the parity of the sky and of the waves, the
 * water). Each frame, inside the renderer of the view: {@link #render(CommandBuffer, ViewFrame, PictureHook)}.
 * </p>
 */
public final class StagePicture implements AutoCloseable
// CHECKSTYLE ON: ClassFanOutComplexity|ClassDataAbstractionCoupling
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
    /** Layer of the ambience, over the whole scene: the actors, the heroes and the waves included. */
    public static final int LAYER_AMBIENCE = 8;
    /** Key of the pictures of the waves. */
    public static final ResourceKey WAVES_FILE = new ResourceKey("panel/waves.png");
    /** Width of a picture of the waves: their period on the map (camera-display.md, "What is drawn"). */
    public static final int WAVE_WIDTH = 32;
    /** Height of a picture of the waves (copper.md, "Water", "Surface"). */
    public static final int WAVE_HEIGHT = 16;
    /** Number of pictures of the waves (copper.md, "Water", "Surface"). */
    public static final int WAVE_PICTURES = 7;
    /**
     * Lines from the wave line of the map to the top of the waves (copper.md, "Water", "Surface"): they start at
     * {@code surface - 8}, the surface counted from the camera of the original, {@value StageCamera#TOP} lines above
     * the first line of the picture.
     */
    public static final int WAVE_TOP = 8;
    /** Mask of the colour of a pixel. */
    static final int RGB = 0xFFFFFF;
    /** Shift of the alpha of a pixel. */
    static final int ALPHA = 24;

    /** What the picture is drawn from. */
    private final PictureSetup setup;
    /** The view. */
    private final PlayerView view;
    /** The options. */
    private final PictureOptions options;
    /** What the theme draws. */
    private final ThemeScenery scenery;
    /** The lines of the picture. */
    private final Copper copper;
    /** The water, {@code null} if none. */
    private final WaterLevel water;
    /** Height of the map, in pixels. */
    private final int mapHeight;
    /** What the renderer was given, released at the end. */
    private final StageTextures given;
    /** Texture of the sky and its index map: the size of the view, every pixel of slot 1. */
    private final IndexedPicture sky;
    /** Line palette of the sky. */
    private final int skyPalette;
    /** Line palette of the tiles. */
    private final int foregroundPalette;
    /** Texture of the tileset, the colour 0 transparent, and its index map. */
    private final IndexedPicture tiles;
    /** The surface of the water, {@code null} without water. */
    private final WaterSurface surface;
    /** The camera of the view. */
    private final StageCamera camera;
    /** The lines the tiles are drawn higher than their place. */
    private int lift;
    /** The slide to or from another theme, {@code null} for none. */
    private ThemeSlide slide;
    /** The releases of what the renderer was given for the other theme, until it is no more drawn. */
    private final List<Runnable> held = new ArrayList<>();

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
        this(setup,
             view,
             camera,
             frameHeight,
             textures,
             options,
             line,
             read(setup, view, frameHeight, cache).makeAll(textures));

        if (setup.change() != null)
        {
            final ThemeScenery other = new ThemeScenery(setup.toChange(),
                                                        view,
                                                        options,
                                                        textures,
                                                        readChange(setup, view, frameHeight, cache).makeAll(textures));
            slide = new ThemeSlide(scenery, other, 0, 0, false);
            held.addAll(other.takeReleases());
        }
    }

    /**
     * Create the picture of a stage of a play for a view from what the renderer was given before.
     * 
     * @param setup What the picture is drawn from.
     * @param view The view of the player.
     * @param camera The camera of the view.
     * @param frameHeight The height of the logical frame: the palettes are by line of the frame.
     * @param textures The texture store of the renderer.
     * @param options The options of the picture.
     * @param line The line of the water of the play, {@code null} for a line of its own, stepped by the picture.
     * @param given What the renderer was given for the theme, the tileset and the view, all of it; closed with the
     *            picture.
     */
    public StagePicture(PictureSetup setup,
                        PlayerView view,
                        StageCamera camera,
                        int frameHeight,
                        TextureStore textures,
                        PictureOptions options,
                        WaterLine line,
                        StageTextures given)
    {
        super();

        this.setup = setup;
        this.view = view;
        this.camera = camera;
        this.options = options;
        this.given = given;
        final TileMap map = setup.map();
        mapHeight = map.getHeight() * map.getTileHeight();
        scenery = new ThemeScenery(setup, view, options, textures, given);
        copper = scenery.getCopper();
        water = createWater(line, view.getFarthest().height(), frameHeight);

        sky = given.getSky();
        skyPalette = given.getSkyPalette();
        foregroundPalette = given.getForegroundPalette();
        tiles = given.getTiles();
        surface = water == null ? null
                                : new WaterSurface(setup.parts().water(),
                                                   water,
                                                   given,
                                                   view,
                                                   options.flicker(),
                                                   map.getWidth() * map.getTileWidth());
    }

    /**
     * Read what the renderer is given for a picture.
     * 
     * @param setup What the picture is drawn from.
     * @param view The view of the player.
     * @param frameHeight The height of the logical frame.
     * @param cache The images of the scene.
     * @return What the renderer is given, none of it given yet.
     */
    private static StageTextures read(PictureSetup setup, PlayerView view, int frameHeight, ImageCache cache)
    {
        return new StageTextures(setup.parts(),
                                 setup.folder(),
                                 setup.map().getTileset().getSheet().getImage().copyToBuffer(),
                                 setup.tileRegisters(),
                                 view.getLargestDrawn(),
                                 frameHeight,
                                 key -> read(cache, key),
                                 setup.change() == null ? ThemeGroups.NONE : setup.change().parts().groups());
    }

    /**
     * Read what the renderer is given for the other theme of a stage, the tiles left to the picture.
     * 
     * @param setup What the picture is drawn from, with another theme.
     * @param view The view of the player.
     * @param frameHeight The height of the logical frame.
     * @param cache The images of the scene.
     * @return What the renderer is given, none of it given yet.
     */
    private static StageTextures readChange(PictureSetup setup, PlayerView view, int frameHeight, ImageCache cache)
    {
        return new StageTextures(setup.change().parts(),
                                 setup.change().folder(),
                                 null,
                                 setup.tileRegisters(),
                                 view.getLargestDrawn(),
                                 frameHeight,
                                 key -> read(cache, key));
    }

    /**
     * Read a picture.
     * 
     * @param cache The images.
     * @param key The key of the picture.
     * @return Its pixels.
     */
    private static PixelBuffer read(ImageCache cache, ResourceKey key)
    {
        final Image image = cache.load(key);
        try
        {
            return image.copyToBuffer();
        }
        finally
        {
            image.release();
        }
    }

    /**
     * Create the water of the picture, if the theme has some.
     * 
     * @param line The line of the water of the play, {@code null} for a line of its own.
     * @param lines The largest height of the view.
     * @param frameHeight The height of the logical frame.
     * @return The water, {@code null} without water in the theme.
     */
    private WaterLevel createWater(WaterLine line, int lines, int frameHeight)
    {
        final WaterLevel level;
        if (setup.parts().water() == null)
        {
            level = null;
        }
        else if (line == null)
        {
            level = new WaterLevel(setup.parts().water(), mapHeight, lines, frameHeight);
        }
        else
        {
            level = new WaterLevel(setup.parts().water(), line, lines, frameHeight);
        }
        return level;
    }

    /**
     * Move the effects by one step: the counters of the layers, the alternation of the sky, the water, its wobble and
     * its bubbles, the ambience
     * (the line of the water of a play is taken as the play stepped it). They are one step ahead of the rest
     * (camera-display.md, "Order"), so call it in the step before the picture, after the step of the play.
     */
    public void step()
    {
        if (water != null)
        {
            water.step();
        }
        if (surface != null)
        {
            surface.step();
        }
        final double top = water == null ? Double.NEGATIVE_INFINITY : (double) mapHeight - water.getLine() - WAVE_TOP;
        scenery.step(top);
        if (slide != null)
        {
            slide.step(top);
            if (setup.change() == null && slide.getPart() <= 0.0)
            {
                slide = null;
            }
        }
    }

    /**
     * Tell what the ambience did in the last step that is heard: the lightnings and the drops, nothing without the
     * ambience (docs/remake/sound.md, "Sounds of the ambience").
     * 
     * @param ear Hears it.
     */
    public void tellAmbience(AmbienceEar ear)
    {
        scenery.tellAmbience(ear);
        if (slide != null)
        {
            slide.tellAmbience(ear);
        }
    }

    /**
     * Slide the colours from those of the picture of the stage left, in {@value SlideSteps#STEPS} steps. That picture
     * is closed, its own slide ended.
     * 
     * @param left The picture of the stage left, drawn in the same view.
     * @param columns The columns of the map of that stage right of this map.
     * @param lines The lines of the map of that stage below the top of this map.
     * @return The releases of what the picture left held and that is no more drawn, one handle each; the others are
     *         given by {@link #takeLeft()} once the slide is ended.
     */
    public List<Runnable> slideFrom(StagePicture left, int columns, int lines)
    {
        scenery.keepAmbience(left.scenery);
        slide = new ThemeSlide(scenery, left.scenery, columns, lines, true);
        final List<Runnable> releases = left.takeReleases();
        if (slide.isDrawn())
        {
            held.addAll(releases);
            releases.clear();
        }
        return releases;
    }

    /**
     * Make the ambience before the picture is shown.
     */
    public void prepareAmbience()
    {
        scenery.prepareAmbience();
    }

    /**
     * Take the ambience out of the picture, to go on in the one that replaces it.
     * 
     * @return The ambience, {@code null} if none.
     */
    public AmbienceDrawing takeAmbience()
    {
        return scenery.takeAmbience();
    }

    /**
     * Go on with the ambience of the picture before, if the theme has the same: nothing of it jumps when the map or the
     * stage changes. Else it is closed.
     * 
     * @param before The ambience, {@code null} for none.
     */
    public void keepAmbience(AmbienceDrawing before)
    {
        if (before != null && !scenery.keepAmbience(before))
        {
            before.close();
        }
    }

    /**
     * Take the releases of what the picture of the stage left held, once the slide from it is ended.
     * 
     * @return The releases, one handle each, empty before or if there is none left.
     */
    public List<Runnable> takeLeft()
    {
        if (slide != null || held.isEmpty())
        {
            return List.of();
        }
        final List<Runnable> releases = List.copyOf(held);
        held.clear();
        return releases;
    }

    /**
     * Slide the colours, from the next step on, to the theme of the place of the hero, in a stage with another theme in
     * a part of it ({@link PictureSetup#change()}); nothing in the others.
     * 
     * @param x The middle of the hero, cells from the left of the level.
     */
    public void followHero(double x)
    {
        if (slide != null && setup.change() != null)
        {
            slide.setWanted(setup.change().change().isAt(x));
        }
    }

    /**
     * End the slide of the colours at once, as at a start or a restart.
     */
    public void settle()
    {
        if (slide != null)
        {
            slide.settle();
        }
    }

    /**
     * Get the part of the other theme in the colours.
     * 
     * @return The part, from 0, the theme of the stage alone, to 1, the other one alone.
     */
    public double getChange()
    {
        return slide == null ? 0.0 : slide.getPart();
    }

    /**
     * Draw the picture, inside the renderer of the view. Between two steps the tiles, the layers and the water are
     * placed from the column and the line of the view rounded as the sprites are ({@link PlayerView#getPixelLeft}),
     * so an object at rest stays on its tiles at every part of a step. The picture is drawn in the viewport of the
     * view widened by its guard columns ({@link PlayerView#getDrawnViewport()}), each column of the view moved right
     * by {@link PlayerView#getGuardLeft()}: the line scroll of the water shifts real pixels in at the edges.
     * 
     * @param commands The buffer of the frame, with the viewport of the view.
     * @param frame The frame of the view.
     * @param hook The drawing of the objects and of the hero.
     */
    public void render(CommandBuffer commands, ViewFrame frame, PictureHook hook)
    {
        commands.setViewport(view.getDrawnViewport());
        final int width = view.getDrawnWidth();
        final int height = view.getHeight();
        final int left = view.getPixelLeft(frame.getAlpha());
        final int top = mapHeight - view.getPixelTop(frame.getAlpha());
        scenery.compute(left, top, camera, water);
        final int frameLine = view.getFrameLine();
        scenery.fill(frameLine);
        if (slide != null)
        {
            slide.fill(frameLine);
        }
        renderFlash(frameLine, frame.getAlpha());
        scenery.update();

        commands.add(sky.texture(), 0, 0, width, height)
                .position(0, 0)
                .layer(LAYER_SKY)
                .raster(sky.indexMap(), skyPalette);
        renderLight(commands, frameLine);
        final boolean waveStep = water != null && (!options.flicker() || water.isWaveStep());
        final int wavesLine = getWavesLine(frame.getAlpha());
        final int backgroundEnd = waveStep && options.flicker() ? Math.clamp(wavesLine, 0, height) : height;
        renderPlayfield(commands, backgroundEnd);
        if (waveStep && !options.flicker())
        {
            surface.renderHalfBackground(commands, sky, skyPalette, Math.clamp(wavesLine, 0, height));
        }
        renderTiles(commands, left - view.getGuardLeft(), top + lift);
        hook.draw(commands, frame, LAYER_OBJECTS);
        hook.draw(commands, frame, LAYER_HERO);
        renderWobble(commands, frameLine);
        renderSurface(commands, left - view.getGuardLeft(), wavesLine, waveStep);
        scenery.renderAmbience(commands, frame.getAlpha(), foregroundPalette);
        if (slide != null)
        {
            slide.renderAmbience(commands, frame.getAlpha(), foregroundPalette);
        }
    }

    /**
     * Lighten the colours of the lines by the lightning of the ambience, if any.
     * 
     * @param frameLine The line of the frame of the first line of the view.
     * @param alpha The part of the step drawn, from 0 to 1.
     */
    private void renderFlash(int frameLine, double alpha)
    {
        if (slide == null)
        {
            final double part = scenery.getFlash(alpha);
            if (part > 0.0)
            {
                scenery.flash(frameLine, scenery, part);
            }
        }
        else
        {
            slide.flash(frameLine, alpha);
        }
    }

    /**
     * Draw the light behind the playfields, if any.
     * 
     * @param commands The buffer.
     * @param frameLine The line of the frame of the first line of the view.
     */
    private void renderLight(CommandBuffer commands, int frameLine)
    {
        if (slide == null)
        {
            scenery.renderLight(commands, frameLine, 1.0F);
        }
        else
        {
            slide.renderLight(commands, frameLine);
        }
    }

    /**
     * Draw the layers and the ground of the second playfield.
     * 
     * @param commands The buffer.
     * @param end The line of the view where they stop.
     */
    private void renderPlayfield(CommandBuffer commands, int end)
    {
        if (slide == null)
        {
            scenery.renderPlayfield(commands, end, 1.0F);
        }
        else
        {
            slide.renderPlayfield(commands, end);
        }
    }

    /**
     * Draw the surface of the water, if any, in front of the hero: its waves at the steps that show them, then its
     * bubbles.
     * 
     * @param commands The buffer.
     * @param left The left of the drawing, the view and its guard columns, in pixels of the map.
     * @param line The line of the view of the top of the waves.
     * @param waveStep {@code true} if the waves are shown.
     */
    private void renderSurface(CommandBuffer commands, int left, int line, boolean waveStep)
    {
        if (surface == null)
        {
            return;
        }
        if (waveStep)
        {
            surface.renderWaves(commands, left, line);
        }
        surface.renderBubbles(commands, left, line);
    }

    /**
     * Shift the lines under the surface drawn so far, up to the hero, by the wobble of the water.
     * 
     * @param commands The buffer.
     * @param frameLine The line of the frame of the first line of the view.
     */
    private void renderWobble(CommandBuffer commands, int frameLine)
    {
        if (hasWobble()
            && water.getWobble().fill(frameLine,
                                                    copper.getWaterLine(),
                                                    view.getHeight(),
                                                    view.getDensity()))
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
     * Draw the tiles in view, with the colours of their line.
     * 
     * @param commands The buffer.
     * @param left The left of the drawing, the view and its guard columns, in pixels of the map.
     * @param top The top of the tiles in view, in pixels of the map.
     */
    private void renderTiles(CommandBuffer commands, int left, int top)
    {
        final TileMap map = setup.map();
        final SpriteSheet sheet = map.getTileset().getSheet();
        final int size = map.getTileWidth();
        final int columns = map.getWidth();
        final int rows = map.getHeight();
        final int firstColumn = Math.max(0, Math.floorDiv(left, size));
        final int lastColumn = Math.min(columns - 1, Math.floorDiv(left + view.getDrawnWidth() - 1, size));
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
     * Draw the mount of the ride, the sprites of the layers of the playfield 0 (copper.md, "Parallax of the ride"),
     * on the layer of the hero: the part of each picture of the mount, placed from the hero by its {@code follow}.
     * Call it from the hook before the hero.
     * 
     * @param commands The buffer of the frame, with the viewport of the view.
     * @param heroColumn The column of the view of the middle of the hero.
     * @param mount The picture of the mount, 0 to 13.
     * @param offset The vertical offset of the mount, pixels, y downwards.
     */
    public void renderMount(CommandBuffer commands, int heroColumn, int mount, int offset)
    {
        scenery.getLayers().renderMount(commands, heroColumn, mount, offset);
    }

    /**
     * Tell whether the stage has a mount to draw: a layer of sprites with pictures (the ride).
     * 
     * @return {@code true} if a mount is drawn by {@link #renderMount(CommandBuffer, int, int, int)}.
     */
    public boolean hasMount()
    {
        return scenery.getLayers().hasMount();
    }

    /**
     * Set the lines the tiles are drawn higher than their place, from the next frame ({@link Hover#getLines()}).
     * 
     * @param lines The lines, 0 at rest.
     */
    public void setLift(int lines)
    {
        lift = lines;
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
     * Set the colours an actor writes to the registers of the map, from the next frame ({@link Copper#setWritten}): the
     * tiles, the layers and the objects drawn with {@link #getObjectsPalette()} take them.
     * 
     * @param colours The colours, the registers from 0, 12-bit words {@code 0xRGB}, empty for the colours of the stage.
     */
    public void setWritten(int[] colours)
    {
        copper.setWritten(colours);
    }

    /**
     * Set the steps of the play, from the next frame ({@link Copper#setSteps(long)}): the pulse of the theme.
     * 
     * @param steps The steps.
     */
    public void setSteps(long steps)
    {
        copper.setSteps(steps);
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
     * Get the line palette of the tiles.
     * 
     * @return The handle of the line palette, {@value Copper#FOREGROUND_COLORS} colours by line.
     */
    public int getForegroundPalette()
    {
        return foregroundPalette;
    }

    /**
     * Get the line palette of the objects: those drawn by the hook take it with their own index map.
     * 
     * @return The handle of the line palette, {@value Copper#FOREGROUND_COLORS} colours by line: the one of the tiles
     *         ({@link #getForegroundPalette()}) unless the theme tints them apart.
     */
    public int getObjectsPalette()
    {
        return given.getObjectsPalette();
    }

    /**
     * Get the colours of the line palette of the objects ({@link #getObjectsPalette()}), as drawn in this frame.
     * 
     * @return The colours, by line of the frame then by register from 1, {@code 0xRRGGBB}, to be read only.
     */
    public int[] getObjectsTable()
    {
        return given.getObjectsTable();
    }

    /**
     * Get the alternation of the sky: the key I toggles it.
     * 
     * @return The alternation.
     */
    public SkyAlternation getAlternation()
    {
        return scenery.getAlternation();
    }

    /**
     * Switch the alternation of the sky, as the key I does.
     */
    public void toggleAlternation()
    {
        scenery.getAlternation().toggle();
        if (slide != null)
        {
            slide.toggleAlternation();
        }
    }

    /**
     * Get the counters of the layers: a play gives those of the clouds to the next stage.
     * 
     * @return The counters.
     */
    public LayerCounters getCounters()
    {
        return scenery.getCounters();
    }

    /**
     * Get the line of the view of the top of the waves, {@value #WAVE_TOP} lines from the wave line of the map: from it
     * down the waves and the second playfield alternate (camera-display.md, "Alternating effects").
     * 
     * @param alpha The part of the step drawn, from 0 to 1.
     * @return The line of the view, the height of the view without water.
     */
    public int getWavesLine(double alpha)
    {
        if (water == null)
        {
            return view.getHeight();
        }
        return water.getLine() + WAVE_TOP - (mapHeight - view.getPixelTop(alpha));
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

    /**
     * Take the releases of what the renderer was given, one handle each: the picture is closed once all are run.
     * 
     * @return The releases, to run on the runtime thread.
     */
    public List<Runnable> takeReleases()
    {
        final List<Runnable> releases = scenery.takeReleases();
        releases.addAll(held);
        held.clear();
        return releases;
    }

    @Override
    public void close()
    {
        takeReleases().forEach(Runnable::run);
    }
}
