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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.audio.Audio;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.audio.PcmFormat;
import com.b3dgs.lionengine.audio.SilentAudioBackend;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test {@link RainBed} (docs/remake/sound.md, "The rain"): two loops whose volumes follow the strength of the rain,
 * without a jump, and no voice without rain.
 */
final class RainBedTest
{
    /** Frames of the output in a step. */
    private static final int FRAMES = 44_100 / Scale.RATE;
    /** Most difference of a volume. */
    private static final double EXACT = 1.0E-9;

    /** The resources. */
    private final Resources resources = Game.createResources();
    /** The output. */
    private final FakeAudioBackend output = new FakeAudioBackend(new QueuedInbox());
    /** The audio. */
    private final AudioSetup setup = new AudioSetup(output, null, resources);

    /**
     * Create the test.
     */
    RainBedTest()
    {
        super();
    }

    /**
     * Run steps with a rain, its audio too.
     * 
     * @param rain The sound.
     * @param strength The strength asked in each step.
     * @param steps The steps.
     */
    private void run(RainBed rain, double strength, int steps)
    {
        for (int step = 0; step < steps; step++)
        {
            rain.ask(strength);
            rain.step();
            output.advance(FRAMES);
        }
    }

    /**
     * Check the volumes of the two loops.
     * 
     * @param light The one of the near drops.
     * @param strong The one of the roar.
     */
    private void assertVolumes(double light, double strong)
    {
        final List<Integer> voices = output.getPlayingVoices();
        assertEquals(2, voices.size());
        assertEquals(light, output.getGain(voices.get(0).intValue()), EXACT);
        assertEquals(strong, output.getGain(voices.get(1).intValue()), EXACT);
    }

    /**
     * Test a shower: nothing before it, then two loops that never end, in stereo; the near drops first and the roar
     * with the strength; both stopped after it, by steps, and started again by the next one.
     */
    @Test
    void testShower()
    {
        try (RainBed rain = new RainBed(setup, resources))
        {
            rain.prepare();
            rain.prepare();
            run(rain, 0.0, Scale.RATE);
            assertEquals(0, output.getPlayingCount(), "dry");

            run(rain, 0.1, Scale.RATE);
            assertVolumes(0.5, 0.1);
            for (final Integer voice : output.getPlayingVoices())
            {
                assertTrue(output.isLooping(voice.intValue()));
            }
            assertEquals(PcmFormat.STEREO, output.getPlayed().get(0).getFormat().channels());
            run(rain, 0.5, Scale.RATE);
            assertVolumes(1.0, 0.5);
            run(rain, 1.0, 20 * Scale.RATE);
            assertVolumes(1.0, 1.0);
            assertEquals(2, output.getPlayed().size(), "started once");

            run(rain, 0.0, RainBed.FADE - 1);
            assertVolumes(Math.sqrt(1.0 / RainBed.FADE / RainBed.FULL_LIGHT), 1.0 / RainBed.FADE);
            run(rain, 0.0, 1);
            assertVolumes(0.0, 0.0);
            run(rain, 0.0, 1);
            assertEquals(0, output.getPlayingCount(), "over");
            run(rain, 1.0, 1);
            assertEquals(4, output.getPlayed().size(), "the next one");
        }
        assertEquals(0, output.getPlayingCount(), "closed");
    }

    /**
     * Test that no step changes the strength heard by more than its part of the fade, and that a slow change, as one of
     * a shower, is followed at once.
     */
    @Test
    void testFade()
    {
        try (RainBed rain = new RainBed(setup, resources))
        {
            rain.prepare();
            for (int step = 1; step <= RainBed.FADE; step++)
            {
                run(rain, 1.0, 1);
                assertEquals((double) step / RainBed.FADE,
                             output.getGain(output.getPlayingVoices().get(1).intValue()),
                             EXACT);
            }
            run(rain, 0.99, 1);
            assertVolumes(1.0, 0.99);
        }
    }

    /**
     * Test the views of a step: the strongest rain of them, 1 at most; asked for one step only; the stop at once, and
     * nothing kept from it.
     */
    @Test
    void testViews()
    {
        try (RainBed rain = new RainBed(setup, resources))
        {
            rain.prepare();
            for (int step = 0; step < RainBed.FADE; step++)
            {
                rain.ask(0.2);
                rain.ask(0.6);
                run(rain, 0.4, 1);
            }
            assertVolumes(1.0, 0.6);
            run(rain, 7.0, Scale.RATE);
            assertVolumes(1.0, 1.0);
            rain.ask(1.0);
            rain.stop();
            assertEquals(0, output.getPlayingCount());
            rain.step();
            assertEquals(0, output.getPlayingCount(), "not asked any more");
        }
    }

    /**
     * Test the volume of the effects: it is the one of the rain, that is unheard without it.
     */
    @Test
    void testVolume()
    {
        try (RainBed rain = new RainBed(setup, resources))
        {
            rain.prepare();
            setup.applyVolumes(1.0, 0.5);
            run(rain, 1.0, Scale.RATE);
            assertVolumes(0.5, 0.5);
            setup.applyVolumes(1.0, 0.0);
            assertVolumes(0.0, 0.0);
        }
    }

    /**
     * Test a play whose loops are not read, and one without a sound line: silent, without failure.
     */
    @Test
    void testSilent()
    {
        try (RainBed rain = new RainBed(setup, resources))
        {
            run(rain, 1.0, 2);
            assertEquals(0, output.getPlayingCount());
        }
        final AudioSetup silent = new AudioSetup(new SilentAudioBackend(), null, resources);
        try (RainBed rain = new RainBed(silent, resources))
        {
            rain.prepare();
            run(rain, 1.0, 2);
            assertEquals(0, silent.getAudio().getPlayingCount());
        }
    }

    /**
     * Test that the effects never take the voices of the rain, however many play at once.
     */
    @Test
    void testKept()
    {
        try (RainBed rain = new RainBed(setup, resources);
             AudioEffects effects = new AudioEffects(setup, resources))
        {
            rain.prepare();
            run(rain, 1.0, 1);
            final List<Integer> voices = output.getPlayingVoices();
            final SoundEffect effect = SoundBank.load(resources).get("3-x", 1);
            for (int i = 0; i < 2 * Audio.DEFAULT_MAX_VOICES; i++)
            {
                effects.play(effect, 0, 0.0);
            }
            assertTrue(output.getPlayingVoices().containsAll(voices));
            assertEquals(voices.size() + 1, output.getPlayingCount());
        }
    }
}
