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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.GamepadButton;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.pickup.PickupRegistry;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.panel.Prompt;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryRun;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.theme.SkyColor;
import com.b3dgs.lionheart.view.Earthquake;
import com.b3dgs.lionheart.view.SkyAlternation;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the cheat mode of the original (requirement P13, game-loop.md, "Cheat mode" and "Keys"): its switch in a pause
 * that started while the hero kneeled, and each of its keys once on.
 */
final class PlayCheatsTest
{
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Steps of the start: the hero lands. */
    private static final int LAND = 60;
    /** Steps to kneel. */
    private static final int KNEEL = 10;
    /** Steps of a death and its restart. */
    private static final int RESTART = 200;
    /** Left of the first crystals of 1-1, m (records 9 to 13 of its placement, x 80 to 83). */
    private static final double CRYSTAL_X = 80.0;
    /** Width of the first crystals of 1-1, m. */
    private static final double CRYSTALS_WIDTH = 3.0;
    /** Feet of the flying hero through the first crystals of 1-1, m (their areas from y 57 to 60). */
    private static final double CRYSTAL_Y = 57.5;
    /** Start of the flight to the crystals, left of them, m: out of the view, they are created as he comes. */
    private static final double APPROACH = 24.0;
    /** Move of the flight in a step, m. */
    private static final double FLIGHT_STEP = 0.25;
    /** Steps longer than a stroke. */
    private static final int STROKE = 40;
    /** Precision of a place, meters. */
    private static final double PRECISION = 1.0E-9;
    /** Vertical offsets of the picture after the switch, pixels, Y down: 11 steps of shake, then still. */
    private static final int[] SHAKE =
    {
        3, -3, -3, 2, 2, -2, -2, 1, 1, -1, -1, 0
    };

    /** The play. */
    private StagePlay play;
    /** The actions of the step. */
    private final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
    /** The actions held, by id. */
    private final boolean[] down = new boolean[Actions.LIST.size()];
    /** The actions held in the previous step, by id. */
    private final boolean[] before = new boolean[Actions.LIST.size()];

    /**
     * Create the play of 1-1, the hero landed.
     *
     * @return The play.
     */
    private StagePlay create()
    {
        play = new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             new StageStart(StoryPlayTest.STAGE,
                                            StageStart.NORMAL,
                                            1.0,
                                            LevelProgress.NO_ORDER,
                                            false),
                             Actions.createPlayers(1),
                             PlayTouch.split(SIZE, 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
        steps(LAND);
        return play;
    }

    /**
     * Run a step with the actions held.
     *
     * @return {@code true} if the simulation stepped.
     */
    private boolean step()
    {
        final ActionFrame input = inputs.get(0);
        input.clear();
        for (final Action action : Actions.LIST)
        {
            final int i = action.id();
            input.setDigital(action, down[i], down[i] && !before[i], !down[i] && before[i]);
            before[i] = down[i];
        }
        return play.step(inputs);
    }

    /**
     * Run steps with the actions held.
     *
     * @param count The number of steps.
     */
    private void steps(int count)
    {
        for (int i = 0; i < count; i++)
        {
            step();
        }
    }

    /**
     * Press an action for one step, then release it for one step.
     *
     * @param action The action.
     * @return {@code true} if the step of the press stepped the simulation.
     */
    private boolean tap(Action action)
    {
        down[action.id()] = true;
        final boolean stepped = step();
        down[action.id()] = false;
        step();
        return stepped;
    }

    /**
     * Kneel, pause, hold CTRL and press HELP: the keys that switch the cheat mode.
     */
    private void switchCheats()
    {
        down[Actions.DOWN.id()] = true;
        steps(KNEEL);
        assertTrue(getHero().isKneeling());
        down[Actions.PAUSE.id()] = true;
        step();
        down[Actions.PAUSE.id()] = false;
        down[Actions.DOWN.id()] = false;
        step();
        assertEquals(Prompt.PAUSE, play.getPrompt());
        down[Actions.CONTROL.id()] = true;
        step();
        assertEquals(Prompt.PAUSE, play.getPrompt(), "CTRL does not end the pause of a kneeling hero");
        down[Actions.HELP.id()] = true;
        step();
        down[Actions.HELP.id()] = false;
        down[Actions.CONTROL.id()] = false;
        step();
    }

    /**
     * Get the hero.
     *
     * @return The hero.
     */
    private Hero getHero()
    {
        return play.getHeroes().get(play.getHero(0));
    }

    /**
     * Test the switch: on in a pause of a kneeling hero by CTRL held and HELP, the pause ends and the screen shakes 16
     * steps, the picture moving vertically in the first 11 by the table of the earthquake (game-loop.md, "Cheat mode",
     * checked on {@code cheats.mp4}: 3, -3, -3, 2, 2, -2, -2, 1, 1, -1, -1 pixels); the same keys switch it off.
     */
    @Test
    void testSwitch()
    {
        create();
        assertFalse(play.getCheats().isOn());
        down[Actions.DOWN.id()] = true;
        steps(KNEEL);
        down[Actions.PAUSE.id()] = true;
        step();
        down[Actions.PAUSE.id()] = false;
        down[Actions.CONTROL.id()] = true;
        step();
        down[Actions.HELP.id()] = true;
        step();
        assertTrue(play.getCheats().isOn());
        assertEquals(Prompt.NONE, play.getPrompt());
        assertEquals(Earthquake.START_COUNTER - 1,
                     play.getCamera(0).getEarthquake().getCounter(),
                     "the play goes on in the step that ends the pause");
        final int[] shake = new int[SHAKE.length];
        shake[0] = play.getCamera(0).getEarthquake().getOffsetY();
        down[Actions.HELP.id()] = false;
        down[Actions.CONTROL.id()] = false;
        for (int i = 1; i < shake.length; i++)
        {
            step();
            shake[i] = play.getCamera(0).getEarthquake().getOffsetY();
        }
        assertArrayEquals(SHAKE, shake, "the shake of cheats.mp4, frames 76 to 86, then still");
        steps(Earthquake.START_COUNTER - shake.length);
        assertEquals(0, play.getCamera(0).getEarthquake().getCounter());

        switchCheats();
        assertFalse(play.getCheats().isOn());
    }

    /**
     * Test the pause of a kneeling hero ended by CTRL released before HELP, and the pause of a standing hero where
     * CTRL and HELP do nothing.
     */
    @Test
    void testNoSwitch()
    {
        create();
        down[Actions.DOWN.id()] = true;
        steps(KNEEL);
        tap(Actions.PAUSE);
        down[Actions.DOWN.id()] = false;
        down[Actions.CONTROL.id()] = true;
        step();
        assertEquals(Prompt.PAUSE, play.getPrompt());
        down[Actions.CONTROL.id()] = false;
        step();
        assertEquals(Prompt.NONE, play.getPrompt(), "CTRL released first ends the pause");
        assertFalse(play.getCheats().isOn());

        steps(KNEEL);
        assertFalse(getHero().isKneeling());
        tap(Actions.PAUSE);
        down[Actions.CONTROL.id()] = true;
        step();
        down[Actions.HELP.id()] = true;
        step();
        down[Actions.CONTROL.id()] = false;
        down[Actions.HELP.id()] = false;
        step();
        assertEquals(Prompt.PAUSE, play.getPrompt());
        assertFalse(play.getCheats().isOn());
    }

    /**
     * Test the keys of the cheat mode while it is off: nothing.
     */
    @Test
    void testKeysOff()
    {
        create();
        tap(Actions.POSE);
        tap(Actions.SOUND_NEXT);
        tap(Actions.STEP_MODE);
        tap(Actions.STAGES.get(2));
        assertFalse(Heroes.isHappy(getHero()));
        assertEquals(0, play.getCheats().getSound());
        assertFalse(play.getCheats().isStepping());
        assertEquals(PlayCheats.NONE, play.getCheats().takeJump());
        assertTrue(tap(Actions.DIE));
        assertFalse(getHero().isDying());
    }

    /**
     * Test the death by D and by a hit: no life lost while on; lost again once off.
     */
    @Test
    void testLivesKept()
    {
        create();
        switchCheats();
        final Stock stock = play.getStock(0);
        final int lives = stock.getLives();
        tap(Actions.DIE);
        assertTrue(getHero().isDying());
        steps(RESTART);
        assertEquals(lives, stock.getLives());
        assertFalse(getHero().isDying());

        switchCheats();
        play.getFights().kill(0);
        assertEquals(lives - 1, stock.getLives());
    }

    /**
     * Test a stage key: the screen black and the play still while held, the stage to load at its release; the keys
     * of no stage: black for 10 steps, the music off, nothing to load.
     */
    @Test
    void testStageKeys()
    {
        create();
        switchCheats();
        down[Actions.STAGES.get(2).id()] = true;
        assertFalse(step());
        assertTrue(play.isBlack());
        assertFalse(step());
        down[Actions.STAGES.get(2).id()] = false;
        assertFalse(step());
        assertEquals(2, play.getCheats().takeJump());
        assertEquals(PlayCheats.NONE, play.getCheats().takeJump());
        assertEquals("1-2", play.getCheats().getStages().get(2));
        assertEquals("8-1", play.getCheats().getStages().get(Actions.STAGE_COUNT - 1));

        play.setCheats(play.getCheats());
        assertFalse(play.isBlack());
        down[Actions.NO_STAGE.id()] = true;
        assertFalse(step());
        down[Actions.NO_STAGE.id()] = false;
        assertTrue(step());
        assertEquals(PlayCheats.NONE, play.getCheats().takeJump());
        assertTrue(play.getCheats().isMusicOff());
        for (int i = 1; i < StagePlay.BLACK_STEPS; i++)
        {
            assertTrue(play.isBlack());
            assertTrue(step());
        }
        assertFalse(play.isBlack());
    }

    /**
     * Test the pose of the key 5: the pose of the victory for 100 steps, then the extro.
     */
    @Test
    void testPose()
    {
        create();
        switchCheats();
        down[Actions.POSE.id()] = true;
        step();
        down[Actions.POSE.id()] = false;
        assertTrue(Heroes.isHappy(getHero()));
        for (int i = 1; i < PlayCheats.POSE_STEPS; i++)
        {
            assertFalse(play.getCheats().isExtro(), "step " + i);
            step();
        }
        assertTrue(play.getCheats().isExtro());
    }

    /**
     * Test the test sound: its number by cursor up and down, from 0, played by S.
     */
    @Test
    void testSound()
    {
        create();
        switchCheats();
        tap(Actions.SOUND_PREVIOUS);
        assertEquals(0, play.getCheats().getSound());
        tap(Actions.SOUND_NEXT);
        tap(Actions.SOUND_NEXT);
        tap(Actions.SOUND_NEXT);
        tap(Actions.SOUND_PREVIOUS);
        assertEquals(2, play.getCheats().getSound());
        down[Actions.SOUND_TEST.id()] = true;
        step();
        assertTrue(play.getLog().isHeard(2));
        down[Actions.SOUND_TEST.id()] = false;
        step();
        assertFalse(play.getLog().isHeard(2));
    }

    /**
     * Test the flight: CTRL starts it, the moves of the mouse move the hero, signed bytes, his rules do not run, and
     * between two steps he is drawn from his place before the move to the new one, as the camera moves; CTRL again ends
     * it.
     */
    @Test
    void testFlight()
    {
        create();
        switchCheats();
        tap(Actions.CONTROL);
        assertTrue(play.getCheats().getFlight().isFlying(0));
        assertTrue(getHero().getSteed().isCheatFlight());
        final Transformable place = play.getPlace(0);
        play.getCheats().getFlight().setPointer(0, 100.0, 100.0);
        step();
        final double x = place.getX();
        final double y = place.getY();
        play.getCheats().getFlight().setPointer(0, 110.0, 80.0);
        step();
        assertEquals(x + Scale.toMeters(10.0), place.getX(), PRECISION);
        assertEquals(y + Scale.toMeters(20.0), place.getY(), PRECISION);
        assertEquals(x, place.getPreviousX(), PRECISION, "drawn from the place before the move, as the camera");
        assertEquals(y, place.getPreviousY(), PRECISION);
        play.getCheats().getFlight().setPointer(0, 400.0, 80.0);
        step();
        assertEquals(x + Scale.toMeters(10.0 + CheatFlight.POINTER_MAX), place.getX(), PRECISION);
        step();
        assertEquals(x + Scale.toMeters(10.0 + CheatFlight.POINTER_MAX), place.getX(), PRECISION, "still mouse");

        final double held = place.getX();
        play.getCheats().getFlight().setMotion(0, 0.4, 0.0);
        step();
        assertEquals(held, place.getX(), PRECISION, "the mouse held: less than half a pixel kept");
        play.getCheats().getFlight().setMotion(0, 0.4, -3.0);
        step();
        assertEquals(held + Scale.toMeters(1.0), place.getX(), PRECISION, "the parts of a pixel added");
        play.getCheats().getFlight().setPointer(0, 0.0, 0.0);
        step();
        assertEquals(held + Scale.toMeters(1.0), place.getX(), PRECISION, "the mouse released: no jump");

        tap(Actions.CONTROL);
        assertFalse(play.getCheats().getFlight().isFlying(0));
        assertFalse(getHero().getSteed().isCheatFlight());
    }

    /**
     * Run a step with a key of the keyboard held or released, read with the default bindings.
     *
     * @param state The input.
     * @param key The key.
     * @param held {@code true} to hold it.
     */
    private void step(InputState state, int key, boolean held)
    {
        if (held)
        {
            state.press(key);
        }
        else
        {
            state.release(key);
        }
        state.advance();
        inputs.get(0).clear();
        state.capture(inputs.get(0));
        play.step(inputs);
    }

    /**
     * Test the default keys once the mode is on: the left control key switches the flight and starts no stroke, the
     * right one strikes and starts no flight.
     */
    @Test
    void testKeysOfFlightAndStroke()
    {
        create();
        switchCheats();
        final InputState state = new InputState(Actions.createDefaultBindings());

        step(state, Key.CONTROL_RIGHT, true);
        assertFalse(play.getCheats().getFlight().isFlying(0), "no flight");
        boolean struck = false;
        for (int i = 0; i < STROKE; i++)
        {
            step(state, Key.CONTROL_RIGHT, true);
            struck |= play.getFights().get(0).getCounter() != 0 || play.getFights().get(0).getType() != 0;
        }
        assertTrue(struck, "a stroke");
        step(state, Key.CONTROL_RIGHT, false);
        for (int i = 0; i < STROKE; i++)
        {
            step(state, Key.CONTROL_RIGHT, false);
        }

        step(state, Key.CONTROL_LEFT, true);
        assertTrue(play.getCheats().getFlight().isFlying(0), "the flight");
        for (int i = 0; i < STROKE; i++)
        {
            step(state, Key.CONTROL_LEFT, true);
            assertEquals(0, play.getFights().get(0).getType(), "no stroke");
            assertEquals(0, play.getFights().get(0).getCounter(), "no stroke");
        }
    }

    /**
     * Hold or release a key given to the stroke and to the control of the cheat mode, both on it.
     *
     * @param held {@code true} to hold it.
     */
    private void holdControl(boolean held)
    {
        down[Actions.CONTROL.id()] = held;
        down[Actions.ATTACK.id()] = held;
    }

    /**
     * Tell if the hero does not draw his sword nor strike in a number of steps.
     *
     * @param count The number of steps.
     * @return {@code true} if no step counts the button of the stroke.
     */
    private boolean isStill(int count)
    {
        boolean still = true;
        for (int i = 0; i < count; i++)
        {
            step();
            still &= play.getFights().get(0).getType() == 0 && play.getFights().get(0).getCounter() == 0;
        }
        return still;
    }

    /**
     * Test that the control key only switches (owner): in the pause the mode, on the play the flight, on and off, long
     * or short, no stroke comes from its press, during it nor after it; its next press strikes when it does not switch.
     */
    @Test
    void testSwitchStartsNoStroke()
    {
        create();
        down[Actions.DOWN.id()] = true;
        steps(KNEEL);
        tap(Actions.PAUSE);
        holdControl(true);
        step();
        down[Actions.HELP.id()] = true;
        step();
        assertTrue(play.getCheats().isOn());
        down[Actions.HELP.id()] = false;
        assertTrue(isStill(STROKE), "the switch of the mode, the key held");
        holdControl(false);
        down[Actions.DOWN.id()] = false;
        assertTrue(isStill(STROKE));

        for (final int held : new int[] { 1, STROKE })
        {
            holdControl(true);
            assertTrue(isStill(held), "the switch of the flight on");
            assertTrue(play.getCheats().getFlight().isFlying(0));
            holdControl(false);
            assertTrue(isStill(STROKE));
            holdControl(true);
            assertTrue(isStill(held), "the switch of the flight off");
            assertFalse(play.getCheats().getFlight().isFlying(0));
            holdControl(false);
            assertTrue(isStill(LAND));
        }

        down[Actions.ATTACK.id()] = true;
        assertFalse(isStill(STROKE), "a stroke on a key that does not switch");
    }

    /**
     * Test that a hero takes no pickup while flying by the mouse (owner, 2026-12-21): the flight ends the step of the
     * hero before his contacts (game-loop.md, "Each frame", the hero step, 3; collisions.md, "Each frame", point 7); once the
     * flight ended on a crystal of 1-1 he takes it, the mode still on (owner, 2026-12-21: pickup off only while
     * flying).
     */
    @Test
    void testFlightTakesNoPickup()
    {
        create();
        switchCheats();
        tap(Actions.CONTROL);
        assertTrue(play.getCheats().getFlight().isFlying(0));
        final Transformable place = play.getPlace(0);
        final int crystals = play.getStock(0).getCrystals();
        for (double x = CRYSTAL_X - APPROACH; x < CRYSTAL_X + CRYSTALS_WIDTH; x += FLIGHT_STEP)
        {
            place.setPosition(x, CRYSTAL_Y);
            place.setPreviousPosition(x, CRYSTAL_Y);
            step();
        }
        assertEquals(crystals, play.getStock(0).getCrystals(), "no pickup in the flight");
        final Actors actors = play.getActors();
        long crystal = World.NO_OBJECT;
        for (int i = 0; i < actors.getCount() && crystal == World.NO_OBJECT; i++)
        {
            final long id = actors.getOrdered(i);
            if (play.getSimulation().getWorld().isAlive(id) && actors.get(id).getType() == PickupRegistry.CRYSTAL)
            {
                crystal = id;
            }
        }
        assertNotEquals(World.NO_OBJECT, crystal, "the crystals flown through are still there");

        final double x = actors.getCenterX(crystal);
        final double y = actors.getBottom(crystal) - Scale.toMeters(8.0);
        place.setPosition(x, y);
        place.setPreviousPosition(x, y);
        tap(Actions.CONTROL);
        assertFalse(play.getCheats().getFlight().isFlying(0));
        assertTrue(play.getCheats().isOn());
        assertTrue(play.getStock(0).getCrystals() > crystals, "the pickup in the cheat mode without the flight");
    }

    /**
     * Test that a hero flying by the mouse does not end the stage in its exit (owner, 2026-12-24: as the other
     * contacts, the places of the level are off while flying); once the flight ended there, he ends it.
     */
    @Test
    void testFlightMeetsNoExit()
    {
        create();
        switchCheats();
        tap(Actions.CONTROL);
        assertTrue(play.getCheats().getFlight().isFlying(0));
        final LevelExit exit = findExit();
        final double x = exit.area().x() + exit.area().width() / 2.0;
        final double y = exit.area().y() + Scale.toMeters(1.0);
        final Transformable place = play.getPlace(0);
        place.setPosition(x, y);
        place.setPreviousPosition(x, y);
        steps(LAND);
        assertNull(play.getProgress().getExit(), "no exit while flying");

        down[Actions.CONTROL.id()] = true;
        step();
        down[Actions.CONTROL.id()] = false;
        assertFalse(play.getCheats().getFlight().isFlying(0));
        step();
        assertNotNull(play.getProgress().getExit(), "the exit once the flight ended");
    }

    /**
     * Find the first exit of the level played.
     *
     * @return The exit.
     */
    private LevelExit findExit()
    {
        for (final LevelLayer layer : play.getStage().getLevel().layers())
        {
            if (layer instanceof final ObjectLayer objects && !objects.exits().isEmpty())
            {
                return objects.exits().get(0);
            }
        }
        throw new AssertionError("No exit");
    }

    /**
     * Test that the HELP of the switch is not also the HELP of the second button (owner, 2026-12-21: the switch
     * sometimes disabled the jump by up): the stick up still jumps after the mode is switched on, then off and on
     * again.
     */
    @Test
    void testSwitchKeepsJumpWithUp()
    {
        create();
        final boolean withUp = getHero().getStick().isJumpWithUp();
        switchCheats();
        assertTrue(play.getCheats().isOn());
        assertEquals(withUp, getHero().getStick().isJumpWithUp(), "on");
        switchCheats();
        assertFalse(play.getCheats().isOn());
        assertEquals(withUp, getHero().getStick().isJumpWithUp(), "off");
        switchCheats();
        assertTrue(play.getCheats().isOn());
        assertEquals(withUp, getHero().getStick().isJumpWithUp(), "on again");
        tap(Actions.HELP);
        assertNotEquals(withUp, getHero().getStick().isJumpWithUp(), "HELP once on still switches the second button");
    }

    /**
     * Test HELP once on: the jump on a second button switched; Return: the earthquake; M: the music off and on.
     */
    @Test
    void testSwitches()
    {
        create();
        switchCheats();
        final boolean withUp = getHero().getStick().isJumpWithUp();
        tap(Actions.HELP);
        assertNotEquals(withUp, getHero().getStick().isJumpWithUp());
        tap(Actions.HELP);
        assertEquals(withUp, getHero().getStick().isJumpWithUp());

        steps(Earthquake.START_COUNTER);
        down[Actions.QUAKE.id()] = true;
        step();
        down[Actions.QUAKE.id()] = false;
        assertEquals(Earthquake.START_COUNTER - 1, play.getCamera(0).getEarthquake().getCounter());

        tap(Actions.MUSIC);
        assertTrue(play.getCheats().isMusicOff());
        tap(Actions.MUSIC);
        assertFalse(play.getCheats().isMusicOff());
    }

    /**
     * Test the key I (game-loop.md, "Keys", column "Always"; camera-display.md, "Sky and key I"): without the cheat mode it
     * stops the alternation of the sky of 1-1, and starts it again; not during a pause; a load sets it again.
     */
    @Test
    void testSky()
    {
        try (DrawnStage stage = new DrawnStage("1-1", SIZE, services -> services))
        {
            play = stage.getPlay();
            final SkyAlternation sky = stage.getDrawing().getPicture(0).getAlternation();
            stage.step(1);
            assertFalse(play.getCheats().isOn());
            assertTrue(sky.isAlternating());

            stage.getInput().setDigital(Actions.SKY, true, true, false);
            stage.step(1);
            assertFalse(sky.isAlternating());
            assertEquals(SkyColor.FIRST, sky.getShown(false), "the first colour, not the mean");
            stage.getInput().setDigital(Actions.SKY, true, false, false);
            stage.step(2);
            assertFalse(sky.isAlternating(), "a key held switches once");

            stage.getInput().setDigital(Actions.SKY, true, true, false);
            stage.step(1);
            assertTrue(sky.isAlternating());
            stage.step(1);
            assertFalse(sky.isAlternating());

            stage.getInput().clear();
            stage.getInput().setDigital(Actions.PAUSE, true, true, false);
            stage.step(1);
            assertEquals(Prompt.PAUSE, play.getPrompt());
            stage.getInput().clear();
            stage.getInput().setDigital(Actions.SKY, true, true, false);
            stage.step(1);
            assertTrue(play.getCheats().isSkySwitched(), "not read during the pause");

            play.getCheats().start(play, play.getCheats().getStages());
            assertFalse(play.getCheats().isSkySwitched(), "a load sets it again");
        }
    }

    /**
     * Test the key I in a stage whose sky does not alternate, 1-2: it starts the alternation.
     */
    @Test
    void testSkyStarted()
    {
        try (DrawnStage stage = new DrawnStage("1-2", SIZE, services -> services))
        {
            final SkyAlternation sky = stage.getDrawing().getPicture(0).getAlternation();
            stage.step(1);
            assertFalse(sky.isAlternating());
            stage.getInput().setDigital(Actions.SKY, true, true, false);
            stage.step(1);
            assertTrue(sky.isAlternating());
        }
    }

    /**
     * Test the single step: the right button switches it, each step then waits for a click of the left button.
     */
    @Test
    void testSingleStep()
    {
        create();
        switchCheats();
        tap(Actions.STEP_MODE);
        assertTrue(play.getCheats().isStepping());
        assertFalse(step());
        assertFalse(step());
        down[Actions.STEP.id()] = true;
        assertFalse(step());
        down[Actions.STEP.id()] = false;
        assertTrue(step());
        assertFalse(step());
        tap(Actions.STEP_MODE);
        assertFalse(play.getCheats().isStepping());
        assertTrue(step());
    }

    /**
     * Test the default bindings of the keys of the cheat mode: the keys of the original, HELP on Page Down.
     */
    @Test
    void testBindings()
    {
        final Bindings bindings = Actions.createDefaultBindings();
        assertArrayEquals(new int[] { Key.PAGE_DOWN }, bindings.getCodes(Actions.HELP));
        assertArrayEquals(new int[] { Key.CONTROL_LEFT }, bindings.getCodes(Actions.CONTROL));
        assertArrayEquals(new int[] { Key.CONTROL_RIGHT, GamepadButton.X },
                          bindings.getCodes(Actions.ATTACK));
        assertArrayEquals(new int[] { Key.DIGIT_5 }, bindings.getCodes(Actions.POSE));
        assertArrayEquals(new int[] { Key.F1 }, bindings.getCodes(Actions.STAGES.get(0)));
        assertArrayEquals(new int[] { Key.F10 }, bindings.getCodes(Actions.STAGES.get(9)));
        assertArrayEquals(new int[] { Key.DIGIT_4 }, bindings.getCodes(Actions.STAGES.get(13)));
        assertEquals(4, bindings.getCodes(Actions.NO_STAGE).length);
        assertArrayEquals(new int[] { Key.I }, bindings.getCodes(Actions.SKY));
        assertArrayEquals(new int[] { Key.ENTER }, bindings.getCodes(Actions.QUAKE));
        assertArrayEquals(new int[] { PointerButton.RIGHT }, bindings.getCodes(Actions.STEP_MODE));
        assertArrayEquals(new int[] { PointerButton.LEFT }, bindings.getCodes(Actions.STEP));
        for (int i = 0; i < Actions.LIST.size(); i++)
        {
            assertEquals(i, Actions.LIST.get(i).id());
        }
    }

    /**
     * Test the jump of a game of the story: the stage from its start, the stock kept by the caller; an unknown stage
     * throws.
     */
    @Test
    void testStoryJump()
    {
        final StoryFile story = StoryFile.load(RESOURCES, PlaySetup.ORIGINAL_STORY.story());
        final DifficultyFile difficulty = DifficultyFile.load(RESOURCES, PlaySetup.ORIGINAL_STORY.difficulty());
        final StoryRun run = StoryRun.resume(story, difficulty, "1-1", 2, new Stock(4, 4, 2, 1), 3, 3, 0L);
        assertEquals(Actions.STAGE_COUNT, story.cheats().size());
        for (final String id : story.cheats())
        {
            run.jump(id);
            assertEquals(id, run.getStage().id());
            assertEquals(LevelProgress.NO_ORDER, run.getCheckpoint());
        }
        assertThrows(IllegalArgumentException.class, () -> run.jump("9-9"));
    }

    /**
     * Test the jump in the scene of a stage alone: the stage of the key loads, the cheat mode stays on.
     */
    @Test
    void testSceneJump()
    {
        final PlayServices services = new PlayServices(RESOURCES,
                                                       new RecordingBackend(),
                                                       Strings.load(RESOURCES, Strings.REFERENCE),
                                                       AudioSetup.createSilent(RESOURCES),
                                                       () -> {},
                                                       null,
                                                       false);
        final PlayScene scene = new PlayScene(new CommandBuffer(SIZE.width(), SIZE.height(), Game.COMMAND_CAPACITY),
                                              SIZE,
                                              Actions.createPlayers(1),
                                              services,
                                              PlaySetup.TEST);
        scene.enter();
        play = scene.getPlay();
        play.getCheats().toggle(play);
        down[Actions.STAGES.get(2).id()] = true;
        sceneStep(scene);
        down[Actions.STAGES.get(2).id()] = false;
        sceneStep(scene);
        assertEquals(2, scene.getLoads());
        assertEquals(StageFile.load(RESOURCES, new ResourceKey("worlds/world-1/levels/1-2/stage.json")).level(),
                     scene.getPlay().getStage().getFile().level());
        assertTrue(scene.getPlay().getCheats().isOn());
        assertFalse(scene.getPlay().isBlack() && scene.getPlay().getCheats().isBlack());
        scene.exit();
    }

    /**
     * Run a step of the scene with the actions held.
     *
     * @param scene The scene.
     */
    private void sceneStep(PlayScene scene)
    {
        final ActionFrame input = inputs.get(0);
        input.clear();
        for (final Action action : Actions.LIST)
        {
            final int i = action.id();
            input.setDigital(action, down[i], down[i] && !before[i], !down[i] && before[i]);
            before[i] = down[i];
        }
        scene.step(inputs);
    }
}
