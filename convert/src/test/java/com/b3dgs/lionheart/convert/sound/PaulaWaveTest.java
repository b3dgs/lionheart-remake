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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionheart.convert.Output;

/**
 * Test {@link PaulaWave}: the samples written at the period of their effect, each byte held as the sound chip does.
 */
final class PaulaWaveTest
{
    /** The original material of the repository. */
    private static final Path ORIGINAL = Path.of("..", "original");
    /** Place of the rate in a WAV header. */
    private static final int RATE = 24;
    /** Place of the bits in a WAV header. */
    private static final int BITS = 34;

    /**
     * Test the factor and the rate of a period: the smallest whole multiple of the rate of the chip that reaches
     * 44,100 Hz (docs/reference/specs/audio.md "Periods": 3,546,895 / period).
     */
    @Test
    void testFactorAndRate()
    {
        assertEquals(2, PaulaWave.factor(143));
        assertEquals(49_607, PaulaWave.rate(143));
        assertEquals(12, PaulaWave.factor(960));
        assertEquals(44_336, PaulaWave.rate(960));
        assertEquals(27, PaulaWave.factor(2152));
        assertEquals(44_501, PaulaWave.rate(2152));
        assertEquals(2, PaulaWave.factor(113));
    }

    /**
     * Test the sample 15 of 1_x, played by the effect 3 at the period 1712 and by the effect 4 at the period 856: two
     * files at the rate of each period, not at the rate of the original file (2,071 Hz for both), each byte held.
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testOneFileByPeriod(@TempDir Path folder) throws IOException
    {
        new SoundConverter().convert(ORIGINAL, new Output(folder));

        final byte[] original = Files.readAllBytes(ORIGINAL.resolve("sounds/1_x/15.wav"));
        assertEquals(2_071, header(original).getInt(RATE));
        assertHeld(original, Files.readAllBytes(folder.resolve("sounds/1-x/sample-15.wav")), 1712);
        assertHeld(original, Files.readAllBytes(folder.resolve("sounds/1-x/sample-15-note-49.wav")), 856);
    }

    /**
     * Check a file held from a sample.
     * 
     * @param original The sample of the original.
     * @param held The file written.
     * @param period The period of the effect.
     */
    private static void assertHeld(byte[] original, byte[] held, int period)
    {
        final int factor = PaulaWave.factor(period);
        assertEquals(Math.round(factor * 3_546_895.0 / period), header(held).getInt(RATE));
        assertEquals(PaulaWave.BITS_8, header(held).getShort(BITS));
        final int frames = original.length - PaulaWave.HEADER;
        assertEquals(frames * factor, held.length - PaulaWave.HEADER);
        for (int i = 0; i < frames * factor; i++)
        {
            assertEquals(original[PaulaWave.HEADER + i / factor], held[PaulaWave.HEADER + i], "frame " + i);
        }
    }

    /**
     * Test a sample at a volume: the same frames in 16 bits, each byte from its middle times the volume times 4; at the
     * loudest volume, the file of 8 bits.
     */
    @Test
    void testVolume()
    {
        final byte[] sample = PaulaWave.wav(new byte[] {0, (byte) 0x80, (byte) 0xFF}, 2_936, PaulaWave.BITS_8);
        assertArrayEquals(PaulaWave.hold(sample, 1208), PaulaWave.hold(sample, 1208, PaulaWave.FULL_VOLUME));
        final byte[] held = PaulaWave.hold(sample, 1208, 38);
        final int factor = PaulaWave.factor(1208);
        assertEquals(PaulaWave.BITS_16, header(held).getShort(BITS));
        assertEquals(PaulaWave.rate(1208), header(held).getInt(RATE));
        assertEquals(PaulaWave.HEADER + 3 * factor * Short.BYTES, held.length);
        final int[] values = {-128 * 38 * 4, 0, 127 * 38 * 4};
        for (int i = 0; i < 3 * factor; i++)
        {
            assertEquals(values[i / factor], header(held).getShort(PaulaWave.HEADER + i * Short.BYTES), "frame " + i);
        }
    }

    /**
     * Read a WAV header.
     * 
     * @param wav The file.
     * @return The bytes, little endian.
     */
    private static ByteBuffer header(byte[] wav)
    {
        return ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
    }
}
