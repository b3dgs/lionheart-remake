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

import java.util.ArrayList;
import java.util.List;

/**
 * The parameters of a type of object: the first ones, then a group that repeats, such as the points of a platform.
 * 
 * @param first The first parameters.
 * @param repeated The parameters of each group after them, empty for none.
 */
public record ObjectParameters(List<ObjectParameter> first, List<ObjectParameter> repeated)
{
    /**
     * Copy the parameters.
     */
    public ObjectParameters
    {
        first = List.copyOf(first);
        repeated = List.copyOf(repeated);
    }

    /**
     * Get the parameter of a number.
     * 
     * @param number The number, from 1.
     * @return The parameter, one without description beyond those of the type.
     */
    public ObjectParameter get(int number)
    {
        final ObjectParameter found;
        if (number <= first.size())
        {
            found = first.get(number - 1);
        }
        else if (repeated.isEmpty())
        {
            found = ObjectParameter.of(number);
        }
        else
        {
            found = repeated.get((number - 1 - first.size()) % repeated.size());
        }
        return found;
    }

    /**
     * Get the number of groups.
     * 
     * @param count The number of parameters of an object.
     * @return The number of whole groups after the first parameters.
     */
    public int getGroups(int count)
    {
        return repeated.isEmpty() ? 0 : Math.max(0, count - first.size()) / repeated.size();
    }

    /**
     * Get the values of an object just placed.
     * 
     * @return The values: those of the first parameters, then one group.
     */
    public List<Integer> getInitial()
    {
        final List<Integer> values = new ArrayList<>();
        first.forEach(parameter -> values.add(Integer.valueOf(parameter.initial())));
        repeated.forEach(parameter -> values.add(Integer.valueOf(parameter.initial())));
        if (values.isEmpty())
        {
            values.add(Integer.valueOf(0));
        }
        return values;
    }
}
