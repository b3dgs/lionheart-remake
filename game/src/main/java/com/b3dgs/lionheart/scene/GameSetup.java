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

import com.b3dgs.lionengine.platform.DisplayMode;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionheart.core.DataFolder;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.TouchLayout;
import com.b3dgs.lionheart.network.NetworkPermission;

/**
 * What only the game knows of its start, whoever opens its window, its devices and its sound: a launcher of the engine
 * ({@link Game#createFactory}) or the launcher of the game ({@link Launch}).
 * 
 * @param storage The writable storage of the options and the saves of the player.
 * @param developer What is added for a developer: nothing, the debug view, or a development build, which starts on the
 *            gallery.
 * @param touch The layout of the touch controls of the first player, {@code null} without a touch screen.
 * @param original {@code true} for the original display (requirement V1): the frame is the base view of
 *            {@link com.b3dgs.lionheart.view.OriginalScreen#FRAME}, the play draws its picture of 280 x 208 at the
 *            place of the Amiga, the rest black.
 * @param screenshots The writable folder of the screenshots of the key F12 ({@code debug.Screenshots}), {@code null}
 *            for none.
 * @param refreshRate The refresh rate of the display, hertz: that of the screen, {@link Scale#RATE} on the original
 *            display, {@link DisplayMode#UNKNOWN} when the launcher does not know it. The option "Original game" shows
 *            the flicker of the original at 50 or a multiple of it only (requirement V4).
 * @param dataFolder The data folder of the player, read before the files of the package
 *            ({@link Game#openDataFolder}), {@code null} for none.
 * @param localNetwork The permission of the player to reach the local network, asked when he hosts or joins a game and
 *            never before, {@code null} on a system which does not ask.
 */
public record GameSetup(ResourceProvider storage,
                        DeveloperMode developer,
                        TouchLayout touch,
                        boolean original,
                        ResourceProvider screenshots,
                        int refreshRate,
                        DataFolder dataFolder,
                        NetworkPermission localNetwork)
{
    /**
     * Get the same setup with the data folder of the player.
     * 
     * @param folder The data folder, {@code null} for none.
     * @return The setup.
     */
    GameSetup withDataFolder(DataFolder folder)
    {
        return new GameSetup(storage,
                             developer,
                             touch,
                             original,
                             screenshots,
                             refreshRate,
                             folder,
                             localNetwork);
    }

    /**
     * Get the same setup on a system which asks the player for the local network.
     * 
     * @param permission The permission of the player, {@code null} on a system which does not ask.
     * @return The setup.
     */
    GameSetup withLocalNetwork(NetworkPermission permission)
    {
        return new GameSetup(storage,
                             developer,
                             touch,
                             original,
                             screenshots,
                             refreshRate,
                             dataFolder,
                             permission);
    }
}
