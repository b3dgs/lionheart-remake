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
import java.nio.ByteOrder;
import java.util.List;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionheart.convert.Output;

/**
 * The sound of the rain of the ancient town (docs/remake/sound.md, "The rain"): two loops made here from random numbers
 * alone, without any recording nor sample. The {@code light} one is a thin hiss with near drops, the {@code strong} one
 * the roar of a downpour, whose drops are too many to be told apart; the game plays both at once and follows the
 * strength of the rain with their volumes.
 *
 * <p>
 * A loop is a ring: what goes over its end goes on at its start, the filters as the drops, so nothing is heard where it
 * starts again. It is made of:
 * </p>
 * <ul>
 * <li>the far drops, a noise whose octaves are nearly as strong as each other, but weak at the bottom, another one in
 * each ear;</li>
 * <li>the near drops, at random times, levels and places, most of them far and a few close: a hit, a noise of one to
 * three milliseconds around a tone, and for some of them the note of the bubble it leaves in a puddle, that goes
 * up;</li>
 * <li>a slow swell, another one in each ear.</li>
 * </ul>
 */
final class RainLoops
{
    /** Folder of the loops. */
    static final String FOLDER = "sounds/rain";
    /** Comment of their provenance. */
    static final String COMMENT = "Synthesized from random numbers: no recording, no sample";
    /** Frames in a second: the hiss of a rain goes up to 12 kHz or more. */
    static final int RATE = 32_000;
    /** The ears. */
    static final int CHANNELS = 2;
    /** The loops. */
    static final List<Loop> LOOPS = List.of(new Loop("light.wav", 3L, 5.3, 0.018, 600.0, 12_000.0, 200.0, 0.3),
                                            new Loop("strong.wav", 5L, 3.3, 0.05, 150.0, 10_000.0, 1200.0, 0.2));

    /** Loudest value of a word. */
    private static final double LOUDEST = 32_767.0;
    /** A turn. */
    private static final double TURN = 2.0 * StrictMath.PI;
    /** Most of the swell of the noise, a part of its level. */
    private static final double SWELL = 0.06;
    /** Times the second wave of the swell comes back in a loop, the first one once. */
    private static final double QUICKER = 3.0;
    /** Times a filter goes around the ring: its state at the end of the first one is the one of the start. */
    private static final int ROUNDS = 2;
    /** Part of the poles of the filter that gives the same strength to each octave. */
    private static final double[] POLES = {0.997_65, 0.963, 0.57};
    /** Weights of these poles, then of the noise itself. */
    private static final double[] WEIGHTS = {0.099_046, 0.296_516_4, 1.052_691_3, 0.184_8};
    /** Times a near drop may be louder than the farthest one. */
    private static final double NEAREST = 6.0;
    /** Lowest and highest tone of the hit of a drop, hertz. */
    private static final double[] HIT_TONE = {1200.0, 9000.0};
    /** Shortest and longest hit of a drop, seconds to fall by two thirds. */
    private static final double[] HIT_TIME = {0.000_6, 0.002_5};
    /** How narrow the hit of a drop is around its tone, 0 for a tone alone. */
    private static final double HIT_WIDTH = 0.75;
    /** Part of the drops that leave a bubble. */
    private static final double BUBBLES = 0.25;
    /** Lowest and highest tone of a bubble, hertz. */
    private static final double[] BUBBLE_TONE = {1500.0, 5000.0};
    /** Shortest and longest bubble, seconds to fall by two thirds. */
    private static final double[] BUBBLE_TIME = {0.003, 0.009};
    /** Part by which the tone of a bubble goes up while it falls by two thirds. */
    private static final double BUBBLE_RISE = 0.06;
    /** Level of a bubble beside the one of its hit. */
    private static final double BUBBLE_LEVEL = 0.45;
    /** Seconds from a hit to its bubble. */
    private static final double BUBBLE_LATE = 0.002;
    /** Times the length of a fall by two thirds that is made: a thousandth is left. */
    private static final double TAIL = 7.0;

    /**
     * Private constructor.
     */
    private RainLoops()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Write the loops.
     *
     * @param output The output.
     * @return The names of the files, in {@link #FOLDER}.
     * @throws IOException If a file cannot be written.
     */
    static List<String> write(Output output) throws IOException
    {
        for (final Loop loop : LOOPS)
        {
            output.write(FOLDER + "/" + loop.file(), render(loop));
        }
        return LOOPS.stream().map(Loop::file).toList();
    }

    /**
     * Render a loop.
     *
     * @param loop The loop.
     * @return The WAV file, 16 bits, stereo.
     */
    static byte[] render(Loop loop)
    {
        final RandomSource random = new RandomSource(loop.seed());
        final int frames = (int) StrictMath.round(loop.seconds() * RATE);
        final double[][] far = new double[CHANNELS][];
        for (int channel = 0; channel < CHANNELS; channel++)
        {
            far[channel] = createFar(loop, frames, random);
        }
        final double[][] near = createNear(loop, frames, random);
        final double noise = StrictMath.sqrt(1.0 - loop.near()) / getLevel(far);
        final double drops = StrictMath.sqrt(loop.near()) / getLevel(near);
        final ByteBuffer data = ByteBuffer.allocate(frames * CHANNELS * Short.BYTES).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < frames; i++)
        {
            for (int channel = 0; channel < CHANNELS; channel++)
            {
                final double value = loop.level() * (noise * far[channel][i] + drops * near[channel][i]);
                data.putShort((short) StrictMath.round(LOUDEST * Math.clamp(value, -1.0, 1.0)));
            }
        }
        return PaulaWave.wav(data.array(), RATE, PaulaWave.BITS_16, CHANNELS);
    }

    /**
     * Get the level of a sound.
     *
     * @param sound The samples by ear.
     * @return The root of the mean of their squares.
     */
    private static double getLevel(double[][] sound)
    {
        double sum = 0.0;
        for (final double[] channel : sound)
        {
            for (final double value : channel)
            {
                sum += value * value;
            }
        }
        return StrictMath.sqrt(sum / (sound.length * sound[0].length));
    }

    /**
     * Create the noise of the far drops in one ear.
     *
     * @param loop The loop.
     * @param frames Its length.
     * @param random The source.
     * @return The samples, a ring.
     */
    private static double[] createFar(Loop loop, int frames, RandomSource random)
    {
        final double[] noise = new double[frames];
        for (int i = 0; i < frames; i++)
        {
            noise[i] = random.nextDouble(-1.0, 1.0);
        }
        flatten(noise);
        pass(noise, loop.low(), true);
        pass(noise, loop.low(), true);
        pass(noise, loop.high(), false);
        final double start = random.nextDouble();
        for (int i = 0; i < frames; i++)
        {
            final double part = (double) i / frames;
            noise[i] *= 1.0
                        + SWELL * StrictMath.sin(TURN * (part + start))
                        + SWELL * StrictMath.sin(TURN * (QUICKER * part - start));
        }
        return noise;
    }

    /**
     * Give the same strength to each octave of a noise that has the same one at each tone.
     *
     * @param ring The samples, changed.
     */
    private static void flatten(double[] ring)
    {
        final double[] states = new double[POLES.length];
        for (int i = 0; i < ROUNDS * ring.length; i++)
        {
            final int index = i % ring.length;
            double value = WEIGHTS[POLES.length] * ring[index];
            for (int pole = 0; pole < POLES.length; pole++)
            {
                states[pole] = POLES[pole] * states[pole] + WEIGHTS[pole] * ring[index];
                value += states[pole];
            }
            if (i >= ring.length)
            {
                ring[index] = value;
            }
        }
    }

    /**
     * Weaken the tones on one side of a tone, by half an octave and more.
     *
     * @param ring The samples, changed.
     * @param tone The tone, hertz.
     * @param above {@code true} to keep the tones above, {@code false} for those under it.
     */
    private static void pass(double[] ring, double tone, boolean above)
    {
        final double part = 1.0 - StrictMath.exp(-TURN * tone / RATE);
        double low = 0.0;
        for (int i = 0; i < ROUNDS * ring.length; i++)
        {
            final int index = i % ring.length;
            low += part * (ring[index] - low);
            if (i >= ring.length)
            {
                ring[index] = above ? ring[index] - low : low;
            }
        }
    }

    /**
     * Create the near drops.
     *
     * @param loop The loop.
     * @param frames Its length.
     * @param random The source.
     * @return The samples by ear, a ring.
     */
    private static double[][] createNear(Loop loop, int frames, RandomSource random)
    {
        final double[][] ring = new double[CHANNELS][frames];
        final int count = (int) StrictMath.round(loop.drops() * loop.seconds());
        for (int i = 0; i < count; i++)
        {
            // Many are far and few are near: as many at each distance as the ground has places there.
            final double level = 1.0 / StrictMath.sqrt(random.nextDouble(1.0 / (NEAREST * NEAREST), 1.0));
            final double side = random.nextDouble();
            final double[] ears = {level * StrictMath.sqrt(1.0 - side), level * StrictMath.sqrt(side)};
            final int start = random.nextInt(frames);
            addHit(ring, start, ears, random);
            if (random.nextDouble() < BUBBLES)
            {
                addBubble(ring, start + (int) (BUBBLE_LATE * RATE), ears, random);
            }
        }
        return ring;
    }

    /**
     * Get a value between two others, as many in each octave.
     *
     * @param bounds The lowest and the highest value.
     * @param random The source.
     * @return The value.
     */
    private static double choose(double[] bounds, RandomSource random)
    {
        return bounds[0] * StrictMath.pow(bounds[1] / bounds[0], random.nextDouble());
    }

    /**
     * Add the hit of a drop: a noise around a tone, that falls.
     *
     * @param ring The samples by ear, completed.
     * @param start The first frame.
     * @param ears The level in each ear.
     * @param random The source.
     */
    private static void addHit(double[][] ring, int start, double[] ears, RandomSource random)
    {
        final double turn = TURN * choose(HIT_TONE, random) / RATE;
        final double length = choose(HIT_TIME, random) * RATE;
        final double pole = 1.0 - HIT_WIDTH * StrictMath.sin(turn / 2.0);
        final double first = 2.0 * pole * StrictMath.cos(turn);
        final double second = -pole * pole;
        double last = 0.0;
        double before = 0.0;
        for (int i = 0; i < length * TAIL; i++)
        {
            final double noise = random.nextDouble(-1.0, 1.0) * StrictMath.exp(-i / length);
            final double value = (1.0 - pole) * noise + first * last + second * before;
            add(ring, start + i, ears, value - before);
            before = last;
            last = value;
        }
    }

    /**
     * Add the bubble of a drop: a tone that goes up and falls.
     *
     * @param ring The samples by ear, completed.
     * @param start The first frame.
     * @param ears The level in each ear.
     * @param random The source.
     */
    private static void addBubble(double[][] ring, int start, double[] ears, RandomSource random)
    {
        final double turn = TURN * choose(BUBBLE_TONE, random) / RATE;
        final double length = choose(BUBBLE_TIME, random) * RATE;
        double phase = 0.0;
        for (int i = 0; i < length * TAIL; i++)
        {
            phase += turn * (1.0 + BUBBLE_RISE * i / length);
            add(ring, start + i, ears, BUBBLE_LEVEL * StrictMath.exp(-i / length) * StrictMath.sin(phase));
        }
    }

    /**
     * Add a value to the ring.
     *
     * @param ring The samples by ear, completed.
     * @param frame The frame, that may be over the end.
     * @param ears The level in each ear.
     * @param value The value.
     */
    private static void add(double[][] ring, int frame, double[] ears, double value)
    {
        for (int channel = 0; channel < CHANNELS; channel++)
        {
            ring[channel][frame % ring[channel].length] += ears[channel] * value;
        }
    }

    /**
     * A loop.
     *
     * @param file The name of its file.
     * @param seed The seed of its random numbers.
     * @param seconds Its length: not the one of the other loop, so that both never come back together.
     * @param level Its level, the root of the mean of the squares, 1 at the loudest.
     * @param low The tone under which the far drops are weak, hertz.
     * @param high The tone over which the far drops are weak, hertz.
     * @param drops The near drops in a second.
     * @param near The part of the power that the near drops have, from 0 to 1.
     */
    record Loop(String file,
                long seed,
                double seconds,
                double level,
                double low,
                double high,
                double drops,
                double near)
    {
        // Record.
    }
}
