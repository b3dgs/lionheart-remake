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
 * The debug view, of {@code --debug} and the development builds (requirement G8, docs/remake/debug-view.md): layers,
 * collision, boxes, markers, hit points, state of the hero, window of the logic, statistics of the frames, each
 * family switched by its action. It reads every package of the play and calls the engine; nothing calls it but the
 * scenes when it is asked. The screenshots of the key F12 (owner, 2026-12-21) work in every build: the drawing of the
 * frames of the scene package takes them.
 */
package com.b3dgs.lionheart.debug;
