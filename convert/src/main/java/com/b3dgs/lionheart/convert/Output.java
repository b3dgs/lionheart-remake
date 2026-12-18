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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.gallery.Contents;

/**
 * The output of a converter: the files it writes under a folder, the resources of the game or a temporary folder of
 * {@code --check}, each written whole and once.
 */
public final class Output
{
    /**
     * A character of a part of a path: an ASCII lowercase letter, digit, hyphen or underscore (Unicode classes kept to
     * ASCII, since the path is a file name of every platform).
     */
    private static final String PART = "[-_\\p{Lower}\\p{Digit}&&\\p{ASCII}]";
    /** Form of a folder or a name: parts separated by dots. */
    private static final String SEGMENT = PART + "++(\\." + PART + "++)*+";
    /** Form of a path: folders and a name of lowercase letters, digits, dots, hyphens and underscores. */
    private static final Pattern PATH = Pattern.compile(SEGMENT + "(/" + SEGMENT + ")*+",
                                                        Pattern.UNICODE_CHARACTER_CLASS);

    /** The folder of the files. */
    private final Path root;
    /** The paths written, sorted. */
    private final Set<String> written = new TreeSet<>();

    /**
     * Create an output.
     * 
     * @param root The folder of the files.
     */
    public Output(Path root)
    {
        super();

        this.root = root;
    }

    /**
     * Write a file, its folders created.
     * 
     * @param path The path of the file under the folder, with {@code /}: {@code worlds/swamp/sprites/frog.png}.
     * @param bytes The whole content.
     * @throws IOException If it cannot be written.
     * @throws IllegalArgumentException If the path is not a plain relative path of lowercase names, is an override, is
     *             in the folder of the lists of the gallery, or was already written.
     */
    public void write(String path, byte[] bytes) throws IOException
    {
        if (!PATH.matcher(path).matches())
        {
            throw new IllegalArgumentException("Not a path of the resources: " + path);
        }
        if (path.contains(DataFiles.OVERRIDE + ".") || path.endsWith(DataFiles.OVERRIDE))
        {
            throw new IllegalArgumentException("An override is written by hand, never converted: " + path);
        }
        if (path.startsWith(Contents.FOLDER))
        {
            throw new IllegalArgumentException("The lists of the gallery are written by the command line: " + path);
        }
        if (!written.add(path))
        {
            throw new IllegalArgumentException("Written twice: " + path);
        }
        final Path file = root.resolve(path);
        Files.createDirectories(file.getParent());
        Files.write(file, bytes);
    }

    /**
     * Get the files written.
     * 
     * @return The keys of the files, sorted.
     */
    public List<ResourceKey> getFiles()
    {
        final List<ResourceKey> files = new ArrayList<>();
        for (final String path : written)
        {
            files.add(new ResourceKey(path));
        }
        return files;
    }
}
