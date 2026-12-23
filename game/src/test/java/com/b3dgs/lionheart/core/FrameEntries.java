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
package com.b3dgs.lionheart.core;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderCommand;

/**
 * The entries of a frame, read as copies: they stay as they were when the frame is drawn again.
 */
public final class FrameEntries
{
    /**
     * Private constructor.
     */
    private FrameEntries()
    {
        super();
    }

    /**
     * Get the entries of a frame in the order they are drawn.
     * 
     * @param frame The frame.
     * @return The entries; their viewport starts right of the guard band ({@link CommandBuffer#getGuard()}).
     */
    public static List<RenderCommand> drawn(CommandBuffer frame)
    {
        final List<RenderCommand> entries = new ArrayList<>();
        for (int rank = 0; rank < frame.size(); rank++)
        {
            final RenderCommand entry = new RenderCommand();
            frame.read(rank, entry);
            entries.add(entry);
        }
        return entries;
    }

    /**
     * Get the entries of a layer of a frame, in the order they are drawn.
     * 
     * @param frame The frame.
     * @param layer The layer.
     * @return The entries.
     */
    public static List<RenderCommand> ofLayer(CommandBuffer frame, int layer)
    {
        return drawn(frame).stream().filter(entry -> entry.getLayer() == layer).toList();
    }
}
