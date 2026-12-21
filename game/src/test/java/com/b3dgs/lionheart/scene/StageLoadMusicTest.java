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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.InboxEvent;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.level.LevelArea;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.memory.MemoryProvider;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test of the music at the load of a stage (game-loop.md, "Load of a stage", point 1: screen off, music and sound off):
 * the song of the stage left, or the jingle of its victory, is not heard over the loading picture of the next one.
 */
final class StageLoadMusicTest
{
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Most steps of a loading picture, its black steps and a walk to an exit. */
    private static final int LIMIT = 2000;
    /** A silent log. */
    private static final Log LOG = new Log((level, message, error) ->
    {
        // Silent
    });

    /** The actions of the step. */
    private final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST));
    /** The scene. */
    private PlayScene scene;

    /**
     * Close the scene.
     */
    @AfterEach
    void close()
    {
        if (scene != null)
        {
            scene.exit();
            scene.dispose();
        }
    }

    /**
     * Run a step, the fire button pressed every second step.
     *
     * @param fire {@code true} to press the fire button.
     */
    private void step(boolean fire)
    {
        inputs.get(0).clear();
        inputs.get(0).setDigital(Actions.ATTACK, fire, fire, false);
        scene.step(inputs);
    }

    /**
     * Run the loading picture and the black steps, the fire button tapped.
     */
    private void waitPlay()
    {
        int steps = 0;
        while ((scene.isLoading() || scene.getPlay().isBlack()) && steps < LIMIT)
        {
            step(steps % 2 == 0);
            steps++;
        }
        assertFalse(scene.isLoading());
    }

    /**
     * Find the area of the first exit of the level played.
     *
     * @return The area.
     */
    private LevelArea findExit()
    {
        for (final LevelLayer layer : scene.getPlay().getStage().getLevel().layers())
        {
            if (layer instanceof final ObjectLayer objects && !objects.exits().isEmpty())
            {
                return objects.exits().get(0).area();
            }
        }
        throw new AssertionError("no exit");
    }

    /**
     * Test the end of 3-3 by its exit: the music of 3-3 stops at the load of 4-1, its loading picture is silent, and
     * the music of 4-1 starts once the picture is gone.
     */
    @Test
    void testMusicStopsAtLoad()
    {
        final Saves saves = new Saves(new MemoryProvider(), LOG);
        saves.setProgress("lionheart",
                          "normal",
                          new Progress("3-3", Progress.NO_CHECKPOINT, 4, 4, 3, 3, 0, 1, 0L, false));
        saves.write();
        final PlayServices services = new PlayServices(RESOURCES,
                                                       new RecordingBackend(),
                                                       Strings.load(RESOURCES, Strings.REFERENCE),
                                                       AudioSetup.create(new FakeAudioBackend(new NoInbox()),
                                                                         RESOURCES,
                                                                         LOG),
                                                       null,
                                                       null,
                                                       false,
                                                       saves);
        scene = (PlayScene) services.createPlay(new CommandBuffer(SIZE.width(), SIZE.height(), Game.COMMAND_CAPACITY),
                                                SIZE,
                                                Actions.createPlayers(1),
                                                false,
                                                PlaySetup.ORIGINAL_STORY);
        scene.enter();
        assertEquals("3-3", scene.getRun().getStage().id());
        waitPlay();
        assertNotNull(scene.getSounds().getPlaying(), "the music of 3-3");

        final LevelArea exit = findExit();
        int steps = 0;
        while (!scene.isLoading() && steps < LIMIT)
        {
            final Transformable place = scene.getPlay().getPlace(0);
            final double x = exit.x() + exit.width() / 2.0;
            final double y = exit.y() + place.getHeight() / 2.0 + Scale.toMeters(1.0);
            place.setPosition(x, y);
            place.setPreviousPosition(x, y);
            step(false);
            steps++;
        }
        assertTrue(scene.isLoading());
        assertEquals("4-1", scene.getRun().getStage().id());
        assertNull(scene.getSounds().getPlaying(), "no music over the loading picture");

        waitPlay();
        assertNotNull(scene.getSounds().getPlaying(), "the music of 4-1");
    }

    /**
     * An inbox that delivers nothing.
     */
    private static final class NoInbox implements Inbox
    {
        /**
         * Create the inbox.
         */
        NoInbox()
        {
            super();
        }

        @Override
        public boolean post(InboxEvent event)
        {
            assertNotNull(event);
            return true;
        }

        @Override
        public void deliverAll()
        {
            // Nothing is kept.
        }

        @Override
        public long getDroppedCount()
        {
            return 0L;
        }
    }
}
