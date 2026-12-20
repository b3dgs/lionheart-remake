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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.InboxEvent;
import com.b3dgs.lionengine.audio.Audio;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test the tune effect of the menu: effect -1 of the module {@code options_ping}, converted with its sample, played
 * by the sounds that follow the effects of that module without its music (menu.md, "Input"; audio.md, effect -1).
 */
final class MenuPingTest
{
    /**
     * Test the effect of the bank: audible, lock 20, priority 0.
     */
    @Test
    void testBank()
    {
        final SoundEffect ping = SoundBank.load(Game.createResources()).get(Tracks.MENU, Tracks.MENU_PING);
        assertNotNull(ping);
        assertTrue(ping.isAudible());
        assertEquals(20, ping.lock());
        assertEquals(0, ping.priority());
    }

    /**
     * Test the ping played: one voice at the end of the step, none without the module of the menu.
     */
    @Test
    void testPlayed()
    {
        final FakeAudioBackend backend = new FakeAudioBackend(new NoInbox());
        try (Sounds sounds = new Sounds(new Audio(backend), Game.createResources(), null))
        {
            sounds.getEffects().play(Tracks.MENU_PING, 0.0, 0.0);
            sounds.step();
            assertEquals(0, backend.getPlayingCount(), "no module");
            sounds.setEffects(Tracks.MENU);
            sounds.getEffects().play(Tracks.MENU_PING, 0.0, 0.0);
            sounds.step();
            assertEquals(1, backend.getPlayingCount());
        }
        assertEquals(0, backend.getPlayingCount());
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
