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

import com.b3dgs.lionengine.audio.Audio;
import com.b3dgs.lionengine.audio.AudioBackend;
import com.b3dgs.lionengine.audio.AudioStreamDecoder;
import com.b3dgs.lionengine.audio.LongSound;
import com.b3dgs.lionengine.audio.LongSoundLoader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.MemoryFiles;

/**
 * The music on the engine audio: the modules are played by the decoder of Sonic Arranger, one track per song, looping.
 */
public final class AudioMusic implements MusicOutput, AutoCloseable
{
    /** Extension of the modules. */
    private static final String EXTENSION = "sa";

    /** The audio. */
    private final Audio audio;
    /** The loader of the long sounds. */
    private final LongSoundLoader loader;
    /** The modules, those of the next songs kept in memory. */
    private final MemoryFiles files;
    /** Can the modules be decoded. */
    private final boolean decodable;
    /** The music that plays, {@code null} if none. */
    private LongSound music;
    /** The voice of the music. */
    private int voice = AudioBackend.NO_VOICE;

    /**
     * Create the output.
     * 
     * @param audio The audio of the launcher.
     * @param resources The resources of the game.
     * @param decoder The decoder of the modules, {@code null} for a platform without it: no music.
     */
    public AudioMusic(Audio audio, Resources resources, AudioStreamDecoder decoder)
    {
        super();

        this.audio = audio;
        files = new MemoryFiles(resources);
        loader = new LongSoundLoader(new Resources(files));
        decodable = decoder != null;
        if (decodable)
        {
            loader.setDecoder(EXTENSION, decoder);
        }
    }

    /**
     * Read a module and keep it in memory, so that its song starts without reading a file. Any thread.
     * 
     * @param file The module.
     */
    void keep(ResourceKey file)
    {
        if (decodable)
        {
            files.keep(file);
        }
    }

    @Override
    public void play(ResourceKey file, int track)
    {
        stop();
        if (!decodable)
        {
            return;
        }
        music = loader.stream(file, track);
        music.setLooping(true);
        music.prepare();
        voice = audio.play(music);
    }

    @Override
    public void stop()
    {
        if (voice != AudioBackend.NO_VOICE)
        {
            audio.stop(voice);
            voice = AudioBackend.NO_VOICE;
        }
        if (music != null)
        {
            music.release();
            music = null;
        }
    }

    @Override
    public void close()
    {
        stop();
    }
}
