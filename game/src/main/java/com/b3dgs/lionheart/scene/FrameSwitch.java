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

import com.b3dgs.lionengine.platform.LogicalSize;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.menu.FrameResize;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The switch of the logical frame size of the platform, with the frame of the scenes that {@link Startup} creates:
 * the menu in high resolution asks for twice the frame of the play, the play and the cinematics get their own size
 * back (engine area 160, "Switch the logical frame size between two scenes"). The platform applies a size at once,
 * or refuses one larger than both the screen and the size of its creation and keeps the current one; the frame of the
 * scenes is resized to the size applied, which is returned.
 */
final class FrameSwitch implements FrameResize
{
    /** The platform owning the logical frame. */
    private final Platform platform;
    /** The frame of the scenes. */
    private final CommandBuffer frame;

    /**
     * Create the switch.
     * 
     * @param platform The platform owning the logical frame.
     * @param frame The frame of the scenes, resized with the logical frame.
     */
    FrameSwitch(Platform platform, CommandBuffer frame)
    {
        super();

        this.platform = platform;
        this.frame = frame;
    }

    /**
     * Get the frame of the scenes of a start, its logical size switched by the platform.
     * 
     * @param platform The platform owning the logical frame.
     * @param frame The frame of the scenes, resized with the logical frame.
     * @param size The logical size of the frame of the play.
     * @return The frame of the scenes, for the {@link MenuScenes}.
     */
    static MenuScenes.Frame frame(Platform platform, CommandBuffer frame, ViewSize size)
    {
        return new MenuScenes.Frame(frame, size, new FrameSwitch(platform, frame));
    }

    /**
     * Get the logical frame size of the platform.
     * 
     * @return The size, pixels.
     */
    ViewSize getSize()
    {
        return new ViewSize(platform.getLogicalWidth(), platform.getLogicalHeight());
    }

    @Override
    public ViewSize resize(ViewSize wanted)
    {
        if (wanted.equals(getSize()))
        {
            return wanted;
        }
        final LogicalSize applied = platform.setLogicalSize(new LogicalSize(wanted.width(), wanted.height()));
        frame.resize(applied.width(), applied.height());
        return new ViewSize(applied.width(), applied.height());
    }
}
