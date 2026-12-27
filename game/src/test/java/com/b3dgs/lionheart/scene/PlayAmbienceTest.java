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
import com.b3dgs.lionengine.audio.PcmFormat;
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
 * lightning, the rain with the one drawn, a drop with its splash, one sound for two views, nothing in the events of the play nor in the network.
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
    /** Seconds of a test of the rain. */
    private static final int RAIN = 300;
    /** Frames of the output in a step. */
    private static final int FRAMES = 44_100 / Scale.RATE;
    /** Shorter than a thunder, longer than a drop, seconds. */
    private static final double LONG = 1.0;
    /** Length of a drop, seconds. */
    private static final double SHORT = 0.242;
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
    /** The strength of the rain told in the step, 0 for none. */
    private double rain;
    /** Keeps what the views told. */
    private final AmbienceEar ear = new AmbienceEar()
    {
        @Override
        public void hearThunder(int variant, double x, double y)
        {
            told.add(new Told(THUNDER, variant, x, y));
        }

        @Override
        public void hearDrop(int size, double x, double y)
        {
            told.add(new Told(DROP, size, x, y));
        }

        @Override
        public void hearRain(double strength)
        {
            rain = Math.max(rain, strength);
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
        rain = 0.0;
        for (final StagePicture picture : pictures)
        {
            picture.tellAmbience(ear);
        }
        return List.copyOf(told);
    }

    /**
     * Get the sounds of a kind of those told.
     * 
     * @param sounds What was told.
     * @param effect The effect.
     * @return Those of this effect.
     */
    private static List<Told> only(List<Told> sounds, int effect)
    {
        return sounds.stream().filter(sound -> sound.effect() == effect).toList();
    }

    /**
     * Get the voices of the effects that play, without those of the rain, which never end.
     * 
     * @param audio The audio.
     * @return The voices, the oldest first.
     */
    private static List<Integer> getEffects(FakeAudioBackend audio)
    {
        return audio.getPlayingVoices().stream().filter(voice -> !audio.isLooping(voice.intValue())).toList();
    }

    /**
     * Get the volume of the roar of the rain.
     * 
     * @param audio The audio.
     * @return The volume, 0 without rain.
     */
    private static double getRoar(FakeAudioBackend audio)
    {
        final List<Integer> loops = audio.getPlayingVoices()
                                         .stream()
                                         .filter(voice -> audio.isLooping(voice.intValue()))
                                         .toList();
        assertTrue(loops.isEmpty() || loops.size() == 2, "both loops or none");
        return loops.isEmpty() ? 0.0 : audio.getGain(loops.getLast().intValue());
    }

    /**
     * Count the effects played, without the loops of the rain, in stereo.
     * 
     * @param audio The audio.
     * @return The number.
     */
    private static int countPlayed(FakeAudioBackend audio)
    {
        return (int) audio.getPlayed().stream().filter(sound -> sound.getFormat().channels() == PcmFormat.MONO).count();
    }

    /**
     * Check that a sound just played is one of those told, on its side.
     * 
     * @param audio The audio.
     * @param sounds What was told.
     */
    private static void assertSide(FakeAudioBackend audio, List<Told> sounds)
    {
        final double pan = audio.getPan(getEffects(audio).getLast().intValue());
        assertTrue(sounds.stream().anyMatch(sound -> Math.abs(sound.x() * SoundPan.MOST - pan) < EXACT), "side " + pan);
    }

    /**
     * Test the first storm of 3-1: each lightning starts its thunder in its step, on the side of its bolt, at full gain,
     * the rain heard under it and never on its voice.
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
                final int before = countPlayed(audio);
                stage.step(1);
                final List<Told> bolts = only(take(stage), THUNDER);
                final int played = countPlayed(audio) - before;
                assertEquals(bolts.isEmpty() ? 0 : 1, played, "with the flash at " + step);
                assertTrue(getEffects(audio).size() <= 1, "one voice at " + step);
                if (played == 1)
                {
                    final int voice = getEffects(audio).getLast().intValue();
                    assertSide(audio, bolts);
                    assertEquals(bolts.get(0).variant() * 2,
                                 12.0 * Math.log(audio.getPitch(voice)) / Math.log(2.0),
                                 1.0E-6);
                    assertEquals(1.0, audio.getGain(voice));
                    assertTrue(audio.getPlayed().getLast().getDuration() > LONG);
                    assertTrue(getRoar(audio) > 0.4, "the rain of a storm");
                    thunders++;
                }
                audio.advance(FRAMES);
                inbox.deliverAll();
            }
            assertTrue(thunders > 1, thunders + " thunders");
        }
    }

    /**
     * Test the rain heard in five minutes of 3-1: in each step the strength of the one drawn, from a drizzle to a
     * downpour, and nothing in a dry time.
     */
    @Test
    void testRain()
    {
        final QueuedInbox inbox = new QueuedInbox();
        final FakeAudioBackend audio = new FakeAudioBackend(inbox);
        try (DrawnStage stage = load(TOWN, 1);
             Sounds sounds = new AudioSetup(audio, null, Game.createResources()).createSounds())
        {
            stage.getPlay().getMusic().setSounds(sounds);
            double most = 0.0;
            int dry = 0;
            for (int step = 0; step < RAIN * Scale.RATE; step++)
            {
                stage.step(1);
                take(stage);
                audio.advance(FRAMES);
                inbox.deliverAll();
                assertEquals(rain, getRoar(audio), EXACT, "as drawn at " + step);
                most = Math.max(most, rain);
                dry += rain > 0.0 ? 0 : 1;
            }
            assertTrue(most > 0.7, "a downpour: " + most);
            assertTrue(dry > RAIN * Scale.RATE / 10, "dry steps: " + dry);
        }
    }

    /**
     * Test ten minutes of drops in the two caves and in the citadel: some are heard, sparse, at most one in a second, each in the step of a
     * splash in the view and on its side.
     * 
     * @param id The stage.
     */
    @ParameterizedTest
    @ValueSource(strings = {"underworld/levels/u-1", "underworld/levels/u-2", "world-7/levels/7-1"})
    void testDrops(String id)
    {
        final QueuedInbox inbox = new QueuedInbox();
        final FakeAudioBackend audio = new FakeAudioBackend(inbox);
        try (DrawnStage stage = load(getStage(id), 1);
             Sounds sounds = new AudioSetup(audio, null, Game.createResources()).createSounds())
        {
            stage.getPlay().getMusic().setSounds(sounds);
            int last = -Scale.RATE;
            int splashes = 0;
            int heard = 0;
            int step = 0;
            while (step < MINUTES * MINUTE && (step == 0 || stage.getPlay().isStepped()))
            {
                step++;
                final int before = audio.getPlayed().size();
                stage.step(1);
                final List<Told> drops = take(stage);
                splashes += drops.size();
                if (audio.getPlayed().size() > before && isDrop(audio))
                {
                    assertSide(audio, drops);
                    assertTrue(step - last >= Scale.RATE, "two in a second");
                    last = step;
                    heard++;
                }
                audio.advance(FRAMES);
                inbox.deliverAll();
            }
            assertTrue(heard > 5 * step / MINUTE && heard < 40 * step / MINUTE, heard + " of " + splashes);
        }
    }

    /**
     * Tell if the last sound played is a drop, by its length, and not an effect of the play.
     * 
     * @param audio The audio.
     * @return {@code true} if it is.
     */
    private static boolean isDrop(FakeAudioBackend audio)
    {
        return Math.abs(audio.getPlayed().getLast().getDuration() - SHORT) < 0.001;
    }

    /**
     * Get a stage.
     * 
     * @param id The folder of the stage.
     * @return Its file.
     */
    private static ResourceKey getStage(String id)
    {
        return new ResourceKey("worlds/" + id + "/stage.json");
    }

    /**
     * Test a split screen: both views show the same rain and their lightnings; the rain is heard once, one thunder at a
     * time, of two in a step the one nearest to the middle of its view.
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
            int heard = 0;
            for (int step = 0; step < STORM; step++)
            {
                final int before = countPlayed(audio);
                stage.step(1);
                final List<Told> bolts = only(take(stage), THUNDER);
                assertTrue(getEffects(audio).size() <= 1 && countPlayed(audio) - before <= 1, "one at " + step);
                if (countPlayed(audio) > before)
                {
                    assertSide(audio, List.of(Collections.min(bolts, Comparator.comparingDouble(Told::getDistance))));
                    heard++;
                }
                audio.advance(FRAMES);
                inbox.deliverAll();
                assertEquals(rain, getRoar(audio), EXACT, "one rain at " + step);
            }
            assertTrue(heard > 1, heard + " thunders");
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
            while (only(take(stage), THUNDER).isEmpty())
            {
                stage.step(1);
            }
            assertEquals(List.of(), events);
            final int thunder = getEffects(audio).getLast().intValue();
            stage.getPlay().getSimulation().getEvents().sound(HURT, 0.0, 0.0);
            stage.step(1);
            assertEquals(List.of(Integer.valueOf(HURT)), events);
            assertEquals(1, getEffects(audio).size());
            assertFalse(audio.isPlaying(thunder), "cut");
            assertEquals(3, audio.getPlayingCount(), "the rain goes on");
        }
    }

    /**
     * Test the end of a stage in a storm: nothing is heard after it.
     */
    @Test
    void testStop()
    {
        final FakeAudioBackend audio = new FakeAudioBackend(new QueuedInbox());
        try (DrawnStage stage = load(TOWN, 1);
             Sounds sounds = new AudioSetup(audio, null, Game.createResources()).createSounds())
        {
            stage.getPlay().getMusic().setSounds(sounds);
            while (only(take(stage), THUNDER).isEmpty())
            {
                stage.step(1);
            }
            assertEquals(1, getEffects(audio).size());
            assertEquals(3, audio.getPlayingCount(), "with the rain");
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
        final StageStart start = new StageStart(getStage("underworld/levels/u-1"), StageStart.NORMAL, 1.0, LevelProgress.NO_ORDER, false);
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
        assertFalse(received.contains(Integer.valueOf(DROP)));
    }

    /**
     * What a view told.
     * 
     * @param effect The effect.
     * @param variant The variant of the thunder, or the size of the drop.
     * @param x The column in the view.
     * @param y The line in the view.
     */
    private record Told(int effect, int variant, double x, double y)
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
