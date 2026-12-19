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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

/**
 * Test {@link SyntheticEffect}: the instrument {@code fx7} of the effects 0, 3 and 4 (docs/reference/specs/audio.md,
 * "Which instrument").
 */
final class SyntheticEffectTest
{
    /** The original material of the repository. */
    private static final Path ORIGINAL = Path.of("..", "original");
    /** Volumes written, one per step of 12 ticks: 59 18 8 4 10 4 8 3 6 2 4 0 2 1 0 0 x 63 / 64. */
    private static final int[] VOLUMES =
    {
        58, 17, 7, 3, 9, 3, 7, 2, 5, 1, 3, 0, 1, 0, 0, 0
    };
    /** Ticks of a step of the volume table. */
    private static final int DELAY = 12;

    /**
     * Test the ticks of effect 0 of 1_x (instrument 25, period 143): the volume table, then the end of the voice at 192
     * ticks; the vibrato of speed 30 and divisor 127, at most 4 units of period.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testTicks() throws IOException
    {
        final SyntheticEffect.Ticks ticks = SyntheticEffect.ticks(instrument("1_x", "25"), module("1_x"), 143);

        assertEquals(192, ticks.count());
        for (int tick = 0; tick < ticks.count(); tick++)
        {
            assertEquals(VOLUMES[tick / DELAY], ticks.volumes()[tick], "tick " + tick);
            assertTrue(Math.abs(ticks.periods()[tick] - 143) <= 4, "tick " + tick);
        }
        assertEquals(143, ticks.periods()[0]);
        // Second tick: sine[30] = 86, 86 x 4 / 127 = 2.
        assertEquals(145, ticks.periods()[1]);
    }

    /**
     * Test the sound of effect 3 of 1_e (instrument 18, period 1712): 16 bits at the rate of the period, the tone of a
     * waveform of 8 bytes per cycle (3,546,895 / 1712 / 8 = 259 Hz), loud at the start, 156 ticks heard.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testRender() throws IOException
    {
        final byte[] wav = SyntheticEffect.render(instrument("1_e", "18"), module("1_e"), 1712);
        final ByteBuffer in = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        final int rate = PaulaWave.rate(1712);

        assertEquals(rate, in.getInt(24));
        assertEquals(PaulaWave.BITS_16, in.getShort(34));
        final int frames = (wav.length - PaulaWave.HEADER) / 2;
        assertEquals(156L * SyntheticEffect.TICK_CLOCKS * rate / SoundConverter.PAULA_CLOCK, frames);
        int crossings = 0;
        int peak = 0;
        final int second = Math.min(frames, rate);
        for (int i = 1; i < second; i++)
        {
            final short previous = in.getShort(PaulaWave.HEADER + (i - 1) * 2);
            final short value = in.getShort(PaulaWave.HEADER + i * 2);
            if (previous < 0 && value >= 0)
            {
                crossings++;
            }
            peak = Math.max(peak, Math.abs(value));
        }
        assertEquals(259.0F, (float) crossings, 3.0F);
        assertEquals(127 * 58 * 4, peak);
    }

    /**
     * Test that an instrument with a sample is refused.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testSampleRefused() throws IOException
    {
        final String[] sample = instrument("1_x", "15");
        final byte[] module = module("1_x");
        assertThrows(IllegalArgumentException.class, () -> SyntheticEffect.render(sample, module, 960));
    }

    /**
     * Read the row of an instrument.
     * 
     * @param module The module.
     * @param number The number of the instrument.
     * @return The row.
     * @throws IOException If the file cannot be read.
     */
    private static String[] instrument(String module, String number) throws IOException
    {
        for (final String line : Files.readAllLines(ORIGINAL.resolve("sounds/instruments.tsv"), StandardCharsets.UTF_8))
        {
            final String[] row = line.split("\t", -1);
            if (row[0].equals(module) && row[1].equals(number))
            {
                return row;
            }
        }
        throw new IllegalStateException(module + " " + number);
    }

    /**
     * Read a module.
     * 
     * @param module The module.
     * @return The bytes.
     * @throws IOException If the file cannot be read.
     */
    private static byte[] module(String module) throws IOException
    {
        return Files.readAllBytes(ORIGINAL.resolve("music/" + module + ".mus"));
    }
}
