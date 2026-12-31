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
import com.b3dgs.lionengine.audio.AudioDecoders;
import com.b3dgs.lionengine.audio.AudioStreamDecoder;
import com.b3dgs.lionengine.audio.MixerGroup;
import com.b3dgs.lionengine.audio.SilentAudioBackend;
import com.b3dgs.lionengine.audio.codec.sc68.SonicArrangerDecoder;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.Resources;

/**
 * The audio of a launcher with what the game plays on it: one {@link Audio} over the backend of the launcher, and the
 * decoders of its sounds, those of the modules of music among them. A launcher without a sound line gives a
 * {@link SilentAudioBackend}: the game plays the same, unheard. A platform without the natives of sc68 gets a setup
 * with no music.
 */
public final class AudioSetup
{
    /**
     * Ticks of the music per second, the rate the decoder calls the player at: the CIA timer A of the original counts
     * 14,321 clocks of 709,379 Hz, 49.534 ticks per second for the whole game; the tempo field of a song (always 50)
     * programs a timer whose interrupt is never installed (specs/audio.md, "Timer").
     */
    public static final double REPLAY_RATE = 709_379.0 / 14_321.0;

    /** Extension of the modules of music. */
    public static final String MODULE_EXTENSION = "sa";

    /** Warning of a platform that cannot play the music. */
    public static final String NO_MUSIC = "No music";

    /** The audio. */
    private final Audio audio;
    /** The decoders of the sounds. */
    private final AudioDecoders decoders = new AudioDecoders();
    /** {@code true} if the modules of music can be decoded. */
    private final boolean music;
    /** The resources of the game. */
    private final Resources resources;
    /** The log, told the songs that cannot be played. */
    private final Log log;
    /** The volume of the music applied, {@code NaN} for none yet. */
    private double musicVolume = Double.NaN;
    /** The volume of the effects applied, {@code NaN} for none yet. */
    private double effectsVolume = Double.NaN;

    /**
     * Create the setup.
     * 
     * @param backend The backend of the launcher.
     * @param resources The resources of the game.
     * @param log The log.
     * @return The setup.
     */
    public static AudioSetup create(AudioBackend backend, Resources resources, Log log)
    {
        return new AudioSetup(backend, createDecoder(resources, log), resources, log);
    }

    /**
     * Create the setup of a play without a launcher, such as one of the editor: nothing is heard, and no music is
     * decoded.
     * 
     * @param resources The resources of the game.
     * @return The setup.
     */
    public static AudioSetup createSilent(Resources resources)
    {
        return new AudioSetup(new SilentAudioBackend(), null, resources);
    }

    /**
     * Create the decoder of the modules of music, from the player of the game data, replaying every song at
     * {@link #REPLAY_RATE}.
     * 
     * @param resources The resources of the game.
     * @param log The log, warned when there is no music.
     * @return The decoder, {@code null} if the natives of sc68 or the player are not available.
     */
    public static AudioStreamDecoder createDecoder(Resources resources, Log log)
    {
        try
        {
            final byte[] player = resources.readBytes(MusicTable.load(resources).getPlayer(),
                                                      SonicArrangerDecoder.MAX_PLAYER_BYTES);
            return new SonicArrangerDecoder(player, REPLAY_RATE);
        }
        catch (final UnsatisfiedLinkError | ResourceException | DefinitionException
               | IllegalArgumentException exception)
        {
            log.log(LogLevel.WARNING, NO_MUSIC, exception);
            return null;
        }
    }

    /**
     * Create the setup with a decoder of the modules of music.
     * 
     * @param backend The backend of the launcher.
     * @param decoder The decoder of the modules, {@code null} for a platform without it: no music.
     * @param resources The resources of the game.
     */
    public AudioSetup(AudioBackend backend, AudioStreamDecoder decoder, Resources resources)
    {
        this(backend, decoder, resources, new Log());
    }

    /**
     * Create the setup with a decoder of the modules of music and a log.
     * 
     * @param backend The backend of the launcher.
     * @param decoder The decoder of the modules, {@code null} for a platform without it: no music.
     * @param resources The resources of the game.
     * @param log The log, told the songs that cannot be played.
     */
    public AudioSetup(AudioBackend backend, AudioStreamDecoder decoder, Resources resources, Log log)
    {
        super();

        audio = new Audio(backend);
        this.resources = resources;
        this.log = log;
        music = decoder != null;
        if (music)
        {
            decoders.set(MODULE_EXTENSION, decoder);
        }
    }

    /**
     * Get the audio.
     * 
     * @return The audio.
     */
    public Audio getAudio()
    {
        return audio;
    }

    /**
     * Get the decoders of the sounds, shared by the effects and the music.
     * 
     * @return The decoders.
     */
    public AudioDecoders getDecoders()
    {
        return decoders;
    }

    /**
     * Get the log.
     * 
     * @return The log.
     */
    Log getLog()
    {
        return log;
    }

    /**
     * Tell if the modules of music can be decoded.
     * 
     * @return {@code false} on a platform without the natives of sc68: no music is played.
     */
    public boolean hasMusic()
    {
        return music;
    }

    /**
     * Create the sounds of a play.
     * 
     * @return The sounds.
     * @throws ResourceException If a data file cannot be read.
     */
    public Sounds createSounds()
    {
        return new Sounds(this, resources);
    }

    /**
     * Apply the volumes of the options to the groups of the audio: music and effects. Nothing happens when
     * the volumes are those already applied, so it can be called at each frame.
     * 
     * @param songs The volume of the music, from 0 to 1.
     * @param effects The volume of the effects, from 0 to 1.
     */
    public void applyVolumes(double songs, double effects)
    {
        if (Double.compare(songs, musicVolume) == 0 && Double.compare(effects, effectsVolume) == 0)
        {
            return;
        }
        musicVolume = songs;
        effectsVolume = effects;
        audio.getGroup(MixerGroup.MUSIC).setGain(Math.clamp(songs, Audio.MIN_GAIN, Audio.MAX_GAIN));
        audio.getGroup(MixerGroup.EFFECTS).setGain(Math.clamp(effects, Audio.MIN_GAIN, Audio.MAX_GAIN));
    }
}
