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
 * The tool "can this place be reached" (requirements E4 and E7): a search of a route with the real hero, headless, and
 * the replay of a route. {@link com.b3dgs.lionheart.reach.Reach} is its entry. Nothing here runs during a play: the
 * checks of the editor and the random levels call it. It calls core, input, actor, hero, fight, stage, strings,
 * view, scene and the engine.
 */
package com.b3dgs.lionheart.reach;
