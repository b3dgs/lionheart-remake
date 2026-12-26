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

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.network.GameKind;
import com.b3dgs.lionheart.network.TestNetwork;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.sound.QueuedInbox;
import com.b3dgs.lionheart.sound.SoundPan;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.view.StagePicture;
import com.b3dgs.lionheart.view.ViewSize;
import com.b3dgs.lionheart.view.ambience.AmbienceEar;

/**
 * Test the sounds of the ambience in a play (docs/remake/sound.md, "Sounds of the ambience"): the thunder with its
 * lightning, a drop with its splash, one sound for two views, nothing in the events of the play nor in the network.
 */
final class PlayAmbienceTest
{
    /** The view. */
    private static final ViewSize SIZE = new ViewSize(426, 240);
    /** The first stage of the ancient town. */
    private static final ResourceKey TOWN = new ResourceKey("worlds/world-3/levels/3-1/stage.json");
    /** Steps to the end of the first storm of 3-1. */
    private static final int STORM = 7000;
    /** Steps of a minute. */
    private static final int MINUTE = 60 * Scale.RATE;
    /** Minutes of a test of the drops. */
    private static final int MINUTES = 10;
    /** Frames of the output in a step. */
    private static final int FRAMES = 44_100 / Scale.RATE;
    /** Shorter than a thunder, longer than a drop, seconds. */
    private static final double LONG = 1.0;
    /** The effect of the thunder. */
    private static final int THUNDER = 73;
    /** The effect of a drop. */
    private static final int DROP = 74;
    /** The hero is hit, of the highest priority. */
    private static final int HURT = 1;
    /** Most difference of a side. */
    private static final double EXACT = 1.0E-9;

    /** What the views told in the step. */
    private final List<Told> told = new ArrayList<>();
    /** Keeps what the views told. */
    private final AmbienceEar ear = new AmbienceEar()
    {
        @Override
        public void hearThunder(int variant, double x, double y)
        {
            told.add(new Told(variant, x, y));
        }

        @Override
        public void hearDrop(int size, double x, double y)
        {
            told.add(new Told(size, x, y));
        }
    };

    /**
     * Load a stage with the ambience.
     * 
     * @param key The stage.
     * @param players The players, a view for each.
     * @return The stage.
     */
    private static DrawnStage load(ResourceKey key, int players)
    {
        return new DrawnStage(key, SIZE, services -> services, players, players);
    }

    /**
     * Get what the views told in the last step.
     * 
     * @param stage The stage.
     * @return What was told, the first view first.
     */
    private List<Told> take(DrawnStage stage)
    {
        return take(stage.getDrawing().getPictures());
    }

    /**
     * Get what the views told in the last step.
     * 
     * @param pictures The pictures of the views.
     * @return What was told, the first view first.
     */
    private List<Told> take(List<StagePicture> pictures)
    {
        told.clear();
        for (final StagePicture picture : pictures)
        {
            picture.tellAmbience(ear);
        }
        return List.copyOf(told);
    }

    /**
     * Test the first storm of 3-1: each lightning starts its thunder in its step, on the side of its bolt, at full gain,
     * and nothing else is heard.
     */
    @Test
    void testThunder()
    {
        final QueuedInbox inbox = new QueuedInbox();
        final FakeAudioBackend audio = new FakeAudioBackend(inbox);
        try (DrawnStage stage = load(TOWN, 1);
             Sounds sounds = new AudioSetup(audio, null, Game.createResources()).createSounds())
        {
            stage.getPlay().getMusic().setSounds(sounds);
            int thunders = 0;
            for (int step = 0; step < STORM; step++)
            {
                final int before = audio.getPlayed().size();
                stage.step(1);
                final List<Told> bolts = take(stage);
                assertEquals(bolts.size(), audio.getPlayed().size() - before, "step " + step);
                for (final Told bolt : bolts)
                {
                    final int voice = audio.getPlayingVoices().getLast().intValue();
                    assertEquals(bolt.x() * SoundPan.MOST, audio.getPan(voice), EXACT);
                    assertEquals(Math.pow(2.0, bolt.variant() * 2 / 12.0), audio.getPitch(voice), EXACT);
                    assertEquals(1.0, audio.getGain(voice));
                    assertTrue(audio.getPlayed().getLast().getDuration() > LONG, "the thunder");
                    thunders++;
                }
                audio.advance(FRAMES);
                inbox.deliverAll();
            }
            assertTrue(thunders > 1, "thunders: " + thunders);
        }
    }

    /**
     * Test ten minutes of drops in the two caves: some are heard, sparse, at most one in a second, each in the step of a
     * splash in the view and on its side.
     * 
     * @param id The stage.
     */
    @ParameterizedTest
    @ValueSource(strings = {"u-1", "u-2"})
    void testDrops(String id)
    {
        final QueuedInbox inbox = new QueuedInbox();
        final FakeAudioBackend audio = new FakeAudioBackend(inbox);
        try (DrawnStage stage = load(getCave(id), 1);
             Sounds sounds = new AudioSetup(audio, null, Game.createResources()).createSounds())
        {
            stage.getPlay().getMusic().setSounds(sounds);
            int last = -Scale.RATE;
            int splashes = 0;
            int heard = 0;
            for (int step = 0; step < MINUTES * MINUTE; step++)
            {
                final int before = audio.getPlayed().size();
                stage.step(1);
                final List<Told> drops = take(stage);
                splashes += drops.size();
                if (audio.getPlayed().size() > before)
                {
                    final double pan = audio.getPan(audio.getPlayingVoices().getLast().intValue());
                    assertTrue(drops.stream().anyMatch(drop -> Math.abs(drop.x() * SoundPan.MOST - pan) < EXACT));
                    assertTrue(step - last >= Scale.RATE, "two in a second");
                    last = step;
                    heard++;
                }
                audio.advance(FRAMES);
                inbox.deliverAll();
            }
            assertTrue(heard > 5 * MINUTES && heard < 40 * MINUTES, heard + " of " + splashes);
        }
    }

    /**
     * Get a stage of Underworld.
     * 
     * @param id The stage.
     * @return Its file.
     */
    private static ResourceKey getCave(String id)
    {
        return new ResourceKey("worlds/underworld/levels/" + id + "/stage.json");
    }

    /**
     * Test a split screen: both views show their lightnings, the thunder of one is heard at a time.
     */
    @Test
    void testSplitScreen()
    {
        final QueuedInbox inbox = new QueuedInbox();
        final FakeAudioBackend audio = new FakeAudioBackend(inbox);
        try (DrawnStage stage = load(TOWN, 2);
             Sounds sounds = new AudioSetup(audio, null, Game.createResources()).createSounds())
        {
            assertEquals(2, stage.getDrawing().getPictures().size());
            stage.getPlay().getMusic().setSounds(sounds);
            int flashes = 0;
            int busy = 0;
            for (int step = 0; step < STORM; step++)
            {
                final int before = audio.getPlayed().size();
                final int playing = audio.getPlayingCount();
                stage.step(1);
                final List<Told> bolts = take(stage);
                final int expected = playing == 0 ? Math.min(1, bolts.size()) : 0;
                assertEquals(expected, audio.getPlayed().size() - before, "step " + step);
                assertTrue(audio.getPlayingCount() <= 1);
                if (expected == 1)
                {
                    final Told near = Collections.min(bolts, Comparator.comparingDouble(Told::getDistance));
                    final int voice = audio.getPlayingVoices().getLast().intValue();
                    assertEquals(near.x() * SoundPan.MOST, audio.getPan(voice), EXACT);
                }
                flashes += bolts.size();
                busy += playing;
                audio.advance(FRAMES);
                inbox.deliverAll();
            }
            assertTrue(flashes > audio.getPlayed().size() && busy > 0, "lightnings: " + flashes);
        }
    }

    /**
     * Test the effects of the play over a storm: the thunder never reaches the events, so that nothing of it is in the
     * records nor sent, and an effect of the play cuts it.
     */
    @Test
    void testCutByThePlay()
    {
        final QueuedInbox inbox = new QueuedInbox();
        final FakeAudioBackend audio = new FakeAudioBackend(inbox);
        final List<Integer> events = new ArrayList<>();
        try (DrawnStage stage = load(TOWN, 1);
             Sounds sounds = new AudioSetup(audio, null, Game.createResources()).createSounds())
        {
            stage.getPlay().getMusic().setSounds(sounds);
            stage.getPlay().getSimulation().getEvents().addListener(event ->
            {
                if (event.getKind() == EventKind.SOUND)
                {
                    events.add(Integer.valueOf(event.getValue()));
                }
            });
            while (audio.getPlayed().isEmpty())
            {
                stage.step(1);
            }
            assertEquals(List.of(), events);
            final int thunder = audio.getPlayingVoices().getLast().intValue();
            stage.getPlay().getSimulation().getEvents().sound(HURT, 0.0, 0.0);
            stage.step(1);
            assertEquals(List.of(Integer.valueOf(HURT)), events);
            assertEquals(1, audio.getPlayingCount());
            assertFalse(audio.isPlaying(thunder), "cut");
        }
    }

    /**
     * Test the end of a stage in a thunder: nothing is heard after it.
     */
    @Test
    void testStop()
    {
        final FakeAudioBackend audio = new FakeAudioBackend(new QueuedInbox());
        try (DrawnStage stage = load(TOWN, 1);
             Sounds sounds = new AudioSetup(audio, null, Game.createResources()).createSounds())
        {
            stage.getPlay().getMusic().setSounds(sounds);
            while (audio.getPlayed().isEmpty())
            {
                stage.step(1);
            }
            assertEquals(1, audio.getPlayingCount());
            sounds.stop();
            assertEquals(0, audio.getPlayingCount());
        }
    }

    /**
     * Test a network game in Underworld: each side has the drops of its own view, and nothing of them is sent.
     */
    @Test
    void testNetwork()
    {
        final List<Integer> received = new ArrayList<>();
        final StageStart start = new StageStart(getCave("u-1"), StageStart.NORMAL, 1.0, LevelProgress.NO_ORDER, false);
        int drops = 0;
        try (MirroredStage stage = new MirroredStage(new TestNetwork(), start, GameKind.COOP))
        {
            stage.setEars((effect, pan) -> received.add(Integer.valueOf(effect)));
            for (int step = 0; step < MINUTE / 2; step++)
            {
                stage.step(1, play ->
                {
                    // Nothing changed
                });
                drops += take(stage.getPictures()).size();
            }
        }
        assertTrue(drops > 0, "drops of the guest");
        assertFalse(received.contains(Integer.valueOf(THUNDER)) || received.contains(Integer.valueOf(DROP)));
    }

    /**
     * What a view told.
     * 
     * @param variant The variant of the thunder, or the size of the drop.
     * @param x The column in the view.
     * @param y The line in the view.
     */
    private record Told(int variant, double x, double y)
    {
        /**
         * Get how far from the middle of the view it is.
         * 
         * @return The distance, 1 at an edge.
         */
        double getDistance()
        {
            return Math.max(Math.abs(x), Math.abs(y));
        }
    }
}
