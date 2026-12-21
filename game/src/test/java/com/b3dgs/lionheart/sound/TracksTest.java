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
     * Test the song of a stage: the module of its world, song 0, song 1 in 7-2, the boss modules of worlds 1 and 6.
     */
    @Test
    void testStage()
    {
        assertEquals(new Track("1-x", 0), Tracks.stage(1, "1-2", false));
        assertEquals(new Track("4-x", 0), Tracks.stage(4, "4-1", false));
        assertEquals(new Track("7-x", 0), Tracks.stage(7, "7-1", false));
        assertEquals(new Track("7-x", 1), Tracks.stage(7, "7-2", false));
        assertEquals(new Track("1-e", 0), Tracks.stage(1, "1-3", true));
        assertEquals(new Track("6-e", 0), Tracks.stage(6, "6-1", true));
        assertEquals(new Track("3-x", 0), Tracks.stage(3, "3-3", true));
    }

    /**
     * Test the boss of the world 4, the jingles and the amulet.
     */
    @Test
    void testBossesAndAmulet()
    {
        assertEquals(new Track("1-e", 0), Tracks.boss4());
        assertEquals(new Track("1-e", 2), Tracks.bossDefeat(1));
        assertEquals(new Track("1-e", 2), Tracks.bossDefeat(4));
        assertEquals(new Track("6-e", 2), Tracks.bossDefeat(6));
        assertEquals(new Track("7-x", 3), Tracks.bossDefeat(7));
        assertNull(Tracks.bossDefeat(5));
        assertEquals(new Track("8-x", 1), Tracks.amulet());
    }

    /**
     * Test the options, the intro and the extro.
     */
    @Test
    void testOptionsIntroExtro()
    {
        assertEquals(new Track("5-x", 0), Tracks.soundTest(5));
        assertEquals(new Track("intro", 0), Tracks.introSong());
        assertEquals(new Track("extro", 0), Tracks.extroSong());
        assertEquals(new Track("extro", 1), Tracks.extroEndWithAmulet());
        assertEquals(new Track("extro", 2), Tracks.extroEndWithoutAmulet());
    }

    /**
     * Test that every case exists in the music of the game and is played from the right track, one song after the
     * other, the first stopped.
     */
    @Test
    void testPlayedFromTheGameFiles()
    {
        service.play(Tracks.stage(7, "7-2", false));
        assertEquals(List.of("music/7-x.sa#2"), log);
        assertEquals("7-x", service.getModule());

        service.play(Tracks.bossDefeat(7));
        assertEquals(List.of("music/7-x.sa#2", "stop", "music/7-x.sa#4"), log);

        service.play(null);
        assertEquals(new Track("7-x", 3), service.getPlaying());

        service.play(Tracks.introSong());
        assertEquals("music/intro.sa#1", log.get(log.size() - 1));
        service.play(Tracks.extroEndWithoutAmulet());
        assertEquals("music/extro.sa#3", log.get(log.size() - 1));
        for (int world = 1; world <= 8; world++)
        {
            service.play(Tracks.stage(world, world + "-1", false));
            assertNotNull(service.getPlaying());
        }
        service.play(Tracks.stage(1, "1-3", true));
        service.play(Tracks.stage(6, "6-1", true));
        service.play(Tracks.boss4());
        service.play(Tracks.bossDefeat(6));
        service.play(Tracks.amulet());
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
     * Test the length of one play of the jingles, awaited by the end of a boss stage (owner, 2026-12-21): positions x 16
     * rows x speed ticks at 49.534 ticks per second (specs/audio.md, "Songs of each module", "Timer"); the poses of 200
     * and 400 steps are shorter.
     */
    @Test
    void testJingleLengths()
    {
        final MusicTable table = MusicTable.load(Game.createResources());
        assertEquals(3 * 16 * 6, table.getTicks(Tracks.bossDefeat(1)));
        assertEquals(5 * 16 * 6, table.getTicks(Tracks.bossDefeat(7)));
        assertEquals(3 * 16 * 6, table.getTicks(Tracks.amulet()));
        assertEquals(0, table.getTicks(new Track("none", 0)));
        assertEquals(3 * 16 * 6 / AudioSetup.REPLAY_RATE, service.getSeconds(Tracks.bossDefeat(6)), 1E-9);
        assertEquals(5.81, service.getSeconds(Tracks.bossDefeat(4)), 0.01);
        assertEquals(9.69, service.getSeconds(Tracks.bossDefeat(7)), 0.01);
    }
}
