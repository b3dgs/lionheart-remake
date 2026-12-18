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
package com.b3dgs.lionheart.save;

import java.util.List;
import java.util.function.UnaryOperator;

import com.b3dgs.lionengine.JsonObject;

/**
 * The hook that brings a saved document of an older version to the current one: one step per version, the step at
 * index {@code n - 1} bringing the version {@code n} to {@code n + 1}. A step changes the members only; the reader
 * then reads the result as a document of its current version.
 */
public final class Migrations
{
    /**
     * Bring a document to the current version.
     * 
     * @param root The root of the document, read with its format checked.
     * @param version The version of the document, from 1 to {@code steps.size() + 1}.
     * @param steps The steps from each version to the next, in order.
     * @return The root of the document in the current version, the same if it already is.
     * @throws IllegalArgumentException If the version has no step to the current one.
     */
    public static JsonObject upgrade(JsonObject root, int version, List<UnaryOperator<JsonObject>> steps)
    {
        if (version < 1 || version > steps.size() + 1)
        {
            throw new IllegalArgumentException("No migration from the version " + version);
        }
        JsonObject current = root;
        for (int i = version - 1; i < steps.size(); i++)
        {
            current = steps.get(i).apply(current);
        }
        return current;
    }

    /**
     * Private constructor.
     */
    private Migrations()
    {
        throw new UnsupportedOperationException();
    }
}
