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

import java.util.List;

import com.b3dgs.lionengine.audio.Audio;
import com.b3dgs.lionengine.audio.AudioBackend;
import com.b3dgs.lionengine.audio.ShortSound;
import com.b3dgs.lionengine.audio.ShortSoundCache;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.Scale;

/**
 * The sound of the rain (docs/remake/sound.md, "The rain"): two loops on voices of their own, so that no effect of the
 * play cuts them and they cut none. They follow the strength of the rain drawn: the near drops of a drizzle first, then
 * the roar of a downpour. They come and go in {@value #FADE} steps when the rain is shown or hidden at once, and are
 * stopped while there is none.
 */
final class RainBed implements AutoCloseable
{
    /** The loop of the near drops, all there in a light rain. */
    static final ResourceKey LIGHT = new ResourceKey("sounds/rain/light.wav");
    /** The loop of the roar, all there in the strongest rain. */
    static final ResourceKey STRONG = new ResourceKey("sounds/rain/strong.wav");
    /** The strength of a rain whose near drops are all heard. */
    static final double FULL_LIGHT = 0.4;
    /** Steps from silence to the strongest rain at least: 0.3 second, longer than a click, too short for a wait. */
    static final int FADE = 15;
    /** The strength under which there is no rain: what a sum of steps may leave. */
    private static final double SILENCE = 1.0E-6;

    /** The audio. */
    private final Audio audio;
    /** The samples. */
    private final ShortSoundCache cache;
    /** The loops, empty until {@link #prepare()}. */
    private List<ShortSound> loops = List.of();
    /** The voices of the loops. */
    private final int[] voices = {AudioBackend.NO_VOICE, AudioBackend.NO_VOICE};
    /** {@code true} from the start of the loops to their stop. */
    private boolean started;
    /** The strength asked in this step. */
    private double asked;
    /** The strength heard. */
    private double strength;

    /**
     * Create the sound, silent.
     * 
     * @param setup The audio of the launcher.
     * @param resources The resources of the game.
     */
    RainBed(AudioSetup setup, Resources resources)
    {
        super();

        audio = setup.getAudio();
        cache = new ShortSoundCache(resources, setup.getDecoders());
    }

    /**
     * Read the loops, at the load of a stage. Nothing if they are read.
     */
    void prepare()
    {
        if (loops.isEmpty())
        {
            loops = List.of(cache.load(LIGHT), cache.load(STRONG));
            loops.forEach(loop -> loop.setLooping(true));
        }
    }

    /**
     * Ask the rain of a view in this step. The strongest of the views is heard.
     * 
     * @param rain The strength of the rain shown, from 0 to 1.
     */
    void ask(double rain)
    {
        asked = Math.max(asked, Math.min(1.0, rain));
    }

    /**
     * End the step: go to the strength asked in it, to silence if none was. The loops are stopped in the step after
     * the one that made them silent.
     */
    void step()
    {
        final double most = 1.0 / FADE;
        final double near = Math.clamp(asked, strength - most, strength + most);
        final double next = near < SILENCE ? 0.0 : near;
        asked = 0.0;
        if (loops.isEmpty() || next <= 0.0 && strength <= 0.0)
        {
            stop();
        }
        else
        {
            start();
            follow(next);
        }
    }

    /**
     * Start the loops, silent, if they do not play.
     */
    private void start()
    {
        if (!started)
        {
            started = true;
            for (int i = 0; i < voices.length; i++)
            {
                loops.get(i).setGain(Audio.MIN_GAIN);
                voices[i] = audio.play(loops.get(i), Audio.MAX_PRIORITY);
            }
        }
    }

    /**
     * Give the loops the volumes of a strength, reached at the end of the step.
     * 
     * @param next The strength.
     */
    private void follow(double next)
    {
        if (Double.compare(next, strength) != 0)
        {
            strength = next;
            loops.get(0).fade(getLight(next), Scale.STEP_SECONDS);
            loops.get(1).fade(next, Scale.STEP_SECONDS);
        }
    }

    /**
     * Get the volume of the near drops: their power goes with the number of the drops, until the roar covers them.
     * 
     * @param rain The strength of the rain, from 0 to 1.
     * @return The volume, from 0 to 1.
     */
    static double getLight(double rain)
    {
        return Math.min(1.0, Math.sqrt(rain / FULL_LIGHT));
    }

    /**
     * Stop the loops at once.
     */
    void stop()
    {
        asked = 0.0;
        strength = 0.0;
        if (started)
        {
            started = false;
            for (int i = 0; i < voices.length; i++)
            {
                if (voices[i] != AudioBackend.NO_VOICE)
                {
                    audio.stop(voices[i]);
                    voices[i] = AudioBackend.NO_VOICE;
                }
            }
        }
    }

    @Override
    public void close()
    {
        stop();
        loops.forEach(ShortSound::release);
        loops = List.of();
    }
}
