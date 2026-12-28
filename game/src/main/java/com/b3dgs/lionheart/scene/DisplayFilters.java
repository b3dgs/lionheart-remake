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

import java.util.List;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.render.hqx.HqxTable;
import com.b3dgs.lionheart.save.Options;

/**
 * The output filter of the options on the display, tried on the renderer before it is shown: a graphics driver may
 * refuse the shader of a filter the renderer supports, which would end the game at the next frame. A filter refused is
 * replaced by none, with a warning in the log; the option of the player stays as he chose it.
 * 
 * @param platform The platform owning the display.
 * @param renderer The renderer that draws the filters.
 * @param log The log, told of a filter refused.
 */
record DisplayFilters(Platform platform, RenderBackend renderer, Log log)
{
    /** Start of the warning of a filter refused, before its id. */
    static final String REFUSED = "Filter refused by the renderer, none is shown:";

    /**
     * Create the filters of a start, and try the ones the launcher asked for at the creation of the platform, saved by
     * the player. A filter can only be tried once the loop runs, so the platform starts without: the filters accepted
     * are shown from the second frame, under the black of the first fade. The rules of {@code HQ2X} and {@code HQ3X},
     * an optional module of the engine, are given to the renderer first: without them the menu offers neither.
     * 
     * @param platform The platform owning the display, not started.
     * @param renderer The renderer that draws the filters.
     * @param log The log, told of a filter refused.
     * @param inbox The inbox of the loop.
     * @return The filters.
     */
    static DisplayFilters start(Platform platform, RenderBackend renderer, Log log, Inbox inbox)
    {
        renderer.registerHqx(new HqxTable());
        final DisplayFilters display = new DisplayFilters(platform, renderer, log);
        final DisplayRequest asked = platform.getDisplayRequest();
        if (!asked.filters().isEmpty())
        {
            platform.apply(asked.withFilters(List.of()));
            inbox.post(() -> platform.apply(display.check(asked)));
        }
        return display;
    }

    /**
     * Apply the filter, the scaling and the vertical synchronization of the options to the display, after a
     * change. Runtime thread only.
     * 
     * @param options The options.
     */
    void apply(Options options)
    {
        platform.apply(check(Game.display(platform, options)));
    }

    /**
     * Try the filters of a request. A filter the renderer does not support is left to the platform, which has a
     * replacement for it.
     * 
     * @param request The request.
     * @return The request, without filter when the renderer refuses one.
     */
    private DisplayRequest check(DisplayRequest request)
    {
        for (final OutputFilter filter : request.filters())
        {
            if (renderer.isSupported(filter) && !renderer.prepare(filter))
            {
                log.log(LogLevel.WARNING, REFUSED, filter.id());
                return request.withFilters(List.of());
            }
        }
        return request;
    }
}
