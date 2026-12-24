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

import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.panel.Prompt;

/**
 * The cheat mode of the original (requirement P13, docs/reference/specs/game-loop.md, "Cheat mode" and "Keys"), one
 * per play of the game, kept from a stage to the next.
 *
 * <p>
 * It is switched on and off in a pause that started while a hero kneeled: {@link Actions#CONTROL} held, then
 * {@link Actions#HELP}; the pause ends, and the screen shakes 16 steps, the picture moving in the first 11 (checked on
 * the recording {@code cheats.mp4}). Releasing {@link Actions#CONTROL} first ends the pause. Once on, no life is lost
 * and its keys work: the stages (the screen black and the music stopped while the key is held, the stage loaded at its
 * release by the scene, the stock kept; the story names the stages, {@code StoryFile.cheats}), the keys of no stage
 * (the screen black for 10 steps, the music off until the next load), the pose of 100 steps then the extro, the test
 * sound, the flight by the mouse, the jump on a second button, the earthquake, the death without a life lost, the music
 * off and on from its beginning, and the single step.
 *
 * <p>
 * The key of the alternating sky ({@link Actions#SKY}, the key I) works without the mode too, until the next load.
 *
 * <p>
 * Left out, as they do nothing in the shipped game or show nothing of the play: the white flashes of Space, the value
 * display of the keypad Enter, the switches of the keypad Del and X.
 */
final class PlayCheats
{
    /** Steps of the pose of the key 5 before the extro. */
    static final int POSE_STEPS = 100;
    /** No stage asked. */
    static final int NONE = -1;
    /** The keys 6 to 9: a stage that does not exist. */
    static final int NO_STAGE = Actions.STAGE_COUNT;
    /** Largest move of the mouse in a step, pixels (the counters are signed bytes). */
    static final int POINTER_MAX = 127;
    /** Smallest move of the mouse in a step, pixels. */
    static final int POINTER_MIN = -128;

    /** Flying by the mouse, by player. */
    private final boolean[] flying;
    /** Last place of the mouse, by player, pixels, {@link Double#NaN} for none. */
    private final double[] pointerX;
    /** Last place of the mouse, by player, pixels, y down, {@link Double#NaN} for none. */
    private final double[] pointerY;
    /** Part of a pixel of the motions of the mouse held not moved yet, by player, pixels. */
    private final double[] restX;
    /** Part of a pixel of the motions of the mouse held not moved yet, by player, pixels, y down. */
    private final double[] restY;
    /** Move of the mouse in the last step, by player, pixels. */
    private final int[] moveX;
    /** Move of the mouse in the last step, by player, pixels, y down. */
    private final int[] moveY;
    /** Place of a flying hero before the move of this step, by player, m: the start of his drawing between steps. */
    private final double[] fromX;
    /** Place of a flying hero before the move of this step, by player, m, y up. */
    private final double[] fromY;
    /** The ids of the stages of the keys F1 to F10 then 1 to 4, in the story played. */
    private List<String> stages = List.of();
    /** The cheat mode is on. */
    private boolean on;
    /** The pause shown started while a hero kneeled. */
    private boolean kneeling;
    /** The mode was switched in this step: its keys are not read before the next step. */
    private boolean switched;
    /** The number of the test sound. */
    private int sound;
    /** The single step is on. */
    private boolean stepping;
    /** The music is off. */
    private boolean musicOff;
    /** The alternation of the sky is switched: stopped where the stage has it, started where it does not. */
    private boolean skySwitched;
    /** The stage whose key is held, {@link #NONE} for none. */
    private int held = NONE;
    /** The stage to load, {@link #NONE} for none. */
    private int jump = NONE;
    /** The screen is black and the sound stopped, from a stage key to the load. */
    private boolean blackout;
    /** Steps of the pose left, 0 for none. */
    private int pose;
    /** The pose is over: the extro is wanted. */
    private boolean extro;

    /**
     * Create the cheat mode of a play, off.
     *
     * @param players The number of players.
     */
    PlayCheats(int players)
    {
        super();

        flying = new boolean[players];
        pointerX = new double[players];
        pointerY = new double[players];
        restX = new double[players];
        restY = new double[players];
        moveX = new int[players];
        moveY = new int[players];
        fromX = new double[players];
        fromY = new double[players];
        Arrays.fill(fromX, Double.NaN);
        Arrays.fill(fromY, Double.NaN);
        Arrays.fill(pointerX, Double.NaN);
        Arrays.fill(pointerY, Double.NaN);
    }

    /**
     * Create the cheat mode of a play, off.
     * 
     * @param players The number of players.
     * @return The cheat mode.
     */
    static PlayCheats create(int players)
    {
        return new PlayCheats(players);
    }

    /**
     * Start with the play of a new stage: the mode and its test sound, single step and music state go on; the flight,
     * the keys held, the switch of the sky, the pose and the black screen end. The lives are kept while the mode is on.
     *
     * @param play The play of the stage.
     */
    void start(StagePlay play)
    {
        stages = play.getCheatStages();
        Arrays.fill(flying, false);
        held = NONE;
        jump = NONE;
        blackout = false;
        pose = 0;
        extro = false;
        kneeling = false;
        musicOff = false;
        skySwitched = false;
        switched = false;
        play.getFights().setLivesKept(on);
    }

    /**
     * Read the pause: remember if a hero kneeled when it started; in such a pause, {@link Actions#CONTROL} held and
     * {@link Actions#HELP} switch the mode, and {@link Actions#CONTROL} released first ends the pause.
     *
     * @param play The play.
     * @param inputs The actions of each player in this step.
     * @param before The prompt before this step.
     * @param now The prompt after the actions of this step.
     * @return {@code true} if the pause must end.
     */
    boolean pause(StagePlay play, List<ActionFrame> inputs, Prompt before, Prompt now)
    {
        boolean end = false;
        if (now != Prompt.PAUSE)
        {
            kneeling = false;
        }
        else if (before != Prompt.PAUSE)
        {
            kneeling = isKneeling(play);
        }
        else if (kneeling)
        {
            for (final ActionFrame input : inputs)
            {
                if (!end && input.isDown(Actions.CONTROL) && input.wasPressed(Actions.HELP))
                {
                    toggle(play);
                    switched = true;
                    end = true;
                }
                else if (input.wasReleased(Actions.CONTROL))
                {
                    end = true;
                }
            }
        }
        return end;
    }

    /**
     * Tell whether a hero kneels.
     *
     * @param play The play.
     * @return {@code true} if one kneels.
     */
    private static boolean isKneeling(StagePlay play)
    {
        boolean kneels = false;
        for (int player = 0; player < play.getPlayerCount(); player++)
        {
            final Hero hero = getHero(play, player);
            kneels |= hero != null && hero.isKneeling();
        }
        return kneels;
    }

    /**
     * Switch the mode on or off: the screen shakes, the lives are kept or lost again; off, the flight and the single
     * step end.
     *
     * @param play The play.
     */
    void toggle(StagePlay play)
    {
        on = !on;
        quake(play);
        play.getFights().setLivesKept(on);
        if (!on)
        {
            for (int player = 0; player < flying.length; player++)
            {
                fly(play, player, false);
            }
            stepping = false;
        }
    }

    /**
     * Read the key of the sky, then the keys of the mode, in a step without prompt; the latter not in the step whose
     * pause switched it: its HELP is the key of the switch, not the one of the second button (owner, 2026-12-21: the
     * switch disabled the jump by up).
     *
     * @param play The play.
     * @param inputs The actions of each player in this step.
     * @return {@code true} if the step must wait: a stage key held, a stage to load, the single step without click.
     */
    boolean step(StagePlay play, List<ActionFrame> inputs)
    {
        final boolean wait;
        readSky(inputs);
        if (!on || switched)
        {
            wait = false;
        }
        else if (jump != NONE)
        {
            wait = true;
        }
        else if (held != NONE)
        {
            wait = waitRelease(play, inputs);
        }
        else
        {
            wait = readInputs(play, inputs);
        }
        switched = false;
        return wait;
    }

    /**
     * Read the key that switches the alternation of the sky, with or without the mode; not while a stage key is held or
     * its stage loads, where the original only waits.
     * 
     * @param inputs The actions of each player in this step.
     */
    private void readSky(List<ActionFrame> inputs)
    {
        for (final ActionFrame input : inputs)
        {
            if (held == NONE && jump == NONE && input.wasPressed(Actions.SKY))
            {
                skySwitched = !skySwitched;
            }
        }
    }

    /**
     * Read the keys of each player, then move the flying heroes.
     * 
     * @param play The play.
     * @param inputs The actions of each player in this step.
     * @return {@code true} if the step must wait: a stage key pressed, the single step without click.
     */
    private boolean readInputs(StagePlay play, List<ActionFrame> inputs)
    {
        boolean wait = stepping;
        for (int player = 0; player < inputs.size(); player++)
        {
            final ActionFrame input = inputs.get(player);
            readStage(play, input);
            readKeys(play, player, input);
            readSound(play, player, input);
            if (input.wasReleased(Actions.STEP) || input.wasPressed(Actions.BACK))
            {
                wait = false;
            }
        }
        if (held == NONE)
        {
            for (int player = 0; player < inputs.size(); player++)
            {
                move(play, player);
            }
        }
        return wait || held != NONE;
    }

    /**
     * Read the stage keys: the screen black and the music stopped at once. A key the story names no stage for does
     * nothing.
     *
     * @param play The play.
     * @param input The actions of a player.
     */
    private void readStage(StagePlay play, ActionFrame input)
    {
        for (int i = 0; i < stages.size() && held == NONE; i++)
        {
            if (input.wasPressed(Actions.STAGES.get(i)))
            {
                held = i;
            }
        }
        if (held == NONE && input.wasPressed(Actions.NO_STAGE))
        {
            held = NO_STAGE;
        }
        if (held != NONE)
        {
            blackout = true;
            play.getMusic().stop();
        }
    }

    /**
     * Wait until the stage key is released: then the stage is to load, or for the keys of no stage, the screen comes
     * back after its black steps and the music stays off.
     *
     * @param play The play.
     * @param inputs The actions of each player in this step.
     * @return {@code true} while the step waits.
     */
    private boolean waitRelease(StagePlay play, List<ActionFrame> inputs)
    {
        final Action action = held == NO_STAGE ? Actions.NO_STAGE : Actions.STAGES.get(held);
        boolean down = false;
        for (final ActionFrame input : inputs)
        {
            down |= input.isDown(action);
        }
        if (!down && held == NO_STAGE)
        {
            blackout = false;
            musicOff = true;
            play.blacken();
            held = NONE;
        }
        else if (!down)
        {
            jump = held;
            held = NONE;
        }
        return held != NONE || jump != NONE;
    }

    /**
     * Read the keys of the pose, the flight and the second button, then the switches.
     *
     * @param play The play.
     * @param player The index of the player.
     * @param input The actions of the player.
     */
    private void readKeys(StagePlay play, int player, ActionFrame input)
    {
        if (input.wasPressed(Actions.POSE) && pose == 0 && !extro)
        {
            startPose(play);
        }
        if (input.wasPressed(Actions.CONTROL))
        {
            fly(play, player, !flying[player]);
        }
        if (input.wasPressed(Actions.HELP))
        {
            final Hero hero = getHero(play, player);
            if (hero != null)
            {
                hero.getStick().setJumpWithUp(!hero.getStick().isJumpWithUp());
            }
        }
        readSwitches(play, player, input);
    }

    /**
     * Read the keys of the earthquake, the death, the music and the single step.
     * 
     * @param play The play.
     * @param player The index of the player.
     * @param input The actions of the player.
     */
    private void readSwitches(StagePlay play, int player, ActionFrame input)
    {
        if (input.wasPressed(Actions.QUAKE))
        {
            quake(play);
        }
        if (input.wasPressed(Actions.DIE))
        {
            play.getFights().kill(player);
        }
        if (input.wasPressed(Actions.MUSIC))
        {
            switchMusic(play);
        }
        if (input.wasPressed(Actions.STEP_MODE))
        {
            stepping = !stepping;
        }
    }

    /**
     * Read the keys of the test sound: its number minus 1, plus 1, and played at the hero.
     *
     * @param play The play.
     * @param player The index of the player.
     * @param input The actions of the player.
     */
    private void readSound(StagePlay play, int player, ActionFrame input)
    {
        if (input.wasPressed(Actions.SOUND_PREVIOUS))
        {
            sound = Math.max(0, sound - 1);
        }
        if (input.wasPressed(Actions.SOUND_NEXT))
        {
            sound = Math.min(StagePlay.EFFECTS - 1, sound + 1);
        }
        if (input.wasPressed(Actions.SOUND_TEST))
        {
            final Transformable place = play.getPlace(player);
            play.getSimulation().getEvents().sound(sound, place.getX(), place.getY());
        }
    }

    /**
     * Start the pose of the victory of every hero.
     *
     * @param play The play.
     */
    private void startPose(StagePlay play)
    {
        pose = POSE_STEPS;
        for (int player = 0; player < play.getPlayerCount(); player++)
        {
            final Hero hero = getHero(play, player);
            if (hero != null)
            {
                Heroes.setHappy(hero, true);
            }
        }
    }

    /**
     * Switch the music off, or on again from its beginning.
     *
     * @param play The play.
     */
    private void switchMusic(StagePlay play)
    {
        musicOff = !musicOff;
        if (musicOff)
        {
            play.getMusic().stop();
        }
        else
        {
            play.getMusic().play();
        }
    }

    /**
     * Start or end the flight of the hero of a player.
     *
     * @param play The play.
     * @param player The index of the player.
     * @param flight {@code true} to fly by the mouse.
     */
    private void fly(StagePlay play, int player, boolean flight)
    {
        flying[player] = flight;
        moveX[player] = 0;
        moveY[player] = 0;
        final Hero hero = getHero(play, player);
        if (hero != null)
        {
            hero.getSteed().setCheatFlight(flight);
        }
    }

    /**
     * Move a flying hero by the move of the mouse.
     *
     * @param play The play.
     * @param player The index of the player.
     */
    private void move(StagePlay play, int player)
    {
        if (flying[player])
        {
            final Transformable place = play.getPlace(player);
            fromX[player] = place.getX();
            fromY[player] = place.getY();
            final double x = fromX[player] + Scale.toMeters(moveX[player]);
            final double y = fromY[player] - Scale.toMeters(moveY[player]);
            place.setPosition(x, y);
            place.setPreviousPosition(x, y);
        }
        moveX[player] = 0;
        moveY[player] = 0;
    }

    /**
     * Shake the screen of each player.
     *
     * @param play The play.
     */
    private static void quake(StagePlay play)
    {
        for (int player = 0; player < play.getPlayerCount(); player++)
        {
            play.getCamera(player).startEarthquake();
        }
    }

    /**
     * Get the hero of a player.
     *
     * @param play The play.
     * @param player The index of the player.
     * @return The hero, {@code null} for none.
     */
    private static Hero getHero(StagePlay play, int player)
    {
        final long id = play.getHero(player);
        if (id == World.NO_OBJECT || !play.getHeroes().getStorage().has(id))
        {
            return null;
        }
        return play.getHeroes().get(id);
    }

    /**
     * Give each flying hero, after the step of the simulation, his place before the move of the mouse as his previous
     * place: the step starts from the place moved to, so that the collision sees no move, then the drawing between two
     * steps goes from the old place to the new one, as the camera does, instead of showing the hero ahead of the
     * scenery by the move of the step.
     *
     * @param play The play.
     */
    void moved(StagePlay play)
    {
        for (int player = 0; player < flying.length; player++)
        {
            if (flying[player] && !Double.isNaN(fromX[player]))
            {
                play.getPlace(player).setPreviousPosition(fromX[player], fromY[player]);
            }
            fromX[player] = Double.NaN;
            fromY[player] = Double.NaN;
        }
    }

    /**
     * Count a step that ran: the pose, then the extro.
     */
    void stepped()
    {
        if (pose > 0)
        {
            pose--;
            extro = pose == 0;
        }
    }

    /**
     * Set the place of the mouse of a player in this step: its move since the last step, signed bytes, moves a flying
     * hero.
     *
     * @param player The index of the player.
     * @param x The horizontal place, pixels of the frame.
     * @param y The vertical place, pixels of the frame, y down.
     */
    void setPointer(int player, double x, double y)
    {
        restX[player] = 0.0;
        restY[player] = 0.0;
        if (!Double.isNaN(pointerX[player]))
        {
            moveX[player] = clamp(Math.round(x - pointerX[player]));
            moveY[player] = clamp(Math.round(y - pointerY[player]));
        }
        pointerX[player] = x;
        pointerY[player] = y;
    }

    /**
     * Set the motion of the mouse held in the window of a player in this step ({@link PlayPointer}): it moves a flying
     * hero by whole pixels, signed bytes, the parts of a pixel kept for the next step. The place of the mouse is
     * forgotten: the next {@link #setPointer(int, double, double)} moves nothing.
     *
     * @param player The index of the player.
     * @param x The horizontal motion, pixels of the frame.
     * @param y The vertical motion, pixels of the frame, y down.
     */
    void setMotion(int player, double x, double y)
    {
        final long whole = Math.round(restX[player] + x);
        final long wholeY = Math.round(restY[player] + y);
        restX[player] += x - whole;
        restY[player] += y - wholeY;
        moveX[player] = clamp(whole);
        moveY[player] = clamp(wholeY);
        pointerX[player] = Double.NaN;
        pointerY[player] = Double.NaN;
    }

    /**
     * Keep a move of the mouse in a signed byte.
     *
     * @param move The move, pixels.
     * @return The move kept, pixels.
     */
    private static int clamp(long move)
    {
        return Math.clamp(move, POINTER_MIN, POINTER_MAX);
    }

    /**
     * Tell whether the mode is on.
     *
     * @return {@code true} once switched on.
     */
    boolean isOn()
    {
        return on;
    }

    /**
     * Get the number of the test sound.
     *
     * @return The number, from 0 to {@link StagePlay#EFFECTS} excluded.
     */
    int getSound()
    {
        return sound;
    }

    /**
     * Tell whether the single step is on.
     *
     * @return {@code true} if each step waits for a click.
     */
    boolean isStepping()
    {
        return stepping;
    }

    /**
     * Tell whether the alternation of the sky is switched, for the pictures of the views ({@link PlayDrawing}).
     *
     * @return {@code true} if switched since the load of the stage.
     */
    boolean isSkySwitched()
    {
        return skySwitched;
    }

    /**
     * Tell whether the music is off.
     *
     * @return {@code true} if off.
     */
    boolean isMusicOff()
    {
        return musicOff;
    }

    /**
     * Read the mouse of a player: on a desktop the mouse of the first player is held in the window while his hero
     * flies by it and no prompt is shown ({@link PlayPointer}; the pause and the quit dialogue free it), and its
     * motion moves the hero; else its place.
     *
     * @param play The play.
     * @param player The index of the player.
     * @param state The input of the player, advanced.
     * @param pointer The mouse held of the desktop, {@code null} for none.
     */
    void readPointer(StagePlay play, int player, InputState state, PlayPointer pointer)
    {
        final boolean holder = player == 0 && pointer != null;
        if (holder)
        {
            pointer.hold(flying[0] && play.getPrompt() == Prompt.NONE);
        }
        if (holder && pointer.isHeld())
        {
            setMotion(player, pointer.takeX(), pointer.takeY());
        }
        else
        {
            setPointer(player, state.getPointerX(0), state.getPointerY(0));
        }
    }

    /**
     * Tell whether the hero of a player flies by the mouse.
     *
     * @param player The index of the player.
     * @return {@code true} while flying.
     */
    boolean isFlying(int player)
    {
        return flying[player];
    }

    /**
     * Tell whether the screen is black: from a stage key to the load.
     *
     * @return {@code true} while black.
     */
    boolean isBlack()
    {
        return blackout;
    }

    /**
     * Take the stage to load.
     *
     * @return The index of the stage in the order of the keys, {@link #NONE} for none; given once.
     */
    int takeJump()
    {
        final int taken = jump;
        jump = NONE;
        return taken;
    }

    /**
     * Take the stage a key asks for, once its key is released.
     * 
     * @return The id of the stage in the story, {@code null} for none; given once.
     */
    String takeStage()
    {
        final int taken = takeJump();
        return taken == NONE ? null : stages.get(taken);
    }

    /**
     * Tell whether the pose of the key 5 is over: the extro is wanted.
     *
     * @return {@code true} once the pose is over.
     */
    boolean isExtro()
    {
        return extro;
    }
}
