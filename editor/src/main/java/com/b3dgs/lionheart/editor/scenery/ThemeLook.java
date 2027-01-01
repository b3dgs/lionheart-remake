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

import java.util.HashMap;
import java.util.Map;

import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * How the picture of a theme is looked at, kept while the theme changes: the stage that shows it and the place of the
 * camera. The view reads it, the controls of the theme change it. Swing event thread only.
 */
final class ThemeLook
{
    /** The looks, by key of the theme file. */
    private static final Map<String, ThemeLook> LOOKS = new HashMap<>();

    /** The stage, {@code null} for the one of the theme. */
    private ResourceKey stage;
    /** The one of the theme, {@code null} if it is not known. */
    private ResourceKey usual;
    /** The place across the map, from 0 to 1, below 0 for the start of the stage. */
    private double across = -1.0;
    /** The height of the camera in the map, from 0 for the bottom to 1, below 0 for the start of the stage. */
    private double height = -1.0;
    /** {@code true} if the camera goes along the map. */
    private boolean moving;

    /**
     * Create a look.
     */
    private ThemeLook()
    {
        super();
    }

    /**
     * Get the look of a theme.
     * 
     * @param theme The key of the theme file.
     * @return The look, always the same for a key.
     */
    static ThemeLook of(ResourceKey theme)
    {
        return LOOKS.computeIfAbsent(theme.path(), key -> new ThemeLook());
    }

    /**
     * Get the stage shown.
     * 
     * @return The key of its file, {@code null} for the one of the theme.
     */
    ResourceKey getStage()
    {
        return stage;
    }

    /**
     * Get the stage of the theme.
     * 
     * @return The key of its file, {@code null} if it is not known.
     */
    ResourceKey getUsual()
    {
        return usual;
    }

    /**
     * Set the stage of the theme, shown while no other one is chosen.
     * 
     * @param key The key of its file.
     */
    void setUsual(ResourceKey key)
    {
        usual = key;
    }

    /**
     * Show another stage, from its start.
     * 
     * @param key The key of its file.
     */
    void setStage(ResourceKey key)
    {
        stage = key;
        across = -1.0;
        height = -1.0;
    }

    /**
     * Get the place across the map.
     * 
     * @return The place, from 0 to 1, below 0 for the start of the stage.
     */
    double getAcross()
    {
        return across;
    }

    /**
     * Get the height of the camera.
     * 
     * @return The height, from 0 for the bottom of the map to 1, below 0 for the start of the stage.
     */
    double getHeight()
    {
        return height;
    }

    /**
     * Set the place of the camera.
     * 
     * @param x The place across the map, from 0 to 1.
     * @param y The height, from 0 to 1.
     */
    void setPlace(double x, double y)
    {
        across = Math.clamp(x, 0.0, 1.0);
        height = Math.clamp(y, 0.0, 1.0);
    }

    /**
     * Tell whether the camera goes along the map.
     * 
     * @return {@code true} if it does.
     */
    boolean isMoving()
    {
        return moving;
    }

    /**
     * Set whether the camera goes along the map.
     * 
     * @param move {@code true} to go.
     */
    void setMoving(boolean move)
    {
        moving = move;
    }
}
