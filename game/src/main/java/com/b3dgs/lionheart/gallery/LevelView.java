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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.graphics.ImageDecodingException;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.theme.ThemeFile;

/**
 * A level: the sky of the theme of its stage, its tile layers scrolled to and fro, and the first frames of some
 * sprites of its world on the ground of the frame. The camera follows the height of the ground.
 */
final class LevelView implements View
{
    /** Speed of the camera, in pixels per second. */
    static final double SPEED = 48.0;
    /** Number of sprites shown. */
    static final int MAX_SPRITES = 6;
    /** Largest width of the sprites shown, in pixels. */
    private static final int MAX_WIDTH = 48;
    /** Margin of the objects asked for around the view, in tiles. */
    private static final int MARGIN = 4;
    /** Share of the lag of the camera on the height wanted, per step. */
    private static final double EASE = 0.1;
    /** Share of the height of the frame under the mean height of the objects. */
    private static final double VIEW_BELOW = 0.5;
    /** Distance of the sprites from the bottom of the frame, in pixels. */
    private static final int FLOOR = 24;

    /** The name of the file. */
    private final String name;
    /** The sheets of the tilesets. */
    private final SheetGroup group;
    /** The tile maps, in layer order. */
    private final LevelMaps maps;
    /** The level. */
    private final Level level;
    /** The sky, {@code null} if the stage has no theme. */
    private final Sky sky;
    /** The sprites of the world. */
    private final List<SpriteView> sprites = new ArrayList<>();
    /** The places of the objects, in tiles: the horizontal ones, then the vertical ones. */
    private final double[][] places;
    /** The width of the level, in pixels. */
    private final int pixelWidth;
    /** The height of the level, in pixels. */
    private final int pixelHeight;
    /** The width of the frame, in pixels. */
    private final int viewWidth;
    /** The height of the frame, in pixels. */
    private final int viewHeight;
    /** The time spent, in seconds. */
    private double time;
    /** The horizontal place of the camera, in pixels from the left. */
    private double cameraX;
    /** The vertical place of the camera, in pixels from the bottom. */
    private double cameraY;

    /**
     * Load the level.
     * 
     * @param canvas The canvas of the gallery.
     * @param key The key of the level file.
     * @param sheets The sprite sheets of the gallery: the first of the world of the level are shown.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is refused.
     */
    LevelView(Canvas canvas, ResourceKey key, List<ResourceKey> sheets)
    {
        super();

        name = key.path();
        level = new LevelLoader(canvas.resources()).load(key);
        group = new SheetGroup(canvas.cache());
        final LevelMaps created;
        boolean done = false;
        try
        {
            created = LevelMaps.create(level, group, canvas.resources());
            done = true;
        }
        finally
        {
            if (!done)
            {
                group.release();
            }
        }
        maps = created;
        int width = 0;
        int height = 0;
        for (final TileMap map : maps.getLayers().getMaps())
        {
            map.setLayer(Canvas.LAYER_TILES);
            width = Math.max(width, map.getWidth() * map.getTileWidth());
            height = Math.max(height, map.getHeight() * map.getTileHeight());
        }
        pixelWidth = width;
        pixelHeight = height;
        places = readPlaces(canvas, key);
        sky = readSky(canvas, key);
        addSprites(canvas, key, sheets);
        viewWidth = canvas.size().width();
        viewHeight = canvas.size().height();
        cameraY = maps.getLayers().getMaps().isEmpty() ? 0.0 : wantedY();
    }

    /**
     * Read the sky of the theme of the stage of a level.
     * 
     * @param canvas The canvas.
     * @param key The key of the level file.
     * @return The sky, {@code null} if the stage or its theme cannot be read.
     */
    private static Sky readSky(Canvas canvas, ResourceKey key)
    {
        final String path = key.path();
        final String folder = path.substring(0, path.lastIndexOf('/'));
        final String stageFolder = folder.endsWith("/hard") ? folder.substring(0, folder.length() - 5) : folder;
        Sky read = null;
        try
        {
            final StageFile stage = StageFile.load(canvas.resources(), new ResourceKey(stageFolder + "/stage.json"));
            read = new Sky(ThemeFile.load(canvas.resources(), stage.theme()).sky());
        }
        catch (final ResourceException | DefinitionException | ImageDecodingException exception)
        {
            canvas.log().log(LogLevel.WARNING, "Gallery: no sky for " + path, exception);
        }
        return read;
    }

    /**
     * Load the first small sprites of the world of the level.
     * 
     * @param canvas The canvas.
     * @param key The key of the level file.
     * @param sheets The sprite sheets of the gallery.
     */
    private void addSprites(Canvas canvas, ResourceKey key, List<ResourceKey> sheets)
    {
        final String path = key.path();
        final int end = path.indexOf("/levels/");
        final String prefix = end < 0 ? path : path.substring(0, end) + "/sprites/";
        for (final ResourceKey sheet : sheets)
        {
            if (sprites.size() < MAX_SPRITES && sheet.path().startsWith(prefix))
            {
                addSprite(canvas, sheet);
            }
        }
    }

    /**
     * Load a small sprite, if it is narrow enough.
     * 
     * @param canvas The canvas.
     * @param sheet The sprite sheet.
     */
    private void addSprite(Canvas canvas, ResourceKey sheet)
    {
        try
        {
            final SpriteView view = new SpriteView(canvas, sheet);
            if (view.getCellWidth() <= MAX_WIDTH)
            {
                sprites.add(view);
            }
            else
            {
                view.close();
            }
        }
        catch (final ResourceException | DefinitionException | ImageDecodingException exception)
        {
            canvas.log().log(LogLevel.WARNING, "Gallery: no sprite " + sheet, exception);
        }
    }

    /**
     * Get the number of tile layers.
     * 
     * @return The count.
     */
    int getLayers()
    {
        return maps.getLayers().getMaps().size();
    }

    /**
     * Get the number of sprites shown.
     * 
     * @return The count.
     */
    int getSprites()
    {
        return sprites.size();
    }

    /**
     * Get the sky.
     * 
     * @return The sky, {@code null} if none.
     */
    Sky getSky()
    {
        return sky;
    }

    /**
     * Read the places of the objects of a level, from its placement file beside it.
     * 
     * @param canvas The canvas.
     * @param key The key of the level file.
     * @return The horizontal and vertical places of the objects, in tiles, y up, empty if there is no placement.
     */
    private static double[][] readPlaces(Canvas canvas, ResourceKey key)
    {
        final String path = key.path();
        double[][] places = new double[2][0];
        try
        {
            final JsonValue root = DataFiles.read(canvas.resources(),
                                                  new ResourceKey(path.substring(0, path.lastIndexOf('/'))
                                                                  + "/placement.json"));
            final JsonArray objects = root.asObject().get("objects").asArray();
            places = new double[2][objects.size()];
            for (int i = 0; i < objects.size(); i++)
            {
                final JsonArray area = objects.get(i).asObject().get("area").asArray();
                places[0][i] = area.get(0).asDouble();
                places[1][i] = area.get(1).asDouble();
            }
        }
        catch (final ResourceException | DefinitionException exception)
        {
            canvas.log().log(LogLevel.INFO, "Gallery: no placement for " + path + ": " + exception.getMessage());
        }
        return places;
    }

    /**
     * Get the bottom of the camera the objects in view ask for: their mean height, in the middle of the view.
     * 
     * @return The bottom of the camera, in pixels.
     */
    private double wantedY()
    {
        final TileMap map = maps.getLayers().getMaps().get(0);
        final double first = cameraX / map.getTileWidth() - MARGIN;
        final double last = first + (double) viewWidth / map.getTileWidth() + 2 * MARGIN;
        double sum = 0.0;
        int count = 0;
        for (int i = 0; i < places[0].length; i++)
        {
            if (places[0][i] >= first && places[0][i] <= last)
            {
                sum += places[1][i];
                count++;
            }
        }
        final double middle = count == 0 ? map.getHeight() / 2.0 : sum / count;
        return Math.clamp(middle * map.getTileHeight() - viewHeight * VIEW_BELOW,
                          0.0,
                          Math.max(0.0, (double) pixelHeight - viewHeight));
    }

    @Override
    public String label()
    {
        return name + " " + level.width() + "x" + level.height();
    }

    @Override
    public void update(double stepSeconds)
    {
        time += stepSeconds;
        for (final SpriteView sprite : sprites)
        {
            sprite.update(stepSeconds);
        }
        moveCamera();
    }

    /**
     * Move the camera by one step: across the level and back, then towards the height the objects in view ask for.
     */
    private void moveCamera()
    {
        final double range = Math.max(0, pixelWidth - viewWidth);
        if (range > 0)
        {
            final double cycle = 2.0 * range / SPEED;
            final double phase = time % cycle;
            cameraX = (phase < cycle / 2.0 ? phase : cycle - phase) * SPEED;
        }
        if (!maps.getLayers().getMaps().isEmpty())
        {
            cameraY += (wantedY() - cameraY) * EASE;
        }
    }

    /**
     * Get the horizontal place of the camera.
     * 
     * @return The place, in pixels from the left.
     */
    double getCameraX()
    {
        return cameraX;
    }

    /**
     * Get the vertical place of the camera.
     * 
     * @return The place, in pixels from the bottom.
     */
    double getCameraY()
    {
        return cameraY;
    }

    @Override
    public void render(Canvas canvas)
    {
        if (sky != null)
        {
            sky.render(canvas);
        }
        for (final TileMap map : maps.getLayers().getMaps())
        {
            map.render(canvas.frame(), (int) cameraX, (int) cameraY, viewWidth, viewHeight);
        }
        for (int i = 0; i < sprites.size(); i++)
        {
            sprites.get(i)
                   .renderAt(canvas, viewWidth * (i + 1.0) / (sprites.size() + 1), (double) viewHeight - FLOOR, 1);
        }
    }

    @Override
    public void close()
    {
        for (final SpriteView sprite : sprites)
        {
            sprite.close();
        }
        maps.getLayers().close();
        group.release();
    }
}
