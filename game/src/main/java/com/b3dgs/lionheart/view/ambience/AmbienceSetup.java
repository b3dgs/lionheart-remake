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

import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.tilemap.TileMap;

/**
 * What the ambience of a stage is drawn from, apart from its theme.
 * 
 * @param textures The texture store of the renderer.
 * @param width The largest width drawn of the view, pixels.
 * @param height The largest height of the view, pixels.
 * @param map The tiles of the stage: the rain ends on their ground.
 * @param places The places of the stage from which the ambience comes: the ceilings of the drops, the trees of
 *            the leaves, the grounds under the fireflies, {@link Places#NONE} for the other kinds.
 * @param behind The layer of what is behind the tiles.
 * @param over The layer of the tiles: what is drawn on it goes by before them, behind the actors and the heroes.
 * @param before The layer of what is before the tiles, over the actors and the heroes: the layer {@code front} in
 *            a play.
 * @param front The layer of what is over the whole scene: the snow.
 */
public record AmbienceSetup(TextureStore textures,
                            int width,
                            int height,
                            TileMap map,
                            Places places,
                            int behind,
                            int over,
                            int before,
                            int front)
{
    // Values only
}
