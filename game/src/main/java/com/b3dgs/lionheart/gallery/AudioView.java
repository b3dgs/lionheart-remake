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
package com.b3dgs.lionheart.gallery;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Locale;

import com.b3dgs.lionengine.audio.PcmBuffer;
import com.b3dgs.lionengine.audio.WavDecoder;
import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * A sound effect or a music module. A sound shows its wave, one bar per column of the frame, the highest sample of
 * the part of the sound of the column; a music shows its name and its size, as a module is played by the decoder of
 * the launcher only. Both say whether the jukebox plays them.
 */
final class AudioView implements View
{
    /** Number of columns of the wave. */
    static final int COLUMNS = 200;
    /** Height of the wave, in pixels. */
    private static final int WAVE_HEIGHT = 80;
    /** Colour of the wave. */
    private static final int WAVE_COLOR = 0xFF60C060;
    /** Colour of the line of the silence. */
    private static final int LINE_COLOR = 0xFF406040;
    /** Size of the mark of a file that plays, in pixels. */
    private static final int MARK = 8;
    /** Size of the largest music read for its size, in bytes. */
    private static final int LIMIT = 1 << 20;

    /** The name of the file. */
    private final String name;
    /** The text of what is known of the file. */
    private final String info;
    /** The height of each column of the wave, from 0 to 1, empty for a music. */
    private final double[] wave;
    /** The jukebox. */
    private final Jukebox jukebox;
    /** The file. */
    private final ResourceKey key;

    /**
     * Read the file.
     * 
     * @param canvas The canvas of the gallery.
     * @param key The key of the file.
     * @param kind The kind of the file, sound or music.
     * @param jukebox The jukebox that plays it.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.audio.AudioDecodingException If the sound is refused.
     */
    AudioView(Canvas canvas, ResourceKey key, Kind kind, Jukebox jukebox)
    {
        super();

        this.key = key;
        this.jukebox = jukebox;
        name = key.path();
        if (kind == Kind.SOUND)
        {
            try (InputStream input = canvas.resources().open(key))
            {
                final PcmBuffer pcm = new WavDecoder().decode(input);
                wave = wave(pcm);
                info = String.format(Locale.ROOT, "%.2f s %d Hz", pcm.getDuration(), pcm.getFormat().sampleRate());
            }
            catch (final IOException exception)
            {
                throw new UncheckedIOException(exception);
            }
        }
        else
        {
            wave = new double[0];
            info = canvas.resources().readBytes(key, LIMIT).length + " bytes";
        }
    }

    /**
     * Get the highest sample of each column of a sound.
     * 
     * @param pcm The sound.
     * @return The height of each column, from 0 to 1.
     */
    private static double[] wave(PcmBuffer pcm)
    {
        final int frames = pcm.getFrames();
        final int channels = pcm.getFormat().channels();
        final double[] columns = new double[COLUMNS];
        final short[] samples = new short[Math.max(1, frames * channels)];
        pcm.readFrames(0, samples, 0, frames);
        for (int i = 0; i < frames * channels; i++)
        {
            final int column = (int) ((long) (i / channels) * COLUMNS / frames);
            columns[column] = Math.clamp(Math.abs((double) samples[i]) / Short.MAX_VALUE, columns[column], 1.0);
        }
        return columns;
    }

    /**
     * Get the wave.
     * 
     * @return The height of each column, from 0 to 1, empty for a music.
     */
    double[] getWave()
    {
        return wave.clone();
    }

    @Override
    public String label()
    {
        return name + " " + info;
    }

    @Override
    public void update(double stepSeconds)
    {
        // Nothing moves.
    }

    @Override
    public void render(Canvas canvas)
    {
        final int width = canvas.size().width();
        final int middle = canvas.size().height() / 2;
        final double left = (width - wave.length) / 2.0;
        canvas.fill(left, middle, Math.max(wave.length, 1), 1, LINE_COLOR, Canvas.LAYER_SPRITES);
        for (int i = 0; i < wave.length; i++)
        {
            final double half = Math.max(1.0, wave[i] * WAVE_HEIGHT / 2.0);
            canvas.fill(left + i, middle - half, 1, 2.0 * half, WAVE_COLOR, Canvas.LAYER_SPRITES);
        }
        if (jukebox.isPlaying(key))
        {
            canvas.fill(width / 2.0 - MARK / 2.0, (double) middle + WAVE_HEIGHT, MARK, MARK, WAVE_COLOR,
                        Canvas.LAYER_SPRITES);
        }
    }

    @Override
    public void close()
    {
        // Nothing was acquired.
    }
}
