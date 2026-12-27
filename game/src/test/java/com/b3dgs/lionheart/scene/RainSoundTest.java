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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.network.GameKind;
import com.b3dgs.lionheart.network.TestNetwork;
import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.sound.QueuedInbox;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the sound of the rain in the scene of the play (docs/remake/sound.md, "The rain"): heard in 3-1 with the first
 * shower, silent in a pause and once the scene is left; heard by the guest of a network game.
 */
final class RainSoundTest
{
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(426, 240);
    /** Most steps of a loading picture, and to the first shower. */
    private static final int LIMIT = 2000;
    /** Steps in which the rain goes silent and is stopped. */
    private static final int FADE = 16;
    /** Frames of the output in a step. */
    private static final int FRAMES = 44_100 / Scale.RATE;

    /** The output. */
    private final FakeAudioBackend audio = new FakeAudioBackend(new QueuedInbox());
    /** The actions of the step. */
    private final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST));
    /** The scene, {@code null} for none. */
    private PlayScene scene;

    /**
     * Create the test.
     */
    RainSoundTest()
    {
        super();
    }

    /**
     * Start the story at 3-1.
     */
    private void start()
    {
        final Log log = new Log((level, message, error) ->
        {
            // Silent
        });
        final Saves saves = new Saves(new MemoryProvider(), log);
        saves.setProgress("lionheart",
                          "normal",
                          new Progress("3-1", Progress.NO_CHECKPOINT, 4, 4, 3, 3, 0, 1, 0L, false));
        saves.write();
        final PlayServices services = new PlayServices(RESOURCES,
                                                       new RecordingBackend(),
                                                       Strings.load(RESOURCES, Strings.REFERENCE),
                                                       new AudioSetup(audio, null, RESOURCES),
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
    }

    /**
     * Close the scene.
     */
    @AfterEach
    void close()
    {
        if (scene != null)
        {
            scene.exit();
        }
        assertEquals(0, audio.getPlayingCount(), "left");
    }

    /**
     * Run a step.
     *
     * @param action The action pressed, {@code null} for none.
     */
    private void step(Action action)
    {
        inputs.get(0).clear();
        if (action != null)
        {
            inputs.get(0).setDigital(action, true, true, false);
        }
        scene.step(inputs);
        audio.advance(FRAMES);
    }

    /**
     * Count the loops that play.
     * 
     * @return The voices that never end: the rain only.
     */
    private long countLoops()
    {
        return audio.getPlayingVoices().stream().filter(voice -> audio.isLooping(voice.intValue())).count();
    }

    /**
     * Test the rain of 3-1 in a pause, then after it, and in the question of the quit.
     */
    @Test
    void testPause()
    {
        start();
        for (int step = 0; step < LIMIT && scene.isLoading(); step++)
        {
            step(step % 2 == 0 ? Actions.ATTACK : null);
        }
        assertFalse(scene.isLoading());
        for (int step = 0; step < LIMIT && countLoops() == 0; step++)
        {
            step(null);
        }
        assertEquals(2, countLoops(), "the first shower");
        for (int step = 0; step < FADE; step++)
        {
            step(null);
        }
        for (final Action prompt : List.of(Actions.PAUSE, Actions.BACK))
        {
            assertEquals(2, countLoops());
            step(prompt);
            for (int step = 0; step < FADE; step++)
            {
                step(null);
            }
            assertFalse(scene.getPlay().isStepped());
            assertEquals(0, countLoops(), "silent with " + prompt);
            step(prompt);
            step(null);
            assertTrue(scene.getPlay().isStepped());
        }
        assertEquals(2, countLoops(), "back with the play");
    }

    /**
     * Test the guest of a network game: he hears the rain of the pictures of his own view, asked by nothing sent.
     */
    @Test
    void testGuest()
    {
        final StageStart start = new StageStart(new ResourceKey("worlds/world-3/levels/3-1/stage.json"),
                                                StageStart.NORMAL,
                                                1.0,
                                                LevelProgress.NO_ORDER,
                                                false);
        try (MirroredStage stage = new MirroredStage(new TestNetwork(), start, GameKind.COOP);
             Sounds sounds = new AudioSetup(audio, null, RESOURCES).createSounds())
        {
            final PlayAmbience ambience = new PlayAmbience(sounds.getAmbience());
            for (int step = 0; step < LIMIT && countLoops() == 0; step++)
            {
                stage.step(1, play ->
                {
                    // Nothing changed
                });
                ambience.step(stage.getPictures());
            }
            assertEquals(2, countLoops());
        }
    }
}
