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
 * A parameter of a type of object.
 * 
 * @param name Its name.
 * @param tip What it does, empty when the name is enough.
 * @param unit Its unit.
 * @param initial The value of an object just placed.
 * @param min The lowest value.
 * @param max The highest value.
 * @param choices The names of its values for {@link ObjectUnit#CHOICE}, the first one {@code min}; else empty.
 */
public record ObjectParameter(String name, String tip, ObjectUnit unit, int initial, int min, int max,
                              List<String> choices)
{
    /** The lowest value of a word of the original. */
    public static final int LOWEST = Short.MIN_VALUE;
    /** The highest value of a word of the original. */
    public static final int HIGHEST = Short.MAX_VALUE;

    /**
     * Get a parameter nobody described.
     * 
     * @param number Its number, from 1.
     * @return The parameter.
     */
    public static ObjectParameter of(int number)
    {
        return new ObjectParameter("Parameter " + number, "", ObjectUnit.RAW, 0, LOWEST, HIGHEST, List.of());
    }

    /**
     * Copy the choices.
     */
    public ObjectParameter
    {
        choices = List.copyOf(choices);
    }
}
