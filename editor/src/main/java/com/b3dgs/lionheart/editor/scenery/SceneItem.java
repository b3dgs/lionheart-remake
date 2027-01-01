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
import java.util.Comparator;
import java.util.List;

/**
 * Something that stands behind the tiles, or in the air before them, and its place in the theme file.
 * 
 * @param kind What it is.
 * @param path Its path in the file.
 * @param name Its name.
 * @param picture Its picture, empty for none.
 */
record SceneItem(Kind kind, String path, String name, String picture)
{
    /** Path of the layers. */
    static final String LAYERS = "layers/list";
    /** Member of a picture. */
    static final String IMAGE = "image";

    /**
     * What an item is.
     */
    enum Kind
    {
        /** The particles. */
        AMBIENCE("Ambience", "ambience"),
        /** The water or the lava. */
        WATER("Water", "water"),
        /** The ground in perspective. */
        GROUND("Ground in perspective", "ground"),
        /** A layer. */
        LAYER("Layer", LAYERS),
        /** The moon or the sun. */
        LIGHT("Moon or sun", "light"),
        /** The line of the horizon. */
        HORIZON("Horizon", "layers/horizon");

        /** Its name. */
        private final String title;
        /** Its path. */
        private final String path;

        /**
         * Create a kind.
         * 
         * @param title Its name.
         * @param path Its path in the file, the list for a layer.
         */
        Kind(String title, String path)
        {
            this.title = title;
            this.path = path;
        }

        /**
         * Get the name.
         * 
         * @return The name shown.
         */
        String getTitle()
        {
            return title;
        }

        /**
         * Get the path.
         * 
         * @return The path in the file, the list for a layer.
         */
        String getPath()
        {
            return path;
        }
    }

    /**
     * Get the items of a theme.
     * 
     * @param draft The theme.
     * @return The items, the nearest first.
     */
    static List<SceneItem> read(ThemeDraft draft)
    {
        final List<SceneItem> items = new ArrayList<>();
        for (final Kind kind : Kind.values())
        {
            if (kind == Kind.LAYER)
            {
                items.addAll(readLayers(draft));
            }
            else if (draft.get(kind.path) != null)
            {
                items.add(new SceneItem(kind, kind.path, kind.title, draft.getText(kind.path + '/' + IMAGE, "")));
            }
        }
        return items;
    }

    /**
     * Get the layers of a theme.
     * 
     * @param draft The theme.
     * @return The layers, the nearest first.
     */
    private static List<SceneItem> readLayers(ThemeDraft draft)
    {
        final List<SceneItem> layers = new ArrayList<>();
        for (int i = draft.getSize(LAYERS) - 1; i >= 0; i--)
        {
            final String path = LAYERS + '/' + i;
            layers.add(new SceneItem(Kind.LAYER,
                                     path,
                                     draft.getText(path + "/name", "layer"),
                                     draft.getText(path + '/' + IMAGE, "")));
        }
        layers.sort(Comparator.comparingDouble(layer -> -draft.getNumber(layer.path + "/order", 0.0)));
        return layers;
    }
}
