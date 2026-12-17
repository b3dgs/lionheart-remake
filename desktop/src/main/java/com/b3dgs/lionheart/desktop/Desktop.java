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

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.platform.awt.AwtPlatform;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionheart.Game;

/**
 * Borderless desktop launcher. Close with the system window shortcut.
 */
public final class Desktop
{
    /**
     * Main function.
     * 
     * @param args The arguments (none).
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        final DisplayMode mode = GraphicsEnvironment.getLocalGraphicsEnvironment()
                                                    .getDefaultScreenDevice()
                                                    .getDisplayMode();
        final AwtPlatform platform = new AwtPlatform(mode.getWidth(),
                                                     mode.getHeight(),
                                                     Game.display(),
                                                     new Log().getSink());
        Game.start(platform, new AwtRenderBackend(platform));
    }

    /**
     * Private constructor.
     */
    private Desktop()
    {
        throw new UnsupportedOperationException();
    }
}
