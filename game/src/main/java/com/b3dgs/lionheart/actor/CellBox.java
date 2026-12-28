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
package com.b3dgs.lionheart.actor;

/**
 * The box of some pictures of an actor type (objects.md, "Creation and drawing", 8: each graphic of the original has
 * its own hit box).
 * 
 * @param first The first cell of the sheet.
 * @param last The last cell of the sheet.
 * @param box The box, from the pivot of the sheet.
 */
public record CellBox(int first, int last, ActorBox box)
{
    /**
     * Tell if a picture has this box.
     * 
     * @param cell The cell of the sheet.
     * @return {@code true} if so.
     */
    public boolean has(int cell)
    {
        return cell >= first && cell <= last;
    }
}
