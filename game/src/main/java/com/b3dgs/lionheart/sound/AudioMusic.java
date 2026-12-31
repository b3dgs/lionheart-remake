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

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.WorkerPool;
import com.b3dgs.lionengine.audio.Audio;
import com.b3dgs.lionengine.audio.AudioDecodingException;
import com.b3dgs.lionengine.audio.LongSound;
import com.b3dgs.lionengine.audio.LongSoundLoader;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.MemoryFiles;

/**
 * The music on the engine audio: the modules are played by the decoder of Sonic Arranger, one track per song, looping.
 * The files of a page come from a server, late or never: a song waits for its module without holding the game
 * ({@link #prepare(ResourceKey, WorkerPool)}), and one that cannot be read is logged and leaves the game without music.
 */
public final class AudioMusic implements MusicOutput, AutoCloseable
{
    /** Warning of a module that cannot be played. */
    private static final String UNREAD = "No music: ";

    /** The audio. */
    private final Audio audio;
    /** The loader of the long sounds. */
    private final LongSoundLoader loader;
    /** The modules, those of the next songs kept in memory. */
    private final MemoryFiles files;
    /** The modules that a worker reads. */
    private final Map<ResourceKey, Boolean> reading = new ConcurrentHashMap<>();
    /** The log. */
    private final Log log;
    /** Can the modules be decoded. */
    private final boolean decodable;
    /** The music that plays, {@code null} if none. */
    private LongSound music;
    /** The module of the song that waits for it, {@code null} if none. */
    private ResourceKey waited;
    /** The track of the song that waits. */
    private int waitedTrack;

    /**
     * Create the output.
     * 
     * @param setup The audio of the launcher, without music on a platform that cannot decode the modules.
     * @param resources The resources of the game.
     */
    public AudioMusic(AudioSetup setup, Resources resources)
    {
        super();

        audio = setup.getAudio();
        files = new MemoryFiles(resources);
        loader = new LongSoundLoader(new Resources(files), setup.getDecoders());
        decodable = setup.hasMusic();
        log = setup.getLog();
    }

    /**
     * Read a module and keep it in memory, so that its song starts without reading a file. Any thread. A module that
     * cannot be read is logged, and read again by its song.
     * 
     * @param file The module.
     */
    void keep(ResourceKey file)
    {
        if (decodable)
        {
            try
            {
                files.keep(file);
            }
            catch (final ResourceException exception)
            {
                log.log(LogLevel.WARNING, UNREAD + file.path(), exception);
            }
        }
    }

    /**
     * Ask a worker for a module, kept in memory: its song, played meanwhile, starts at the first {@link #step()} after
     * the module came.
     * 
     * @param file The module.
     * @param workers The workers.
     */
    void prepare(ResourceKey file, WorkerPool workers)
    {
        if (decodable && !files.isKept(file) && reading.put(file, Boolean.TRUE) == null)
        {
            workers.submit(() ->
            {
                try
                {
                    keep(file);
                }
                finally
                {
                    reading.remove(file);
                }
            });
        }
    }

    /**
     * Start the song that waited for its module, once a worker has read it.
     */
    void step()
    {
        if (waited != null && !reading.containsKey(waited))
        {
            final ResourceKey file = waited;
            waited = null;
            start(file, waitedTrack);
        }
    }

    /**
     * Start a song. One that cannot be read or decoded is logged, and nothing plays.
     * 
     * @param file The module.
     * @param track The track of the song in the module, from 1.
     */
    private void start(ResourceKey file, int track)
    {
        final LongSound song = loader.stream(file, track);
        try
        {
            song.setLooping(true);
            song.prepare();
            audio.play(song);
            music = song;
        }
        catch (final ResourceException | AudioDecodingException exception)
        {
            song.release();
            log.log(LogLevel.WARNING, UNREAD + file.path(), exception);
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
        if (reading.containsKey(file))
        {
            waited = file;
            waitedTrack = track;
        }
        else
        {
            start(file, track);
        }
    }

    @Override
    public void stop()
    {
        waited = null;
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
