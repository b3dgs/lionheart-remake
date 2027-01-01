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
package com.b3dgs.lionheart.sound;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.audio.AudioDecodingException;
import com.b3dgs.lionengine.audio.AudioStreamDecoder;
import com.b3dgs.lionengine.audio.PcmBuffer;
import com.b3dgs.lionengine.audio.PcmSource;

/**
 * Test the packs of songs of the platforms without sc68.
 */
final class SongPackDecoderTest
{
    /** The songs of the pack tested. */
    private static final byte[][] SONGS = {{1, 2, 3}, {4}, {5, 6}};

    /** The bytes the decoder of a song was given. */
    private byte[] given;
    /** The decoder, over one that keeps the bytes it is given. */
    private final SongPackDecoder decoder = new SongPackDecoder(new AudioStreamDecoder()
    {
        @Override
        public PcmBuffer decode(InputStream input) throws IOException
        {
            given = input.readAllBytes();
            return null;
        }

        @Override
        public PcmSource open(InputStream input) throws IOException
        {
            final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            for (int value = input.read(); value >= 0; value = input.read())
            {
                bytes.write(value);
            }
            given = bytes.toByteArray();
            return null;
        }
    });

    /**
     * Create a pack.
     * 
     * @return The pack of {@link #SONGS}.
     * @throws IOException Never.
     */
    private static InputStream pack() throws IOException
    {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        final DataOutputStream output = new DataOutputStream(bytes);
        output.writeInt(SONGS.length);
        for (final byte[] song : SONGS)
        {
            output.writeInt(song.length);
        }
        for (final byte[] song : SONGS)
        {
            output.write(song);
        }
        return new ByteArrayInputStream(bytes.toByteArray());
    }

    /**
     * Test that each track gives the bytes of its song only, streamed or decoded whole, the first one by default.
     * 
     * @throws IOException Never.
     */
    @Test
    void testTracks() throws IOException
    {
        for (int i = 0; i < SONGS.length; i++)
        {
            decoder.open(pack(), i + 1);
            assertArrayEquals(SONGS[i], given);
            decoder.decode(pack(), i + 1);
            assertArrayEquals(SONGS[i], given);
        }
        decoder.open(pack());
        assertArrayEquals(SONGS[0], given);
        decoder.decode(pack());
        assertArrayEquals(SONGS[0], given);
    }

    /**
     * Test that a track out of the pack, and what is no pack, are refused.
     */
    @Test
    void testRefused()
    {
        assertThrows(AudioDecodingException.class, () -> decoder.open(pack(), 0));
        assertThrows(AudioDecodingException.class, () -> decoder.open(pack(), SONGS.length + 1));
        assertThrows(AudioDecodingException.class,
                     () -> decoder.open(new ByteArrayInputStream(new byte[]{'O', 'g', 'g', 'S'})));
        assertThrows(IOException.class, () -> decoder.open(new ByteArrayInputStream(new byte[1])));
    }
}
