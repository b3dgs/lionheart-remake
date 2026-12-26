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

import java.util.function.Function;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.input.InputDevice;
import com.b3dgs.lionengine.input.awt.AwtInput;
import com.b3dgs.lionengine.input.glfw.GlfwInput;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.platform.awt.AwtPlatform;
import com.b3dgs.lionengine.platform.lwjgl.LwjglPlatform;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionengine.render.opengl.GlRenderBackend;
import com.b3dgs.lionheart.core.DataFolder;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The window of the desktop launcher, with what draws in it and its keyboard and mouse: OpenGL, or AWT.
 * 
 * @param platform The platform owning the window.
 * @param renderer The renderer of the platform.
 * @param input The creation of the keyboard and the mouse of the window, on the inbox of the loop.
 */
record DesktopWindow(Platform platform, RenderBackend renderer, Function<Inbox, InputDevice> input)
{
    /**
     * Create the window, opened by the start of the game.
     * 
     * @param openGl <code>true</code> to draw with OpenGL, <code>false</code> with AWT.
     * @param frame The logical frame.
     * @param display The display request.
     * @param data The data folder of the player, whose shaders replace those of the game, <code>null</code> for none.
     * @param log The log of the game.
     * @return The window.
     */
    static DesktopWindow create(boolean openGl, ViewSize frame, DisplayRequest display, DataFolder data, Log log)
    {
        if (openGl)
        {
            final LwjglPlatform platform = new LwjglPlatform(frame.width(), frame.height(), display, log.getSink());
            return new DesktopWindow(platform,
                                     new GlRenderBackend(platform, Game.createPlayerResources(data)),
                                     inbox -> new GlfwInput(platform, inbox));
        }
        final AwtPlatform platform = new AwtPlatform(frame.width(), frame.height(), display, log.getSink());
        return new DesktopWindow(platform, new AwtRenderBackend(platform), inbox -> new AwtInput(platform, inbox));
    }
}
