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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.render.OutputFilter;

/**
 * Test {@link Filters} by requirement V7: the filters of the engine offered, off by default.
 */
final class FiltersTest
{
    /**
     * Test the filters offered: none first, then those supported.
     */
    @Test
    void testOffered()
    {
        assertEquals(List.of(OutputFilter.NONE), Filters.offered(filter -> false));
        assertEquals(List.of(OutputFilter.NONE, OutputFilter.HQ2X, OutputFilter.CRT),
                     Filters.offered(filter -> filter.equals(OutputFilter.HQ2X) || filter.equals(OutputFilter.CRT)));
        assertEquals(5, Filters.offered(filter -> true).size());
    }

    /**
     * Test the request: empty by default.
     */
    @Test
    void testRequest()
    {
        assertEquals(OutputFilter.NONE, Filters.DEFAULT);
        assertEquals(List.of(), Filters.request(Filters.DEFAULT));
        assertEquals(List.of(OutputFilter.CRT), Filters.request(OutputFilter.CRT));
    }
}
