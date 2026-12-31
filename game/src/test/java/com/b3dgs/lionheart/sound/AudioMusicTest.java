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

import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.WorkerPool;
import com.b3dgs.lionengine.WorkerTask;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.audio.WavDecoder;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test {@link AudioMusic} with modules that come late or never, as those a page asks its server for.
 */
final class AudioMusicTest
{
    /** A module. */
    private static final ResourceKey SONG = new ResourceKey("music/song.sa");
    /** A module in the package. */
    private static final ResourceKey OTHER = new ResourceKey("music/other.sa");
    /** What the modules hold here. */
    private static final ResourceKey CONTENT = new ResourceKey("sounds/1-e/sample-09.wav");

    /** The output. */
    private final FakeAudioBackend output = new FakeAudioBackend(new QueuedInbox());
    /** The messages of the log. */
    private final List<String> logged = new ArrayList<>();
    /** The server. */
    private final Server server = new Server();
    /** The worker. */
    private final Worker worker = new Worker();
    /** The setup. */
    private final AudioSetup setup = new AudioSetup(output,
                                                    new WavDecoder(),
                                                    new Resources(server),
                                                    new Log((level, message, error) -> logged.add(level + " " + message)));

    /**
     * Create the test.
     */
    AudioMusicTest()
    {
        super();
    }

    /**
     * Test a module that a worker reads: its song waits for it, then starts once.
     */
    @Test
    void testLate()
    {
        try (AudioMusic music = new AudioMusic(setup, new Resources(server)))
        {
            music.prepare(SONG, worker);
            music.prepare(SONG, worker);
            assertEquals(1, worker.tasks.size(), "asked once");
            music.play(SONG, 1);
            music.step();
            assertEquals(0, output.getPlayingCount(), "the game goes on without it");

            worker.run();
            music.step();
            music.step();
            assertEquals(1, output.getPlayingCount());
            assertEquals(1, server.reads);
            music.prepare(SONG, worker);
            assertEquals(0, worker.tasks.size(), "in memory");
        }
        assertEquals(List.of(), logged);
    }

    /**
     * Test a song stopped or replaced while it waits for its module: it does not start when the module comes.
     */
    @Test
    void testStoppedBefore()
    {
        try (AudioMusic music = new AudioMusic(setup, new Resources(server)))
        {
            music.prepare(SONG, worker);
            music.play(SONG, 1);
            music.stop();
            music.play(SONG, 1);
            music.play(OTHER, 1);
            assertEquals(1, output.getPlayingCount(), "the other one plays at once");
            worker.run();
            music.step();
            assertEquals(1, output.getPlayingCount());
        }
    }

    /**
     * Test a module that the server does not give: the game goes on without music, warned in the log, and another song
     * plays.
     */
    @Test
    void testNever()
    {
        server.refused = SONG;
        try (AudioMusic music = new AudioMusic(setup, new Resources(server)))
        {
            music.play(SONG, 1);
            assertEquals(0, output.getPlayingCount());
            music.prepare(SONG, worker);
            music.play(SONG, 1);
            worker.run();
            music.step();
            assertEquals(0, output.getPlayingCount());
            final String warning = LogLevel.WARNING + " No music: " + SONG.path();
            assertEquals(List.of(warning, warning, warning), logged);

            music.play(OTHER, 1);
            assertEquals(1, output.getPlayingCount());
        }
    }

    /**
     * A server that gives the modules but one.
     */
    private static final class Server implements ResourceProvider
    {
        /** The files of the game. */
        private final Resources files = Game.createResources();
        /** The module not given, {@code null} for none. */
        private ResourceKey refused;
        /** The modules read. */
        private int reads;

        /**
         * Create the server.
         */
        Server()
        {
            super();
        }

        @Override
        public boolean has(ResourceKey key)
        {
            return true;
        }

        @Override
        public InputStream open(ResourceKey key)
        {
            if (key.equals(refused))
            {
                throw new ResourceException(key, ResourceException.Reason.INACCESSIBLE, null);
            }
            reads++;
            return files.open(CONTENT);
        }
    }

    /**
     * A worker that runs its tasks when told.
     */
    private static final class Worker implements WorkerPool
    {
        /** The tasks. */
        private final Queue<WorkerTask> tasks = new ArrayDeque<>();

        /**
         * Create the worker.
         */
        Worker()
        {
            super();
        }

        /**
         * Run the tasks.
         */
        void run()
        {
            while (!tasks.isEmpty())
            {
                tasks.remove().execute();
            }
        }

        @Override
        public void submit(WorkerTask task)
        {
            tasks.add(task);
        }

        @Override
        public int getWorkerCount()
        {
            return 1;
        }
    }
}
