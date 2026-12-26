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
package com.b3dgs.lionheart.view.ambience;

import java.util.function.IntUnaryOperator;

import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.tilemap.TileMap;

/**
 * What the ambience of a stage is drawn from, apart from its theme.
 * 
 * @param textures The texture store of the renderer.
 * @param width The largest width drawn of the view, pixels.
 * @param height The largest height of the view, pixels.
 * @param lines The height of the logical frame, pixels.
 * @param map The tiles of the stage: the rain ends on their ground.
 * @param sky The colour of the sky, {@code 0xRRGGBB}, by line of the frame, as drawn in the frame.
 * @param behind The layer of what is behind the tiles.
 * @param among The layer of what is between the tiles and the actors.
 * @param front The layer of what is over the whole scene.
 */
public record AmbienceSetup(TextureStore textures,
                            int width,
                            int height,
                            int lines,
                            TileMap map,
                            IntUnaryOperator sky,
                            int behind,
                            int among,
                            int front)
{
    // Values only
}
