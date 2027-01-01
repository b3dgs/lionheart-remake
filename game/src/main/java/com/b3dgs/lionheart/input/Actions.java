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
package com.b3dgs.lionheart.input;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionKind;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.BindingsBuilder;
import com.b3dgs.lionengine.input.GamepadAxis;
import com.b3dgs.lionengine.input.GamepadButton;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.input.PointerButton;

/**
 * The actions of a player: the only input the rules of the game read, never a key or a button. Each player has his own
 * bindings over these actions, his own devices and his own {@link com.b3dgs.lionengine.input.InputState}, advanced
 * once per step by the scene that runs ({@link com.b3dgs.lionheart.core.Simulation} during a play).
 * 
 * <p>
 * The menus use the same actions: the directions to move, {@link #ATTACK} to confirm, {@link #BACK} to leave. The jump
 * is its own action, so that the options can give it to up or to a button (requirement P5).
 * 
 * <p>
 * The keys of the cheat mode of the original (requirement P13, docs/reference/specs/game-loop.md, "Keys" and "Cheat
 * mode") are actions too, bound by default to the keys of the original: HELP is Page Down on a PC (owner,
 * 2026-12-20), Return the main enter key. Only the play reads them, and only once the cheat mode is on, but
 * {@link #HELP} and {@link #CONTROL} also switch it on and off during a pause, and {@link #SKY} works without it, as in
 * the original. {@link #SCREENSHOT} (F12, which the
 * original does not have) works in every scene. The actions of the debug view (requirement G8,
 * docs/remake/debug-view.md) are read with the debug view only, on keys that nothing else uses. The zoom of the
 * picture ({@link #ZOOM_IN}, {@link #ZOOM_OUT}, {@link #ZOOM_RESET}, docs/remake/views.md, "Zoom") is on the wheel of
 * the mouse.
 */
public final class Actions
{
    /** Move left. */
    public static final Action LEFT = new Action(0, "left", ActionKind.DIGITAL);
    /** Move right. */
    public static final Action RIGHT = new Action(1, "right", ActionKind.DIGITAL);
    /** Look up, climb, jump when the options say so. */
    public static final Action UP = new Action(2, "up", ActionKind.DIGITAL);
    /** Crouch, go down. */
    public static final Action DOWN = new Action(3, "down", ActionKind.DIGITAL);
    /** Jump. */
    public static final Action JUMP = new Action(4, "jump", ActionKind.DIGITAL);
    /** Strike with the sword, confirm in a menu: the fire button of the original. */
    public static final Action ATTACK = new Action(5, "attack", ActionKind.DIGITAL);
    /** Pause and resume. */
    public static final Action PAUSE = new Action(6, "pause", ActionKind.DIGITAL);
    /** Leave a menu, ask to quit. */
    public static final Action BACK = new Action(7, "back", ActionKind.DIGITAL);
    /** HELP of the Amiga: switches the cheat mode during a pause, then the jump on a second button. */
    public static final Action HELP = new Action(8, "help", ActionKind.DIGITAL);
    /**
     * CTRL of the Amiga: held to switch the cheat mode, then switches the flight by the mouse. On the left control key
     * alone by default, the stroke being on the right one (owner, 2026-12-27).
     */
    public static final Action CONTROL = new Action(9, "control", ActionKind.DIGITAL);
    /** Cheat: the pose of the victory, then the extro (key 5). */
    public static final Action POSE = new Action(10, "pose", ActionKind.DIGITAL);
    /** Number of stages the cheat mode can jump to, in the order of the script of the original. */
    public static final int STAGE_COUNT = 14;
    /** Id of the action of the first stage. */
    private static final int FIRST_STAGE = 11;
    /** Cheat: jump to a stage of the script, by index from 0 (keys F1 to F10, 1 to 4). */
    public static final List<Action> STAGES = List.copyOf(createStages());
    /** Cheat: the keys of no stage, they only turn the screen and the sound off (keys 6 to 9). */
    public static final Action NO_STAGE = new Action(FIRST_STAGE + STAGE_COUNT, "no-stage", ActionKind.DIGITAL);
    /** Cheat: the number of the test sound minus 1 (cursor up). */
    public static final Action SOUND_PREVIOUS = new Action(NO_STAGE.id() + 1, "sound-previous", ActionKind.DIGITAL);
    /** Cheat: the number of the test sound plus 1 (cursor down). */
    public static final Action SOUND_NEXT = new Action(SOUND_PREVIOUS.id() + 1, "sound-next", ActionKind.DIGITAL);
    /** Cheat: play the test sound (S). */
    public static final Action SOUND_TEST = new Action(SOUND_NEXT.id() + 1, "sound-test", ActionKind.DIGITAL);
    /** Cheat: an earthquake (Return). */
    public static final Action QUAKE = new Action(SOUND_TEST.id() + 1, "quake", ActionKind.DIGITAL);
    /** Cheat: the death of the hero, no life lost (D). */
    public static final Action DIE = new Action(QUAKE.id() + 1, "die", ActionKind.DIGITAL);
    /** Cheat: the music off, on again from its beginning (M). */
    public static final Action MUSIC = new Action(DIE.id() + 1, "music", ActionKind.DIGITAL);
    /** Cheat: the single step on, off (right mouse button). */
    public static final Action STEP_MODE = new Action(MUSIC.id() + 1, "step-mode", ActionKind.DIGITAL);
    /** Cheat: a click runs one step in the single step (left mouse button). */
    public static final Action STEP = new Action(STEP_MODE.id() + 1, "step", ActionKind.DIGITAL);
    /**
     * A screenshot of the frame as drawn, before the scaling of the display (F12, free on the Amiga and in the cheat
     * mode; owner, 2026-12-21). Read by the launch of the frames, never by the rules.
     */
    public static final Action SCREENSHOT = new Action(STEP.id() + 1, "screenshot", ActionKind.DIGITAL);
    /** Switches the alternating sky of the stage (I), with or without the cheat mode. */
    public static final Action SKY = new Action(SCREENSHOT.id() + 1, "sky", ActionKind.DIGITAL);
    /** Debug view: switches the state of the heroes (H). */
    public static final Action DEBUG_STATE = new Action(SKY.id() + 1, "debug-state", ActionKind.DIGITAL);
    /** Debug view: switches the hit points of the actors (E). */
    public static final Action DEBUG_HIT_POINTS = new Action(DEBUG_STATE.id() + 1,
                                                             "debug-hit-points", ActionKind.DIGITAL);
    /** Debug view: switches the layers of the picture (L). */
    public static final Action DEBUG_LAYERS = new Action(DEBUG_HIT_POINTS.id() + 1, "debug-layers", ActionKind.DIGITAL);
    /** Debug view: switches the collision of the tiles (T). */
    public static final Action DEBUG_TILES = new Action(DEBUG_LAYERS.id() + 1, "debug-tiles", ActionKind.DIGITAL);
    /** Debug view: switches the boxes of the heroes and of the actors (B). */
    public static final Action DEBUG_BOXES = new Action(DEBUG_TILES.id() + 1, "debug-boxes", ActionKind.DIGITAL);
    /** Debug view: switches the start, the checkpoints and the exits (K). */
    public static final Action DEBUG_MARKERS = new Action(DEBUG_BOXES.id() + 1, "debug-markers", ActionKind.DIGITAL);
    /** Debug view: switches the window the actors are created around (W). */
    public static final Action DEBUG_WINDOW = new Action(DEBUG_MARKERS.id() + 1, "debug-window", ActionKind.DIGITAL);
    /** Debug view: switches the statistics of the frames (F). */
    public static final Action DEBUG_STATISTICS = new Action(DEBUG_WINDOW.id() + 1,
                                                             "debug-statistics", ActionKind.DIGITAL);
    /** Zoom of the picture of the play in, one notch (wheel of the mouse away from the player). */
    public static final Action ZOOM_IN = new Action(DEBUG_STATISTICS.id() + 1, "zoom-in", ActionKind.DIGITAL);
    /** Zoom of the picture of the play out, one notch (wheel of the mouse toward the player). */
    public static final Action ZOOM_OUT = new Action(ZOOM_IN.id() + 1, "zoom-out", ActionKind.DIGITAL);
    /** The picture of the play back at its own size (middle button of the mouse). */
    public static final Action ZOOM_RESET = new Action(ZOOM_OUT.id() + 1, "zoom-reset", ActionKind.DIGITAL);
    /** Debug view: the play goes faster while held (tabulation key). */
    public static final Action DEBUG_FAST_FORWARD = new Action(ZOOM_RESET.id() + 1,
                                                               "debug-fast-forward", ActionKind.DIGITAL);
    /** Every action, by id. */
    public static final List<Action> LIST = List.copyOf(createList());
    /** The keys of the stages of the cheat mode: F1 to F10, then 1 to 4. */
    private static final int[] STAGE_KEYS =
    {
        Key.F1, Key.F2, Key.F3, Key.F4, Key.F5, Key.F6, Key.F7, Key.F8, Key.F9, Key.F10, Key.DIGIT_1, Key.DIGIT_2,
        Key.DIGIT_3, Key.DIGIT_4
    };

    /**
     * Create the bindings of a player before the options give his own: the arrows, the pad and its left stick,
     * space and A to jump, the right control and X to strike, P and start to pause, escape and back to leave, back on a
     * pad and on an Android device, where a back key bound to no action closes the game, and the keys of the original
     * for the cheat mode, its CTRL on the left control key.
     * 
     * @return The default bindings.
     */
    public static Bindings createDefaultBindings()
    {
        final BindingsBuilder builder = new BindingsBuilder().bind(LEFT, Key.LEFT)
                                                             .bind(RIGHT, Key.RIGHT)
                                                             .bind(UP, Key.UP)
                                                             .bind(DOWN, Key.DOWN)
                                                             .bind(JUMP, Key.SPACE)
                                                             .bind(ATTACK, Key.CONTROL_RIGHT)
                                                             .bind(PAUSE, Key.P)
                                                             .bind(PAUSE, GamepadButton.START)
                                                             .bind(BACK, Key.ESCAPE, Key.BACK)
                                                             .bind(BACK, GamepadButton.BACK)
                                                             .bind(HELP, Key.PAGE_DOWN)
                                                             .bind(CONTROL, Key.CONTROL_LEFT)
                                                             .bind(POSE, Key.DIGIT_5);
        bindGamepad(builder);
        for (int i = 0; i < STAGE_COUNT; i++)
        {
            builder.bind(STAGES.get(i), STAGE_KEYS[i]);
        }
        return builder.bind(NO_STAGE, Key.DIGIT_6)
                           .bind(NO_STAGE, Key.DIGIT_7)
                           .bind(NO_STAGE, Key.DIGIT_8)
                           .bind(NO_STAGE, Key.DIGIT_9)
                           .bind(SOUND_PREVIOUS, Key.UP)
                           .bind(SOUND_NEXT, Key.DOWN)
                           .bind(SOUND_TEST, Key.S)
                           .bind(QUAKE, Key.ENTER)
                           .bind(DIE, Key.D)
                           .bind(MUSIC, Key.M)
                           .bind(STEP_MODE, PointerButton.RIGHT)
                           .bind(STEP, PointerButton.LEFT)
                           .bind(SCREENSHOT, Key.F12)
                           .bind(SKY, Key.I)
                           .bind(DEBUG_STATE, Key.H)
                           .bind(DEBUG_HIT_POINTS, Key.E)
                           .bind(DEBUG_LAYERS, Key.L)
                           .bind(DEBUG_TILES, Key.T)
                           .bind(DEBUG_BOXES, Key.B)
                           .bind(DEBUG_MARKERS, Key.K)
                           .bind(DEBUG_WINDOW, Key.W)
                           .bind(DEBUG_STATISTICS, Key.F)
                           .bind(ZOOM_IN, PointerButton.WHEEL_UP)
                           .bind(ZOOM_OUT, PointerButton.WHEEL_DOWN)
                           .bind(ZOOM_RESET, PointerButton.MIDDLE)
                           .bind(DEBUG_FAST_FORWARD, Key.TAB)
                           .build();
    }

    /**
     * Create the bindings of a player before the options give his own. The second player has the left part of the
     * keyboard, on keys that no other action has: Z and C to move, A and X for up and down, V to jump, G to strike,
     * and a gamepad of his own, played as the one of the first player; his other actions have no button, the pause and
     * the quit of the first player serve both. The other players have
     * those of the first one ({@link #createDefaultBindings()}), of use on a pad.
     * 
     * @param player The index of the player.
     * @return The default bindings.
     */
    public static Bindings createDefaultBindings(int player)
    {
        if (player != 1)
        {
            return createDefaultBindings();
        }
        final BindingsBuilder builder = new BindingsBuilder();
        for (final Action action : LIST)
        {
            builder.declare(action);
        }
        builder.bind(LEFT, Key.Z)
               .bind(RIGHT, Key.C)
               .bind(UP, Key.A)
               .bind(DOWN, Key.X)
               .bind(JUMP, Key.V)
               .bind(ATTACK, Key.G);
        bindGamepad(builder);
        return builder.build();
    }

    /**
     * Bind the actions that play a hero to a gamepad: the direction pad and the left stick to move, A to jump, X to
     * strike.
     * 
     * @param builder The builder of the bindings of a player.
     */
    private static void bindGamepad(BindingsBuilder builder)
    {
        builder.bind(LEFT, GamepadButton.DPAD_LEFT)
               .bindNegative(LEFT, GamepadAxis.LEFT_X)
               .bind(RIGHT, GamepadButton.DPAD_RIGHT, GamepadAxis.LEFT_X)
               .bind(UP, GamepadButton.DPAD_UP)
               .bindNegative(UP, GamepadAxis.LEFT_Y)
               .bind(DOWN, GamepadButton.DPAD_DOWN, GamepadAxis.LEFT_Y)
               .bind(JUMP, GamepadButton.A)
               .bind(ATTACK, GamepadButton.X);
    }

    /**
     * Create the actions of the stages of the cheat mode.
     * 
     * @return The actions, by index of the stage from 0.
     */
    private static List<Action> createStages()
    {
        final List<Action> stages = new ArrayList<>(STAGE_COUNT);
        for (int i = 0; i < STAGE_COUNT; i++)
        {
            stages.add(new Action(FIRST_STAGE + i, "stage-" + (i + 1), ActionKind.DIGITAL));
        }
        return stages;
    }

    /**
     * Create the list of every action.
     * 
     * @return The actions, by id.
     */
    private static List<Action> createList()
    {
        final List<Action> list = new ArrayList<>(List.of(LEFT, RIGHT, UP, DOWN, JUMP, ATTACK, PAUSE, BACK));
        list.add(HELP);
        list.add(CONTROL);
        list.add(POSE);
        list.addAll(STAGES);
        list.addAll(List.of(NO_STAGE, SOUND_PREVIOUS, SOUND_NEXT, SOUND_TEST, QUAKE, DIE, MUSIC, STEP_MODE, STEP));
        list.add(SCREENSHOT);
        list.add(SKY);
        list.addAll(List.of(DEBUG_STATE,
                            DEBUG_HIT_POINTS,
                            DEBUG_LAYERS,
                            DEBUG_TILES,
                            DEBUG_BOXES,
                            DEBUG_MARKERS,
                            DEBUG_WINDOW,
                            DEBUG_STATISTICS,
                            ZOOM_IN,
                            ZOOM_OUT,
                            ZOOM_RESET,
                            DEBUG_FAST_FORWARD));
        return list;
    }

    /**
     * Create the players of a game, each with the default bindings and no device yet.
     * 
     * @param count The number of players.
     * @return The players, by index.
     * @throws IllegalArgumentException If the count is not positive.
     */
    public static List<Player> createPlayers(int count)
    {
        if (count < 1)
        {
            throw new IllegalArgumentException("At least one player: " + count);
        }
        final Player[] players = new Player[count];
        for (int i = 0; i < count; i++)
        {
            players[i] = new Player(createDefaultBindings(i));
        }
        return List.of(players);
    }

    /**
     * Private constructor.
     */
    private Actions()
    {
        throw new UnsupportedOperationException();
    }
}
