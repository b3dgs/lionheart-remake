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
package com.b3dgs.lionheart.scene;

import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionheart.input.TouchLayout;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * What the launcher gives a play scene.
 * 
 * @param resources The resources of the game.
 * @param textures The texture store of the renderer.
 * @param strings The texts of the player.
 * @param audio The audio of the launcher, {@code null} for none.
 * @param quit Called when the player confirms to quit.
 * @param touch The layout of the touch controls of the first player, {@code null} for none.
 * @param development {@code true} for a development build: the debug view is drawn.
 */
public record PlayServices(Resources resources,
                           TextureStore textures,
                           StringTable strings,
                           AudioSetup audio,
                           Runnable quit,
                           TouchLayout touch,
                           boolean development)
{
    /**
     * Create the play scene of the test level.
     * 
     * @param frame The frame to draw in.
     * @param size The logical size of the frame.
     * @param players The players, by index.
     * @return The scene.
     */
    public Scene createPlay(CommandBuffer frame, ViewSize size, List<Player> players)
    {
        return new PlayScene(frame, size, players, this, PlaySetup.TEST);
    }
}
