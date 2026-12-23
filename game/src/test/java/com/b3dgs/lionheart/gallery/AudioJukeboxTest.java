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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.audio.AudioBackend;
import com.b3dgs.lionengine.audio.FadeListener;
import com.b3dgs.lionengine.audio.PcmBuffer;
import com.b3dgs.lionengine.audio.PcmStream;
import com.b3dgs.lionengine.audio.VoiceListener;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.sound.AudioSetup;

/**
 * Test {@link AudioJukebox} over a backend that plays nothing: a sound is played and stopped, a music is refused
 * without a decoder, the sound before is stopped by the next one.
 */
final class AudioJukeboxTest
{
    /** A sound of the game. */
    private static final ResourceKey SOUND = new ResourceKey("sounds/1-e/sample-09.wav");
    /** Another sound of the game. */
    private static final ResourceKey OTHER = new ResourceKey("sounds/1-e/sample-10.wav");
    /** A music of the game. */
    private static final ResourceKey MUSIC = new ResourceKey("music/1-e.sa");

    /** The voices playing. */
    private final List<Integer> voices = new ArrayList<>();
    /** The number of voices started. */
    private int started;
    /** The backend. */
    private final AudioBackend backend = new AudioBackend()
    {
        @Override
        public int getMaxVoices()
        {
            return 32;
        }

        @Override
        public void setVoiceListener(VoiceListener listener)
        {
            // Voices never end by themselves.
        }

        @Override
        public void setFadeListener(FadeListener listener)
        {
            // No fade.
        }

        @Override
        public int play(PcmBuffer buffer, double gain, double pan, double pitch, double lowPass, boolean looping)
        {
            started++;
            voices.add(started);
            return started;
        }

        @Override
        public int play(PcmStream stream, double gain, double pan, double pitch, double lowPass)
        {
            started++;
            voices.add(started);
            return started;
        }

        @Override
        public void setGain(int voice, double gain)
        {
            // Not used.
        }

        @Override
        public void setPan(int voice, double pan)
        {
            // Not used.
        }

        @Override
        public void setPitch(int voice, double pitch)
        {
            // Not used.
        }

        @Override
        public void setLowPass(int voice, double cutoff)
        {
            // Not used.
        }

        @Override
        public void fade(int voice, double gain, double seconds)
        {
            // Not used.
        }

        @Override
        public void pause(int voice)
        {
            // Not used.
        }

        @Override
        public void resume(int voice)
        {
            // Not used.
        }

        @Override
        public void pauseOutput()
        {
            // Not used.
        }

        @Override
        public void resumeOutput()
        {
            // Not used.
        }

        @Override
        public void stop(int voice)
        {
            voices.remove(Integer.valueOf(voice));
        }

        @Override
        public boolean isPlaying(int voice)
        {
            return voices.contains(voice);
        }

        @Override
        public void close()
        {
            voices.clear();
        }
    };

    /**
     * Create the jukebox over the backend of the test, on a platform that cannot decode the music.
     * 
     * @return The jukebox.
     */
    private AudioJukebox createJukebox()
    {
        final Resources resources = Game.createResources();
        return new AudioJukebox(new AudioSetup(backend, null, resources), resources);
    }

    /**
     * Test the sounds: played, stopped by stop and by the next sound.
     */
    @Test
    void testSounds()
    {
        final AudioJukebox jukebox = createJukebox();

        assertFalse(jukebox.isPlaying(SOUND));
        jukebox.play(SOUND);
        assertTrue(jukebox.isPlaying(SOUND));
        assertFalse(jukebox.isPlaying(OTHER));
        jukebox.play(OTHER);
        assertFalse(jukebox.isPlaying(SOUND), "One file at a time");
        assertTrue(jukebox.isPlaying(OTHER));
        assertEquals(1, voices.size());
        jukebox.stop();
        assertFalse(jukebox.isPlaying(OTHER));
        assertTrue(voices.isEmpty());
    }

    /**
     * Test that a music is not played without the decoder of the launcher, and that the silent jukebox plays nothing.
     */
    @Test
    void testMusic()
    {
        final AudioJukebox jukebox = createJukebox();

        jukebox.play(MUSIC);

        assertFalse(jukebox.isPlaying(MUSIC));
        assertTrue(voices.isEmpty());
        final Jukebox silent = new SilentJukebox();
        silent.play(SOUND);
        silent.stop();
        assertFalse(silent.isPlaying(SOUND));
    }
}
