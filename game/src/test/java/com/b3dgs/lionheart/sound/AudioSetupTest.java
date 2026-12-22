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

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.InboxEvent;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.audio.MixerGroup;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test {@link AudioSetup}: the saved volumes of the options reach the groups of the music and of the effects.
 */
final class AudioSetupTest
{
    /**
     * Test the volumes applied to the groups, and the setup of a play that nobody hears: the same sounds, no
     * music.
     */
    @Test
    void testApplyVolumes()
    {
        final AudioSetup setup = AudioSetup.create(new FakeAudioBackend(new NoInbox()), Game.createResources(), new Log());
        assertNotNull(setup.getAudio());

        setup.applyVolumes(0.3, 0.6);
        assertEquals(0.3, setup.getAudio().getGroup(MixerGroup.MUSIC).getGain(), 1.0E-9);
        assertEquals(0.6, setup.getAudio().getGroup(MixerGroup.EFFECTS).getGain(), 1.0E-9);
        setup.applyVolumes(0.0, 1.0);
        assertEquals(0.0, setup.getAudio().getGroup(MixerGroup.MUSIC).getGain(), 1.0E-9);
        assertEquals(1.0, setup.getAudio().getGroup(MixerGroup.EFFECTS).getGain(), 1.0E-9);

        final AudioSetup silent = AudioSetup.createSilent(Game.createResources());
        silent.applyVolumes(0.5, 0.5);
        assertFalse(silent.hasMusic());
        try (Sounds sounds = silent.createSounds())
        {
            sounds.play(Tracks.introSong());
            sounds.setEffects(Tracks.MENU);
            sounds.getEffects().play(Tracks.MENU_PING, 0.0, 0.0);
            sounds.step();
            assertEquals(Tracks.introSong(), sounds.getPlaying());
            assertEquals(0, silent.getAudio().getPlayingCount());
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
