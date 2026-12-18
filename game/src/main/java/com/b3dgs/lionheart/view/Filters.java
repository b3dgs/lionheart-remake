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
package com.b3dgs.lionheart.view;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.b3dgs.lionengine.render.OutputFilter;

/**
 * The output filters of the engine offered to the player (requirement V7): none by default, then those the renderer
 * supports among the standard ones. The accidents of the Amiga display are not reproduced. The option that keeps the
 * choice and the request of the launcher, {@code DisplayRequest}, are outside the view.
 */
public final class Filters
{
    /** The filter by default: none. */
    public static final OutputFilter DEFAULT = OutputFilter.NONE;
    /** The standard filters of the engine, in the order offered. */
    private static final List<OutputFilter> STANDARD = List.of(OutputFilter.NONE,
                                                               OutputFilter.BILINEAR,
                                                               OutputFilter.HQ2X,
                                                               OutputFilter.HQ3X,
                                                               OutputFilter.CRT);

    /**
     * Get the filters offered.
     * 
     * @param supported Tells if the renderer supports a filter ({@code RenderBackend::isSupported}).
     * @return The filters, {@link #DEFAULT} first, unmodifiable.
     */
    public static List<OutputFilter> offered(Predicate<OutputFilter> supported)
    {
        final List<OutputFilter> offered = new ArrayList<>(STANDARD.size());
        for (final OutputFilter filter : STANDARD)
        {
            if (filter.equals(DEFAULT) || supported.test(filter))
            {
                offered.add(filter);
            }
        }
        return List.copyOf(offered);
    }

    /**
     * Get the filters of the display request for a choice.
     * 
     * @param chosen The filter chosen.
     * @return The filters to request, empty for {@link #DEFAULT}.
     */
    public static List<OutputFilter> request(OutputFilter chosen)
    {
        return DEFAULT.equals(chosen) ? List.of() : List.of(chosen);
    }

    /**
     * No instance.
     */
    private Filters()
    {
        throw new UnsupportedOperationException();
    }
}
