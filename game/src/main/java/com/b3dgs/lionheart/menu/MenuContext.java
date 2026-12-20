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
package com.b3dgs.lionheart.menu;

import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * What a scene of the menu draws with and reads from.
 * 
 * @param frame The frame to draw in, the frame of the scenes.
 * @param size The logical size of the frame of the play, half the frame of the menu in high resolution.
 * @param input The state of the first player, which {@link MenuScene} advances.
 * @param resources The resources of the game.
 * @param textures The texture store of the renderer.
 * @param resize Switches the logical frame size and the frame with it.
 */
public record MenuContext(CommandBuffer frame,
                          ViewSize size,
                          InputState input,
                          Resources resources,
                          TextureStore textures,
                          FrameResize resize)
{
    /**
     * Create a context whose frame never changes: the menu draws the bitmap at half its size in the frame of the play.
     * 
     * @param frame The frame to draw in.
     * @param size The logical size of the frame.
     * @param input The state of the first player, which {@link MenuScene} advances.
     * @param resources The resources of the game.
     * @param textures The texture store of the renderer.
     */
    public MenuContext(CommandBuffer frame, ViewSize size, InputState input, Resources resources, TextureStore textures)
    {
        this(frame, size, input, resources, textures, FrameResize.fixed(size));
    }
}
