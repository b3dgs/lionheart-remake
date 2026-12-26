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

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.theme.ThemeFile;
import com.b3dgs.lionheart.theme.ThemeLayer;
import com.b3dgs.lionheart.theme.ThemeLayers;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * What the picture of a stage is drawn from, apart from the view: the theme, its folder, the tiles and the palette they
 * were drawn with, and the line of the hero.
 * 
 * <p>
 * The palette of the tiles (docs/game.md, "Tileset shared by stages with other palettes"): a tileset holds the colours
 * of the stage it was drawn for; each colour of a tile is the register of that palette, and is drawn with the colour of
 * the register in the stage shown. Two stages that share a tileset with other palettes (2-1 and 2-2) thus show their
 * own colours. The palette of a tileset is the one of the theme of the same name in the folder {@code theme} of its
 * world ({@link #getTileRegisters(Resources, ResourceKey)}).
 * </p>
 * 
 * @param parts The theme of the stage.
 * @param folder The folder of the theme, ending with a slash: the pictures of its layers are there.
 * @param map The tiles of the stage.
 * @param tileRegisters The {@value com.b3dgs.lionheart.theme.ThemeColor#REGISTER_COUNT} colour registers the tileset
 *            was drawn with, {@code 0xRRGGBB}.
 * @param heroLine The first line of the hero in the picture of the original, {@value Copper#HERO_LINE} by default.
 * @param change The other theme of the stage, to which the colours slide in a part of it, {@code null} for none.
 */
public record PictureSetup(ThemeParts parts, String folder, TileMap map, int[] tileRegisters, int heroLine,
                           PictureChange change)
{
    /** Folder of the tilesets in a world. */
    private static final String TILESETS = "/tilesets/";
    /** Folder of the themes in a world. */
    private static final String THEMES = "/theme/";

    /**
     * Create what the picture of a stage of one theme is drawn from.
     * 
     * @param parts The theme of the stage.
     * @param folder The folder of the theme, ending with a slash.
     * @param map The tiles of the stage.
     * @param tileRegisters The colour registers the tileset was drawn with.
     * @param heroLine The first line of the hero in the picture of the original.
     */
    public PictureSetup(ThemeParts parts, String folder, TileMap map, int[] tileRegisters, int heroLine)
    {
        this(parts, folder, map, tileRegisters, heroLine, null);
    }

    /**
     * Get the same stage with another theme in a part of it.
     * 
     * @param other The other theme, {@code null} for none.
     * @return What its picture is drawn from.
     */
    public PictureSetup withChange(PictureChange other)
    {
        return new PictureSetup(parts, folder, map, tileRegisters, heroLine, other);
    }

    /**
     * Get the same stage in its other theme.
     * 
     * @return What its picture is drawn from there.
     */
    PictureSetup toChange()
    {
        return new PictureSetup(change.parts(), change.folder(), map, tileRegisters, heroLine);
    }

    /**
     * Get the colour registers a tileset was drawn with: the palette of the theme of the same name, in the folder
     * {@code theme} beside the folder {@code tilesets} of the tileset.
     * 
     * @param resources The resources of the game.
     * @param tileset The key of the tileset file, {@code worlds/<world>/tilesets/<name>.json}.
     * @return The {@value com.b3dgs.lionheart.theme.ThemeColor#REGISTER_COUNT} registers, {@code 0xRRGGBB}.
     * @throws IllegalArgumentException If the key is not in a folder {@code tilesets}.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the theme cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the theme is refused.
     */
    public static int[] getTileRegisters(Resources resources, ResourceKey tileset)
    {
        final String path = tileset.path();
        final int folder = path.lastIndexOf(TILESETS);
        if (folder < 0)
        {
            throw new IllegalArgumentException("Not a tileset of a world: " + path);
        }
        final String name = path.substring(folder + TILESETS.length());
        final ResourceKey theme = new ResourceKey(path.substring(0, folder) + THEMES + name);
        return ThemeParts.palette(ThemeFile.load(resources, theme).tints());
    }

    /**
     * Get a theme with the colour registers of another theme: the sky, the lists, the layers, the ground, the water,
     * the light, the tints by group and the ambience kept. After the switch to the map of a boss part, its tiles, its
     * objects and their hit flash take the colours of the boss part (the airship of 5-e after the ride of 5-1), with
     * the pulse of its registers, and the layers of the boss part that the theme lacks are added
     * ({@link #withLayers(ThemeLayers, ThemeLayers)}): the strip of 5_e, the road of the ride
     * drawn above the ground once the map of the airship, which has no road, replaces the one of 5_1 (copper.md,
     * "Parallax of the ride": "Strip above the ground, 5_e only").
     * 
     * @param resources The resources of the game.
     * @param parts The theme.
     * @param colours The theme file of the colour registers, {@code null} for those of {@code parts}.
     * @return The theme.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the theme of the colours cannot be read.
     */
    public static ThemeParts withColours(Resources resources, ThemeParts parts, ResourceKey colours)
    {
        if (colours == null)
        {
            return parts;
        }
        final ThemeParts part = ThemeParts.load(resources, colours);
        return new ThemeParts(parts.sky(),
                              parts.foreground(),
                              parts.background(),
                              part.palette(),
                              withLayers(parts.layers(), part.layers()),
                              parts.ground(),
                              parts.water(),
                              parts.light(),
                              part.flash(),
                              part.objects(),
                              parts.groups(),
                              parts.ambience(),
                              part.pulse());
    }

    /**
     * Get the layers of a stage with the layers of its boss part that it lacks, by name: each one before the first
     * layer of the stage on the same playfield, so that it is drawn behind it (the strip of 5_e before the ground of
     * the ride, both on the playfield of the tiles), else after the last one.
     * 
     * @param layers The layers of the stage, {@code null} for none.
     * @param added The layers of the boss part, {@code null} for none.
     * @return The layers, {@code layers} itself when nothing is added.
     */
    static ThemeLayers withLayers(ThemeLayers layers, ThemeLayers added)
    {
        if (layers == null || added == null)
        {
            return layers;
        }
        final List<ThemeLayer> list = new ArrayList<>(layers.list());
        for (final ThemeLayer layer : added.list())
        {
            if (list.stream().noneMatch(kept -> kept.name().equals(layer.name())))
            {
                list.add(firstOnPlayfield(list, layer.playfield()), layer);
            }
        }
        return list.size() == layers.list().size() ? layers
                                                   : new ThemeLayers(layers.horizon(),
                                                                     layers.counter(),
                                                                     List.copyOf(list));
    }

    /**
     * Get the index of the first layer of a playfield.
     * 
     * @param list The layers.
     * @param playfield The playfield.
     * @return The index, the size of the list if none is on the playfield.
     */
    private static int firstOnPlayfield(List<ThemeLayer> list, int playfield)
    {
        int at = list.size();
        for (int i = list.size() - 1; i >= 0; i--)
        {
            if (list.get(i).playfield() == playfield)
            {
                at = i;
            }
        }
        return at;
    }

    @Override
    public boolean equals(Object object)
    {
        return object instanceof PictureSetup other && Arrays.deepEquals(components(), other.components());
    }

    @Override
    public int hashCode()
    {
        return Arrays.deepHashCode(components());
    }

    @Override
    public String toString()
    {
        return "PictureSetup[parts=" + parts + ", folder=" + folder + ", map=" + map + ", tileRegisters="
               + Arrays.toString(tileRegisters) + ", heroLine=" + heroLine + ", change=" + change + "]";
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
            parts,
            folder,
            map,
            tileRegisters,
            Integer.valueOf(heroLine),
            change
        };
    }
}
