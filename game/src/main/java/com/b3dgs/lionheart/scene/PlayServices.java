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
import com.b3dgs.lionheart.save.Saves;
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
 * @param development {@code true} for a development build: the debug view is drawn, the test level is played.
 * @param saves The saves of the user, the progress of a story written at each stage (requirement P2); {@code null}
 *            for none.
 */
public record PlayServices(Resources resources,
                           TextureStore textures,
                           StringTable strings,
                           AudioSetup audio,
                           Runnable quit,
                           TouchLayout touch,
                           boolean development,
                           Saves saves)
{
    /**
     * Create the services without saves.
     * 
     * @param resources The resources of the game.
     * @param textures The texture store of the renderer.
     * @param strings The texts of the player.
     * @param audio The audio of the launcher, {@code null} for none.
     * @param quit Called when the player confirms to quit.
     * @param touch The layout of the touch controls of the first player, {@code null} for none.
     * @param development {@code true} for a development build: the debug view is drawn, the test level is played.
     */
    public PlayServices(Resources resources,
                        TextureStore textures,
                        StringTable strings,
                        AudioSetup audio,
                        Runnable quit,
                        TouchLayout touch,
                        boolean development)
    {
        this(resources, textures, strings, audio, quit, touch, development, null);
    }

    /**
     * Create the play scene of the launchers: the test level in a development build, else the story from its saved
     * progress ({@link PlaySetup#ORIGINAL_STORY}).
     * 
     * @param frame The frame to draw in.
     * @param size The logical size of the frame.
     * @param players The players, by index.
     * @return The scene.
     */
    public Scene createPlay(CommandBuffer frame, ViewSize size, List<Player> players)
    {
        return createPlay(frame, size, players, false);
    }

    /**
     * Create the play scene of the launchers, in the original display or in the view of the frame.
     * 
     * @param frame The frame to draw in.
     * @param size The logical size of the frame.
     * @param players The players, by index.
     * @param original {@code true} for the original display: the picture of the play is 280 x 208 at the place of the
     *            Amiga in the frame ({@link com.b3dgs.lionheart.view.OriginalScreen}).
     * @return The scene.
     */
    public Scene createPlay(CommandBuffer frame, ViewSize size, List<Player> players, boolean original)
    {
        return new PlayScene(frame,
                             size,
                             players,
                             this,
                             development ? PlaySetup.TEST : PlaySetup.ORIGINAL_STORY,
                             original);
    }
}
