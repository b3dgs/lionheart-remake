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
package com.b3dgs.lionheart.debug;

import com.b3dgs.lionengine.debug.DebugOverlay;
import com.b3dgs.lionengine.debug.FrameStats;
import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.Resources;

/**
 * The statistics of the frames of a development build, the overlay of the engine ({@link DebugOverlay}): the frames and
 * the steps by second, the time of a frame, the commands and the draw calls, the memory, and the times of the last
 * frames as bars. At the bottom left of the frame, over every scene, once for all the views.
 */
public final class DebugStatistics implements AutoCloseable
{
    /** Lines of text of the overlay. */
    private static final int LINES = 4;
    /** Margins above, between and under the text and the bars of the overlay. */
    private static final int MARGINS = 3;

    /** The sheets of the font. */
    private final SheetGroup group;
    /** The shapes. */
    private final Shapes shapes;
    /** The switches, for the family of the statistics alone. */
    private final DebugSwitches switches = new DebugSwitches();
    /** The times of the last frames. */
    private final FrameStats stats = new FrameStats();
    /** The overlay. */
    private final DebugOverlay overlay;
    /** The height of the overlay, pixels. */
    private final int height;

    /**
     * Create the statistics.
     * 
     * @param resources The resources of the game.
     * @param textures The texture store of the renderer.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the font cannot be read.
     */
    private DebugStatistics(Resources resources, TextureStore textures)
    {
        super();

        group = new SheetGroup(new ImageCache(resources, textures));
        shapes = new Shapes(textures);
        final BitmapFont font = DebugFont.load(resources, group);
        overlay = new DebugOverlay(font, shapes, stats, null);
        height = DebugOverlay.PADDING * MARGINS + font.getLineHeight() * LINES + DebugOverlay.GRAPH_HEIGHT;
    }

    /**
     * Create the statistics, hidden.
     * 
     * @param resources The resources of the game.
     * @param textures The texture store of the renderer.
     * @return The statistics.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the font cannot be read.
     */
    public static DebugStatistics create(Resources resources, TextureStore textures)
    {
        return new DebugStatistics(resources, textures);
    }

    /**
     * Count a step and switch the statistics if their action was pressed in it.
     * 
     * @param input The input of the first player, advanced by the scene.
     */
    public void step(InputState input)
    {
        stats.step();
        switches.step(input);
    }

    /**
     * Count a frame, and draw the statistics over it if they are shown.
     * 
     * @param frame The frame, the scene drawn.
     * @param renderer The renderer, for its draw calls.
     * @param elapsedSeconds The time since the last frame, seconds.
     */
    public void render(CommandBuffer frame, RenderBackend renderer, double elapsedSeconds)
    {
        stats.frame(elapsedSeconds);
        if (switches.isShown(DebugFamily.STATISTICS))
        {
            frame.resetViewport();
            overlay.setPosition(0, frame.getLogicalHeight() - height);
            overlay.draw(frame, renderer);
        }
    }

    @Override
    public void close()
    {
        shapes.close();
        group.release();
    }
}
