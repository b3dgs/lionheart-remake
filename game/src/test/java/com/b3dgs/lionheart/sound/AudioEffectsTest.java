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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.InboxEvent;
import com.b3dgs.lionengine.audio.Audio;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test {@link AudioEffects}: an effect plays at full gain on its side of the view, and cuts the one that plays
 * (docs/remake/sound.md; docs/reference/specs/audio.md, "Sound effects").
 */
final class AudioEffectsTest
{
    /** An effect of the converted sounds. */
    private static final SoundEffect EFFECT = new SoundEffect(9, 10, 20, new ResourceKey("sounds/1-x/sample-10.wav"));

    /**
     * Create the effects over a backend.
     * 
     * @param backend The backend.
     * @return The effects.
     */
    private static AudioEffects create(FakeAudioBackend backend)
    {
        final Resources resources = Game.createResources();
        return new AudioEffects(new AudioSetup(backend, null, resources), resources);
    }

    /**
     * Test an effect on a side: heard at full gain, at most 50 % to this side, and the next one cuts it.
     */
    @Test
    void testOneVoice()
    {
        final FakeAudioBackend backend = new FakeAudioBackend(new NoInbox());
        try (AudioEffects effects = create(backend))
        {
            effects.play(EFFECT, 0, -2.0);
            assertEquals(1, backend.getPlayingCount());
            final int first = firstPlaying(backend);
            assertEquals(Audio.MAX_GAIN, backend.getGain(first));
            assertEquals(-SoundPan.MOST, backend.getPan(first));

            effects.play(EFFECT, 0, 0.25);
            assertEquals(1, backend.getPlayingCount(), "one voice for the effects");
            assertEquals(Audio.NORMAL_PITCH, backend.getPitch(firstPlaying(backend)));
            assertEquals(0.25, backend.getPan(firstPlaying(backend)));
        }
        assertEquals(0, backend.getPlayingCount());
    }

    /**
     * Test the change of the note of an effect: 2^(notes / 12), the four notes of the explosion (-2 to 1).
     */
    @Test
    void testPitch()
    {
        final FakeAudioBackend backend = new FakeAudioBackend(new NoInbox());
        try (AudioEffects effects = create(backend))
        {
            effects.play(EFFECT, -2, SoundPan.CENTER);
            assertEquals(Math.pow(2.0, -2.0 / 12.0), backend.getPitch(firstPlaying(backend)), 1.0E-9);
            effects.play(EFFECT, 1, SoundPan.CENTER);
            assertEquals(Math.pow(2.0, 1.0 / 12.0), backend.getPitch(firstPlaying(backend)), 1.0E-9);
        }
        assertEquals(Audio.MAX_PITCH, AudioEffects.pitch(24));
        assertEquals(Audio.MIN_PITCH, AudioEffects.pitch(-24));
    }

    /**
     * Test what the sounds of the ambience ask: an effect prepared plays nothing, one plays until its end or until it is
     * stopped, and one that ended is not taken for the one after it.
     */
    @Test
    void testPlaying()
    {
        final QueuedInbox inbox = new QueuedInbox();
        final FakeAudioBackend backend = new FakeAudioBackend(inbox);
        try (AudioEffects effects = create(backend))
        {
            assertFalse(effects.isPlaying());
            effects.stop();
            effects.prepare(EFFECT);
            assertEquals(0, backend.getPlayed().size());

            effects.play(EFFECT, 0, SoundPan.CENTER);
            assertTrue(effects.isPlaying());
            backend.advance(backend.getPlayed().getFirst().getFrames());
            inbox.deliverAll();
            assertFalse(effects.isPlaying(), "ended");

            effects.play(EFFECT, 0, SoundPan.CENTER);
            assertTrue(effects.isPlaying());
            effects.stop();
            assertFalse(effects.isPlaying(), "stopped");
            assertEquals(0, backend.getPlayingCount());
        }
    }

    /**
     * Get the first voice that plays.
     * 
     * @param backend The backend.
     * @return The voice.
     */
    private static int firstPlaying(FakeAudioBackend backend)
    {
        for (int voice = 0; voice < Audio.DEFAULT_MAX_VOICES; voice++)
        {
            if (backend.isPlaying(voice))
            {
                return voice;
            }
        }
        return fail("no voice plays");
    }

    /**
     * An inbox that delivers nothing: the test reads the backend directly.
     */
    private static final class NoInbox implements Inbox
    {
        /**
         * Create the inbox.
         */
        NoInbox()
        {
            super();
        }

        @Override
        public boolean post(InboxEvent event)
        {
            assertNotNull(event);
            return true;
        }

        @Override
        public void deliverAll()
        {
            // Nothing is kept.
        }

        @Override
        public long getDroppedCount()
        {
            return 0L;
        }
    }
}
