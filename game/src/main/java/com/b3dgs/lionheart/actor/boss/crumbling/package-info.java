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
 * A boss of bones that rises from the ground, walks to the hero, strikes the ground with a hand, throws bones and
 * falls to pieces at each third of its hit points before it assembles again, faster: a type of the remake alone. Owner:
 * batch G39. Description: docs/remake/desert.md, "Boss".
 * 
 * <p>
 * Its types and their classes are in {@link CrumblingRegistry}, the only registry of the package. It calls core, actor,
 * actor.part, actor.boss and the engine.
 */
package com.b3dgs.lionheart.actor.boss.crumbling;
