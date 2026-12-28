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
package com.b3dgs.lionheart.web.tools;

import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.audio.AudioDecodingException;
import com.b3dgs.lionengine.audio.AudioStreamDecoder;
import com.b3dgs.lionengine.audio.PcmFormat;
import com.b3dgs.lionengine.audio.PcmSource;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.sound.AudioSetup;

/**
 * Plays every song of the modules of music with the decoder of the desktop game, and writes the pack of each module,
 * read by {@code SongPackDecoder}: one play of each song, in OGG Vorbis, encoded by the program {@code ffmpeg}.
 */
public final class SongPacker
{
    /** Quality of the encoder, about 96 kbit/s: the samples of the Amiga have few high frequencies. */
    private static final String QUALITY = "2";
    /** Frames decoded at a time. */
    private static final int BLOCK = 4096;
    /** Extension of the modules. */
    private static final String EXTENSION = "." + AudioSetup.MODULE_EXTENSION;

    /**
     * Main function.
     * 
     * @param args The folder of the modules, then the folder of the packs.
     * @throws IOException If the modules cannot be listed.
     */
    public static void main(String[] args) throws IOException // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        final AudioStreamDecoder decoder = AudioSetup.createDecoder(Game.createResources(), new Log());
        if (decoder == null)
        {
            throw new IllegalStateException("The natives of sc68 are missing on this system");
        }
        final List<Path> modules;
        try (Stream<Path> files = Files.list(Path.of(args[0])))
        {
            modules = files.filter(file -> file.toString().endsWith(EXTENSION)).toList();
        }
        final Path target = Path.of(args[1]);
        Files.createDirectories(target);
        modules.parallelStream().forEach(module ->
        {
            try
            {
                pack(decoder, module, target.resolve(module.getFileName()));
            }
            catch (final IOException exception)
            {
                throw new UncheckedIOException(module.toString(), exception);
            }
        });
    }

    /**
     * Write the pack of a module.
     * 
     * @param decoder The decoder of the modules.
     * @param module The module.
     * @param target The pack.
     * @throws IOException If a file cannot be read or written, or the encoder fails.
     */
    private static void pack(AudioStreamDecoder decoder, Path module, Path target) throws IOException
    {
        final byte[] bytes = Files.readAllBytes(module);
        final List<byte[]> songs = new ArrayList<>();
        PcmSource source = decoder.open(new ByteArrayInputStream(bytes), 1);
        while (source != null)
        {
            try (PcmSource played = source)
            {
                songs.add(encode(played));
            }
            source = open(decoder, bytes, songs.size() + 1);
        }
        try (DataOutputStream output = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(target))))
        {
            output.writeInt(songs.size());
            for (final byte[] song : songs)
            {
                output.writeInt(song.length);
            }
            for (final byte[] song : songs)
            {
                output.write(song);
            }
        }
    }

    /**
     * Open a song after the first one.
     * 
     * @param decoder The decoder of the modules.
     * @param module The module.
     * @param track The song, from 1.
     * @return The song, {@code null} after the last one.
     * @throws IOException If the module cannot be read.
     */
    private static PcmSource open(AudioStreamDecoder decoder, byte[] module, int track) throws IOException
    {
        try
        {
            return decoder.open(new ByteArrayInputStream(module), track);
        }
        catch (final AudioDecodingException exception)
        {
            return null;
        }
    }

    /**
     * Encode one play of a song.
     * 
     * @param source The song.
     * @return The OGG Vorbis file.
     * @throws IOException If the encoder is missing or fails.
     */
    private static byte[] encode(PcmSource source) throws IOException
    {
        final File file = File.createTempFile("song", ".ogg");
        try
        {
            final PcmFormat format = source.getFormat();
            final Process encoder = new ProcessBuilder("ffmpeg",
                                                       "-nostdin",
                                                       "-loglevel",
                                                       "error",
                                                       "-y",
                                                       "-f",
                                                       "s16le",
                                                       "-ar",
                                                       Integer.toString(format.sampleRate()),
                                                       "-ac",
                                                       Integer.toString(format.channels()),
                                                       "-i",
                                                       "pipe:0",
                                                       "-c:a",
                                                       "libvorbis",
                                                       "-q:a",
                                                       QUALITY,
                                                       file.getPath()).redirectOutput(ProcessBuilder.Redirect.DISCARD)
                                                                      .redirectError(ProcessBuilder.Redirect.INHERIT)
                                                                      .start();
            try (OutputStream output = new BufferedOutputStream(encoder.getOutputStream()))
            {
                write(source, output);
            }
            final int code = encoder.waitFor();
            if (code != 0)
            {
                throw new IOException("ffmpeg ended with " + code);
            }
            return Files.readAllBytes(file.toPath());
        }
        catch (final InterruptedException exception)
        {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted", exception);
        }
        finally
        {
            Files.delete(file.toPath());
        }
    }

    /**
     * Write the frames of a song.
     * 
     * @param source The song.
     * @param output The output, 16-bit little-endian.
     * @throws IOException If the song cannot be decoded or written.
     */
    private static void write(PcmSource source, OutputStream output) throws IOException
    {
        final int channels = source.getFormat().channels();
        final short[] samples = new short[BLOCK * channels];
        final byte[] bytes = new byte[samples.length * Short.BYTES];
        int frames = source.read(samples, 0, BLOCK);
        while (frames > 0)
        {
            for (int i = 0; i < frames * channels; i++)
            {
                bytes[i * Short.BYTES] = (byte) samples[i];
                bytes[i * Short.BYTES + 1] = (byte) (samples[i] >> Byte.SIZE);
            }
            output.write(bytes, 0, frames * channels * Short.BYTES);
            frames = source.read(samples, 0, BLOCK);
        }
    }

    /**
     * Private constructor.
     */
    private SongPacker()
    {
        throw new UnsupportedOperationException();
    }
}
