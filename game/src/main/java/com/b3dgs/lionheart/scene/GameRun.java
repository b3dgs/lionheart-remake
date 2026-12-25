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
package com.b3dgs.lionheart.scene;

import com.b3dgs.lionengine.audio.AudioBackend;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionengine.runtime.SceneManager;

/**
 * A game wired on a platform ({@link Game#create}): the launcher starts it, then closes it once its loop has stopped,
 * which leaves the scenes and closes the audio backend the launcher opened. On the desktop {@link #start()} returns
 * when the loop stops; on Android it returns at once, and the activity closes the game in {@code onDestroy}, once the
 * platform has ended the loop.
 */
public final class GameRun implements AutoCloseable
{
    /**
     * Create the game of a start, not started.
     * 
     * @param platform The platform owning the window.
     * @param loop The loop of the game.
     * @param scenes The scenes.
     * @param sounds Releases what is kept between the scenes: the sounds of the menu first.
     * @param audio The audio backend of the launcher, closed with the game.
     * @return The game.
     */
    static GameRun of(Platform platform, GameLoop loop, SceneManager scenes, Runnable sounds, AudioBackend audio)
    {
        return new GameRun(platform, loop, scenes, sounds, audio);
    }

    /** The platform owning the window. */
    private final Platform platform;
    /** The loop of the game. */
    private final GameLoop loop;
    /** The scenes. */
    private final SceneManager scenes;
    /** Releases what is kept between the scenes: the sounds of the menu, the statistics of a development build. */
    private final Runnable sounds;
    /** The audio backend of the launcher. */
    private final AudioBackend audio;
    /** {@code true} once closed. */
    private boolean closed;

    /**
     * Create the game of a start, not started.
     * 
     * @param platform The platform owning the window.
     * @param loop The loop of the game.
     * @param scenes The scenes.
     * @param sounds Releases what is kept between the scenes: the sounds of the menu first.
     * @param audio The audio backend of the launcher, closed with the game.
     */
    private GameRun(Platform platform, GameLoop loop, SceneManager scenes, Runnable sounds, AudioBackend audio)
    {
        super();

        this.platform = platform;
        this.loop = loop;
        this.scenes = scenes;
        this.sounds = sounds;
        this.audio = audio;
    }

    /**
     * Start the platform with the loop of the game: this returns when the loop stops on the desktop, at once on
     * Android.
     */
    public void start()
    {
        platform.start(loop, loop.getInbox());
    }

    /**
     * End the game, its loop stopped or failed: leave the scenes, then close the audio backend, also when a scene
     * fails. Nothing if already closed.
     */
    @Override
    public void close()
    {
        if (closed)
        {
            return;
        }
        closed = true;
        try
        {
            scenes.clear();
            sounds.run();
        }
        finally
        {
            audio.close();
        }
    }
}
