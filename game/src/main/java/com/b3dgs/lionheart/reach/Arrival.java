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
 * Where a route leads the hero.
 * 
 * @param place The place of the hero after the last step played.
 * @param steps The steps played: those of the route, fewer if a life is lost or the stage ends before.
 * @param rest {@code true} if he stands at rest there, looking to the right: another route can start there.
 * @param lost {@code true} if he lost a life; the replay stops there.
 * @param hurts The hit points lost.
 * @param exit The name of the exit he took, {@code null} for none; the replay stops there.
 */
public record Arrival(Place place, int steps, boolean rest, boolean lost, int hurts, String exit)
{
}
