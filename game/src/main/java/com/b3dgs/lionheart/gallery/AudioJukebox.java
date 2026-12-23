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
import com.b3dgs.lionengine.audio.LongSound;
import com.b3dgs.lionengine.audio.LongSoundLoader;
import com.b3dgs.lionengine.audio.ShortSound;
import com.b3dgs.lionengine.audio.ShortSoundCache;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.sound.AudioSetup;

/**
 * The jukebox over the audio of the engine: the sounds ({@code wav}) are short sounds, the music ({@code sa}) a long
 * sound streamed by the decoder of the modules, which needs the natives of the platform. One file plays at a
 * time.
 */
public final class AudioJukebox implements Jukebox
{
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
    /** The voice of the short sound that plays. */
    private int voice = AudioBackend.NO_VOICE;
    /** The short sound that plays, {@code null} if none. */
    private ShortSound sound;
    /** The long sound that plays, {@code null} if none. */
    private LongSound longSound;

    /**
     * Create the jukebox.
     * 
     * @param setup The audio of the launcher; the music is not played on a platform that cannot decode the modules.
     * @param resources The resources of the game.
     */
    public AudioJukebox(AudioSetup setup, Resources resources)
    {
        super();

        audio = setup.getAudio();
        sounds = new ShortSoundCache(resources, setup.getDecoders());
        loader = new LongSoundLoader(resources, setup.getDecoders());
        music = setup.hasMusic();
    }

    @Override
    public void play(ResourceKey file)
    {
        stop();
        if (AudioSetup.MODULE_EXTENSION.equals(file.getExtension()))
        {
            if (music)
            {
                longSound = loader.stream(file);
                audio.play(longSound);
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
        final boolean heard = longSound == null ? voice != AudioBackend.NO_VOICE && audio.isPlaying(voice)
                                                : longSound.isPlaying();
        return file.equals(playing) && heard;
    }
}
