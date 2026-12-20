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
package com.b3dgs.lionheart.desktop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.audio.PcmSource;
import com.b3dgs.lionengine.audio.codec.sc68.Sc68Decoder;
import com.b3dgs.lionengine.audio.codec.sc68.SonicArrangerDecoder;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.cinematic.Timeline;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.sound.MusicTable;
import com.b3dgs.lionheart.sound.Tracks;

/**
 * Test the rate of the music of the remake against the timeline of the cinematics: the intro decoded by the decoder of
 * the game, with the natives of sc68 of this launcher, repeats its patterns of 96 ticks (speed 6, 16 rows) every 96 /
 * {@link Timeline#MUSIC_RATE} seconds, the rate of the CIA timer of the original, so the scenes on the points of the
 * music start when the remake plays them, on the frames of the original (specs/cinematics.md 7, specs/audio.md
 * "Timer").
 */
final class MusicRateTest
{
    /** Frames per second of the decoded music. */
    private static final int RATE = Sc68Decoder.DEFAULT_SAMPLE_RATE;
    /** Ticks of a pattern of the intro: speed 6, 16 rows. */
    private static final int PATTERN_TICKS = 96;
    /** First second analysed, in the middle of the intro. */
    private static final int FROM_SECONDS = 60;
    /** Seconds analysed. */
    private static final int SECONDS = 40;
    /** Frames of a value of the envelope. */
    private static final int HOP = 21;
    /** Values of the moving average removed from the envelope. */
    private static final int AVERAGE = 400;
    /** Ticks per second of the tempo field of the songs, which the original ignores. */
    private static final double TEMPO = 50.0;
    /** Most seconds between the measured period and the expected one. */
    private static final double TOLERANCE = 0.002;

    /**
     * Decode the music of the intro, from {@link #FROM_SECONDS} for {@link #SECONDS}, into its envelope.
     * 
     * @return The envelope, the mean of the absolute values of each {@link #HOP} frames, its moving average removed.
     * @throws IOException If the music cannot be read.
     */
    private static double[] envelope() throws IOException
    {
        final Resources resources = Game.createResources();
        final MusicTable table = MusicTable.load(resources);
        final MusicTable.Entry intro = table.get(Tracks.introSong());
        final SonicArrangerDecoder decoder = assertInstanceOf(SonicArrangerDecoder.class,
                                                             AudioSetup.createDecoder(resources, new Log()));
        assertEquals(AudioSetup.REPLAY_RATE, decoder.getReplayRate());
        try (InputStream input = resources.open(intro.file()); PcmSource source = decoder.open(input, intro.track()))
        {
            final int rate = source.getFormat().sampleRate();
            assertEquals(RATE, rate);
            final int channels = source.getFormat().channels();
            final short[] buffer = new short[HOP * channels];
            for (int i = 0; i < FROM_SECONDS * rate / HOP; i++)
            {
                read(source, buffer);
            }
            final double[] values = new double[SECONDS * rate / HOP];
            for (int i = 0; i < values.length; i++)
            {
                read(source, buffer);
                double sum = 0.0;
                for (final short sample : buffer)
                {
                    sum += Math.abs(sample);
                }
                values[i] = sum / buffer.length;
            }
            final double[] centred = new double[values.length];
            for (int i = 0; i < values.length; i++)
            {
                double sum = 0.0;
                int count = 0;
                for (int j = Math.max(0, i - AVERAGE / 2); j < Math.min(values.length, i + AVERAGE / 2); j++)
                {
                    sum += values[j];
                    count++;
                }
                centred[i] = values[i] - sum / count;
            }
            return centred;
        }
    }

    /**
     * Fill a buffer with the next frames.
     * 
     * @param source The source.
     * @param buffer The buffer, filled.
     * @throws IOException If the source cannot be read or ends.
     */
    private static void read(PcmSource source, short[] buffer) throws IOException
    {
        final int channels = source.getFormat().channels();
        int done = 0;
        while (done < buffer.length / channels)
        {
            final int read = source.read(buffer, done * channels, buffer.length / channels - done);
            if (read <= 0)
            {
                throw new IOException("End of the music");
            }
            done += read;
        }
    }

    /**
     * Get the autocorrelation of the envelope at a lag.
     * 
     * @param values The envelope.
     * @param lag The lag, values.
     * @return The sum of the products.
     */
    private static double correlate(double[] values, int lag)
    {
        double sum = 0.0;
        for (int i = 0; i + lag < values.length; i++)
        {
            sum += values[i] * values[i + lag];
        }
        return sum;
    }

    /**
     * Test the period of the patterns of the intro: 96 ticks at {@link Timeline#MUSIC_RATE}, 1.938 seconds, not at the
     * tempo of the song, 50 ticks per second (1.920 seconds).
     * 
     * @throws IOException If the music cannot be read.
     */
    @Test
    void testPatternPeriod() throws IOException
    {
        final double[] values = envelope();
        final double perSecond = (double) RATE / HOP;
        final double expected = PATTERN_TICKS / Timeline.MUSIC_RATE;
        final double tempo = PATTERN_TICKS / TEMPO;
        final int first = (int) ((tempo - 0.05) * perSecond);
        final int last = (int) ((expected + 0.05) * perSecond);
        int best = first;
        double max = Double.NEGATIVE_INFINITY;
        final double[] products = new double[last + 2];
        for (int lag = first - 1; lag <= last + 1; lag++)
        {
            products[lag] = correlate(values, lag);
        }
        for (int lag = first; lag <= last; lag++)
        {
            if (products[lag] > max)
            {
                max = products[lag];
                best = lag;
            }
        }
        final double before = products[best - 1];
        final double after = products[best + 1];
        final double shift = 0.5 * (before - after) / (before - 2.0 * max + after);
        final double period = (best + shift) / perSecond;
        assertEquals(expected, period, TOLERANCE);
        assertTrue(Math.abs(period - tempo) > Math.abs(period - expected), () -> "Period " + period);
    }
}
