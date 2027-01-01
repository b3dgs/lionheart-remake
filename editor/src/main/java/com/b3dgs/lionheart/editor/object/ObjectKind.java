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
package com.b3dgs.lionheart.editor.object;

import java.util.List;

/**
 * A type of object: its name, what it does and what its parameters mean.
 * 
 * @param type The type, column tactic of {@code original/enemies.tsv}.
 * @param text Its name, its group and what it does.
 * @param parameters Its parameters.
 * @param flags The bits of its flags that are its own.
 * @param shape What its parameters draw.
 * @param handle The parameter of the distance drawn, from 1, 0 for none.
 */
public record ObjectKind(int type, Text text, ObjectParameters parameters, List<ObjectFlag> flags, ObjectShape shape,
                         int handle)
{
    /**
     * Get a type nobody described.
     * 
     * @param type The type.
     * @return The kind, its parameters numbered.
     */
    public static ObjectKind of(int type)
    {
        return new ObjectKind(type,
                              new Text("Type " + type, ObjectGroup.DEVICES, ""),
                              new ObjectParameters(List.of(), List.of()),
                              List.of(),
                              ObjectShape.NONE,
                              0);
    }

    /**
     * Copy the flags.
     */
    public ObjectKind
    {
        flags = List.copyOf(flags);
    }

    /**
     * The texts of a type.
     * 
     * @param name Its name.
     * @param group Its group.
     * @param about What it does, empty when nobody said it.
     */
    public record Text(String name, ObjectGroup group, String about)
    {
        // Data only.
    }
}
