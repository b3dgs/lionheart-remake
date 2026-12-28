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
package com.b3dgs.lionheart.gallery;

import java.util.Locale;
import java.util.Set;

import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * What the gallery shows of a file, chosen by its path: the lists of the converters hold the data files too
 * (provenance, placements, stages), which the gallery does not show.
 */
public enum Kind
{
    /** A picture, shown at its size. */
    PICTURE,
    /** A sprite sheet, every animation played in turn. */
    SPRITE,
    /** A level: its sky, its tiles and some sprites of its world, scrolled. */
    LEVEL,
    /** A theme: its sky and its layers of the background, scrolled. */
    THEME,
    /** A sound effect: its wave, played on action. */
    SOUND,
    /** A music module, played on action. */
    MUSIC;

    /** Name of the file of a level. */
    private static final String LEVEL_FILE = "level.json";
    /** Suffix of the type files of the actors, beside their sheets. */
    private static final String TYPE_SUFFIX = "-type.json";
    /** Suffix of the offsets file of a sprite sheet. */
    private static final String OFFSETS_SUFFIX = "-offsets.json";
    /** Name of the provenance files. */
    private static final String PROVENANCE = "provenance.json";
    /** The sheets of the hero. */
    private static final Set<String> HERO = Set.of("hero/hero.json",
                                                    "hero/hero-hang.json",
                                                    "hero/hero-trail.json");

    /**
     * Get what the gallery shows of a file.
     * 
     * @param file The file of a list.
     * @return The kind, {@code null} if the gallery does not show it.
     */
    public static Kind of(ResourceKey file)
    {
        final String path = file.path().toLowerCase(Locale.ROOT);
        return switch (file.getExtension() == null ? "" : file.getExtension().toLowerCase(Locale.ROOT))
        {
            case "png" -> PICTURE;
            case "wav" -> SOUND;
            case "sa" -> MUSIC;
            case "json" -> ofData(path);
            default -> null;
        };
    }

    /**
     * Get what the gallery shows of a data file.
     * 
     * @param path The path of the file, in lower case.
     * @return The kind, {@code null} if the gallery does not show it.
     */
    private static Kind ofData(String path)
    {
        final String name = path.substring(path.lastIndexOf('/') + 1);
        Kind kind = null;
        if (LEVEL_FILE.equals(name) && path.contains("/levels/"))
        {
            kind = LEVEL;
        }
        else if (!PROVENANCE.equals(name) && path.contains("/theme/"))
        {
            kind = THEME;
        }
        else if (isSheet(path, name))
        {
            kind = SPRITE;
        }
        return kind;
    }

    /**
     * Check if a data file is a sprite sheet: the sheets are in the folders of the sprites, the panel and the hero.
     * 
     * @param path The path of the file, in lower case.
     * @param name The name of the file.
     * @return {@code true} for a sprite sheet.
     */
    private static boolean isSheet(String path, String name)
    {
        final boolean folder = path.contains("/sprites/") || path.startsWith("panel/") || HERO.contains(path);
        return folder && !PROVENANCE.equals(name) && !name.endsWith(TYPE_SUFFIX) && !name.endsWith(OFFSETS_SUFFIX);
    }
}
