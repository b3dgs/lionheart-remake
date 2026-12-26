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
import static org.junit.jupiter.api.Assertions.fail;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.InboxEvent;
import com.b3dgs.lionengine.audio.Audio;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test {@link AudioEffects}: in the original game an effect plays at full gain and centered wherever its source is, and
 * cuts the one that plays (docs/reference/specs/audio.md, "Sound effects"); in the remake four play together, each on
 * its side (docs/remake/sound.md).
 */
final class AudioEffectsTest
{
    /** An effect of the converted sounds. */
    private static final SoundEffect EFFECT = new SoundEffect(9, 10, 20, new ResourceKey("sounds/1-x/sample-10.wav"));

    /**
     * Create the effects over a backend.
     * 
     * @param backend The backend.
     * @param original {@code true} for the original game.
     * @return The effects.
     */
    private static AudioEffects create(FakeAudioBackend backend, boolean original)
    {
        final Resources resources = Game.createResources();
        return new AudioEffects(new AudioSetup(backend, null, resources), resources, original);
    }

    /**
     * Play an effect of a priority on the left, and get its voice, the last one started.
     * 
     * @param effects The effects.
     * @param backend The backend.
     * @param priority The priority.
     * @return The voice.
     */
    private static int play(AudioEffects effects, FakeAudioBackend backend, int priority)
    {
        effects.play(new SoundEffect(EFFECT.effect(), EFFECT.lock(), priority, EFFECT.file()), 0, SoundPan.CENTER);
        return Collections.max(backend.getPlayingVoices()).intValue();
    }

    /**
     * Test the original game: an effect at the side of the view is heard at full gain, centered, and the next one cuts
     * it.
     */
    @Test
    void testFullGainAnywhere()
    {
        final FakeAudioBackend backend = new FakeAudioBackend(new NoInbox());
        try (AudioEffects effects = create(backend, true))
        {
            effects.play(EFFECT, 0, SoundPan.MOST);
            assertEquals(1, backend.getPlayingCount());
            final int first = firstPlaying(backend);
            assertEquals(Audio.MAX_GAIN, backend.getGain(first));
            assertEquals(Audio.CENTER_PAN, backend.getPan(first));

            effects.play(EFFECT, 0, -SoundPan.MOST);
            assertEquals(1, backend.getPlayingCount(), "one voice for the effects");
            assertEquals(Audio.NORMAL_PITCH, backend.getPitch(firstPlaying(backend)));
        }
        assertEquals(0, backend.getPlayingCount());
    }

    /**
     * Test the remake: the effects play together, each at full gain with its own side and note, at most 50 % to one
     * side.
     */
    @Test
    void testOverlap()
    {
        final FakeAudioBackend backend = new FakeAudioBackend(new NoInbox());
        try (AudioEffects effects = create(backend, false))
        {
            effects.play(EFFECT, 0, -0.25);
            effects.play(EFFECT, 1, 2.0);
            effects.play(EFFECT, 0, -2.0);
            final List<Integer> voices = backend.getPlayingVoices().stream().sorted().toList();
            assertEquals(3, voices.size());
            assertEquals(List.of(-0.25, 0.5, -0.5), voices.stream().map(backend::getPan).toList());
            assertEquals(Audio.NORMAL_PITCH, backend.getPitch(voices.get(0)));
            assertEquals(AudioEffects.pitch(1), backend.getPitch(voices.get(1)));
            assertEquals(Audio.MAX_GAIN, backend.getGain(voices.get(2)));
        }
        assertEquals(0, backend.getPlayingCount());
    }

    /**
     * Test the fifth effect: it cuts the lowest priority, the oldest of them, whatever its own priority.
     */
    @Test
    void testVoicesBusy()
    {
        final FakeAudioBackend backend = new FakeAudioBackend(new NoInbox());
        try (AudioEffects effects = create(backend, false))
        {
            final int strong = play(effects, backend, 5);
            final int older = play(effects, backend, 1);
            final int newer = play(effects, backend, 1);
            final int middle = play(effects, backend, 2);
            assertEquals(AudioEffects.VOICES, backend.getPlayingCount());

            final int weak = play(effects, backend, 0);
            assertEquals(Set.of(strong, newer, middle, weak), Set.copyOf(backend.getPlayingVoices()), "not " + older);

            final int next = play(effects, backend, 3);
            assertEquals(Set.of(strong, newer, middle, next), Set.copyOf(backend.getPlayingVoices()), "not " + weak);

            final int last = play(effects, backend, 5);
            assertEquals(Set.of(strong, middle, next, last), Set.copyOf(backend.getPlayingVoices()), "not " + newer);
        }
    }

    /**
     * Test a voice whose effect ended: it is free for the next one, which cuts nothing.
     */
    @Test
    void testVoiceFree()
    {
        final DirectInbox inbox = new DirectInbox();
        final FakeAudioBackend backend = new FakeAudioBackend(inbox);
        try (AudioEffects effects = create(backend, false))
        {
            final int first = play(effects, backend, 0);
            backend.advance(Integer.MAX_VALUE / 2);
            assertEquals(0, backend.getPlayingCount());
            for (int i = 0; i < AudioEffects.VOICES; i++)
            {
                play(effects, backend, 1);
            }
            assertEquals(AudioEffects.VOICES, backend.getPlayingCount());
            assertFalse(backend.getPlayingVoices().contains(first));
        }
    }

    /**
     * Test the change of the note of an effect: 2^(notes / 12), the four notes of the explosion (-2 to 1).
     */
    @Test
    void testPitch()
    {
        final FakeAudioBackend backend = new FakeAudioBackend(new NoInbox());
        try (AudioEffects effects = create(backend, true))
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
     * An inbox that delivers at once.
     */
    private static final class DirectInbox implements Inbox
    {
        /**
         * Create the inbox.
         */
        DirectInbox()
        {
            super();
        }

        @Override
        public boolean post(InboxEvent event)
        {
            event.deliver();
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
