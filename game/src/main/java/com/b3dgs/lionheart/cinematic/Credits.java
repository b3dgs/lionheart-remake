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
 * The credits of the extro (specs/cinematics.md 11.4), written by the
 * converter from {@code original/programs/texts.tsv}: in English, as the original gives them, with the names of its
 * authors. A language translates a part of them and adds those of the remake ({@link CreditsLanguage}).
 * 
 * @param entries The entries, in order.
 */
public record Credits(List<Credits.Entry> entries)
{
    /** Format of the file. */
    public static final String FORMAT = DataFiles.PREFIX + "cinematic-credits";
    /** Version of the format. */
    public static final int VERSION = 1;
    /** The credits of the extro. */
    public static final ResourceKey EXTRO = new ResourceKey("cinematics/extro/credits.json");
    /** No credits. */
    public static final Credits NONE = new Credits(List.of());

    /** Members of an entry. */
    static final Schema ENTRY = new Schema();
    /** Wait. */
    private static final Parameter<Integer> WAIT = ENTRY.integer("wait")
                                                        .description("Lines from this entry to the next.")
                                                        .min(Integer.valueOf(0))
                                                        .required();
    /** Column. */
    private static final Parameter<Integer> X = ENTRY.integer("x")
                                                     .description("Left of the text, pixels.")
                                                     .min(Integer.valueOf(0))
                                                     .required();
    /** Font. */
    private static final Parameter<Boolean> LARGE = ENTRY.bool("large")
                                                         .description("True for the large font.")
                                                         .required();
    /** Text. */
    private static final Parameter<String> TEXT = ENTRY.text("text").description("The text.").required();
    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Entries. */
    private static final Parameter<List<Configuration>> ENTRY_LIST = SCHEMA.object("credits", ENTRY)
                                                                        .description("The entries, in order.")
                                                                        .list()
                                                                        .required();

    static
    {
        ENTRY.close();
        SCHEMA.close();
    }

    /**
     * Check the credits.
     * 
     * @param entries The entries, in order.
     */
    public Credits
    {
        entries = List.copyOf(entries);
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
     * Load the credits.
     * 
     * @param resources The resources.
     * @param key The file.
     * @return The credits.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is not valid.
     */
    public static Credits load(Resources resources, ResourceKey key)
    {
        return read(DataFiles.read(resources, key));
    }

    /**
     * Read the credits.
     * 
     * @param root The root of the document.
     * @return The credits.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is not valid.
     */
    public static Credits read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final List<Entry> entries = readEntries(ENTRY_LIST.read(configuration));
        configuration.checkAllRead();
        return new Credits(entries);
    }

    /**
     * Read a list of entries.
     * 
     * @param list The members of each entry.
     * @return The entries.
     */
    static List<Entry> readEntries(List<Configuration> list)
    {
        final List<Entry> entries = new ArrayList<>();
        for (final Configuration entry : list)
        {
            entries.add(new Entry(WAIT.readInt(entry),
                                  X.readInt(entry),
                                  LARGE.read(entry).booleanValue(),
                                  TEXT.read(entry)));
        }
        return entries;
    }

    /**
     * Get these credits, those of the original, in a language.
     * 
     * @param language The translations of the language and the additions of the remake.
     * @param additions {@code true} with the additions of the remake, {@code false} with the translations only.
     * @return The credits: each entry not translated is the one of the original, in its order.
     */
    public Credits with(CreditsLanguage language, boolean additions)
    {
        final List<Entry> shown = new ArrayList<>();
        int next = 0;
        for (final CreditsLanguage.Part part : language.parts())
        {
            shown.addAll(entries.subList(next, part.at()));
            next = part.at() + part.count();
            if (!part.isAddition())
            {
                shown.addAll(part.credits());
            }
            else if (additions)
            {
                final int before = shown.size() - 1;
                final int left = shown.get(before).lines() - part.after();
                shown.set(before, shown.get(before).withLines(part.after()));
                shown.addAll(part.credits());
                final Entry last = shown.get(shown.size() - 1);
                shown.set(shown.size() - 1, last.withLines(last.lines() + left));
            }
        }
        shown.addAll(entries.subList(next, entries.size()));
        return new Credits(shown);
    }

    /**
     * Get the lines of the whole list: the sum of the waits.
     * 
     * @return The lines.
     */
    int getLines()
    {
        int lines = 0;
        for (final Entry entry : entries)
        {
            lines += entry.lines();
        }
        return lines;
    }

    /**
     * An entry of the credits.
     * 
     * @param lines The lines from this entry to the next (its wait), 0 for at once.
     * @param x The left of the text, pixels.
     * @param large {@code true} for the large font.
     * @param text The text.
     */
    public record Entry(int lines, int x, boolean large, String text)
    {
        /**
         * Get this entry with another wait.
         * 
         * @param wait The lines from this entry to the next.
         * @return The entry.
         */
        Entry withLines(int wait)
        {
            return new Entry(wait, x, large, text);
        }
    }
}
