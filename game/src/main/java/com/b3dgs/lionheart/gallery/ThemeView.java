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

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ParallaxLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.theme.ThemeFile;

/**
 * A theme: its sky in bands and the pictures of its layers of the background, drawn from the bottom of the frame and
 * scrolled, the farther ones slower. The ground picture of the theme, if it has one, is the lowest.
 */
final class ThemeView implements View
{
    /** Member of the picture of a layer. */
    private static final String IMAGE = "image";
    /** Speed of the first layer, in pixels per second. */
    private static final double SPEED = 10.0;
    /** Distance of the bottom of the layers from the bottom of the frame, in pixels. */
    private static final int FLOOR = 8;

    /** The name of the file. */
    private final String name;
    /** The sky. */
    private final Sky sky;
    /** The pictures. */
    private final List<Image> images = new ArrayList<>();
    /** The layers, one per picture. */
    private final List<ParallaxLayer> layers = new ArrayList<>();
    /** The time spent, in seconds. */
    private double time;

    /**
     * Load the theme.
     * 
     * @param canvas The canvas of the gallery.
     * @param key The key of the theme file.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the theme is refused.
     */
    ThemeView(Canvas canvas, ResourceKey key)
    {
        super();

        name = key.path();
        final ThemeFile theme = ThemeFile.load(canvas.resources(), key);
        sky = new Sky(theme.sky());
        final String folder = name.substring(0, name.lastIndexOf('/') + 1);
        final List<String> files = pictures(theme);
        boolean done = false;
        try
        {
            for (final String file : files)
            {
                final Image image = canvas.cache().load(new ResourceKey(folder + file));
                images.add(image);
                final ParallaxLayer layer = new ParallaxLayer(image);
                layer.setFactor(1.0, 0.0);
                layer.setLayer(Canvas.LAYER_BACK);
                layers.add(layer);
            }
            done = true;
        }
        finally
        {
            if (!done)
            {
                close();
            }
        }
    }

    /**
     * Get the pictures of a theme: the layers of the background that have one, then the ground.
     * 
     * @param theme The theme.
     * @return The names of the picture files, beside the theme file.
     */
    private static List<String> pictures(ThemeFile theme)
    {
        final List<String> files = new ArrayList<>();
        final JsonValue list = theme.layers() == null ? null : theme.layers().asObject().get("list");
        if (list != null && !list.isNull())
        {
            final JsonArray array = list.asArray();
            for (int i = 0; i < array.size(); i++)
            {
                final JsonObject layer = array.get(i).asObject();
                if (layer.has(IMAGE))
                {
                    files.add(layer.get(IMAGE).asString());
                }
            }
        }
        final JsonValue ground = theme.ground();
        if (ground != null && ground.getKind() == JsonValue.Kind.OBJECT)
        {
            final JsonObject object = ground.asObject();
            if (object.has(IMAGE))
            {
                files.add(object.get(IMAGE).asString());
            }
        }
        return files;
    }

    /**
     * Get the sky.
     * 
     * @return The sky.
     */
    Sky getSky()
    {
        return sky;
    }

    /**
     * Get the number of pictures shown over the sky.
     * 
     * @return The count.
     */
    int getLayers()
    {
        return layers.size();
    }

    @Override
    public String label()
    {
        return name + " " + sky.getBands() + " bands " + layers.size() + " layers";
    }

    @Override
    public void update(double stepSeconds)
    {
        time += stepSeconds;
    }

    @Override
    public void render(Canvas canvas)
    {
        sky.render(canvas);
        final int width = canvas.size().width();
        final int height = canvas.size().height();
        for (int i = 0; i < layers.size(); i++)
        {
            final ParallaxLayer layer = layers.get(i);
            layer.setOffset(0.0, (double) height - FLOOR - images.get(i).getHeight());
            layer.render(canvas.frame(), time * SPEED * (i + 1), 0.0, width, height);
        }
    }

    @Override
    public void close()
    {
        for (final Image image : images)
        {
            image.release();
        }
        images.clear();
        layers.clear();
    }
}
