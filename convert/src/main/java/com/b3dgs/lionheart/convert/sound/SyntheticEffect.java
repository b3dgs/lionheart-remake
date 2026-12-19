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

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;

/**
 * The sound of a synthetic instrument played as an effect, rendered as the player of the original makes it on voice 3
 * (docs/reference/specs/audio.md "Voice update", "Start: SANewSynth", "Which instrument"): its waveform loops at the
 * period of the note, the vibrato moves the period at each tick, the volume table sets the volume at each tick, and the
 * voice ends with the table. The first update runs in the tick of the start. Only the instruments of the effects are
 * rendered ({@code fx7}): no synthetic effect on the waveform, no pitch table, no portamento, no arpeggio; another
 * one is refused. Written in 16 bits (the byte of the waveform times the volume, as the chip), at
 * {@link PaulaWave#rate(int)}.
 */
public final class SyntheticEffect
{
    /** Clocks of the sound chip in a tick of the player: 5 x 14,321 (docs/reference/formats/mus.md "Time"). */
    public static final int TICK_CLOCKS = 5 * 14_321;
    /** Master volume of the game (audio.md "Voice update", U12). */
    public static final int MASTER_VOLUME = 63;
    /** Column of the type: 0 sample, else waveform. */
    private static final int TYPE = 3;
    /** Column of the number of the waveform. */
    private static final int WAVEFORM = 4;
    /** Column of the length in words. */
    private static final int LENGTH = 5;
    /** Column of the volume. */
    private static final int VOLUME = 7;
    /** Column of the fine tuning. */
    private static final int FINE_TUNE = 8;
    /** Column of the portamento. */
    private static final int PORTAMENTO = 9;
    /** Column of the delay of the vibrato, -1 for none. */
    private static final int VIBRATO_DELAY = 10;
    /** Column of the speed of the vibrato. */
    private static final int VIBRATO_SPEED = 11;
    /** Column of the divisor of the depth of the vibrato. */
    private static final int VIBRATO_DEPTH = 12;
    /** Column of the length of the start of the pitch table. */
    private static final int PITCH_LENGTH = 15;
    /** Column of the length of the loop of the pitch table. */
    private static final int PITCH_LOOP = 16;
    /** Column of the volume table. */
    private static final int VOLUME_TABLE = 17;
    /** Column of the delay of the volume table. */
    private static final int VOLUME_DELAY = 18;
    /** Column of the length of the start of the volume table. */
    private static final int VOLUME_LENGTH = 19;
    /** Column of the length of the loop of the volume table. */
    private static final int VOLUME_LOOP = 20;
    /** Column of the synthetic effect. */
    private static final int SYNTH_EFFECT = 24;
    /** Place in the module of the offset of the waveforms (5th of the table of offsets at its start). */
    private static final int WAVEFORMS_OFFSET = 16;
    /** Place in the module of the offset of the volume tables (6th of the table of offsets at its start). */
    private static final int VOLUME_TABLES_OFFSET = 20;
    /** Size of a waveform and of a volume table. */
    private static final int TABLE = 128;
    /** Lowest period written (audio.md "Voice update", U8). */
    private static final int MIN_PERIOD = 113;
    /** Volume of the chip at its loudest. */
    private static final int FULL_VOLUME = 64;
    /** Value of the low byte of the delay of the vibrato for none. */
    private static final int NO_VIBRATO = 255;
    /** Mask of a byte. */
    private static final int BYTE = 0xFF;
    /** Factor of the table of the vibrato (U6). */
    private static final int VIBRATO_FACTOR = 4;
    /** Factor from a byte times a volume to a word. */
    private static final int WORD = 4;
    /** Value of a field that is not used. */
    private static final String NONE = "0";
    /** Separator of the fields in a message. */
    private static final String SPACE = " ";
    /** Vibrato table ({@code l17F0}, audio.md "Vibrato table"). */
    private static final int[] VIBRATO =
    {
        0, 3, 6, 9, 12, 16, 19, 22, 25, 28, 31, 34, 37, 40, 43, 46,
        49, 52, 54, 57, 60, 63, 66, 68, 71, 73, 76, 78, 81, 83, 86, 88,
        90, 92, 94, 96, 98, 100, 102, 104, 106, 108, 109, 111, 112, 114, 115, 116,
        118, 119, 120, 121, 122, 123, 123, 124, 125, 125, 126, 126, 126, 127, 127, 127,
        127, 127, 127, 127, 126, 126, 125, 125, 124, 124, 123, 122, 121, 120, 119, 118,
        117, 116, 114, 113, 112, 110, 108, 107, 105, 103, 101, 99, 97, 95, 93, 91,
        89, 87, 84, 82, 80, 77, 75, 72, 69, 67, 64, 61, 59, 56, 53, 50,
        47, 44, 41, 39, 36, 32, 29, 26, 23, 20, 17, 14, 11, 8, 5, 2,
        -1, -4, -7, -10, -14, -17, -20, -23, -26, -29, -32, -35, -38, -41, -44, -47,
        -50, -53, -55, -58, -61, -64, -66, -69, -72, -74, -77, -79, -82, -84, -86, -88,
        -91, -93, -95, -97, -99, -101, -103, -104, -106, -108, -109, -111, -112, -114, -115, -116,
        -118, -119, -120, -121, -122, -122, -123, -124, -124, -125, -125, -126, -126, -126, -126, -126,
        -126, -126, -126, -126, -126, -125, -125, -124, -124, -123, -122, -121, -120, -119, -118, -117,
        -116, -115, -113, -112, -110, -109, -107, -105, -104, -102, -100, -98, -96, -94, -92, -90,
        -87, -85, -83, -80, -78, -75, -73, -70, -68, -65, -62, -60, -57, -54, -51, -48,
        -45, -42, -39, -37, -34, -30, -27, -24, -21, -18, -15, -12, -9, -6, -3, 0
    };

    /**
     * Render the sound of an instrument at a period.
     *
     * @param instrument The row of the instrument ({@code original/sounds/instruments.tsv}).
     * @param module The module of the original ({@code original/music/<module>.mus}).
     * @param period The period of the note of the effect.
     * @return The WAV file, 16 bits, at {@link PaulaWave#rate(int)} of the period, without the silence at its end.
     * @throws IllegalArgumentException If the instrument is not a synthetic one, or uses a feature not rendered.
     */
    public static byte[] render(String[] instrument, byte[] module, int period)
    {
        check(instrument);
        final Ticks ticks = ticks(instrument, module, period);
        final int length = Integer.parseInt(instrument[LENGTH]) * 2;
        final ByteBuffer in = ByteBuffer.wrap(module);
        final int waveform = in.getInt(WAVEFORMS_OFFSET) + Integer.parseInt(instrument[WAVEFORM]) * TABLE;
        final int rate = PaulaWave.rate(period);
        int heard = ticks.count();
        while (heard > 0 && ticks.volumes()[heard - 1] == 0)
        {
            heard--;
        }
        final long frames = (long) heard * TICK_CLOCKS * rate / SoundConverter.PAULA_CLOCK;
        final ByteArrayOutputStream data = new ByteArrayOutputStream();
        int position = 0;
        long next = ticks.periods()[0];
        for (long frame = 0; frame < frames; frame++)
        {
            final long clock = frame * SoundConverter.PAULA_CLOCK / rate;
            while (clock >= next)
            {
                position = (position + 1) % length;
                next += ticks.periods()[(int) Math.min((long) heard - 1, next / TICK_CLOCKS)];
            }
            final int volume = ticks.volumes()[(int) (clock / TICK_CLOCKS)];
            final int value = module[waveform + position] * volume * WORD;
            data.write(value & BYTE);
            data.write(value >> Byte.SIZE & BYTE);
        }
        return PaulaWave.wav(data.toByteArray(), rate, PaulaWave.BITS_16);
    }

    /**
     * Get the period and the volume written at each tick, the voice update U1 to U13 of the instrument alone on voice
     * 3 (an effect has no row effect, no arpeggio, no chord).
     * 
     * @param instrument The row of the instrument.
     * @param module The module of the original, with the volume tables.
     * @param period The period of the note.
     * @return The ticks, until the volume table ends the voice.
     * @throws IllegalArgumentException If the volume table never ends the voice.
     */
    public static Ticks ticks(String[] instrument, byte[] module, int period)
    {
        final int steps = Integer.parseInt(instrument[VOLUME_LENGTH]);
        final int table = ByteBuffer.wrap(module).getInt(VOLUME_TABLES_OFFSET)
                          + Integer.parseInt(instrument[VOLUME_TABLE]) * TABLE;
        if (steps == 0 || !NONE.equals(instrument[VOLUME_LOOP]) || module[table + steps - 1] != 0)
        {
            throw new IllegalArgumentException("Volume table without end: " + String.join(SPACE, instrument));
        }
        final int delay = Integer.parseInt(instrument[VOLUME_DELAY]);
        final int count = steps * delay;
        final int[] periods = new int[count];
        final int[] volumes = new int[count];
        final int volume = Integer.parseInt(instrument[VOLUME]);
        final int fineTune = Integer.parseInt(instrument[FINE_TUNE]);
        int vibratoDelay = Integer.parseInt(instrument[VIBRATO_DELAY]);
        final int speed = Integer.parseInt(instrument[VIBRATO_SPEED]);
        final int depth = Integer.parseInt(instrument[VIBRATO_DEPTH]);
        int vibratoPosition = 0;
        for (int tick = 0; tick < count; tick++)
        {
            int written = period;
            final boolean vibrato = (vibratoDelay & BYTE) != NO_VIBRATO;
            if (vibrato && vibratoDelay != 0)
            {
                vibratoDelay--;
            }
            else if (vibrato)
            {
                written += vibrato(vibratoPosition, depth);
                vibratoPosition = (vibratoPosition + speed) & BYTE;
            }
            periods[tick] = Math.max(MIN_PERIOD, written - fineTune);
            final int level = (module[table + tick / delay] & BYTE) * MASTER_VOLUME / FULL_VOLUME;
            volumes[tick] = volume * level / FULL_VOLUME;
        }
        return new Ticks(periods, volumes);
    }

    /**
     * Get the change of the period by the vibrato (U6).
     * 
     * @param position The position in the table.
     * @param depth The divisor of the depth, 0 for none.
     * @return The change, rounded towards 0 as the division of the 68000.
     */
    private static int vibrato(int position, int depth)
    {
        return depth == 0 ? 0 : VIBRATO[position] * VIBRATO_FACTOR / depth;
    }

    /**
     * Check that an instrument is a synthetic one that can be rendered.
     *
     * @param instrument The row of the instrument.
     * @throws IllegalArgumentException If it is not.
     */
    private static void check(String[] instrument)
    {
        if (NONE.equals(instrument[TYPE])
            || !NONE.equals(instrument[SYNTH_EFFECT])
            || !NONE.equals(instrument[PORTAMENTO])
            || Integer.parseInt(instrument[PITCH_LENGTH]) + Integer.parseInt(instrument[PITCH_LOOP]) != 0)
        {
            throw new IllegalArgumentException("Instrument not rendered: " + String.join(SPACE, instrument));
        }
    }

    /**
     * Private constructor.
     */
    private SyntheticEffect()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * The periods and volumes of the ticks of an instrument, until its volume table ends.
     *
     * @param periods The period written at each tick.
     * @param volumes The volume written at each tick.
     */
    public record Ticks(int[] periods, int[] volumes)
    {
        /**
         * Get the number of ticks.
         *
         * @return The ticks heard.
         */
        public int count()
        {
            return periods.length;
        }

        @Override
        public boolean equals(Object object)
        {
            return object instanceof Ticks(int[] otherPeriods, int[] otherVolumes)
                   && Arrays.equals(periods, otherPeriods)
                   && Arrays.equals(volumes, otherVolumes);
        }

        @Override
        public int hashCode()
        {
            return 31 * Arrays.hashCode(periods) + Arrays.hashCode(volumes);
        }

        @Override
        public String toString()
        {
            return "Ticks[periods=" + Arrays.toString(periods) + ", volumes=" + Arrays.toString(volumes) + "]";
        }
    }
}
