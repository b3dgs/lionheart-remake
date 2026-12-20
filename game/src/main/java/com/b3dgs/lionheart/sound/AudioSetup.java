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

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.audio.Audio;
import com.b3dgs.lionengine.audio.AudioBackend;
import com.b3dgs.lionengine.audio.AudioStreamDecoder;
import com.b3dgs.lionengine.audio.MixerGroup;
import com.b3dgs.lionengine.audio.codec.sc68.Sc68Decoder;
import com.b3dgs.lionengine.audio.codec.sc68.SonicArrangerDecoder;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.Resources;

/**
 * The audio of a launcher with what the game plays on it: one {@link Audio} over the backend of the launcher, and the
 * decoder of the modules of music. A launcher without a backend (no sound line) gets a setup with no audio; a platform
 * without the natives of sc68 gets a setup with no music.
 */
public final class AudioSetup
{
    /**
     * Ticks of the music per second, the rate the decoder calls the player at: the CIA timer A of the original counts
     * 14,321 clocks of 709,379 Hz, 49.534 ticks per second for the whole game; the tempo field of a song (always 50)
     * programs a timer whose interrupt is never installed (specs/audio.md, "Timer").
     */
    public static final double REPLAY_RATE = 709_379.0 / 14_321.0;

    /** The audio, {@code null} for none. */
    private final Audio audio;
    /** The decoder of the modules, {@code null} for none. */
    private final AudioStreamDecoder decoder;
    /** The resources of the game. */
    private final Resources resources;
    /** The volume of the music applied, {@code NaN} for none yet. */
    private double musicVolume = Double.NaN;
    /** The volume of the effects applied, {@code NaN} for none yet. */
    private double effectsVolume = Double.NaN;

    /**
     * Create the setup.
     * 
     * @param backend The backend of the launcher, {@code null} for none.
     * @param resources The resources of the game.
     * @param log The log.
     * @return The setup.
     */
    public static AudioSetup create(AudioBackend backend, Resources resources, Log log)
    {
        if (backend == null)
        {
            return new AudioSetup(null, null, resources);
        }
        return new AudioSetup(new Audio(backend), createDecoder(resources, log), resources);
    }

    /**
     * Create the decoder of the modules of music, from the player of the game data, replaying every song at
     * {@link #REPLAY_RATE}.
     * 
     * @param resources The resources of the game.
     * @param log The log.
     * @return The decoder, {@code null} if the natives of sc68 or the player are not available.
     */
    public static AudioStreamDecoder createDecoder(Resources resources, Log log)
    {
        try
        {
            final byte[] player = resources.readBytes(MusicTable.load(resources).getPlayer(),
                                                      SonicArrangerDecoder.MAX_PLAYER_BYTES);
            return new SonicArrangerDecoder(player,
                                            Sc68Decoder.DEFAULT_SAMPLE_RATE,
                                            Sc68Decoder.DEFAULT_MAX_FRAMES,
                                            REPLAY_RATE);
        }
        catch (final UnsatisfiedLinkError | ResourceException | DefinitionException
               | IllegalArgumentException exception)
        {
            log.log(LogLevel.INFO, "No music: " + exception.getMessage());
            return null;
        }
    }

    /**
     * Private constructor.
     * 
     * @param audio The audio.
     * @param decoder The decoder.
     * @param resources The resources.
     */
    private AudioSetup(Audio audio, AudioStreamDecoder decoder, Resources resources)
    {
        super();

        this.audio = audio;
        this.decoder = decoder;
        this.resources = resources;
    }

    /**
     * Get the audio.
     * 
     * @return The audio, {@code null} for none.
     */
    public Audio getAudio()
    {
        return audio;
    }

    /**
     * Get the decoder of the modules of music.
     * 
     * @return The decoder, {@code null} for none.
     */
    public AudioStreamDecoder getDecoder()
    {
        return decoder;
    }

    /**
     * Create the sounds of a play.
     * 
     * @return The sounds, {@code null} without audio: the scene then uses {@link SoundService#SILENT}.
     * @throws ResourceException If a data file cannot be read.
     */
    public Sounds createSounds()
    {
        return audio == null ? null : new Sounds(audio, resources, decoder);
    }

    /**
     * Apply the volumes of the options to the groups of the audio: music and effects. Nothing happens without audio or
     * when the volumes are those already applied, so it can be called at each frame.
     * 
     * @param music The volume of the music, from 0 to 1.
     * @param effects The volume of the effects, from 0 to 1.
     */
    public void applyVolumes(double music, double effects)
    {
        if (audio == null || Double.compare(music, musicVolume) == 0 && Double.compare(effects, effectsVolume) == 0)
        {
            return;
        }
        musicVolume = music;
        effectsVolume = effects;
        audio.getGroup(MixerGroup.MUSIC).setGain(Math.clamp(music, Audio.MIN_GAIN, Audio.MAX_GAIN));
        audio.getGroup(MixerGroup.EFFECTS).setGain(Math.clamp(effects, Audio.MIN_GAIN, Audio.MAX_GAIN));
    }
}
