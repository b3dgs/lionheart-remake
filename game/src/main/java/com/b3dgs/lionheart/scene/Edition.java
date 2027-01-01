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

import java.util.function.BiFunction;

import com.b3dgs.lionengine.Clock;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.audio.AudioStreamDecoder;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFolder;
import com.b3dgs.lionheart.network.NetworkAccess;
import com.b3dgs.lionheart.network.NetworkPermission;
import com.b3dgs.lionheart.sound.AudioSetup;

/**
 * What a platform does in its own way: keep the files of the game, play its music and reach the network. The desktop
 * and Android have the standard edition ({@link #createStandard(DataFolder)}). A web page has its own: no class path,
 * no native library and no socket.
 * 
 * @param files The files of the game.
 * @param music Creates the decoder of the modules of music from the resources of the game and the log, warned when
 *            there is no music: {@code null} then.
 * @param network Opens the way to the network, {@code null} for no network play: the mode is listed and cannot be
 *            started.
 * @param browser {@code true} in a browser, which keeps some keys for itself: Control with Page Down changes its tab,
 *            so the pause shows the button of the cheat menu ({@link CheatMenu}).
 */
public record Edition(GameFiles files,
                      BiFunction<Resources, Log, AudioStreamDecoder> music,
                      Network network,
                      boolean browser)
{
    /**
     * Create the edition of the desktop and Android: the files in the class path, the modules of music played by the
     * emulator of sc68, and the network play over UDP.
     * 
     * @param data The data folder of the player, read before the files of the package ({@link Game#openDataFolder}),
     *            {@code null} for none.
     * @return The edition.
     */
    public static Edition createStandard(DataFolder data)
    {
        return new Edition(new PackagedFiles(data), AudioSetup::createDecoder, NetworkAccess::of, false);
    }

    /**
     * Opens the way to the network.
     */
    @FunctionalInterface
    public interface Network
    {
        /**
         * Open the way to the network: nothing is sent before the player hosts or joins a game.
         * 
         * @param platform The platform.
         * @param clock The clock.
         * @param permission The permission of the player, {@code null} on a system which does not ask.
         * @param log The log.
         * @return The way to the network.
         */
        NetworkAccess open(Platform platform, Clock clock, NetworkPermission permission, Log log);
    }
}
