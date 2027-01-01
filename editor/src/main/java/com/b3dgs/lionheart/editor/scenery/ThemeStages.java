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
package com.b3dgs.lionheart.editor.scenery;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * The stages a theme can be shown in: those with a level made of the tiles the theme is made for, which are the tiles
 * of the stages that use it. A theme holds the colours of its tiles, so those of another world mean nothing in it.
 */
final class ThemeStages
{
    /** Logger. */
    private static final Logger LOG = Logger.getLogger(ThemeStages.class.getName());
    /** End of the key of a stage file. */
    private static final String STAGE = "/stage.json";
    /** Folder of the themes of a world. */
    private static final String THEMES = "/theme/";

    /** The stages, in order. */
    private final List<ResourceKey> stages;
    /** The stage that shows the theme when none is chosen. */
    private final ResourceKey usual;

    /**
     * Find the stages of a theme.
     * 
     * @param resources The files of the project.
     * @param keys Their keys.
     * @param theme The key of the theme file.
     */
    ThemeStages(Resources resources, List<String> keys, ResourceKey theme)
    {
        super();
        final Map<String, StageFile> files = read(resources, keys);
        final Map<ResourceKey, ResourceKey> tiles = new HashMap<>();
        files.values().forEach(file -> tiles.computeIfAbsent(file.level(), key -> getTileset(resources, key)));
        usual = findUsual(resources, files, theme);
        final Set<ResourceKey> own = new HashSet<>();
        files.forEach((key, file) ->
        {
            if (key.equals(usual.path()) || isUsed(file, theme))
            {
                own.add(tiles.get(file.level()));
            }
        });
        own.remove(null);
        final List<ResourceKey> found = new ArrayList<>();
        files.forEach((key, file) ->
        {
            if (own.contains(tiles.get(file.level())))
            {
                found.add(new ResourceKey(key));
            }
        });
        stages = List.copyOf(found);
    }

    /**
     * Read the stages that have a level: the random one makes its own when it is played.
     * 
     * @param resources The files of the project.
     * @param keys Their keys.
     * @return The stages by key, in order.
     */
    private static Map<String, StageFile> read(Resources resources, List<String> keys)
    {
        final Map<String, StageFile> files = new TreeMap<>();
        for (final String key : keys.stream().filter(name -> name.endsWith(STAGE)).toList())
        {
            try
            {
                final StageFile file = StageFile.load(resources, new ResourceKey(key));
                if (resources.exists(file.level()))
                {
                    files.put(key, file);
                }
            }
            catch (final DefinitionException | ResourceException exception)
            {
                LOG.log(Level.WARNING, exception, () -> "Stage left out: " + key);
            }
        }
        return files;
    }

    /**
     * Get the tiles of a level.
     * 
     * @param resources The files of the project.
     * @param level The key of the level file.
     * @return The key of the tileset of its first layer of tiles, {@code null} for none or if it cannot be read.
     */
    private static ResourceKey getTileset(Resources resources, ResourceKey level)
    {
        ResourceKey tileset = null;
        try
        {
            tileset = new LevelLoader(resources).load(level)
                                                .layers()
                                                .stream()
                                                .filter(TileLayer.class::isInstance)
                                                .map(layer -> ((TileLayer) layer).tileset())
                                                .findFirst()
                                                .orElse(null);
        }
        catch (final DefinitionException | ResourceException exception)
        {
            LOG.log(Level.WARNING, exception, () -> "Level left out: " + level);
        }
        return tileset;
    }

    /**
     * Tell whether a stage uses a theme.
     * 
     * @param file The stage.
     * @param theme The key of the theme file.
     * @return {@code true} if it starts with it or changes to it.
     */
    private static boolean isUsed(StageFile file, ResourceKey theme)
    {
        return theme.equals(file.theme()) || file.change() != null && theme.equals(file.change().theme());
    }

    /**
     * Find the stage that shows a theme: the one of its name, else the first one that uses it, else the first one of
     * its world.
     * 
     * @param resources The files of the project.
     * @param files The stages.
     * @param theme The key of the theme file.
     * @return The key of the stage file.
     */
    private static ResourceKey findUsual(Resources resources, Map<String, StageFile> files, ResourceKey theme)
    {
        final int at = Math.max(0, theme.path().lastIndexOf(THEMES));
        final String world = theme.path().substring(0, at) + '/';
        ResourceKey found = ThemePreview.findNamed(resources, theme);
        if (found == null)
        {
            found = files.entrySet()
                         .stream()
                         .filter(entry -> isUsed(entry.getValue(), theme))
                         .map(Map.Entry::getKey)
                         .findFirst()
                         .or(() -> files.keySet().stream().filter(key -> key.startsWith(world)).findFirst())
                         .map(ResourceKey::new)
                         .orElse(ThemePreview.DEFAULT);
        }
        return found;
    }

    /**
     * Get the stages the theme can be shown in.
     * 
     * @return The keys of their files, in order.
     */
    List<ResourceKey> getStages()
    {
        return stages;
    }

    /**
     * Get the stage that shows the theme when none is chosen.
     * 
     * @return The key of its file.
     */
    ResourceKey getUsual()
    {
        return usual;
    }
}
