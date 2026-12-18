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
package com.b3dgs.lionheart.convert.picture;

import java.util.Collection;
import java.util.TreeSet;

import com.b3dgs.lionengine.JsonWriter;

/**
 * The {@code provenance.json} of a folder of converted pictures: the author, the source, the license and the tool of
 * each file, as {@code scripts/check-assets.py} reads it.
 */
final class Provenance
{
    /** Name of the tool. */
    private static final String TOOL = "lionheart-remake-convert";

    /**
     * Write the provenance of a folder.
     * 
     * @param names The names of its files.
     * @return The bytes.
     */
    static byte[] bytes(Collection<String> names)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name("format").value("game.provenance");
        writer.name("version").value(1);
        writer.name("files").beginObject();
        for (final String name : new TreeSet<>(names))
        {
            writer.name(name).beginObject();
            writer.name("author").value("Thalion Software GmbH, 1993");
            writer.name("source").value("generated");
            writer.name("license").value("LicenseRef-Thalion-Lionheart");
            writer.name("tools").beginArray().value(TOOL).endArray();
            writer.name("comment").value("Converted from original/. All rights reserved by their holders,"
                                         + " published by decision of the repository owner");
            writer.endObject();
        }
        writer.endObject();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Create the helper, never used.
     */
    private Provenance()
    {
        throw new UnsupportedOperationException();
    }
}
