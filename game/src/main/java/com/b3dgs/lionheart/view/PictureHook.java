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

import com.b3dgs.lionengine.composition.view.ViewFrame;
import com.b3dgs.lionengine.render.CommandBuffer;

/**
 * The drawing of what a stage holds besides its picture: the actors, the shots and the hero, plugged into the order of
 * the layers of the picture ({@link StagePicture}) without changing it.
 */
@FunctionalInterface
public interface PictureHook
{
    /** A hook that draws nothing. */
    PictureHook NONE = (commands, frame, layer) ->
    {
        // Nothing to draw
    };

    /**
     * Draw on a layer of the picture. Called once by picture for {@link StagePicture#LAYER_OBJECTS} (the actors and
     * the shots, part of the playfield of the tiles: graded by the line of the screen, behind the hero) and once for
     * {@link StagePicture#LAYER_HERO} (the hero, in front of the tiles and the objects, behind the waves).
     * 
     * @param commands The buffer of the frame, with the viewport of the view.
     * @param frame The frame of the view: its camera at the alpha of the picture.
     * @param layer The layer to draw on.
     */
    void draw(CommandBuffer commands, ViewFrame frame, int layer);
}
