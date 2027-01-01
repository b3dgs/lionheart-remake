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
package com.b3dgs.lionheart.cinematic;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * What a language changes in the credits of the original, and what the remake adds to them (docs/remake/credits.md).
 * The entries it does not name stay those of the original ({@link Credits#with(CreditsLanguage, boolean)}).
 * 
 * @param parts The parts, in the order of the credits of the original.
 */
public record CreditsLanguage(List<CreditsLanguage.Part> parts)
{
    /** Format of the file. */
    public static final String FORMAT = DataFiles.PREFIX + "cinematic-credits-language";
    /** Version of the format. */
    public static final int VERSION = 1;
    /** Folder of the files in the game resources, one per language. */
    public static final String FOLDER = "cinematics/credits";

    /** Members of a part. */
    private static final Schema PART = new Schema();
    /** Place. */
    private static final Parameter<Integer> AT = PART.integer("at")
                                                     .description("Entry of the original the part starts at, from 0.")
                                                     .min(Integer.valueOf(0))
                                                     .required();
    /** Entries translated. */
    private static final Parameter<Integer> COUNT = PART.integer("count")
                                                        .description("Entries translated, 0 for an addition.")
                                                        .min(Integer.valueOf(0))
                                                        .required();
    /** Wait before an addition. */
    private static final Parameter<Integer> AFTER = PART.integer("after")
                                                        .description("Lines from the entry before to an addition.")
                                                        .min(Integer.valueOf(0))
                                                        .defaultValue(Integer.valueOf(0));
    /** Entries. */
    private static final Parameter<List<Configuration>> ENTRIES = PART.object("credits", Credits.ENTRY)
                                                                      .description("The entries shown, in order.")
                                                                      .list()
                                                                      .required();
    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Parts. */
    private static final Parameter<List<Configuration>> PART_LIST = SCHEMA.object("parts", PART)
                                                                          .description("The parts, in order.")
                                                                          .list()
                                                                          .required();

    static
    {
        PART.close();
        SCHEMA.close();
    }

    /**
     * Check the parts.
     * 
     * @param parts The parts, in the order of the credits of the original.
     */
    public CreditsLanguage
    {
        parts = List.copyOf(parts);
    }

    /**
     * Get the schema of the file.
     * 
     * @return The schema.
     */
    public static Schema getSchema()
    {
        return SCHEMA;
    }

    /**
     * Get the key of the file of a language.
     * 
     * @param language The language code, one of the strings of the game.
     * @return The resource key.
     */
    public static ResourceKey key(String language)
    {
        return new ResourceKey(FOLDER + "/" + language + ".json");
    }

    /**
     * Load the parts.
     * 
     * @param resources The resources.
     * @param language The language code, one of the strings of the game.
     * @return The parts.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is not valid.
     */
    public static CreditsLanguage load(Resources resources, String language)
    {
        return read(DataFiles.read(resources, key(language)));
    }

    /**
     * Read the parts.
     * 
     * @param root The root of the document.
     * @return The parts.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is not valid.
     */
    public static CreditsLanguage read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final List<Part> parts = new ArrayList<>();
        for (final Configuration part : PART_LIST.read(configuration))
        {
            parts.add(new Part(AT.readInt(part),
                               COUNT.readInt(part),
                               AFTER.readInt(part),
                               Credits.readEntries(ENTRIES.read(part))));
        }
        configuration.checkAllRead();
        return new CreditsLanguage(parts);
    }

    /**
     * A part: the translation of entries of the original, or an addition of the remake before one of them.
     * 
     * @param at The entry of the original the part starts at, from 0.
     * @param count The entries of the original translated, 0 for an addition.
     * @param after The lines from the entry before to an addition; what is left of the wait of that entry comes after
     *            the addition.
     * @param credits The entries shown, in order.
     */
    public record Part(int at, int count, int after, List<Credits.Entry> credits)
    {
        /**
         * Check the part.
         * 
         * @param at The entry of the original the part starts at, from 0.
         * @param count The entries of the original translated, 0 for an addition.
         * @param after The lines from the entry before to an addition.
         * @param credits The entries shown, in order.
         */
        public Part
        {
            credits = List.copyOf(credits);
        }

        /**
         * Tell if the part is an addition of the remake.
         * 
         * @return {@code true} for an addition, {@code false} for a translation.
         */
        public boolean isAddition()
        {
            return count == 0;
        }
    }
}
