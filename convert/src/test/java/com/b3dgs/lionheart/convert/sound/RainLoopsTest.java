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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Test {@link RainLoops}: the two loops sound as a rain by the measures of its recordings (docs/remake/sound.md, "The
 * rain"), without a seam, the same at each run.
 */
final class RainLoopsTest
{
    /** Octaves measured, their middle in hertz. */
    private static final double[] OCTAVES = {125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0};
    /** Samples of a window. */
    private static final int WINDOW = 1024;
    /** Windows measured. */
    private static final int WINDOWS = 40;

    /**
     * Create the test.
     */
    RainLoopsTest()
    {
        super();
    }

    /**
     * Read the samples of a file.
     * 
     * @param wav The file.
     * @return The samples by channel, 1 at the loudest.
     */
    private static double[][] read(byte[] wav)
    {
        final ByteBuffer data = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(RainLoops.CHANNELS, data.getShort(22));
        assertEquals(RainLoops.RATE, data.getInt(24));
        assertEquals(RainLoops.RATE * RainLoops.CHANNELS * Short.BYTES, data.getInt(28));
        assertEquals(PaulaWave.BITS_16, data.getShort(34));
        final int frames = (wav.length - PaulaWave.HEADER) / Short.BYTES / RainLoops.CHANNELS;
        final double[][] samples = new double[RainLoops.CHANNELS][frames];
        data.position(PaulaWave.HEADER);
        for (int i = 0; i < frames; i++)
        {
            for (final double[] channel : samples)
            {
                channel[i] = data.getShort() / 32_768.0;
            }
        }
        return samples;
    }

    /**
     * Get the power of the tones of an octave.
     * 
     * @param samples The samples.
     * @param octave The middle of the octave, hertz.
     * @return The power.
     */
    private static double getPower(double[] samples, double octave)
    {
        final double width = (double) RainLoops.RATE / WINDOW;
        double power = 0.0;
        final double half = Math.sqrt(2.0);
        for (int tone = (int) Math.ceil(octave / half / width); tone < octave * half / width; tone++)
        {
            for (int window = 0; window < WINDOWS; window++)
            {
                final int start = window * (samples.length - WINDOW) / WINDOWS;
                double real = 0.0;
                double other = 0.0;
                for (int i = 0; i < WINDOW; i++)
                {
                    final double turn = 2.0 * Math.PI * i / WINDOW;
                    final double value = samples[start + i] * (1.0 - Math.cos(turn));
                    real += value * Math.cos(turn * tone);
                    other += value * Math.sin(turn * tone);
                }
                power += real * real + other * other;
            }
        }
        return power;
    }

    /**
     * Get the level of a part of the samples.
     * 
     * @param samples The samples.
     * @param from The first one.
     * @param count Their number.
     * @return The root of the mean of their squares, in decibels.
     */
    private static double getLevel(double[] samples, int from, int count)
    {
        double sum = 0.0;
        for (int i = from; i < from + count; i++)
        {
            sum += samples[i] * samples[i];
        }
        return 10.0 * Math.log10(sum / count);
    }

    /**
     * Test a loop beside the recordings: how loud it is, its power shared by the octaves from 1 to 8 kHz, weak at the
     * bottom; its peaks and the changes of its level in 50 ms, near drops over a hiss for the light one, an even
     * roar for the strong one; another noise in each ear.
     * 
     * @param index The index of the loop.
     * @param level Its level, decibels.
     * @param bottom Most power of the two octaves under 350 Hz, a part of the whole.
     * @param crest Most of its loudest sample over its level, decibels.
     * @param even Most of the loudest 50 ms over its level, decibels.
     */
    @ParameterizedTest
    @CsvSource({"0, -34.9, 0.02, 26, 6", "1, -26.0, 0.15, 17, 2.5"})
    void testRain(int index, double level, double bottom, double crest, double even)
    {
        final double[][] samples = read(RainLoops.render(RainLoops.LOOPS.get(index)));
        assertEquals(level,
                     (getLevel(samples[0], 0, samples[0].length) + getLevel(samples[1], 0, samples[0].length)) / 2.0,
                     0.5);
        for (final double[] channel : samples)
        {
            final double[] powers = new double[OCTAVES.length];
            double whole = 0.0;
            for (int i = 0; i < powers.length; i++)
            {
                powers[i] = getPower(channel, OCTAVES[i]);
                whole += powers[i];
            }
            assertTrue((powers[0] + powers[1]) / whole < bottom, "bottom " + (powers[0] + powers[1]) / whole);
            for (int i = 3; i < powers.length; i++)
            {
                final double part = powers[i] / whole;
                assertTrue(part > 0.07 && part < 0.45, OCTAVES[i] + " Hz: " + part);
            }
            final double own = getLevel(channel, 0, channel.length);
            double loudest = 0.0;
            for (final double value : channel)
            {
                loudest = Math.max(loudest, Math.abs(value));
            }
            final double over = 20.0 * Math.log10(loudest) - own;
            assertTrue(over > 11.0 && over < crest, "peak " + over);
            final int part = RainLoops.RATE / 20;
            double most = 0.0;
            for (int start = 0; start + part <= channel.length; start += part)
            {
                most = Math.max(most, getLevel(channel, start, part) - own);
            }
            assertTrue(most < even, "loudest 50 ms " + most);
        }
        double both = 0.0;
        for (int i = 0; i < samples[0].length; i++)
        {
            both += samples[0][i] * samples[1][i];
        }
        final double alike = both / samples[0].length / Math.pow(10.0, level / 10.0);
        assertTrue(Math.abs(alike) < 0.4, "ears alike " + alike);
    }

    /**
     * Test the ring: the step from the last sample to the first one is not larger than the others, and no loop is
     * a whole number of times the other one.
     */
    @Test
    void testRing()
    {
        for (final RainLoops.Loop loop : RainLoops.LOOPS)
        {
            for (final double[] channel : read(RainLoops.render(loop)))
            {
                double sum = 0.0;
                for (int i = 1; i < channel.length; i++)
                {
                    sum += (channel[i] - channel[i - 1]) * (channel[i] - channel[i - 1]);
                }
                final double seam = Math.abs(channel[0] - channel[channel.length - 1]);
                assertTrue(seam < 3.0 * Math.sqrt(sum / channel.length), loop.file() + " " + seam);
            }
        }
        final double times = RainLoops.LOOPS.get(0).seconds() / RainLoops.LOOPS.get(1).seconds();
        assertTrue(Math.abs(times - Math.rint(times)) > 0.2, "times " + times);
    }

    /**
     * Test that a loop has the same bytes at each run.
     */
    @Test
    void testSame()
    {
        for (final RainLoops.Loop loop : RainLoops.LOOPS)
        {
            assertArrayEquals(RainLoops.render(loop), RainLoops.render(loop));
        }
    }
}
