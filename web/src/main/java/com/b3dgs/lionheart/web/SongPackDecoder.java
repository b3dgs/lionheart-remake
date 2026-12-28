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
package com.b3dgs.lionheart.web;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;

import com.b3dgs.lionengine.audio.AudioDecodingException;
import com.b3dgs.lionengine.audio.AudioStreamDecoder;
import com.b3dgs.lionengine.audio.PcmBuffer;
import com.b3dgs.lionengine.audio.PcmSource;
import com.b3dgs.lionengine.audio.codec.ogg.OggVorbisDecoder;

/**
 * Decoder of the modules of music of the web edition. A browser cannot run the emulator of sc68, a native library: the
 * build of the page plays each song with it and writes, under the name of the module, the pack of its songs in OGG
 * Vorbis ({@code SongPacker} of the tools). The songs loop from their first frame, as those of the original do.
 * 
 * <p>
 * A pack is the number of songs, the size of each one in bytes, on 32 bits, then the songs: the track 1 first.
 * </p>
 */
final class SongPackDecoder implements AudioStreamDecoder
{
    /** Most songs of a pack. */
    static final int MAX_SONGS = 64;

    /** The decoder of a song. */
    private final AudioStreamDecoder songs;

    /**
     * Create the decoder.
     */
    SongPackDecoder()
    {
        this(new OggVorbisDecoder());
    }

    /**
     * Create the decoder over the one of a song.
     * 
     * @param songs The decoder of a song.
     */
    SongPackDecoder(AudioStreamDecoder songs)
    {
        super();

        this.songs = songs;
    }

    @Override
    public PcmBuffer decode(InputStream input) throws IOException
    {
        return decode(input, 1);
    }

    @Override
    public PcmBuffer decode(InputStream input, int track) throws IOException
    {
        return songs.decode(seek(input, track));
    }

    @Override
    public PcmSource open(InputStream input) throws IOException
    {
        return open(input, 1);
    }

    @Override
    public PcmSource open(InputStream input, int track) throws IOException
    {
        return songs.open(seek(input, track));
    }

    /**
     * Go to a song: the decoder of the song reads the stream to the end of the song only.
     * 
     * @param input The stream of the pack.
     * @param track The song, from 1.
     * @return The stream of the song.
     * @throws IOException If the pack cannot be read.
     * @throws AudioDecodingException If the pack is damaged or has no such song.
     */
    private static InputStream seek(InputStream input, int track) throws IOException
    {
        final DataInputStream data = new DataInputStream(input);
        final int count = data.readInt();
        if (count < 1 || count > MAX_SONGS || track < 1 || track > count)
        {
            throw new AudioDecodingException("No song " + track + " in a pack of " + count);
        }
        long before = 0L;
        int size = 0;
        for (int i = 1; i <= count; i++)
        {
            final int length = data.readInt();
            if (i < track)
            {
                before += length;
            }
            else if (i == track)
            {
                size = length;
            }
        }
        data.skipNBytes(before);
        return new Song(data, size);
    }

    /**
     * The bytes of one song in the stream of a pack.
     */
    private static final class Song extends InputStream
    {
        /** The stream of the pack. */
        private final InputStream input;
        /** Bytes of the song not read. */
        private int left;

        /**
         * Create the stream.
         * 
         * @param input The stream of the pack, at the start of the song.
         * @param size The size of the song, in bytes.
         */
        Song(InputStream input, int size)
        {
            super();

            this.input = input;
            left = size;
        }

        @Override
        public int read() throws IOException
        {
            if (left <= 0)
            {
                return -1;
            }
            left--;
            return input.read();
        }

        @Override
        public int read(byte[] target, int offset, int length) throws IOException
        {
            if (length > 0 && left <= 0)
            {
                return -1;
            }
            final int count = input.read(target, offset, Math.min(length, left));
            left -= Math.max(0, count);
            return count;
        }
    }
}
