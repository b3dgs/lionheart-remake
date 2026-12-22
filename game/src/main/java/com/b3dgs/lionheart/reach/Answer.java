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
 * The answer of a search. A route found is a proof, played by the real hero; no route found is none: it says "no route
 * found within the budget", never "cannot be reached".
 * 
 * @param found {@code true} if the route leads to the goal.
 * @param route The route to the goal, else to the nearest place to the goal reached.
 * @param arrival Where the route leads, played again from its start.
 * @param left The way left from there to the goal, meters, an estimate over the cells of the level; 0 when found.
 * @param tries The plays tried.
 */
public record Answer(boolean found, Route route, Arrival arrival, double left, int tries)
{
}
