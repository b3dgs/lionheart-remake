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

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionheart.panel.HintView;

/**
 * The text of a network game in the middle of the frame: who is awaited, how long he may still answer, that he left
 * (docs/remake/network.md, "Wait").
 */
final class NetworkView implements AutoCloseable
{
    /** Text while the stage of the other player is not ready. */
    static final String WAIT = "network.wait";
    /** Text while the other player does not answer. */
    static final String SILENT = "network.silent";
    /** Text once the guest left. */
    static final String GONE = "network.gone";
    /** Text while the host answers the question of the continue. */
    static final String CHOICE = "network.choice";

    /** The images. */
    private final ImageCache cache;
    /** The view of the text. */
    private final HintView view;

    /**
     * Create the view.
     * 
     * @param services The services of the launcher.
     */
    NetworkView(PlayServices services)
    {
        super();

        cache = new ImageCache(services.resources(), services.textures());
        view = new HintView(cache, services.resources(), services.textures());
    }

    /**
     * Get the text of a player awaited.
     * 
     * @param services The services of the launcher.
     * @param player The index of the player awaited.
     * @param seconds The seconds he may still answer in, 0 while he answers and only loads.
     * @return The text.
     */
    static String getWait(PlayServices services, int player, int seconds)
    {
        final StringBuilder text = new StringBuilder();
        if (seconds > 0)
        {
            services.strings().append(text, SILENT, String.valueOf(player + 1), String.valueOf(seconds));
        }
        else
        {
            services.strings().append(text, WAIT, String.valueOf(player + 1));
        }
        return text.toString();
    }

    /**
     * Draw the text in the middle of the frame.
     * 
     * @param frame The frame.
     * @param text The text, {@code null} for none.
     */
    void render(CommandBuffer frame, String text)
    {
        if (text != null)
        {
            view.renderMiddle(frame, text, new Viewport(0, 0, frame.getLogicalWidth(), frame.getLogicalHeight()));
        }
    }

    @Override
    public void close()
    {
        view.close();
    }
}
