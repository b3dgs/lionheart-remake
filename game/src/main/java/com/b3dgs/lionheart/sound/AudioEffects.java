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

import java.util.HashMap;
import java.util.Map;

import com.b3dgs.lionengine.audio.Audio;
import com.b3dgs.lionengine.audio.AudioBackend;
import com.b3dgs.lionengine.audio.ShortSound;
import com.b3dgs.lionengine.audio.ShortSoundCache;
import com.b3dgs.lionengine.audio.SoundEmitter;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * The effects on the engine audio: one voice, as the original (an effect cuts the one that plays,
 * docs/reference/specs/audio.md, "Sound effects"), at full gain, each on its side (docs/remake/sound.md). A change of
 * the note plays the sample faster or slower, by 2^(1/12) a half tone, as the periods of the original. The samples are
 * decoded when first played, or before ({@link #prepare(SoundEffect)}).
 */
public final class AudioEffects implements EffectOutput, AutoCloseable
{
    /** The audio. */
    private final Audio audio;
    /** The samples. */
    private final ShortSoundCache cache;
    /** The sounds decoded. */
    private final Map<ResourceKey, ShortSound> sounds = new HashMap<>();
    /** Half tones in an octave. */
    private static final double OCTAVE = 12.0;
    /** The pitch and the side of the effect that plays. */
    private final SoundEmitter emitter = new SoundEmitter();
    /** The voice of the effect that plays. */
    private int voice = AudioBackend.NO_VOICE;

    /**
     * Create the output.
     * 
     * @param setup The audio of the launcher.
     * @param resources The resources of the game.
     */
    public AudioEffects(AudioSetup setup, Resources resources)
    {
        super();

        audio = setup.getAudio();
        cache = new ShortSoundCache(resources, setup.getDecoders());
    }

    @Override
    public void play(SoundEffect effect, int notes, double pan)
    {
        stop();
        final ShortSound sound = sounds.computeIfAbsent(effect.file(), cache::loadLazily);
        emitter.setPitch(pitch(notes));
        emitter.setPan(Math.clamp(pan, -SoundPan.MOST, SoundPan.MOST));
        voice = audio.play(sound, effect.priority() + effect.lock(), emitter);
    }

    @Override
    public boolean isPlaying()
    {
        return voice != AudioBackend.NO_VOICE && audio.isPlaying(voice);
    }

    @Override
    public void prepare(SoundEffect effect)
    {
        sounds.computeIfAbsent(effect.file(), cache::load);
    }

    @Override
    public void stop()
    {
        if (voice != AudioBackend.NO_VOICE)
        {
            audio.stop(voice);
            voice = AudioBackend.NO_VOICE;
        }
    }

    /**
     * Get the pitch of a change of the note.
     * 
     * @param notes The change, in half tones.
     * @return The pitch, 2^(notes / 12), within {@link Audio#MIN_PITCH} and {@link Audio#MAX_PITCH}.
     */
    public static double pitch(int notes)
    {
        return Math.clamp(Math.pow(2.0, notes / OCTAVE), Audio.MIN_PITCH, Audio.MAX_PITCH);
    }

    @Override
    public void close()
    {
        audio.stopAll();
        for (final ShortSound sound : sounds.values())
        {
            sound.release();
        }
        sounds.clear();
    }
}
