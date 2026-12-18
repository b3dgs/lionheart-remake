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
package com.b3dgs.lionheart.desktop;

import java.awt.DisplayMode;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.audio.AudioBackend;
import com.b3dgs.lionengine.audio.javasound.JavaSoundBackend;
import com.b3dgs.lionengine.input.awt.AwtInput;
import com.b3dgs.lionengine.platform.awt.AwtPlatform;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionengine.resources.file.FileStorageProvider;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Borderless desktop launcher. Close with the system window shortcut. The options and the saves go to the per-user
 * data folder of the game; the argument {@value #DEVELOPMENT} starts a development build, on the gallery
 * (docs/decisions/0009-development-build.md).
 */
public final class Desktop
{
    /** Argument of a development build. */
    public static final String DEVELOPMENT = "--development";

    /**
     * Main function.
     * 
     * @param args The arguments: none, or {@value #DEVELOPMENT}.
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        final DisplayMode mode = GraphicsEnvironment.getLocalGraphicsEnvironment()
                                                    .getDefaultScreenDevice()
                                                    .getDisplayMode();
        final ViewSize frame = Game.frame(mode.getWidth(), mode.getHeight());
        final AwtPlatform platform = new AwtPlatform(frame.width(),
                                                     frame.height(),
                                                     Game.display(),
                                                     new Log().getSink());
        Game.start(platform,
                   new AwtRenderBackend(platform),
                   inbox -> List.of(new AwtInput(platform, inbox)),
                   Desktop::createAudio,
                   FileStorageProvider.forUserData(Saves.GAME_ID),
                   Arrays.asList(args).contains(DEVELOPMENT));
    }

    /**
     * Open the default sound line.
     * 
     * @param inbox The inbox of the loop, which receives the ends of the voices.
     * @return The backend, {@code null} without a sound line: the game plays without sound.
     */
    static AudioBackend createAudio(Inbox inbox)
    {
        try
        {
            return new JavaSoundBackend(inbox);
        }
        catch (final IllegalStateException exception)
        {
            new Log().log(LogLevel.INFO, "No sound: " + exception.getMessage());
            return null;
        }
    }

    /**
     * Private constructor.
     */
    private Desktop()
    {
        throw new UnsupportedOperationException();
    }
}
