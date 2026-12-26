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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.InboxEvent;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.audio.PcmBuffer;
import com.b3dgs.lionengine.audio.WavDecoder;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.climber.DroppingClimber;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.sound.MusicTable;
import com.b3dgs.lionheart.sound.SoundBank;
import com.b3dgs.lionheart.sound.SoundEffect;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the effects of the play in the stages whose music has no effect of its own (docs/remake/sound.md, "Effects of a
 * stage"): a stroke of the hero is heard in the stages of Underworld and of the Desert, with the sample of the module
 * of sounds that their music names, the urchin of Underworld too, and no stage of the game is left without them. The
 * drop of the ambience of Underworld keeps its own sample.
 */
final class StageEffectsTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** The effect of a stroke of the hero (docs/reference/specs/audio.md, "Which instrument": 6). */
    private static final int STROKE = 6;
    /** Steps of the fire button held alone, until the hero is on guard (hero-fight.md, "Advance of a stroke"). */
    private static final int GUARD = 10;
    /** Most steps from the side pressed on guard to the sound of the forward stroke. */
    private static final int LIMIT = 20;
    /** The stage files of the game. */
    private static final Path WORLDS = Path.of("src/main/resources/worlds");
    /** Fewest stage files of the game that name a music: those of the day of this test. */
    private static final int WITH_MUSIC = 46;
    /** A place of u-1 two tiles from the first urchin that hunts, the record 41 at 67 and 27, tiles. */
    private static final double URCHIN_X = 65.0;
    /** The height of this urchin, over the water of the start of the stage (24 tiles), tiles. */
    private static final double URCHIN_Y = 27.0;
    /** Tiles higher than the urchin, in the view and over the 32 pixels of the height of its hunt. */
    private static final double URCHIN_FAR = 4.0;
    /**
     * Steps of the hero held afar: the urchin is seen in the view, as an effect of an actor out of it is not asked, and
     * the lock of the crystal he takes there is over (20 steps), which would refuse the hop.
     */
    private static final int SEEN = 30;
    /** Most steps before the urchin hops to the hero held near it. */
    private static final int HUNT = 10;
    /** The module of sounds that the two musics of the remake name. */
    private static final String WORLD_2 = "2-x";
    /** Size of a view that is drawn, with its ambience. */
    private static final ViewSize DRAWN = new ViewSize(426, 240);
    /** The first stage of Underworld. */
    private static final String CAVE = "underworld/levels/u-1";
    /** The module of sounds that holds the drop of the ambience (docs/remake/sound.md, "Sounds of the ambience"). */
    private static final String DROP_MODULE = "underworld";
    /** The effect of the drop of the ambience. */
    private static final int DROP = 74;
    /** Most steps to the first drop heard in u-1, where about 25 are heard in a minute. */
    private static final int DROP_LIMIT = 1500;

    /**
     * Create the play of a stage, played at once.
     * 
     * @param stage The stage, from the folder of the worlds.
     * @return The play.
     */
    private static StagePlay create(String stage)
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             new StageStart(key(stage),
                                            StageStart.NORMAL,
                                            1.0,
                                            LevelProgress.NO_ORDER,
                                            false),
                             Actions.createPlayers(1),
                             PlayTouch.split(SIZE, 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Get the file of a stage.
     * 
     * @param stage The stage, from the folder of the worlds.
     * @return Its key.
     */
    private static ResourceKey key(String stage)
    {
        return new ResourceKey("worlds/" + stage + "/stage.json");
    }

    /**
     * Make the hero strike forward: the fire button held until he is on guard, then a side, until the stroke is asked.
     * 
     * @param frame His actions.
     * @param play The play.
     * @param backend The audio.
     * @param step Runs a step of the play with these actions.
     * @return The sounds played before the step that asks the stroke.
     */
    private static int strike(ActionFrame frame, StagePlay play, FakeAudioBackend backend, Runnable step)
    {
        frame.setDigital(Actions.ATTACK, true, true, false);
        for (int i = 0; i < GUARD; i++)
        {
            step.run();
            frame.setDigital(Actions.ATTACK, true, false, false);
        }
        frame.setDigital(Actions.RIGHT, true, true, false);
        int before = 0;
        int steps = 0;
        while (!play.getLog().isHeard(STROKE) && steps < LIMIT)
        {
            before = backend.getPlayed().size();
            step.run();
            frame.setDigital(Actions.RIGHT, true, false, false);
            steps++;
        }
        assertTrue(play.getLog().isHeard(STROKE), "the stroke is asked");
        return before;
    }

    /**
     * Read the frames of a sample of the game.
     * 
     * @param effect The effect.
     * @return The frames.
     * @throws IOException If the sample cannot be read.
     */
    private static short[] frames(SoundEffect effect) throws IOException
    {
        try (InputStream input = RESOURCES.open(effect.file()))
        {
            return frames(new WavDecoder().decode(input));
        }
    }

    /**
     * Read the frames of a sound.
     * 
     * @param buffer The sound, mono.
     * @return The frames.
     */
    private static short[] frames(PcmBuffer buffer)
    {
        final short[] frames = new short[buffer.getFrames() * buffer.getFormat().channels()];
        buffer.readFrames(0, frames, 0, buffer.getFrames());
        return frames;
    }

    /**
     * Test a stroke of the hero in a stage: the music of the stage plays, and the voice of the effects plays the
     * sample of the stroke of the module of sounds of this music.
     * 
     * @param stage The stage.
     * @param music The module of its music.
     * @param module The module of sounds of its effects.
     * @throws IOException If a sample cannot be read.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "underworld/levels/u-1, underworld, 2-x", "underworld/levels/u-2, underworld, 2-x",
        "underworld/levels/u-1-small, underworld, 2-x", "underworld/levels/u-2-small, underworld, 2-x",
        "underworld/levels/u-e, 1-e, 1-e", "desert/levels/d-1, desert, 2-x", "desert/levels/d-2, desert, 2-x",
        "desert/levels/d-e, 1-e, 1-e", "world-1/levels/1-1, 1-x, 1-x"
    })
    void testStroke(String stage, String music, String module) throws IOException
    {
        final FakeAudioBackend backend = new FakeAudioBackend(new NoInbox());
        final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST));
        try (StagePlay play = create(stage);
             Sounds sounds = new AudioSetup(backend, null, RESOURCES).createSounds())
        {
            play.getMusic().setSounds(sounds);
            assertEquals(new Track(music, 0), sounds.getPlaying());

            final int before = strike(inputs.get(0), play, backend, () -> assertTrue(play.step(inputs)));
            assertEquals(before + 1, backend.getPlayed().size(), "the stroke is heard");
            assertEquals(1, backend.getPlayingCount(), "on the one voice of the effects");

            final SoundEffect effect = SoundBank.load(RESOURCES).get(module, STROKE);
            assertNotNull(effect);
            assertArrayEquals(frames(effect), frames(backend.getPlayed().getLast()));
        }
    }

    /**
     * Test the urchin of Underworld, which hops with the effect of the small spider of world 2 when it sees the hero
     * (docs/remake/underworld.md, "Sea urchin"): only the module of sounds of world 2 has it, and it is heard.
     * 
     * @throws IOException If a sample cannot be read.
     */
    @Test
    void testUrchin() throws IOException
    {
        final FakeAudioBackend backend = new FakeAudioBackend(new NoInbox());
        final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST));
        try (StagePlay play = create(CAVE);
             Sounds sounds = new AudioSetup(backend, null, RESOURCES).createSounds())
        {
            play.getMusic().setSounds(sounds);
            for (int i = 0; i < SEEN; i++)
            {
                play.place(0, URCHIN_X, URCHIN_Y + URCHIN_FAR);
                assertTrue(play.step(inputs));
                assertFalse(play.getLog().isHeard(DroppingClimber.SOUND_HUNT), "it waits, seen from afar");
            }
            int before = 0;
            int steps = 0;
            while (!play.getLog().isHeard(DroppingClimber.SOUND_HUNT) && steps < HUNT)
            {
                before = backend.getPlayed().size();
                play.place(0, URCHIN_X, URCHIN_Y);
                assertTrue(play.step(inputs));
                steps++;
            }
            assertTrue(play.getLog().isHeard(DroppingClimber.SOUND_HUNT), "the urchin hops");
            assertEquals(before + 1, backend.getPlayed().size(), "the hop is heard");

            final SoundEffect effect = SoundBank.load(RESOURCES).get(WORLD_2, DroppingClimber.SOUND_HUNT);
            assertNotNull(effect);
            assertArrayEquals(frames(effect), frames(backend.getPlayed().getLast()));
        }
    }

    /**
     * Test a drop of the ambience of {@code u-1} beside the effects of the play (docs/remake/sound.md, "Sounds of the
     * ambience"): it is heard with its own sample, of the module {@code underworld}, whatever the module of sounds of
     * the stage, and a stroke of the hero after it cuts it with the sample of this one.
     * 
     * @throws IOException If a sample cannot be read.
     */
    @Test
    void testDrop() throws IOException
    {
        final FakeAudioBackend backend = new FakeAudioBackend(new NoInbox());
        try (DrawnStage stage = new DrawnStage(key(CAVE), DRAWN, services -> services);
             Sounds sounds = new AudioSetup(backend, null, RESOURCES).createSounds())
        {
            stage.getPlay().getMusic().setSounds(sounds);
            final SoundBank bank = SoundBank.load(RESOURCES);
            final SoundEffect drop = bank.get(DROP_MODULE, DROP);
            assertNotNull(drop);
            assertNull(bank.get(DROP_MODULE, STROKE), "no effect of the play in its module");

            int steps = 0;
            while (backend.getPlayed().isEmpty() && steps < DROP_LIMIT)
            {
                stage.step(1);
                steps++;
            }
            assertEquals(1, backend.getPlayed().size(), "a drop is heard");
            assertArrayEquals(frames(drop), frames(backend.getPlayed().getLast()));
            final int voice = backend.getPlayingVoices().getLast().intValue();

            final int before = strike(stage.getInput(), stage.getPlay(), backend, () -> stage.step(1));
            assertEquals(before + 1, backend.getPlayed().size(), "the stroke is heard");
            assertFalse(backend.isPlaying(voice), "the drop is cut");
            assertEquals(1, backend.getPlayingCount());
            assertArrayEquals(frames(bank.get(WORLD_2, STROKE)), frames(backend.getPlayed().getLast()));
        }
    }

    /**
     * Test every stage file of the game that names a music: the module of sounds that this music gives has the stroke
     * of the hero, with a sample. A new music without effects of its own has to name a module of sounds.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testEveryStage() throws IOException
    {
        final List<Path> files;
        try (Stream<Path> walk = Files.walk(WORLDS))
        {
            files = walk.filter(path -> path.endsWith("stage.json")).sorted().toList();
        }
        final SoundBank bank = SoundBank.load(RESOURCES);
        final MusicTable table = MusicTable.load(RESOURCES);
        final List<String> silent = new ArrayList<>();
        int count = 0;
        for (final Path path : files)
        {
            final String text = Files.readString(path, StandardCharsets.UTF_8);
            final Track music = PlaySetup.getMusic(StageFile.read(new JsonReader().read(text, path.toString())));
            if (music != null)
            {
                count++;
                final SoundEffect effect = bank.get(table.getEffects(music.module()), STROKE);
                if (effect == null || !effect.isAudible())
                {
                    silent.add(path.toString());
                }
            }
        }
        assertEquals(List.of(), silent);
        assertTrue(count >= WITH_MUSIC, "stage files read: " + count);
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
            return event != null;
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
