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
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.b3dgs.lionheart.convert.Output;

/**
 * The files of the effects: a sample at the period of its effect ({@link PaulaWave#hold(byte[], int)}), named
 * {@code <module>/sample-<nn>.wav} for the first period of the sample in the module and
 * {@code <module>/sample-<nn>-note-<mm>.wav} for another one; a synthetic instrument rendered
 * ({@link SyntheticEffect}), named {@code <module>/synthetic-note-<mm>.wav} in the first module that has it, the other
 * modules with the same sound naming that file.
 */
final class EffectFiles
{
    /** Folder of the sounds. */
    private static final String SOUNDS = "sounds";
    /** Separator of a folder. */
    private static final String SLASH = "/";
    /** Folder of the samples of 6_e, which has none: its file is the same as 1_e (docs/reference/formats/mus.md). */
    private static final String SAME_SAMPLES = "1_e";
    /** Number of milliseconds in a second. */
    private static final long MILLIS = 1000L;

    /** The folder {@code original/sounds}. */
    private final Path folder;
    /** The folder {@code original/music}. */
    private final Path music;
    /** The output. */
    private final Output output;
    /** The files written by folder, completed. */
    private final Map<String, List<String>> files;
    /** The instruments by module and number. */
    private final Map<String, String[]> instruments = new HashMap<>();
    /** The files of the samples by module, sample and period. */
    private final Map<String, Written> samples = new HashMap<>();
    /** The first period of a sample by module and sample. */
    private final Map<String, Integer> firstPeriods = new HashMap<>();
    /** The files of the synthetic sounds by content. */
    private final Map<ByteBuffer, Written> synthetics = new HashMap<>();

    /**
     * Create the files.
     *
     * @param folder The folder {@code original/sounds}.
     * @param music The folder {@code original/music}.
     * @param output The output.
     * @param files The files written by folder, completed.
     * @throws IOException If the instruments cannot be read.
     */
    EffectFiles(Path folder, Path music, Output output, Map<String, List<String>> files) throws IOException
    {
        super();

        this.folder = folder;
        this.music = music;
        this.output = output;
        this.files = files;
        final List<String> lines = Files.readAllLines(folder.resolve("instruments.tsv"), StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++)
        {
            if (!lines.get(i).isBlank())
            {
                final String[] row = lines.get(i).split("\t", -1);
                instruments.put(row[0] + SLASH + row[1], row);
            }
        }
        final String[] drop = AmbienceEffects.getInstrument();
        instruments.put(drop[0] + SLASH + drop[1], drop);
    }

    /**
     * Get the file of a sample at a period, written once. A sample has one volume.
     *
     * @param module The module in the original.
     * @param sample The number of the sample.
     * @param period The period of the effect.
     * @param note The note of the effect.
     * @param volume The volume of its instrument.
     * @return The file.
     * @throws IOException If a file cannot be read or written.
     */
    Written sample(String module, int sample, int period, int note, int volume) throws IOException
    {
        final String key = module + SLASH + sample + SLASH + period;
        Written written = samples.get(key);
        if (written == null)
        {
            final String first = module + SLASH + sample;
            final Integer firstPeriod = firstPeriods.computeIfAbsent(first, k -> Integer.valueOf(period));
            final String fileName;
            if (firstPeriod.intValue() == period)
            {
                fileName = String.format(Locale.ROOT, "sample-%02d.wav", Integer.valueOf(sample));
            }
            else
            {
                fileName = String.format(Locale.ROOT,
                                         "sample-%02d-note-%02d.wav",
                                         Integer.valueOf(sample),
                                         Integer.valueOf(note));
            }
            final Path source = folder.resolve(Files.isDirectory(folder.resolve(module)) ? module : SAME_SAMPLES);
            final String sampleName = String.format(Locale.ROOT, "%02d.wav", Integer.valueOf(sample));
            final byte[] wav = Files.readAllBytes(source.resolve(sampleName));
            final int rate = (int) Math.round((double) SoundConverter.PAULA_CLOCK / period);
            written = new Written(write(module, fileName, PaulaWave.hold(wav, period, volume)),
                                  (wav.length - PaulaWave.HEADER) * MILLIS / rate);
            samples.put(key, written);
        }
        return written;
    }

    /**
     * Get the file of a synthetic instrument at a period, written once for the same sound.
     *
     * @param module The module in the original.
     * @param instrument The number of the instrument.
     * @param period The period of the effect.
     * @param note The note of the effect.
     * @return The file.
     * @throws IOException If a file cannot be read or written.
     * @throws IllegalArgumentException If the instrument cannot be rendered.
     */
    Written synthetic(String module, int instrument, int period, int note) throws IOException
    {
        final String[] row = instruments.get(module + SLASH + instrument);
        if (row == null)
        {
            throw new IllegalArgumentException("No instrument " + instrument + " in " + module);
        }
        final byte[] wav = SyntheticEffect.render(row, Files.readAllBytes(music.resolve(module + ".mus")), period);
        final ByteBuffer content = ByteBuffer.wrap(wav);
        try
        {
            return synthetics.computeIfAbsent(content, key -> store(module, note, wav, period));
        }
        catch (final UncheckedIOException exception)
        {
            throw new IOException(exception);
        }
    }

    /**
     * Write a synthetic effect.
     *
     * @param module The module in the original.
     * @param note The note.
     * @param wav The content.
     * @param period The period of the note.
     * @return The file written, with its duration.
     * @throws UncheckedIOException If the file cannot be written.
     */
    private Written store(String module, int note, byte[] wav, int period)
    {
        final long frames = (wav.length - PaulaWave.HEADER) / Short.BYTES;
        try
        {
            final String noteName = String.format(Locale.ROOT, "synthetic-note-%02d.wav", Integer.valueOf(note));
            return new Written(write(module, noteName, wav),
                               frames * MILLIS / PaulaWave.rate(period));
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    /**
     * Write a file in the folder of a module.
     *
     * @param module The module in the original.
     * @param fileName The name of the file.
     * @param data The content.
     * @return The file, in the folder {@code sounds}.
     * @throws IOException If the file cannot be written.
     */
    private String write(String module, String fileName, byte[] data) throws IOException
    {
        final String name = SoundConverter.name(module);
        final String file = name + SLASH + fileName;
        output.write(SOUNDS + SLASH + file, data);
        files.computeIfAbsent(SOUNDS + SLASH + name, f -> new ArrayList<>()).add(fileName);
        return file;
    }

    /**
     * A file of an effect.
     *
     * @param file The file, in the folder {@code sounds}.
     * @param length The length of the sound, in milliseconds.
     */
    record Written(String file, long length)
    {
        // Record.
    }
}
