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
package com.b3dgs.lionheart.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.InboxEvent;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.audio.SilentAudioBackend;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.Events;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.sound.SoundPan;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.sound.Track;

/**
 * Test the jingle of a victory counted by {@link PlayMusic} until its first end, awaited by the end of the stage
 * (owner, 2026-12-21: the load of the next stage cut its last seconds), heard or not.
 */
final class PlayMusicTest
{
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** A silent log. */
    private static final Log LOG = new Log((level, message, error) ->
    {
        // Silent
    });

    /**
     * Test the jingle of world 1: one play of 3 positions of 16 rows of 6 ticks at 49.534 ticks per second, 291 steps,
     * longer than the pose of 200 steps; the music of the boss part is no jingle; a stop forgets it.
     */
    @Test
    void testJingle()
    {
        final Track stage = new Track("1-e", 0);
        final PlayMusic music = new PlayMusic(new Events(), stage, SoundPan.CENTERED);
        try (Sounds sounds = AudioSetup.create(new FakeAudioBackend(new NoInbox()), RESOURCES, LOG).createSounds())
        {
            music.setSounds(sounds);
            music.step(stage, stage);
            assertFalse(music.isJinglePlaying());
            music.step(new Track("1-e", 2), stage);
            final int steps = (int) Math.ceil(3 * 16 * 6 / AudioSetup.REPLAY_RATE * Scale.RATE);
            assertEquals(291, steps);
            for (int i = 1; i < steps; i++)
            {
                assertTrue(music.isJinglePlaying(), () -> String.valueOf(steps));
                if (i % 2 == 0)
                {
                    music.step(null, stage);
                }
                else
                {
                    music.awaitJingle();
                }
            }
            assertTrue(music.isJinglePlaying());
            music.awaitJingle();
            assertFalse(music.isJinglePlaying());
            music.step(new Track("1-e", 2), stage);
            music.stop();
            assertFalse(music.isJinglePlaying());
        }
    }

    /**
     * Test the jingle on a launcher without a sound line, which gives a silent backend: nothing is heard, and the end
     * of the stage waits as many steps as with one, so that the play keeps the same pace everywhere.
     */
    @Test
    void testJingleWithoutSoundLine()
    {
        final Track stage = new Track("1-e", 0);
        final PlayMusic music = new PlayMusic(new Events(), stage, SoundPan.CENTERED);
        final AudioSetup setup = AudioSetup.create(new SilentAudioBackend(), RESOURCES, LOG);
        try (Sounds sounds = setup.createSounds())
        {
            music.setSounds(sounds);
            music.step(new Track("1-e", 2), stage);
            assertEquals(0, setup.getAudio().getPlayingCount(), "nothing is heard");
            int steps = 0;
            while (music.isJinglePlaying())
            {
                music.awaitJingle();
                steps++;
            }
            assertEquals(291, steps, "as with a sound line");
        }
    }

    /**
     * An inbox that delivers nothing.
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
            return event != null;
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
