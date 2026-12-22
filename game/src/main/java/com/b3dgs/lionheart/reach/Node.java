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
package com.b3dgs.lionheart.reach;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * A state of the hero kept by a search, found by the holds from the state before.
 * 
 * @param parent The state before, {@code null} for the start.
 * @param holds The holds from the state before.
 * @param steps The steps from the start.
 * @param key The state, rounded: two nodes of the same key are the same for the search.
 * @param cell The cell of the hero and what is left to the actors around him, a part of the key.
 * @param left The way left to the goal, meters.
 * @param hurts The hit points lost.
 * @param near {@code true} if the hero stands beside the place where he has to end.
 * @param met {@code true} if the goal is met.
 */
record Node(Node parent, List<Hold> holds, int steps, long key, int cell, double left, int hurts, boolean near,
            boolean met)
{
    /**
     * Get the route from the start.
     * 
     * @return The route.
     */
    Route getRoute()
    {
        final Deque<List<Hold>> parts = new ArrayDeque<>();
        for (Node node = this; node != null; node = node.parent)
        {
            parts.push(node.holds);
        }
        final List<Hold> all = new ArrayList<>();
        parts.forEach(all::addAll);
        return new Route(all);
    }
}
