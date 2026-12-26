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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.ambience.AmbienceEar;

/**
 * Test {@link AmbientSounds} (docs/remake/sound.md, "Sounds of the ambience"): they take the one voice of the effects
 * only when no effect of the play has it, and give it back at once.
 */
final class AmbientSoundsTest
{
    /** An effect of the play with a lock of 20 steps, the weakest priority of the modules. */
    private static final int PLAYED = 8;
    /** The effects of a module of the original at most, those of the ambience come after. */
    private static final int EFFECTS = 73;
    /** The size of a heavy drop. */
    private static final int HEAVY = 3;
    /** The sample of the thunder. */
    private static final String THUNDER = "sounds/3-x/sample-04.wav";
    /** The sample of the drop. */
    private static final String DROP = "sounds/underworld/synthetic-note-75.wav";
    /** The sample of a splash of the rain. */
    private static final String SPLASH = "sounds/3-x/sample-13-note-59.wav";

    /** A bank without any module. */
    private static final String NONE = """
        {"format":"lionheart.sounds","version":1,"modules":[]}
        """;

    /** The effects of the game. */
    private final SoundBank bank = SoundBank.load(Game.createResources());
    /** Where they are played. */
    private final Voice voice = new Voice();
    /** The effects of the play. */
    private final EffectService effects = new EffectService(bank, voice);
    /** The sounds of the ambience. */
    private final AmbientSounds sounds = new AmbientSounds(bank, effects);

    /**
     * Create the test, in the sounds of the ancient town.
     */
    AmbientSoundsTest()
    {
        super();

        effects.setModule("3-x");
    }

    /**
     * Do a step of the sounds, the effects of the play first.
     * 
     * @return What was played in it.
     */
    private List<String> step()
    {
        voice.played.clear();
        effects.step();
        sounds.step();
        return List.copyOf(voice.played);
    }

    /**
     * Ask a thunder in the middle of a view.
     */
    private void thunder()
    {
        sounds.ask(AmbientSound.THUNDER, 0, 0, 0.0, 0.0);
    }

    /**
     * Ask a heavy drop in the middle of a view.
     */
    private void drop()
    {
        sounds.ask(AmbientSound.DROP, HEAVY, AmbientSounds.DROP_REST, 0.0, 0.0);
    }

    /**
     * Test the notes and the sides: a note by variant of the thunder, a higher one for a smaller drop, none for the
     * smallest; at most 50 % on a side.
     */
    @Test
    void testNotes()
    {
        for (int variant = 0; variant < AmbienceEar.THUNDERS; variant++)
        {
            sounds.ask(AmbientSound.THUNDER, variant, 0, -1.0, 0.9);
            assertEquals(List.of(THUNDER + " " + 2 * variant + " -0.5"), step());
            voice.busy = false;
        }
        final int[] notes = {AmbientSound.SILENT, 7, 3, 0};
        assertEquals(HEAVY, notes.length - 1);
        for (int size = 0; size < notes.length; size++)
        {
            rest();
            sounds.ask(AmbientSound.DROP, size, AmbientSounds.DROP_REST, 0.5, -0.9);
            assertEquals(size == 0 ? List.of() : List.of(DROP + " " + notes[size] + " 0.25"), step());
        }
        assertEquals(List.of(), step(), "asked once, played once");
    }

    /**
     * Let the voice free until a drop can be heard again.
     */
    private void rest()
    {
        voice.busy = false;
        for (int i = 0; i < AmbientSounds.DROP_REST; i++)
        {
            step();
        }
    }

    /**
     * Test that no sound of the ambience is heard over an effect of the play: in its step, while it sounds, and while
     * its lock holds; what was not heard is not heard later.
     */
    @Test
    void testUnderThePlay()
    {
        effects.play(PLAYED, 0.0);
        thunder();
        assertEquals(1, step().size());
        assertFalse(voice.played.getFirst().startsWith(THUNDER), "the effect of the play");

        thunder();
        assertEquals(List.of(), step(), "it sounds");
        voice.busy = false;
        thunder();
        assertEquals(List.of(), step(), "its lock holds");
        for (int i = 0; i < bank.get("3-x", PLAYED).lock(); i++)
        {
            assertEquals(List.of(), step(), "forgotten");
        }
        thunder();
        assertEquals(1, step().size(), "free");
    }

    /**
     * Test that every effect of the play cuts a thunder at once, as if the ambience was silent: the same ones are kept
     * in the same steps, by the same priorities and the same locks.
     */
    @Test
    void testCutByThePlay()
    {
        thunder();
        assertEquals(1, step().size());
        for (int effect = 0; effect < EFFECTS; effect++)
        {
            final SoundEffect row = bank.get("3-x", effect);
            if (row != null && row.isAudible())
            {
                effects.setModule("3-x");
                voice.busy = false;
                thunder();
                step();
                effects.play(effect, 0.0);
                assertEquals(List.of(row.file().path() + " 0 0.0"), step(), "effect " + effect);
            }
        }
        final List<String> without = play(false);
        assertEquals(without, play(true));
        assertTrue(without.size() > 5);
    }

    /**
     * Play effects of several priorities, more often than their locks.
     * 
     * @param ambience Tell if thunders, drops and splashes are asked in every step.
     * @return The effects of the play heard, with their step.
     */
    private List<String> play(boolean ambience)
    {
        final Voice other = new Voice();
        final EffectService service = new EffectService(bank, other);
        final AmbientSounds asked = new AmbientSounds(bank, service);
        service.setModule("3-x");
        final List<String> heard = new ArrayList<>();
        for (int step = 0; step < 10 * Scale.RATE; step++)
        {
            other.played.clear();
            if (step % 7 == 0)
            {
                service.play(step % 5 + 1, 0.0);
            }
            if (ambience)
            {
                asked.ask(AmbientSound.THUNDER, 0, 0, 0.0, 0.0);
                asked.ask(AmbientSound.DROP, 1, AmbientSounds.DROP_REST, 0.0, 0.0);
                asked.ask(AmbientSound.SPLASH, 1, 8, 0.0, 0.0);
            }
            service.step();
            for (final String effect : other.played)
            {
                heard.add(step + " " + effect);
            }
            asked.step();
            other.busy = other.busy && step % 11 != 0;
        }
        return heard;
    }

    /**
     * Test the ambience with itself: a thunder cuts a drop and is chosen in a step with both, a drop cuts nothing, a
     * thunder does not cut another one.
     */
    @Test
    void testThunderOverDrop()
    {
        drop();
        assertEquals(List.of(DROP + " 0 0.0"), step());
        thunder();
        assertEquals(List.of(THUNDER + " 0 0.0"), step(), "over the drop");
        rest();
        voice.busy = true;
        drop();
        assertEquals(List.of(), step(), "under the thunder");
        thunder();
        assertEquals(List.of(), step(), "one at a time");
        voice.busy = false;
        drop();
        thunder();
        drop();
        assertEquals(List.of(THUNDER + " 0 0.0"), step(), "the strongest of the step");
    }

    /**
     * Ask the largest splash of the rain in the middle of a view.
     * 
     * @param rest The rest after it, steps.
     */
    private void splash(int rest)
    {
        sounds.ask(AmbientSound.SPLASH, AmbienceEar.SPLASHES - 1, rest, 0.0, 0.0);
    }

    /**
     * Test the splashes of the rain, the weakest: a note by size; a drop and a thunder cut one and are chosen before it,
     * it cuts nothing, not even another one; an effect of the play cuts it; its rest is its own.
     */
    @Test
    void testSplash()
    {
        final int[] notes = {6, 3, 0};
        for (int size = 0; size < AmbienceEar.SPLASHES; size++)
        {
            voice.busy = false;
            sounds.ask(AmbientSound.SPLASH, size, 0, 1.0, 0.0);
            assertEquals(List.of(SPLASH + " " + notes[size] + " 0.5"), step());
        }
        splash(0);
        assertEquals(List.of(), step(), "one at a time");
        drop();
        splash(0);
        assertEquals(List.of(DROP + " 0 0.0"), step(), "the drop over it");
        splash(0);
        assertEquals(List.of(), step(), "under the drop");
        voice.busy = false;
        splash(0);
        assertEquals(1, step().size(), "the rest of the drop is not its own");
        thunder();
        splash(0);
        assertEquals(List.of(THUNDER + " 0 0.0"), step(), "the thunder over it");
        splash(0);
        assertEquals(List.of(), step(), "under the thunder");
        voice.busy = false;
        splash(0);
        step();
        effects.play(PLAYED, 0.0);
        splash(0);
        assertEquals(1, step().size());
        assertFalse(voice.played.getFirst().startsWith(SPLASH), "cut by the play");
    }

    /**
     * Test the rest after a splash: the one it was asked with, counted from the one heard.
     */
    @Test
    void testRest()
    {
        final List<Integer> heard = new ArrayList<>();
        for (int step = 0; step < Scale.RATE; step++)
        {
            voice.busy = false;
            splash(step < Scale.RATE / 2 ? 8 : 20);
            if (!step().isEmpty())
            {
                heard.add(Integer.valueOf(step));
            }
        }
        assertEquals(List.of(0, 8, 16, 24, 32), heard);
    }

    /**
     * Test the most drops: asked in every step on a free voice, never two in a second.
     */
    @Test
    void testDropsInASecond()
    {
        int last = -Scale.RATE;
        int count = 0;
        for (int step = 0; step < 60 * Scale.RATE; step++)
        {
            voice.busy = false;
            drop();
            if (!step().isEmpty())
            {
                assertTrue(step - last > Scale.RATE - 1, "two in a second at " + step);
                last = step;
                count++;
            }
        }
        assertEquals(60 * Scale.RATE / AmbientSounds.DROP_REST, count);
    }

    /**
     * Test the drops of two views in a step: the one nearest to the middle of its view is heard, alone.
     */
    @Test
    void testNearest()
    {
        sounds.ask(AmbientSound.DROP, 3, AmbientSounds.DROP_REST, -0.8, 0.0);
        sounds.ask(AmbientSound.DROP, 2, AmbientSounds.DROP_REST, 0.4, 0.2);
        sounds.ask(AmbientSound.DROP, 1, AmbientSounds.DROP_REST, 0.1, -0.5);
        assertEquals(List.of(DROP + " 3 0.2"), step());
    }

    /**
     * Test the end of a stage: the thunder is cut, an effect of the play is not.
     */
    @Test
    void testStop()
    {
        thunder();
        step();
        effects.stopAmbient();
        assertFalse(voice.busy);
        effects.play(PLAYED, 0.0);
        step();
        effects.stopAmbient();
        assertTrue(voice.busy);
    }

    /**
     * Test the load of a stage: the three samples are read, before any is played, and a bank without them is silent.
     */
    @Test
    void testPrepare()
    {
        sounds.prepare();
        assertEquals(List.of(THUNDER, DROP, SPLASH), voice.prepared);
        assertEquals(List.of(), voice.played);
        assertNotNull(AmbientSound.THUNDER.get(bank));

        final AmbientSounds none = new AmbientSounds(new SoundBank(new JsonReader().read(NONE, "test")), effects);
        none.prepare();
        none.ask(AmbientSound.THUNDER, 0, 0, 0.0, 0.0);
        none.step();
        assertEquals(List.of(), voice.played);
        assertEquals(new ResourceKey(DROP), AmbientSound.DROP.get(bank).file());
    }

    /**
     * The one voice of the effects, busy until the test frees it.
     */
    private static final class Voice implements EffectOutput
    {
        /** What was played: file, change of note, side. */
        private final List<String> played = new ArrayList<>();
        /** The files read. */
        private final List<String> prepared = new ArrayList<>();
        /** Tell if it sounds. */
        private boolean busy;

        /**
         * Create the voice.
         */
        Voice()
        {
            super();
        }

        @Override
        public void play(SoundEffect effect, int notes, double pan)
        {
            busy = true;
            played.add(effect.file().path() + " " + notes + " " + pan);
        }

        @Override
        public boolean isPlaying()
        {
            return busy;
        }

        @Override
        public void prepare(SoundEffect effect)
        {
            prepared.add(effect.file().path());
        }

        @Override
        public void stop()
        {
            busy = false;
        }
    }
}
