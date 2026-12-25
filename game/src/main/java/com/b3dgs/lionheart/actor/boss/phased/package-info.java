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
/**
 * A boss of several phases and its objects: the last boss of 7_2, its flyer, its statue and its shot, its posts, its
 * platforms and its balls, and the fight they share ({@link PhasedFight}). Owner: batch G20. Specs:
 * docs/reference/specs/bosses.md, "Boss 7" to "The statue in colours 3, 4, 5".
 * 
 * <p>
 * Its types and their classes are in {@link PhasedRegistry}, the only registry of the package. It calls core, actor,
 * actor.boss, the parts it drives ({@code actor.part}) and the engine; the line of the lava ({@code WaterLine}), the
 * height of the level ({@code LevelHeight}) and the look of the heroes ({@code HeroLook}, {@code HeroSight}) are state
 * of {@code actor}.
 */
package com.b3dgs.lionheart.actor.boss.phased;
