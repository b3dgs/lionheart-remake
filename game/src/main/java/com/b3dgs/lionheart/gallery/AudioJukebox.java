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
package com.b3dgs.lionheart.gallery;

import com.b3dgs.lionengine.audio.Audio;
import com.b3dgs.lionengine.audio.AudioBackend;
import com.b3dgs.lionengine.audio.AudioStreamDecoder;
import com.b3dgs.lionengine.audio.LongSound;
import com.b3dgs.lionengine.audio.LongSoundLoader;
import com.b3dgs.lionengine.audio.ShortSound;
import com.b3dgs.lionengine.audio.ShortSoundCache;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.sound.AudioSetup;

/**
 * The jukebox over the audio of the engine: the sounds ({@code wav}) are short sounds, the music ({@code sa}) a long
 * sound streamed by the decoder the launcher gives, which needs the natives of its platform. One file plays at a
 * time.
 */
public final class AudioJukebox implements Jukebox
{
    /** Extension of the music. */
    private static final String MUSIC_EXTENSION = "sa";

    /** The audio. */
    private final Audio audio;
    /** The short sounds. */
    private final ShortSoundCache sounds;
    /** The long sounds. */
    private final LongSoundLoader loader;
    /** Can the music be played. */
    private final boolean music;
    /** The file that plays, {@code null} if none. */
    private ResourceKey playing;
    /** The voice of the file that plays. */
    private int voice = AudioBackend.NO_VOICE;
    /** The short sound that plays, {@code null} if none. */
    private ShortSound sound;
    /** The long sound that plays, {@code null} if none. */
    private LongSound longSound;

    /**
     * Create the jukebox.
     * 
     * @param audio The audio of the launcher.
     * @param resources The resources of the game.
     * @param decoder The decoder of the music modules, {@code null} for a platform without it: the music is then not
     *            played.
     */
    public AudioJukebox(Audio audio, Resources resources, AudioStreamDecoder decoder)
    {
        super();

        this.audio = audio;
        sounds = new ShortSoundCache(resources);
        loader = new LongSoundLoader(resources);
        music = decoder != null;
        if (music)
        {
            loader.setDecoder(MUSIC_EXTENSION, decoder);
        }
    }

    /**
     * Create the jukebox of a launcher.
     * 
     * @param setup The audio of the launcher.
     * @param resources The resources of the game.
     * @return The jukebox, {@link Jukebox#SILENT} without audio.
     */
    public static Jukebox create(AudioSetup setup, Resources resources)
    {
        if (setup.getAudio() == null)
        {
            return Jukebox.SILENT;
        }
        return new AudioJukebox(setup.getAudio(), resources, setup.getDecoder());
    }

    @Override
    public void play(ResourceKey file)
    {
        stop();
        if (MUSIC_EXTENSION.equals(file.getExtension()))
        {
            if (music)
            {
                longSound = loader.stream(file);
                longSound.prepare();
                voice = audio.play(longSound);
                playing = file;
            }
        }
        else
        {
            sound = sounds.load(file);
            voice = audio.play(sound);
            playing = file;
        }
    }

    @Override
    public void stop()
    {
        if (voice != AudioBackend.NO_VOICE)
        {
            audio.stop(voice);
            voice = AudioBackend.NO_VOICE;
        }
        if (sound != null)
        {
            sound.release();
            sound = null;
        }
        if (longSound != null)
        {
            longSound.release();
            longSound = null;
        }
        playing = null;
    }

    @Override
    public boolean isPlaying(ResourceKey file)
    {
        return file.equals(playing) && voice != AudioBackend.NO_VOICE && audio.isPlaying(voice);
    }
}
