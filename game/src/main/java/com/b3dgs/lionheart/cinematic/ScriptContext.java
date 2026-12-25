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
package com.b3dgs.lionheart.cinematic;

import java.util.function.Function;

import com.b3dgs.lionengine.RandomSource;

/**
 * What a scene is made with.
 * 
 * @param scene The scene of the timeline.
 * @param pictures The pictures of the folder.
 * @param palettes The palettes by name: those of the timeline, then those of the pictures; {@code null} for none.
 * @param colors The colours of the screen.
 * @param random The random numbers of the cinematic.
 * @param credits The credits of the cinematic, {@link Credits#NONE} for none.
 * @param options What the remake adds.
 */
public record ScriptContext(SceneData scene,
                            PictureTable pictures,
                            Function<String, int[]> palettes,
                            ScreenColors colors,
                            RandomSource random,
                            Credits credits,
                            CinematicOptions options)
{
    /**
     * Tell if the dynamic effects of the remake are added to the shots.
     * 
     * @return {@code true} if added, {@code false} for the pictures of the original alone.
     */
    public boolean effects()
    {
        return options.effects();
    }

    /**
     * Get the columns of the frame at each side of the screen of the original.
     * 
     * @return The columns, pixels, 0 for the original screen alone.
     */
    public int margin()
    {
        return options.margin();
    }

    /**
     * Get a picture of the scene.
     * 
     * @param index The index in the pictures of the scene.
     * @return The picture.
     */
    public Picture picture(int index)
    {
        return pictures.get(scene.pictures().get(index));
    }

    /**
     * Get a palette.
     * 
     * @param name The name.
     * @return The colours.
     * @throws IllegalStateException If there is no such palette.
     */
    public int[] palette(String name)
    {
        final int[] colors = palettes.apply(name);
        if (colors == null)
        {
            throw new IllegalStateException("Scene " + scene.name() + ": no palette " + name);
        }
        return colors;
    }
}
