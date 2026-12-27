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

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/**
 * The output of the sound chip of the original as a WAV file. The chip holds each byte of a sample for a whole period:
 * its output is a staircase, rich in tones above half the rate of the sample. The audio of the engine resamples with a
 * linear interpolation, which smooths the staircase and loses these tones (a sample of 2,463 Hz keeps 0.2 % of its
 * energy above 4 kHz instead of 9 %). So a sample is written at a whole multiple of its rate, at least
 * {@value #TARGET_RATE} Hz, each byte repeated: the engine then plays the staircase of the chip.
 */
public final class PaulaWave
{
    /** Rate the samples are raised to, at least, in Hertz: the rate of the output of the desktop and Android. */
    public static final int TARGET_RATE = 44_100;
    /** Size of the header of a WAV file. */
    public static final int HEADER = 44;
    /** Bits of a sample of the original. */
    public static final int BITS_8 = 8;
    /** Bits of a rendered synthetic instrument, and of a sample at another volume than the loudest. */
    public static final int BITS_16 = 16;
    /** Volume of the chip at its loudest. */
    public static final int FULL_VOLUME = 64;
    /** Factor from a byte times a volume to a word. */
    static final int WORD = 4;
    /** Middle of the unsigned bytes of a sample. */
    private static final int MIDDLE = 128;
    /** Mask of a byte. */
    private static final int MASK = 0xFF;
    /** Size of the format chunk. */
    private static final int FORMAT_SIZE = 16;
    /** Format PCM. */
    private static final short PCM = 1;
    /** Bits in a byte. */
    private static final int BYTE = 8;
    /** Size of the header after the size of the RIFF chunk. */
    private static final int RIFF_REST = HEADER - 8;

    /**
     * Get the number of times each byte is repeated for a period.
     *
     * @param period The period of the note (docs/reference/specs/audio.md "Periods").
     * @return The factor, 1 or more: the smallest one that reaches {@value #TARGET_RATE} Hz.
     */
    public static int factor(int period)
    {
        return Math.max(1, (int) Math.ceil((double) TARGET_RATE * period / SoundConverter.PAULA_CLOCK));
    }

    /**
     * Get the rate of the file of a period.
     *
     * @param period The period of the note.
     * @return The rate in Hertz, {@link #factor(int)} x {@link SoundConverter#PAULA_CLOCK} / period, rounded.
     */
    public static int rate(int period)
    {
        return (int) Math.round((double) factor(period) * SoundConverter.PAULA_CLOCK / period);
    }

    /**
     * Write a sample of the original (a WAV file of 8 bits, mono) as the chip plays it at a period: each byte repeated
     * {@link #factor(int)} times, at the rate {@link #rate(int)}. The rate written in the original file is not used:
     * a sample played by two effects at two periods has two files.
     *
     * @param wav The WAV file of the original.
     * @param period The period of the effect.
     * @return The WAV file to play.
     */
    public static byte[] hold(byte[] wav, int period)
    {
        final int factor = factor(period);
        final int frames = wav.length - HEADER;
        final byte[] data = new byte[frames * factor];
        for (int i = 0; i < frames; i++)
        {
            final byte value = wav[HEADER + i];
            for (int j = 0; j < factor; j++)
            {
                data[i * factor + j] = value;
            }
        }
        return wav(data, rate(period), BITS_8);
    }

    /**
     * Write a sample of the original as the chip plays it at a period and a volume: as {@link #hold(byte[], int)} at
     * the loudest one; else in 16 bits, the byte times the volume, so that nothing of the sample is lost.
     *
     * @param wav The WAV file of the original.
     * @param period The period of the effect.
     * @param volume The volume of its instrument, from 0 to {@value #FULL_VOLUME}.
     * @return The WAV file to play.
     */
    public static byte[] hold(byte[] wav, int period, int volume)
    {
        if (volume == FULL_VOLUME)
        {
            return hold(wav, period);
        }
        final int factor = factor(period);
        final ByteBuffer data = ByteBuffer.allocate((wav.length - HEADER) * factor * Short.BYTES)
                                          .order(ByteOrder.LITTLE_ENDIAN);
        for (int i = HEADER; i < wav.length; i++)
        {
            final short value = (short) (((wav[i] & MASK) - MIDDLE) * volume * WORD);
            for (int j = 0; j < factor; j++)
            {
                data.putShort(value);
            }
        }
        return wav(data.array(), rate(period), BITS_16);
    }

    /**
     * Write a WAV file, mono, PCM.
     *
     * @param data The samples: unsigned bytes for 8 bits, signed little endian words for 16 bits.
     * @param rate The rate in Hertz.
     * @param bits The bits of a sample, {@link #BITS_8} or {@link #BITS_16}.
     * @return The file.
     */
    public static byte[] wav(byte[] data, int rate, int bits)
    {
        return wav(data, rate, bits, 1);
    }

    /**
     * Write a WAV file, PCM.
     *
     * @param data The samples, those of each channel after one another in a frame.
     * @param rate The rate in Hertz.
     * @param bits The bits of a sample, {@link #BITS_8} or {@link #BITS_16}.
     * @param channels The channels, 1 or 2.
     * @return The file.
     */
    static byte[] wav(byte[] data, int rate, int bits, int channels)
    {
        final int align = channels * bits / BYTE;
        final ByteBuffer out = ByteBuffer.allocate(HEADER + data.length).order(ByteOrder.LITTLE_ENDIAN);
        out.put("RIFF".getBytes(StandardCharsets.US_ASCII));
        out.putInt(RIFF_REST + data.length);
        out.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII));
        out.putInt(FORMAT_SIZE);
        out.putShort(PCM);
        out.putShort((short) channels);
        out.putInt(rate);
        out.putInt(rate * align);
        out.putShort((short) align);
        out.putShort((short) bits);
        out.put("data".getBytes(StandardCharsets.US_ASCII));
        out.putInt(data.length);
        out.put(data);
        return out.array();
    }

    /**
     * Private constructor.
     */
    private PaulaWave()
    {
        throw new UnsupportedOperationException();
    }
}
