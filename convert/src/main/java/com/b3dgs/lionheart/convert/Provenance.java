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
package com.b3dgs.lionheart.convert;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeSet;

import com.b3dgs.lionengine.JsonWriter;

/**
 * The {@code provenance.json} of a folder of converted files: the author, the source, the license and the tool of each
 * file, as {@code scripts/check-assets.py} reads it.
 */
public final class Provenance
{
    /** Author of the original material. */
    public static final String THALION = "Thalion Software GmbH, 1993";
    /** License of the original material. */
    public static final String THALION_LICENSE = "LicenseRef-Thalion-Lionheart";
    /** Comment of a file converted from the original material. */
    public static final String FROM_ORIGINAL = "Converted from original/. All rights reserved by their holders,"
                                               + " published by decision of the repository owner";
    /** Name of the tool. */
    private static final String TOOL = "lionheart-remake-convert";

    /**
     * Write the provenance of files of the same origin, sorted by name.
     * 
     * @param names The names of the files.
     * @param origin Their origin.
     * @return The bytes.
     */
    public static byte[] bytes(Collection<String> names, Origin origin)
    {
        final Map<String, Origin> files = new LinkedHashMap<>();
        for (final String name : new TreeSet<>(names))
        {
            files.put(name, origin);
        }
        return bytes(files);
    }

    /**
     * Write the provenance of files.
     * 
     * @param files The origin of each file, by name, written in the order of the map.
     * @return The bytes.
     */
    public static byte[] bytes(Map<String, Origin> files)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name("format").value("game.provenance");
        writer.name("version").value(1);
        writer.name("files").beginObject();
        for (final Map.Entry<String, Origin> file : files.entrySet())
        {
            final Origin origin = file.getValue();
            writer.name(file.getKey()).beginObject();
            writer.name("author").value(origin.author());
            writer.name("source").value("generated");
            writer.name("license").value(origin.license());
            writer.name("tools").beginArray().value(TOOL).endArray();
            if (origin.comment() != null)
            {
                writer.name("comment").value(origin.comment());
            }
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

    /**
     * What the provenance says of a file.
     * 
     * @param author The author.
     * @param license The license.
     * @param comment The comment, {@code null} if none.
     */
    public record Origin(String author, String license, String comment)
    {
        /** A file converted from the original material. */
        public static final Origin ORIGINAL = new Origin(THALION, THALION_LICENSE, FROM_ORIGINAL);
    }
}
