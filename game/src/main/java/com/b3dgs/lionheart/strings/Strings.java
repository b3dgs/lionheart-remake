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
package com.b3dgs.lionheart.strings;

import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.StringTableLoader;

/**
 * The texts the player sees, one strings file per language in the folder {@value #FOLDER} of the game resources.
 */
public final class Strings
{
    /** Key of the game title. */
    public static final String TITLE = "game.title";
    /** The reference language: every other file has its keys and placeholders. */
    public static final String REFERENCE = "en";
    /** The languages of the game, the reference first. */
    public static final List<String> LANGUAGES = List.of(REFERENCE, "fr", "es", "de", "pt", "it");
    /**
     * The characters the bitmap font of the game must have, each once, in the order of its cells: printable ASCII,
     * then the letters and signs of {@link #LANGUAGES}. A text may use no other character.
     */
    public static final String FONT_CHARACTERS = " !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`"
                                                 + "abcdefghijklmnopqrstuvwxyz{|}~"
                                                 + "ÀÁÂÃÄÇÈÉÊËÌÍÎÏÑÒÓÔÕÖÙÚÛÜßàáâãäçèéêëìíîïñòóôõöùúûüŒœ¡¿«»€’…ºª";
    /** Folder of the strings files in the game resources. */
    public static final String FOLDER = "strings/";

    /**
     * Get the key of the strings file of a language.
     * 
     * @param language The language code.
     * @return The resource key.
     */
    public static ResourceKey key(String language)
    {
        return new ResourceKey(FOLDER + language + ".json");
    }

    /**
     * Load the texts of a language, the missing ones read from the reference language.
     * 
     * @param resources The game resources.
     * @param language The language code, the reference language when the game has no file for it.
     * @return The texts.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is invalid.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     */
    public static StringTable load(Resources resources, String language)
    {
        final StringTableLoader loader = new StringTableLoader(resources);
        final StringTable reference = loader.load(key(REFERENCE));
        if (REFERENCE.equals(language) || !LANGUAGES.contains(language))
        {
            return reference;
        }
        return loader.load(key(language)).withFallback(reference);
    }

    /**
     * Private constructor.
     */
    private Strings()
    {
        throw new UnsupportedOperationException();
    }
}
