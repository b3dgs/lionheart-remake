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
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionheart.core.Events;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.sound.SoundPan;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.sound.Track;

/**
 * Test the music of a passage (docs/remake/passage.md, "Change"): it goes on when both stages name the same song, else
 * the one of the next stage starts, from the module kept in memory.
 */
final class PassageMusicTest
{
    /** The song of the first stage. */
    private static final Track FIRST = new Track("1-x", 0);
    /** Another song. */
    private static final Track OTHER = new Track("2-x", 0);

    /**
     * Test the three cases: the same song, another one, none.
     */
    @Test
    void testChange()
    {
        final List<String> logged = new ArrayList<>();
        final Log log = new Log((level, message, error) -> logged.add(message.toString()));
        final PlayMusic music = new PlayMusic(new Events(), FIRST, SoundPan.CENTERED);
        try (Sounds sounds = AudioSetup.create(new FakeAudioBackend(new PassageInbox()), Game.createResources(), log)
                                       .createSounds())
        {
            music.setSounds(sounds);
            assertEquals(FIRST, sounds.getPlaying(), logged.toString());
            sounds.stop();
            music.change(new Track("1-x", 0));
            assertNull(sounds.getPlaying(), "not started again");

            sounds.keep(OTHER);
            sounds.keep(null);
            music.change(OTHER);
            assertEquals(OTHER, sounds.getPlaying());

            music.change(null);
            assertNull(sounds.getPlaying());
        }
    }
}
