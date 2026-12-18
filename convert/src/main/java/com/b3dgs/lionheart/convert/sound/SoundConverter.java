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
package com.b3dgs.lionheart.convert.sound;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.Converter;
import com.b3dgs.lionheart.convert.Output;

/**
 * The converter {@value #CONVERTER_NAME}: the sound effects and the music modules of the original.
 * 
 * <ul>
 * <li>{@code sounds/<module>/sample-<nn>.wav}: the samples played by an effect ({@code original/sounds/<module>/}),
 * copied as they are, 8 bits mono;</li>
 * <li>{@code sounds/sounds.json} ({@code lionheart.sounds}): by module the effects with their priority, the lock time
 * in rows, the note, the period, the rate to play the file at ({@value #PAULA_CLOCK} / period, Hz), its length in
 * milliseconds and its file. An effect made by synthesis has no file and a length of 0;</li>
 * <li>{@code music/<module>.sa}: each Sonic Arranger module of {@code original/music}, copied as it is, and
 * {@code music/replay.bin}, the replay program given to {@code SonicArrangerDecoder};</li>
 * <li>{@code music/music.json} ({@code lionheart.music}): the modules, their file and their songs of
 * {@code songs.tsv} (track = song + 1).</li>
 * </ul>
 */
public final class SoundConverter implements Converter
{
    /** Name of the converter. */
    public static final String CONVERTER_NAME = "sound";
    /** Clock of the sound chip of the original, in Hertz, divided by the period of a note to get a rate. */
    public static final int PAULA_CLOCK = 3_546_895;
    /** Size of the header of a WAV file written by the original decoder. */
    private static final int WAV_HEADER = 44;
    /** Name of the tool. */
    private static final String TOOL = "lionheart-remake-convert";
    /** Name of the member of the format. */
    private static final String FORMAT = "format";
    /** Name of the member of the version. */
    private static final String VERSION = "version";
    /** Column of the effect. */
    private static final int EFFECT = 1;
    /** Column of the sample. */
    private static final int SAMPLE = 4;
    /** Column of the note. */
    private static final int NOTE = 5;
    /** Column of the period. */
    private static final int PERIOD = 6;
    /** Column of the lock time. */
    private static final int LOCK = 7;
    /** Column of the priority. */
    private static final int PRIORITY = 8;
    /** Number of milliseconds in a second. */
    private static final long MILLIS = 1000L;
    /** Folder of the sounds. */
    private static final String SOUNDS = "sounds";
    /** Folder of the music. */
    private static final String MUSIC = "music";
    /** Name of the replay program. */
    private static final String REPLAY = "replay.bin";
    /** Extension of a music module of the game. */
    private static final String EXTENSION = ".sa";
    /** Size of the header of a module with a table of 8 offsets only. */
    private static final int SHORT_HEADER = 32;
    /** Number of offsets of the table of a module. */
    private static final int OFFSETS = 8;
    /** Size of the bytes between the table and the subsongs of a module of the original. */
    private static final int HEADER_GAP = 8;
    /** Folder of the samples of 6_e, which has none: its file is the same as 1_e (docs/reference/formats/mus.md). */
    private static final String SAME_SAMPLES = "1_e";
    /** Name of the member of the modules. */
    private static final String MODULES = "modules";
    /** Name of the member of a module. */
    private static final String MODULE = "module";
    /** Name of the member of a file. */
    private static final String FILE = "file";
    /** Separator of a folder. */
    private static final String SLASH = "/";
    /** Extension of a module of the original. */
    private static final String ORIGINAL_EXTENSION = ".mus";
    /** Name of the new module, not of the original. */
    private static final String NEW_MODULE = "underworld";

    /**
     * Create the converter.
     */
    public SoundConverter()
    {
        super();
    }

    /**
     * Get the name of a module for the files of the game.
     * 
     * @param module The name in the original, such as {@code 1_x}.
     * @return The name with hyphens, such as {@code 1-x}.
     */
    public static String name(String module)
    {
        return module.replace('_', '-');
    }

    @Override
    public String getName()
    {
        return CONVERTER_NAME;
    }

    @Override
    public void convert(Path original, Output output) throws IOException
    {
        final Map<String, List<String>> files = new TreeMap<>();
        convertSounds(original.resolve(SOUNDS), output, files);
        convertMusic(original.resolve(MUSIC), original.resolve("sounds/songs.tsv"), output, files);
        for (final Map.Entry<String, List<String>> folder : files.entrySet())
        {
            output.write(folder.getKey() + "/provenance.json", provenance(folder.getValue()));
        }
    }

    /**
     * Convert the effects.
     * 
     * @param folder The folder {@code original/sounds}.
     * @param output The output.
     * @param files The files written by folder, completed.
     * @throws IOException If a file cannot be read or written.
     */
    private static void convertSounds(Path folder, Output output, Map<String, List<String>> files) throws IOException
    {
        final Map<String, List<String[]>> modules = new TreeMap<>();
        for (final String[] row : rows(folder.resolve("effects.tsv")))
        {
            modules.computeIfAbsent(row[0], m -> new ArrayList<>()).add(row);
        }
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value("lionheart.sounds");
        writer.name(VERSION).value(1);
        writer.name("clock").value(PAULA_CLOCK);
        writer.name(MODULES).beginArray();
        for (final Map.Entry<String, List<String[]>> module : modules.entrySet())
        {
            final String name = name(module.getKey());
            writer.beginObject();
            writer.name(MODULE).value(name);
            writer.name("effects").beginArray();
            for (final String[] row : module.getValue())
            {
                writeEffect(writer, folder, output, module.getKey(), row, files);
            }
            writer.endArray();
            writer.endObject();
        }
        writer.endArray();
        writer.endObject();
        output.write("sounds/sounds.json", writer.toBytes());
        files.computeIfAbsent(SOUNDS, f -> new ArrayList<>()).add("sounds.json");
    }

    /**
     * Write an effect, and copy its sample.
     * 
     * @param writer The writer.
     * @param folder The folder {@code original/sounds}.
     * @param output The output.
     * @param module The module in the original.
     * @param row The row of the effect.
     * @param files The files written by folder, completed.
     * @throws IOException If a file cannot be read or written.
     */
    private static void writeEffect(JsonWriter writer,
                                    Path folder,
                                    Output output,
                                    String module,
                                    String[] row,
                                    Map<String, List<String>> files) throws IOException
    {
        final int period = Integer.parseInt(row[PERIOD]);
        final int rate = (int) Math.round((double) PAULA_CLOCK / period);
        writer.beginObject();
        writer.name("effect").value(Integer.parseInt(row[EFFECT]));
        writer.name("note").value(Integer.parseInt(row[NOTE]));
        writer.name("period").value(period);
        writer.name("rate").value(rate);
        writer.name("lock").value(Integer.parseInt(row[LOCK]));
        writer.name("priority").value(Integer.parseInt(row[PRIORITY]));
        long length = 0;
        if (!row[SAMPLE].isEmpty())
        {
            final int sample = Integer.parseInt(row[SAMPLE]);
            final Path source = folder.resolve(Files.isDirectory(folder.resolve(module)) ? module : SAME_SAMPLES);
            final byte[] wav = Files.readAllBytes(source.resolve(String.format("%02d.wav", sample)));
            final String sampleName = String.format("sample-%02d.wav", sample);
            final String file = name(module) + SLASH + sampleName;
            final List<String> folderFiles = files.computeIfAbsent(SOUNDS + SLASH + name(module),
                                                                   f -> new ArrayList<>());
            if (!folderFiles.contains(sampleName))
            {
                output.write(SOUNDS + SLASH + file, wav);
                folderFiles.add(sampleName);
            }
            length = (wav.length - WAV_HEADER) * MILLIS / rate;
            writer.name(FILE).value(file);
        }
        else
        {
            writer.name("synthetic").value(true);
        }
        writer.name("length").value(length);
        writer.endObject();
    }

    /**
     * Convert the music.
     * 
     * @param folder The folder {@code original/music}.
     * @param songs The file {@code songs.tsv}.
     * @param output The output.
     * @param files The files written by folder, completed.
     * @throws IOException If a file cannot be read or written.
     */
    private static void convertMusic(Path folder,
                                     Path songs,
                                     Output output,
                                     Map<String, List<String>> files) throws IOException
    {
        final List<String[]> rows = rows(songs);
        final List<String> modules;
        try (Stream<Path> found = Files.list(folder))
        {
            modules = found.map(f -> f.getFileName().toString())
                 .filter(f -> f.endsWith(ORIGINAL_EXTENSION))
                 .map(f -> f.substring(0, f.length() - ORIGINAL_EXTENSION.length()))
                 .sorted()
                 .toList();
        }
        final List<String> written = files.computeIfAbsent(MUSIC, f -> new ArrayList<>());
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value("lionheart.music");
        writer.name(VERSION).value(1);
        writer.name("player").value(REPLAY);
        writer.name(MODULES).beginArray();
        for (final String module : modules)
        {
            final String file = name(module) + EXTENSION;
            output.write(MUSIC + SLASH + file, module(Files.readAllBytes(folder.resolve(module + ORIGINAL_EXTENSION))));
            written.add(file);
            writer.beginObject();
            writer.name(MODULE).value(name(module));
            writer.name(FILE).value(file);
            writer.name("songs").beginArray();
            for (final String[] row : rows)
            {
                if (row[0].equals(module))
                {
                    writeSong(writer, row);
                }
            }
            writer.endArray();
            writer.endObject();
        }
        writer.endArray();
        writer.endObject();
        output.write(MUSIC + SLASH + REPLAY, Files.readAllBytes(folder.resolve(REPLAY)));
        output.write("music/music.json", writer.toBytes());
        written.add(REPLAY);
        written.add("music.json");
    }

    /**
     * Get a module with the header the decoder expects: a table of 8 offsets followed by 8 bytes, 40 bytes, as in
     * every module of the original. A module with a table of 8 offsets only, such as the first version of Underworld,
     * gets the 8 bytes (zeros) and each offset increased by 8. Any other module is returned as it is.
     * 
     * @param module The bytes of the module.
     * @return The bytes of the module with a header of 40 bytes.
     */
    static byte[] module(byte[] module)
    {
        final ByteBuffer in = ByteBuffer.wrap(module);
        final byte[] result;
        if (in.getInt(0) == SHORT_HEADER)
        {
            final ByteBuffer out = ByteBuffer.allocate(module.length + HEADER_GAP);
            for (int i = 0; i < OFFSETS; i++)
            {
                out.putInt(in.getInt(i * Integer.BYTES) + HEADER_GAP);
            }
            out.position(SHORT_HEADER + HEADER_GAP);
            out.put(module, SHORT_HEADER, module.length - SHORT_HEADER);
            result = out.array();
        }
        else
        {
            result = module;
        }
        return result;
    }

    /**
     * Write a song.
     * 
     * @param writer The writer.
     * @param row The row of {@code songs.tsv}.
     */
    private static void writeSong(JsonWriter writer, String[] row)
    {
        final String[] names = {"song", "speed", "rows", "first", "last", "loop", "tempo"};
        writer.beginObject();
        for (int i = 0; i < names.length; i++)
        {
            writer.name(names[i]).value(Integer.parseInt(row[i + 1]));
        }
        writer.name("track").value((long) Integer.parseInt(row[1]) + 1);
        writer.endObject();
    }

    /**
     * Write the provenance of a folder.
     * 
     * @param names The files of the folder.
     * @return The bytes.
     */
    private static byte[] provenance(List<String> names)
    {
        final List<String> sorted = new ArrayList<>(names);
        sorted.sort(null);
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value("game.provenance");
        writer.name(VERSION).value(1);
        writer.name("files").beginObject();
        for (final String name : sorted)
        {
            final boolean data = name.endsWith(".json");
            final boolean added = name.startsWith(NEW_MODULE);
            writer.name(name).beginObject();
            final String author;
            if (data)
            {
                author = "Byron 3D Games Studio";
            }
            else if (added)
            {
                author = "Composed with Claude for the owner of this repository, 2026";
            }
            else
            {
                author = "Thalion Software GmbH, 1993";
            }
            writer.name("author").value(author);
            writer.name("source").value("generated");
            writer.name("license").value(data ? "GPL-3.0-or-later" : "LicenseRef-Thalion-Lionheart");
            writer.name("tools").beginArray().value(TOOL).endArray();
            writer.name("comment").value(data ? "Converted from original/"
                                              : "Converted from original/. All rights reserved by their holders,"
                                                + " published by decision of the repository owner");
            writer.endObject();
        }
        writer.endObject();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Read a table of tabulated values, without its header.
     * 
     * @param file The file.
     * @return The rows, split.
     * @throws IOException If the file cannot be read.
     */
    private static List<String[]> rows(Path file) throws IOException
    {
        final List<String[]> rows = new ArrayList<>();
        final List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++)
        {
            if (!lines.get(i).isBlank())
            {
                rows.add(lines.get(i).split("\t", -1));
            }
        }
        return rows;
    }
}
