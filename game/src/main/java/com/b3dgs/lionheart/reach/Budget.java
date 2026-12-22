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

/**
 * What a search may spend. It counts plays, not seconds, so that the same search stops at the same point on every
 * machine.
 * 
 * @param steps The most steps of a route.
 * @param tries The most plays tried, each a stage created then the route played again from its start.
 * @param hurts The most hit points a route may lose, 0 for a route without a hit.
 */
public record Budget(int steps, int tries, int hurts)
{
    /** A block of a level or the way between two checkpoints, without a hit. */
    public static final Budget DEFAULT = new Budget(3000, 12_000, 0);

    /**
     * Get this budget with other hit points to lose.
     * 
     * @param points The most hit points a route may lose.
     * @return The budget.
     */
    public Budget withHurts(int points)
    {
        return new Budget(steps, tries, points);
    }
}
