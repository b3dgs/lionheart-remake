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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.b3dgs.lionengine.JsonWriter;

/**
 * The credits of the extro ({@code credits 03CB2} of {@code x_3_ext}, specs/cinematics.md 11.4) from
 * {@code original/programs/texts.tsv} to the file {@value #FILE} (format {@value #FORMAT}): one entry per line of the
 * list, its wait in lines before the next entry, its column, its font and its text, in English as in the original.
 * The fonts of the game have no grave accent: the original uses it as an apostrophe, the file gives the apostrophe.
 */
public final class CreditsText
{
    /** File of the credits, in the folder of the extro. */
    public static final String FILE = "credits.json";
    /** Format of the file. */
    public static final String FORMAT = "lionheart.cinematic-credits";

    /** Table of the texts of the programs. */
    private static final String TEXTS = "programs/texts.tsv";
    /** Program of the credits. */
    private static final String PROGRAM = "x_3.EXT";
    /** Mark of the wait of an entry of the credits, in the column of the row. */
    private static final String WAIT = "+";
    /** Name of the large font. */
    private static final String LARGE = "large";
    /** Column of the program. */
    private static final int COLUMN_FILE = 0;
    /** Column of the x. */
    private static final int COLUMN_X = 2;
    /** Column of the wait and the font. */
    private static final int COLUMN_Y = 3;
    /** Column of the text. */
    private static final int COLUMN_TEXT = 4;

    /**
     * No instance.
     */
    private CreditsText()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Read the credits of the original.
     *
     * @param original The folder of the original material.
     * @return The bytes of {@value #FILE}.
     * @throws IOException If the table cannot be read.
     */
    public static byte[] convert(Path original) throws IOException
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name("format").value(FORMAT);
        writer.name("version").value(1);
        writer.name("credits").beginArray();
        for (final String row : Files.readAllLines(original.resolve(TEXTS), StandardCharsets.UTF_8))
        {
            final String[] columns = row.split("\t", -1);
            if (columns.length > COLUMN_TEXT
                && PROGRAM.equals(columns[COLUMN_FILE])
                && columns[COLUMN_Y].startsWith(WAIT))
            {
                final String[] wait = columns[COLUMN_Y].substring(WAIT.length()).split(" ");
                writer.beginObject();
                writer.name("wait").value(Integer.parseInt(wait[0]));
                writer.name("x").value(Integer.parseInt(columns[COLUMN_X]));
                writer.name(LARGE).value(wait.length > 1 && LARGE.equals(wait[1]));
                writer.name("text").value(columns[COLUMN_TEXT].replace('`', '\''));
                writer.endObject();
            }
        }
        writer.endArray();
        writer.endObject();
        return writer.toBytes();
    }
}
