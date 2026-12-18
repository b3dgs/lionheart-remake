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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.InboxEvent;
import com.b3dgs.lionengine.audio.Audio;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test {@link AudioEffects}: an effect plays at full gain and centered wherever its source is, and cuts the one that
 * plays (docs/reference/specs/audio.md, "Sound effects").
 */
final class AudioEffectsTest
{
    /** An effect of the converted sounds. */
    private static final SoundEffect EFFECT = new SoundEffect(9, 10, 20, new ResourceKey("sounds/1-x/sample-10.wav"));
    /** A place far from the origin of the world, meters. */
    private static final double FAR = 500.0;

    /**
     * Test an effect far from the origin: heard at full gain, centered, and the next one cuts it.
     */
    @Test
    void testFullGainAnywhere()
    {
        final FakeAudioBackend backend = new FakeAudioBackend(new NoInbox());
        final Audio audio = new Audio(backend);
        try (AudioEffects effects = new AudioEffects(audio, Game.createResources()))
        {
            effects.play(EFFECT, FAR, FAR);
            assertEquals(1, backend.getPlayingCount());
            final int first = firstPlaying(backend);
            assertEquals(Audio.MAX_GAIN, backend.getGain(first));
            assertEquals(Audio.CENTER_PAN, backend.getPan(first));

            effects.play(EFFECT, -FAR, 0.0);
            assertEquals(1, backend.getPlayingCount(), "one voice for the effects");
        }
        assertEquals(0, backend.getPlayingCount());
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
            assertTrue(event != null);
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
