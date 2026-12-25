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
package com.b3dgs.lionheart.cinematic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Test the steps of the scenes of the intro: on their measured frames, and on the points of the music (requirement
 * S3, specs/cinematics.md 1, 7).
 */
final class TimelineTest
{
    /** Most steps between the start of a scene and its point of the music. */
    private static final int MUSIC_TOLERANCE = 2;
    /** Frame where the music starts (specs/cinematics.md 4.1, "Setup"). */
    private static final int MUSIC = 168;

    /** Ticks of the song of the intro before it starts again (the decoded intro lasts 10,086 ticks). */
    private static final int SONG_TICKS = 10_086;

    /**
     * Get the step of a tick of the music of the remake from its start: its decoder plays the ticks at the rate of the
     * original, 709,379 / 14,321 Hz (specs/audio.md "Timer").
     * 
     * @param tick The tick.
     * @return The steps of 50 per second.
     */
    private static int step(int tick)
    {
        return (int) Math.round(tick * 50.0 * 14_321.0 / 709_379.0);
    }

    /**
     * Get the frame of the recording of a tick of the music from its start, at the tick rate of the original (709,379
     * / 14,321 Hz, specs/audio.md "Tick rate").
     * 
     * @param tick The tick.
     * @return The frames of 50 per second.
     */
    private static int recording(int tick)
    {
        return (int) Math.round(tick * 50.0 * 14_321.0 / 709_379.0);
    }

    /**
     * Get the scenes of the intro by name.
     * 
     * @return The scenes and their steps.
     */
    private static Map<String, Timeline.Entry> entries()
    {
        final Map<String, Timeline.Entry> entries = new LinkedHashMap<>();
        for (final Timeline.Entry entry : new Timeline(Intro.FILE, Set.of()).getEntries())
        {
            entries.put(entry.scene().name(), entry);
        }
        return entries;
    }

    /**
     * Test the scenes before the first point of the music: on the measured frames of original/timelines/intro.tsv.
     */
    @Test
    void testMeasuredFrames()
    {
        final Map<String, Timeline.Entry> entries = entries();
        assertEquals(List.of("landscape",
                             "gate",
                             "zoom",
                             "corridor",
                             "back",
                             "equipment",
                             "roar",
                             "lightning",
                             "castle",
                             "flight",
                             "story"),
                     new ArrayList<>(entries.keySet()));
        assertEquals(0, entries.get("landscape").start());
        assertEquals(2472, entries.get("gate").start());
        assertEquals(2595, entries.get("zoom").start());
        assertEquals(2712, entries.get("corridor").start());
        assertEquals(MUSIC, new Timeline(Intro.FILE, Set.of()).getMusicStep());
    }

    /**
     * Test the start of each scene against the music within 2 steps: a scene on a point of the music starts when the
     * music of the remake reaches it; the scenes after it keep their measured distance to it.
     */
    @Test
    void testMusicPoints()
    {
        final Timeline timeline = new Timeline(Intro.FILE, Set.of());
        final Map<String, Timeline.Entry> entries = entries();
        final int[][] points =
        {
            // Scene, tick, frames from the tick to the scene (specs/cinematics.md 7, 4.5, 5, 6).
            {
                4, 3325, 0
            },
            {
                7, 4120, 0
            },
            {
                8, 4650, 35
            },
            {
                10, 5650, 12
            }
        };
        final List<Timeline.Entry> list = new ArrayList<>(entries.values());
        for (final int[] point : points)
        {
            final Timeline.Entry entry = list.get(point[0]);
            final int music = MUSIC + step(point[1]) + point[2];
            assertTrue(Math.abs(entry.start() - music) <= MUSIC_TOLERANCE, () -> entry.scene().name());
        }
        assertEquals(MUSIC + 3356, entries.get("back").start());
        assertEquals(entries.get("back").start() + 3750 - 3526, entries.get("equipment").start());
        assertEquals(entries.get("equipment").start() + 4227 - 3750, entries.get("roar").start());
        assertEquals(MUSIC + 4159, entries.get("lightning").start());
        assertEquals(MUSIC + 4694 + 35, entries.get("castle").start());
        assertEquals(entries.get("castle").start() + 5341 - 4897, entries.get("flight").start());
        assertEquals(MUSIC + 5703 + 12, entries.get("story").start());
        assertEquals(MUSIC + 5703 + 12 + 10285 - 5885, timeline.getEnd());
    }

    /**
     * Test the scenes of the intro against the recording: the music of the remake at the tick rate of the original,
     * each scene starts on its measured frame of original/timelines/intro.tsv within 2 steps, so the holds between the
     * points keep their measured length (the end of the corridor at frame 3526, the light of the roar at 4326, part 2
     * at 4897, part 3 at 5885, the end at 10285).
     */
    @Test
    void testScenesOnRecording()
    {
        final Map<String, Timeline.Entry> entries = entries();
        final Timeline timeline = new Timeline(Intro.FILE, Set.of());
        assertTrue(Math.abs(entries.get("back").start() - 3526) <= MUSIC_TOLERANCE, "End of the corridor");
        assertTrue(Math.abs(entries.get("lightning").start() - 4326) <= MUSIC_TOLERANCE, "Light of the roar");
        assertTrue(Math.abs(entries.get("castle").start() - 4897) <= MUSIC_TOLERANCE, "Part 2");
        assertTrue(Math.abs(entries.get("story").start() - 5885) <= MUSIC_TOLERANCE, "Part 3");
        assertTrue(Math.abs(timeline.getEnd() - 10285) <= MUSIC_TOLERANCE, "End of the intro");
    }

    /**
     * Test the points of the music against the recording: at the tick rate of the original, each point is on its
     * measured frame (specs/cinematics.md 7), so the timeline of the original meets its own music.
     */
    @Test
    void testRecording()
    {
        assertTrue(Math.abs(MUSIC + recording(3325) - 3526) <= MUSIC_TOLERANCE, "End of the corridor");
        assertTrue(Math.abs(MUSIC + recording(4120) - 4326) <= MUSIC_TOLERANCE, "Light of the roar");
        assertTrue(Math.abs(MUSIC + recording(4650) + 35 - 4897) <= MUSIC_TOLERANCE, "Part 2");
        assertTrue(Math.abs(MUSIC + recording(5650) + 12 - 5885) <= MUSIC_TOLERANCE, "Part 3");
        assertTrue(Math.abs(MUSIC + recording(5650) + 12 + 10285 - 5885 - 10285) <= MUSIC_TOLERANCE, "End");
    }

    /**
     * Test the whole intro played step by step: each scene on a point of the music starts on the step where the music
     * of the remake plays its tick, and the intro ends before the song of {@link #SONG_TICKS} ticks starts again.
     */
    @Test
    void testPlayedOnMusic()
    {
        final CinematicPlayer player = Intro.player(17);
        final Timeline timeline = player.getTimeline();
        final List<String> met = new ArrayList<>();
        SceneData scene = null;
        while (!player.isFinished())
        {
            player.step(false);
            if (player.getScene() != null && player.getScene() != scene)
            {
                scene = player.getScene();
                if (scene.music() != CinematicFile.NONE)
                {
                    final double tick = (player.getStep() - timeline.getMusicStep()) * Timeline.MUSIC_RATE / 50.0;
                    assertEquals(scene.music() + scene.after() * Timeline.MUSIC_RATE / 50.0, tick, 0.5, scene.name());
                    met.add(scene.name());
                }
            }
        }
        assertEquals(List.of("back", "lightning", "castle", "story"), met);
        final double ticks = (timeline.getEnd() - timeline.getMusicStep()) * Timeline.MUSIC_RATE / 50.0;
        assertTrue(ticks < SONG_TICKS, () -> "Intro longer than its song: " + ticks);
    }

    /**
     * Test the measured durations of the late scenes (specs/cinematics.md 8.2, 8.3).
     */
    @Test
    void testDurations()
    {
        final Map<String, Timeline.Entry> entries = entries();
        final int[] zoom = Durations.expand(entries.get("zoom").scene().table("durations"));
        assertEquals(27, zoom.length);
        assertEquals(104, Durations.sum(zoom));
        final int[] corridor = Durations.expand(entries.get("corridor").scene().table("durations"));
        assertEquals(187, corridor.length);
        assertEquals(714, Durations.sum(corridor));
        final int[] gate = entries.get("gate").scene().table("durations");
        assertEquals(123, Durations.sum(gate));
    }
}
