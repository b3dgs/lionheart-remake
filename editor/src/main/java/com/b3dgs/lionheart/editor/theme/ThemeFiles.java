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
package com.b3dgs.lionheart.editor.theme;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.b3dgs.lionengine.resources.FileProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * The files of the themes made in the data folder of the game: a theme, its pictures and the choices it is made from,
 * kept beside it ({@link ThemeChoices}). A file is as made when it is the one its kept choices give, else it was
 * changed by hand, and is written over only when asked.
 */
final class ThemeFiles
{
    /** Folder of the choices beside the themes, each file named as its theme. */
    static final String CHOICES = "choices/";

    /** The data folder of the game. */
    private final File data;
    /** Its files. */
    private final Resources resources;

    /**
     * Get the key of the file of the choices of a theme.
     * 
     * @param theme The theme file.
     * @return The key.
     */
    static ResourceKey choicesOf(ResourceKey theme)
    {
        final String folder = ThemeMaker.folder(theme);
        return new ResourceKey(folder + CHOICES + theme.path().substring(folder.length()));
    }

    /**
     * Get the key of the theme file of choices.
     * 
     * @param choices The file of the choices.
     * @return The key.
     * @throws IllegalArgumentException If the file is not in a folder of choices.
     */
    static ResourceKey themeOf(ResourceKey choices)
    {
        final String folder = ThemeMaker.folder(choices);
        if (!folder.endsWith('/' + CHOICES))
        {
            throw new IllegalArgumentException("The choices must be in the folder " + CHOICES + " beside the theme: "
                                               + choices.path());
        }
        return new ResourceKey(folder.substring(0, folder.length() - CHOICES.length())
                               + choices.path().substring(folder.length()));
    }

    /**
     * Create the files.
     * 
     * @param data The data folder of the game.
     */
    ThemeFiles(File data)
    {
        super();

        this.data = data;
        resources = new Resources(new FileProvider(data));
    }

    /**
     * Get the choices kept beside a theme.
     * 
     * @param theme The theme file.
     * @return The choices, {@code null} if none.
     */
    ThemeChoices getKept(ResourceKey theme)
    {
        final ResourceKey key = choicesOf(theme);
        return resources.exists(key) ? ThemeChoices.load(resources, key) : null;
    }

    /**
     * Check a theme file, changed by hand or not.
     * 
     * @param theme The theme file.
     * @return What is out of the limits of the Amiga.
     */
    List<AmigaLimits.Excess> check(ResourceKey theme)
    {
        return AmigaLimits.check(DataFiles.read(resources, theme).asObject());
    }

    /**
     * Make a theme and its pictures, unless one of them was changed by hand: it is none of the files that the choices
     * made now, the ones made before or the ones kept on the disk give.
     * 
     * @param theme The theme file.
     * @param choices The choices.
     * @param before The choices the theme was made from before, not kept yet, {@code null} if none.
     * @param force {@code true} to lose the changes made by hand.
     * @return The files changed by hand, nothing being written, empty if the theme was made.
     * @throws IOException If a file cannot be read or written.
     * @throws IllegalArgumentException If the choices give a theme out of the limits they keep.
     */
    List<String> make(ResourceKey theme, ThemeChoices choices, ThemeChoices before, boolean force) throws IOException
    {
        final Map<ResourceKey, byte[]> files = ThemeMaker.make(resources, theme, choices);
        final Map<ResourceKey, byte[]> changed = force ? new HashMap<>() : readOthers(files);
        for (final ThemeChoices made : Arrays.asList(before, getKept(theme)))
        {
            if (made != null && !changed.isEmpty())
            {
                final Map<ResourceKey, byte[]> given = ThemeMaker.make(resources, theme, made);
                changed.entrySet().removeIf(file -> Arrays.equals(given.get(file.getKey()), file.getValue()));
            }
        }
        if (changed.isEmpty())
        {
            for (final Map.Entry<ResourceKey, byte[]> file : files.entrySet())
            {
                write(file.getKey(), file.getValue());
            }
        }
        return changed.keySet().stream().map(ResourceKey::path).sorted().toList();
    }

    /**
     * Read the files on the disk that are not the ones given.
     * 
     * @param files The files given.
     * @return The files that are there and that are not the same, by key.
     * @throws IOException If a file cannot be read.
     */
    private Map<ResourceKey, byte[]> readOthers(Map<ResourceKey, byte[]> files) throws IOException
    {
        final Map<ResourceKey, byte[]> others = new HashMap<>();
        for (final Map.Entry<ResourceKey, byte[]> file : files.entrySet())
        {
            final File target = getFile(file.getKey());
            if (target.isFile())
            {
                final byte[] bytes = Files.readAllBytes(target.toPath());
                if (!Arrays.equals(bytes, file.getValue()))
                {
                    others.put(file.getKey(), bytes);
                }
            }
        }
        return others;
    }

    /**
     * Keep the choices of a theme beside it.
     * 
     * @param theme The theme file.
     * @param choices The choices.
     * @throws IOException If the file cannot be written.
     */
    void keep(ResourceKey theme, ThemeChoices choices) throws IOException
    {
        write(choicesOf(theme), choices.write());
    }

    /**
     * Get a file of the data folder.
     * 
     * @param key The key of the file.
     * @return The file.
     */
    private File getFile(ResourceKey key)
    {
        return new File(data, key.path());
    }

    /**
     * Write a file and its folder.
     * 
     * @param key The key of the file.
     * @param bytes The bytes.
     * @throws IOException If it cannot be written.
     */
    private void write(ResourceKey key, byte[] bytes) throws IOException
    {
        final File file = getFile(key);
        Files.createDirectories(Objects.requireNonNull(file.getAbsoluteFile().getParentFile()).toPath());
        Files.write(file.toPath(), bytes);
    }
}
