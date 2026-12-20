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
package com.b3dgs.lionheart.convert.cinematic;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The pictures of a folder of {@code cinematics/}.
 * 
 * @param folder The folder in {@code cinematics/}.
 * @param sources The pictures.
 */
public record Folder(String folder, List<CinematicPictures.Source> sources)
{
    /** Mark of a series of files numbered from 00, followed by their count. */
    private static final String SERIES = "*";
    /** Start of an option of a picture. */
    private static final String OPTION = "+";
    /** Mark of a file of frames side by side, followed by their count. */
    private static final String STRIP = "/";

    /**
     * Check the set.
     * 
     * @param folder The folder in {@code cinematics/}.
     * @param sources The pictures.
     */
    public Folder
    {
        sources = List.copyOf(sources);
    }

    /**
     * Create the pictures of a folder from their lines: the name in the game, the folder of the program, then its
     * files without extension, separated by a space. A file {@code name*n} is the series {@code name00} to
     * {@code name<n - 1>}, one frame each; a file {@code name/n} holds n frames side by side. A word that starts
     * with {@code +} is an option of {@link PictureEffects}.
     * 
     * @param folder The folder in {@code cinematics/}.
     * @param lines The pictures, one per line.
     * @return The pictures of the folder.
     */
    public static Folder of(String folder, String... lines)
    {
        final List<CinematicPictures.Source> sources = new ArrayList<>();
        for (final String line : lines)
        {
            final String[] words = line.split(" ");
            final List<String> files = new ArrayList<>();
            final List<String> options = new ArrayList<>();
            int frames = 0;
            for (int i = 2; i < words.length; i++)
            {
                if (words[i].startsWith(OPTION))
                {
                    options.add(words[i].substring(OPTION.length()));
                }
                else
                {
                    frames += add(words[i], files);
                }
            }
            sources.add(new CinematicPictures.Source(words[0], words[1], files, frames, options));
        }
        return new Folder(folder, sources);
    }

    /**
     * Add the files of a word of a line.
     * 
     * @param word The file, a series or a file of frames.
     * @param files The files.
     * @return The number of frames added.
     */
    private static int add(String word, List<String> files)
    {
        final int count;
        if (word.contains(SERIES))
        {
            final String prefix = word.substring(0, word.indexOf(SERIES));
            count = Integer.parseInt(word.substring(word.indexOf(SERIES) + 1));
            for (int i = 0; i < count; i++)
            {
                files.add(prefix + String.format(Locale.ROOT, "%02d", Integer.valueOf(i)));
            }
        }
        else if (word.contains(STRIP))
        {
            files.add(word.substring(0, word.indexOf(STRIP)));
            count = Integer.parseInt(word.substring(word.indexOf(STRIP) + 1));
        }
        else
        {
            files.add(word);
            count = 1;
        }
        return count;
    }
}
