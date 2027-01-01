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

import java.util.List;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.panel.Prompt;

/**
 * The cheat mode of the original (requirement P13, docs/reference/specs/game-loop.md, "Cheat mode" and "Keys"), one
 * per play of the game, kept from a stage to the next.
 *
 * <p>
 * Only some modes have it ({@link CheatRule}): in the others neither the keys of its switch nor its own answer.
 *
 * <p>
 * It belongs to the first player. It is switched on and off in a pause that started while his hero kneeled: {@link
 * Actions#CONTROL} held, then {@link Actions#HELP}; the pause ends, and the screen shakes 16 steps, the picture moving
 * in the first 11 (checked on the recording {@code cheats.mp4}). Releasing {@link Actions#CONTROL} first ends the
 * pause. Once on, no life is lost and its keys work: the stages (the screen black and the music stopped while the key
 * is held, the stage loaded at its release by the scene, the stock kept; the story names the stages, {@code
 * StoryFile.cheats}), the keys of no stage (the screen black for 10 steps, the music off until the next load), the
 * pose of 100 steps then the extro, the test sound, the flight by the mouse, the jump on a second button, the
 * earthquake, the death without a life lost, the music off and on from its beginning, and the single step.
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

    /** The flight by the mouse. */
    private final CheatFlight flight;
    /** The ids of the stages of the keys F1 to F10 then 1 to 4, in the story played. */
    private List<String> stages = List.of();
    /** The mode can be used in this play. */
    private boolean allowed;
    /** The cheat mode is on. */
    private boolean on;
    /** The pause shown started while a hero kneeled. */
    private boolean kneeling;
    /** The cheat menu ends the pause in this step. */
    private boolean ending;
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

        flight = new CheatFlight(players);
        allowed = CheatRule.isAllowed(players, false, false);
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
     * @param named The ids of the stages the keys of the mode jump to, from the story played, in the order of the keys.
     */
    void start(StagePlay play, List<String> named)
    {
        stages = named;
        flight.land();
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
     * Set if the mode can be used in the play ({@link CheatRule}): what was on is off when it cannot.
     * 
     * @param play The play.
     * @param allowed {@code true} if it can.
     */
    void allow(StagePlay play, boolean allowed)
    {
        if (!allowed && on)
        {
            toggle(play);
        }
        this.allowed = allowed;
    }

    /**
     * Tell whether the mode can be used in the play.
     * 
     * @return {@code true} if its keys answer.
     */
    boolean isAllowed()
    {
        return allowed;
    }

    /**
     * Get the stages the keys of the mode jump to.
     * 
     * @return The ids of the stages in the story played, in the order of the keys.
     */
    List<String> getStages()
    {
        return stages;
    }

    /**
     * Read the pause of the first player: remember if his hero kneeled when it started; in such a pause,
     * {@link Actions#CONTROL} held and {@link Actions#HELP} switch the mode, and {@link Actions#CONTROL} released first
     * ends the pause.
     *
     * @param play The play.
     * @param input The actions of the first player in this step.
     * @param before The prompt before this step.
     * @param now The prompt after the actions of this step.
     * @return {@code true} if the pause must end, never where the mode cannot be used.
     */
    boolean pause(StagePlay play, ActionFrame input, Prompt before, Prompt now)
    {
        boolean end = ending;
        ending = false;
        if (now != Prompt.PAUSE)
        {
            kneeling = false;
        }
        else if (before != Prompt.PAUSE)
        {
            kneeling = isKneeling(play);
        }
        else if (kneeling && allowed)
        {
            if (input.isDown(Actions.CONTROL) && input.wasPressed(Actions.HELP))
            {
                toggle(play);
                takeFire(play, 0, input.isDown(Actions.ATTACK));
                switched = true;
                end = true;
            }
            else if (input.wasReleased(Actions.CONTROL))
            {
                end = true;
            }
        }
        return end;
    }

    /**
     * Tell whether the hero of the first player kneels.
     *
     * @param play The play.
     * @return {@code true} if he kneels.
     */
    private static boolean isKneeling(StagePlay play)
    {
        final Hero hero = getHero(play, 0);
        return hero != null && hero.isKneeling();
    }

    /**
     * Switch the mode on or off, where it can be used: the screen shakes, the lives are kept or lost again; off, the
     * flight and the single step end.
     *
     * @param play The play.
     */
    void toggle(StagePlay play)
    {
        if (!allowed)
        {
            return;
        }
        on = !on;
        quake(play);
        play.getFights().setLivesKept(on);
        if (!on)
        {
            flight.end(play);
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
                flight.move(play, player);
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
            play.getWaits().blacken();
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
        if (input.wasPressed(Actions.POSE))
        {
            pose(play);
        }
        if (input.wasPressed(Actions.CONTROL))
        {
            flight.fly(play, player, !flight.isFlying(player));
            takeFire(play, player, input.wasPressed(Actions.ATTACK));
        }
        if (input.wasPressed(Actions.HELP))
        {
            switchJump(play, player);
        }
        readSwitches(play, player, input);
    }

    /**
     * Take the press of {@link Actions#CONTROL} from {@link Actions#ATTACK}, for a player who has both on one key (not
     * so by default): a switch of the mode or of the flight starts no stroke (owner), whatever the hero does until the
     * key is released.
     * 
     * @param play The play.
     * @param player The index of the player.
     * @param attack {@code true} if the press of the switch is one of the stroke too.
     */
    private static void takeFire(StagePlay play, int player, boolean attack)
    {
        final Hero hero = getHero(play, player);
        if (attack && hero != null)
        {
            hero.getStick().takeFire();
        }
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
            playSound(play, player);
        }
    }

    /**
     * End the pause in this step, from the cheat menu.
     */
    void endPause()
    {
        ending = true;
    }

    /**
     * Do what a button of the cheat menu does for the first player: the one of its key. The test sound is then the
     * next one, from the last to the first, the menu having no key to choose it.
     *
     * @param play The play.
     * @param item The button, one of the cheats and not a page.
     */
    void choose(StagePlay play, CheatItem item)
    {
        switch (item)
        {
            case MODE -> toggle(play);
            case JUMP -> switchJump(play, 0);
            case MUSIC -> switchMusic(play);
            case SKY -> skySwitched = !skySwitched;
            case STEP -> stepping = !stepping;
            default -> run(play, item);
        }
    }

    /**
     * Do what a button of the cheat menu starts.
     *
     * @param play The play.
     * @param item The button.
     */
    private void run(StagePlay play, CheatItem item)
    {
        switch (item)
        {
            case FLIGHT -> flight.fly(play, 0, !flight.isFlying(0));
            case DIE -> play.getFights().kill(0);
            case POSE -> pose(play);
            case SOUND ->
            {
                playSound(play, 0);
                sound = (sound + 1) % StagePlay.EFFECTS;
            }
            case QUAKE -> quake(play);
            default -> throw new IllegalArgumentException("Not a cheat: " + item);
        }
    }

    /**
     * Jump to a stage chosen in the cheat menu, as at the release of its key.
     *
     * @param play The play.
     * @param stage The index of the stage in {@link #getStages()}.
     */
    void jump(StagePlay play, int stage)
    {
        held = NONE;
        jump = stage;
        blackout = true;
        play.getMusic().stop();
    }

    /**
     * Start the pose, unless it is started.
     *
     * @param play The play.
     */
    private void pose(StagePlay play)
    {
        if (pose == 0 && !extro)
        {
            startPose(play);
        }
    }

    /**
     * Switch the jump on a second button.
     *
     * @param play The play.
     * @param player The index of the player.
     */
    private static void switchJump(StagePlay play, int player)
    {
        final Hero hero = getHero(play, player);
        if (hero != null)
        {
            hero.getStick().setJumpWithUp(!hero.getStick().isJumpWithUp());
        }
    }

    /**
     * Play the test sound at the hero.
     *
     * @param play The play.
     * @param player The index of the player.
     */
    private void playSound(StagePlay play, int player)
    {
        final Transformable place = play.getPlace(player);
        play.getSimulation().getEvents().heroSound(player, sound, place.getX(), place.getY());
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
    static Hero getHero(StagePlay play, int player)
    {
        final long id = play.getHero(player);
        if (!play.isIn(player) || !play.getHeroes().getStorage().has(id))
        {
            return null;
        }
        return play.getHeroes().get(id);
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
     * Get the flight by the mouse.
     * 
     * @return The flight.
     */
    CheatFlight getFlight()
    {
        return flight;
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
