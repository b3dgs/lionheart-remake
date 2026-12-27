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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionheart.input.TouchControls;
import com.b3dgs.lionheart.input.TouchLayout;
import com.b3dgs.lionheart.input.TouchView;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The touch controls of the first player in a play scene, and their drawing. Call {@link #close()} at the end.
 */
final class PlayTouch implements AutoCloseable
{
    /** The controls. */
    private final TouchControls controls;
    /** The shapes of the drawing. */
    private final Shapes shapes;
    /** The drawing. */
    private final TouchView view;
    /** What the system takes for its gestures, {@code null} for nothing. */
    private final TouchSafeArea area;

    /**
     * Create the controls.
     * 
     * @param layout The layout.
     * @param size The size of the frame.
     * @param textures The texture store of the renderer.
     * @param area What the system takes for its gestures, {@code null} for nothing.
     */
    PlayTouch(TouchLayout layout, ViewSize size, TextureStore textures, TouchSafeArea area)
    {
        super();

        controls = new TouchControls(layout, size.width(), size.height());
        shapes = new Shapes(textures);
        view = new TouchView(shapes);
        this.area = area;
    }

    /**
     * Create the views of the players, side by side, of the same even width: the middle of a view is a whole pixel. The
     * columns left are between them, under the separation ({@link PlayDrawing#SEPARATION}).
     * 
     * @param size The size of the frame.
     * @param players The number of players.
     * @return The views, by player.
     */
    static List<PlayerView> split(ViewSize size, int players)
    {
        final List<PlayerView> views = new ArrayList<>(players);
        final int width = players == 1 ? size.width() : size.width() / players / 2 * 2;
        for (int player = 0; player < players; player++)
        {
            final int left = player == 0 ? 0 : player * (size.width() - width) / (players - 1);
            views.add(new PlayerView(player, new Viewport(left, 0, width, size.height())));
        }
        return views;
    }

    /**
     * Add the touches of the step to the actions of the devices, the controls clear of the gestures of the system.
     * 
     * @param state The input state of the first player, advanced.
     * @param input The actions of his devices in this step, changed.
     */
    void apply(InputState state, ActionFrame input)
    {
        if (area != null)
        {
            area.clear(controls);
        }
        controls.read(state);
        controls.merge(input);
    }

    /**
     * Get the controls.
     * 
     * @return The controls.
     */
    TouchControls getControls()
    {
        return controls;
    }

    /**
     * Draw the controls.
     * 
     * @param frame The frame.
     */
    void render(CommandBuffer frame)
    {
        view.render(frame, controls);
    }

    @Override
    public void close()
    {
        shapes.close();
    }
}
