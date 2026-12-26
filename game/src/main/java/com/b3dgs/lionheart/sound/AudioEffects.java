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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.audio.Audio;
import com.b3dgs.lionengine.audio.AudioBackend;
import com.b3dgs.lionengine.audio.ShortSound;
import com.b3dgs.lionengine.audio.ShortSoundCache;
import com.b3dgs.lionengine.audio.SoundEmitter;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * The effects on the engine audio, at full gain. The remake has {@value #VOICES} voices and hears an effect on its side
 * (docs/remake/sound.md); the original game has one voice, so an effect cuts the one that plays, always in the middle
 * (docs/reference/specs/audio.md, "Sound effects"). A change of the note plays the sample faster or slower, by 2^(1/12)
 * a half tone, as the periods of the original. The samples are decoded when first played.
 */
public final class AudioEffects implements EffectOutput, AutoCloseable
{
    /** Voices of the effects of the remake (owner, 2026-12-25). */
    static final int VOICES = 4;
    /** Half tones in an octave. */
    private static final double OCTAVE = 12.0;

    /** The audio. */
    private final Audio audio;
    /** The samples. */
    private final ShortSoundCache cache;
    /** The sounds decoded. */
    private final Map<ResourceKey, ShortSound> sounds = new HashMap<>();
    /** The voices. */
    private final List<Voice> pool = new ArrayList<>();
    /** {@code true} for the sound of the original. */
    private final boolean original;
    /** Effects played. */
    private long played;

    /**
     * Create the output.
     * 
     * @param setup The audio of the launcher.
     * @param resources The resources of the game.
     * @param original {@code true} for the sound of the original: one voice, in the middle.
     */
    public AudioEffects(AudioSetup setup, Resources resources, boolean original)
    {
        super();

        audio = setup.getAudio();
        cache = new ShortSoundCache(resources, setup.getDecoders());
        this.original = original;
        final int count = original ? 1 : VOICES;
        for (int i = 0; i < count; i++)
        {
            pool.add(new Voice());
        }
    }

    /**
     * Get the voice of the next effect: a free one, else the one of the lowest priority, the oldest of them.
     * 
     * @return The voice.
     */
    private Voice choose()
    {
        Voice chosen = pool.get(0);
        for (final Voice voice : pool)
        {
            if (!audio.isPlaying(voice.id))
            {
                return voice;
            }
            if (voice.priority < chosen.priority || voice.priority == chosen.priority && voice.rank < chosen.rank)
            {
                chosen = voice;
            }
        }
        return chosen;
    }

    @Override
    public void play(SoundEffect effect, int notes, double pan)
    {
        final Voice voice = choose();
        if (voice.id != AudioBackend.NO_VOICE)
        {
            audio.stop(voice.id);
        }
        final ShortSound sound = sounds.computeIfAbsent(effect.file(), cache::loadLazily);
        voice.emitter.setPitch(pitch(notes));
        voice.emitter.setPan(original ? Audio.CENTER_PAN : Math.clamp(pan, -SoundPan.MOST, SoundPan.MOST));
        voice.priority = effect.priority();
        voice.rank = played;
        played++;
        voice.id = audio.play(sound, effect.priority() + effect.lock(), voice.emitter);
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

    /**
     * A voice: what it plays.
     */
    private static final class Voice
    {
        /** The pitch and the pan, its own: a voice follows its emitter while it plays. */
        private final SoundEmitter emitter = new SoundEmitter();
        /** The voice of the engine, {@link AudioBackend#NO_VOICE} for none. */
        private int id = AudioBackend.NO_VOICE;
        /** The priority of its effect. */
        private int priority;
        /** The rank of its effect among those played: the lowest is the oldest. */
        private long rank;

        /**
         * Create a voice that plays nothing.
         */
        Voice()
        {
            super();
        }
    }
}
