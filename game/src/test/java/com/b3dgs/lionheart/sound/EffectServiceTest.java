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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Slots;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test {@link EffectService} and {@link SoundBank}: which effect of the step is kept, the synthetic effects, the module.
 */
final class EffectServiceTest
{
    /** A bank of two modules. */
    private static final String BANK = """
        {"format":"lionheart.sounds","version":1,"modules":[
          {"module":"a","effects":[
            {"effect":1,"lock":20,"priority":5,"file":"a/one.wav","length":10},
            {"effect":2,"lock":20,"priority":0,"file":"a/two.wav","length":10},
            {"effect":3,"lock":20,"priority":9,"synthetic":true,"length":0}]},
          {"module":"b","effects":[
            {"effect":1,"lock":20,"priority":5,"file":"b/one.wav","length":10}]}]}
        """;

    /** The files played. */
    private final List<String> played = new ArrayList<>();
    /** The service. */
    private final EffectService service = new EffectService(new SoundBank(new JsonReader().read(BANK, "test")),
                                                            this::keep);

    /**
     * Keep an effect played: its file, where it is heard, and its change of note when not 0.
     * 
     * @param effect The effect.
     * @param notes The change of its note.
     * @param pan Where it is heard.
     */
    private void keep(SoundEffect effect, int notes, double pan)
    {
        played.add(effect.file().path() + " " + pan + (notes == 0 ? "" : " " + notes));
    }

    /**
     * Test that the effect with the highest priority of a step is the only one played, on its side.
     */
    @Test
    void testOneEffectPerStep()
    {
        service.setModule("a");
        service.play(2, 0.1);
        service.play(1, 0.3);
        service.play(2, 0.5);
        service.step();

        assertEquals(List.of("sounds/a/one.wav 0.3"), played);
    }

    /**
     * Test that the lock of a strong effect keeps a weak one away in the next steps.
     */
    @Test
    void testLockAcrossSteps()
    {
        service.setModule("a");
        service.play(1, 0.0);
        service.step();
        service.play(2, 0.0);
        service.step();

        assertEquals(1, played.size());
    }

    /**
     * Test that a synthetic effect plays nothing, and that the module gives the sample.
     */
    @Test
    void testSyntheticAndModule()
    {
        service.setModule("a");
        service.play(3, 0.0);
        service.step();
        assertTrue(played.isEmpty());

        service.setModule("b");
        service.play(1, 0.0);
        service.step();
        assertEquals(List.of("sounds/b/one.wav 0.0"), played);

        service.setModule(null);
        service.play(1, 0.0);
        service.step();
        assertEquals(1, played.size());
    }

    /**
     * Test the change of the note: it falls on the effect that waits, even when the effect just asked was refused, is
     * lost with no effect waiting, and starts again at 0 with each accepted effect (objects-common.md "Type 10", 2.2).
     */
    @Test
    void testShift()
    {
        service.setModule("a");
        service.shift(1);
        service.play(1, 0.0);
        service.shift(-2);
        service.step();
        assertEquals(List.of("sounds/a/one.wav 0.0 -2"), played);

        played.clear();
        service.setModule("a");
        service.play(1, 0.0);
        service.play(2, 0.0);
        service.shift(1);
        service.step();
        assertEquals(List.of("sounds/a/one.wav 0.0 1"), played, "the refused effect changes the kept one");

        played.clear();
        service.setModule("a");
        service.play(2, 0.0);
        service.shift(-1);
        service.play(2, 0.0);
        service.step();
        assertEquals(List.of("sounds/a/two.wav 0.0"), played, "a new effect has its own note");
    }

    /**
     * Test that the events of a step reach the service as listener, and the effect is played after the dispatch,
     * where the play of the events hears it.
     */
    @Test
    void testListenerOfTheSimulation()
    {
        final Simulation simulation = new Simulation(Simulation.DEFAULT_SEED, Actions.createPlayers(1));
        service.setModule("a");
        service.setPan((player, x, y) -> x / 10.0);
        simulation.getEvents().addListener(service);
        simulation.getWorld().addSystem(step ->
        {
            simulation.getEvents().sound(2, 1.0, 1.0);
            simulation.getEvents().sound(1, 2.0, 2.0);
        }, Slots.FIGHT);

        simulation.step(Scale.STEP_SECONDS);
        assertTrue(played.isEmpty());
        service.step();

        assertEquals(List.of("sounds/a/one.wav 0.2"), played);
    }

    /**
     * Test the bank of the game: every module has its effects, the synthetic instrument of effect 0 rendered, an
     * unknown one is {@code null}.
     */
    @Test
    void testBankOfTheGame()
    {
        final SoundBank bank = SoundBank.load(Game.createResources());

        assertTrue(bank.has("1-x"));
        assertFalse(bank.has("9-x"));
        assertNotNull(bank.get("1-e", 1));
        assertEquals(new ResourceKey("sounds/1-e/sample-10.wav"), bank.get("1-e", 1).file());
        assertEquals(5, bank.get("1-e", 1).priority());
        assertTrue(bank.get("1-e", 0).isAudible());
        assertEquals(new ResourceKey("sounds/1-e/synthetic-note-80.wav"), bank.get("1-x", 0).file());
        assertNull(bank.get("1-e", 999));
        assertNull(bank.get("9-x", 1));
        assertTrue(bank.has("underworld"));
        assertNull(bank.get("underworld", 1), "no effect of the play there");
    }
}
