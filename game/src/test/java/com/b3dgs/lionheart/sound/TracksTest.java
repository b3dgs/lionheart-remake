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
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test {@link Tracks} and {@link MusicService} on each case of audio.md, "Which music plays when".
 */
final class TracksTest
{
    /** The music played, as {@code file#track}, and {@code stop}. */
    private final List<String> log = new ArrayList<>();
    /** The service over the music of the game. */
    private final MusicService service = new MusicService(MusicTable.load(Game.createResources()), new MusicOutput()
    {
        @Override
        public void play(ResourceKey file, int track)
        {
            log.add(file.path() + "#" + track);
        }

        @Override
        public void stop()
        {
            log.add("stop");
        }
    });

    /**
     * Test the options, the intro and the extro.
     */
    @Test
    void testOptionsIntroExtro()
    {
        assertEquals(new Track("5-x", 0), Tracks.soundTest(5));
        assertEquals(new Track("intro", 0), Tracks.introSong());
        assertEquals(new Track("extro", 0), Tracks.extroSong());
    }

    /**
     * Test that every case exists in the music of the game and is played from the right track, one song after the
     * other, the first stopped.
     */
    @Test
    void testPlayedFromTheGameFiles()
    {
        service.play(new Track("7-x", 1));
        assertEquals(List.of("music/7-x.sa#2"), log);
        assertEquals("7-x", service.getModule());

        service.play(new Track("7-x", 3));
        assertEquals(List.of("music/7-x.sa#2", "stop", "music/7-x.sa#4"), log);

        service.play(null);
        assertEquals(new Track("7-x", 3), service.getPlaying());

        service.play(Tracks.introSong());
        assertEquals("music/intro.sa#1", log.get(log.size() - 1));
        service.play(new Track(Tracks.EXTRO, 2));
        assertEquals("music/extro.sa#3", log.get(log.size() - 1));
        for (int world = 1; world <= 8; world++)
        {
            service.play(Tracks.soundTest(world));
            assertNotNull(service.getPlaying());
        }
        service.play(new Track("1-e", 0));
        service.play(new Track("6-e", 0));
        service.play(new Track("6-e", 2));
        service.play(new Track("8-x", 1));
        assertEquals("music/8-x.sa#2", log.get(log.size() - 1));
    }

    /**
     * Test that stopping the music stops it once, and that a song the file does not have plays nothing.
     */
    @Test
    void testStopAndUnknown()
    {
        service.stop();
        assertEquals(List.of(), log);

        service.play(new Track("1-x", 0));
        service.stop();
        service.stop();
        assertEquals(List.of("music/1-x.sa#1", "stop"), log);
        assertNull(service.getModule());

        service.play(new Track("9-x", 0));
        assertNull(service.getPlaying());
    }

    /**
     * Test the module of sounds of the effects (docs/remake/sound.md, "Effects of a stage"): the one of the module of
     * the song that plays, its own for a module of the original, the one it names for a module written for the remake,
     * none without a song.
     */
    @Test
    void testEffects()
    {
        assertNull(service.getEffects());

        service.play(new Track("8-x", 0));
        assertEquals("8-x", service.getEffects());
        service.play(new Track("1-e", 2));
        assertEquals("1-e", service.getEffects());

        service.play(new Track("underworld", 0));
        assertEquals("underworld", service.getModule());
        assertEquals("2-x", service.getEffects());
        service.play(new Track("desert", 0));
        assertEquals("desert", service.getModule());
        assertEquals("2-x", service.getEffects());

        service.stop();
        assertNull(service.getEffects());
        service.play(new Track("9-x", 0));
        assertNull(service.getEffects(), "a song the file does not have");
    }

    /**
     * Test the length of one play of the jingles, awaited by the end of a boss stage (owner, 2026-12-21): positions x 16
     * rows x speed ticks at 49.534 ticks per second (specs/audio.md, "Songs of each module", "Timer"); the poses of 200
     * and 400 steps are shorter.
     */
    @Test
    void testJingleLengths()
    {
        final MusicTable table = MusicTable.load(Game.createResources());
        assertEquals(3 * 16 * 6, table.getTicks(new Track("1-e", 2)));
        assertEquals(5 * 16 * 6, table.getTicks(new Track("7-x", 3)));
        assertEquals(3 * 16 * 6, table.getTicks(new Track("8-x", 1)));
        assertEquals(0, table.getTicks(new Track("none", 0)));
        assertEquals(3 * 16 * 6 / AudioSetup.REPLAY_RATE, service.getSeconds(new Track("6-e", 2)), 1E-9);
        assertEquals(5.81, service.getSeconds(new Track("1-e", 2)), 0.01);
        assertEquals(9.69, service.getSeconds(new Track("7-x", 3)), 0.01);
    }
}
