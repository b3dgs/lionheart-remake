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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.DeviceEvents;
import com.b3dgs.lionengine.input.GamepadButton;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.pickup.PickupRegistry;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.DeviceSet;
import com.b3dgs.lionheart.input.PlayerBindings;
import com.b3dgs.lionheart.menu.GameMode;
import com.b3dgs.lionheart.menu.LauncherScene;
import com.b3dgs.lionheart.panel.PanelLayout;
import com.b3dgs.lionheart.panel.Piece;
import com.b3dgs.lionheart.panel.PieceKind;
import com.b3dgs.lionheart.panel.Prompt;
import com.b3dgs.lionheart.save.BestTimes;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the versus (docs/remake/versus.md): two heroes in one arena and one view, their strokes on each other, the last
 * one alive, the draw, the potion, from the launcher menu and back to it.
 */
final class VersusTest
{
    /** Name of the mode, its story and its stage. */
    private static final String VERSUS = "versus";
    /** Hearts of a hero. */
    private static final int HEARTS = 8;
    /** Feet of the heroes on the ground of the arena, meters. */
    private static final double GROUND = 5.0;
    /** A place in the middle of the arena, meters. */
    private static final double MIDDLE = 30.0;
    /** Distance of a stroke, meters. */
    private static final double REACH = 2.0;
    /** Steps the sword is raised before a stroke. */
    private static final int RAISE = 20;
    /** Steps of a stroke. */
    private static final int STROKE = 20;
    /** Steps without a new hit after a hit. */
    private static final int PUSHED = 135;
    /** Steps of a death. */
    private static final int DEATH = 75;
    /** Steps between two potions. */
    private static final int SUPPLY = 1000;
    /** Nothing held. */
    private static final List<Action> NONE = List.of();

    /** The game at the launcher menu. */
    private final SpeedrunWalk walk = new SpeedrunWalk(new ViewSize(320, 240), false, 2);

    /**
     * Start the versus.
     * 
     * @return The play.
     */
    private StagePlay start()
    {
        return walk.start(GameMode.VERSUS, "lionheart", "1-1", "normal").getPlay();
    }

    /**
     * Run steps with the actions held by each player.
     * 
     * @param steps The steps.
     * @param first The actions of the first player.
     * @param second The actions of the second player.
     */
    private void hold(int steps, List<Action> first, List<Action> second)
    {
        for (int i = 0; i < steps; i++)
        {
            walk.hold(List.of(first, second));
        }
    }

    /**
     * Put the heroes face to face at the distance of a stroke, on the ground.
     * 
     * @param play The play.
     */
    private void face(StagePlay play)
    {
        play.place(0, MIDDLE, GROUND);
        play.place(1, MIDDLE + REACH, GROUND);
        hold(2, List.of(Actions.RIGHT), List.of(Actions.LEFT));
        play.place(0, MIDDLE, GROUND);
        play.place(1, MIDDLE + REACH, GROUND);
        hold(1, NONE, NONE);
    }

    /**
     * Make players strike once to the front.
     * 
     * @param first {@code true} if the first player strikes.
     * @param second {@code true} if the second player strikes.
     */
    private void strike(boolean first, boolean second)
    {
        final List<Action> raise = List.of(Actions.ATTACK);
        hold(RAISE, first ? raise : NONE, second ? raise : NONE);
        hold(STROKE,
             first ? List.of(Actions.ATTACK, Actions.RIGHT) : NONE,
             second ? List.of(Actions.ATTACK, Actions.LEFT) : NONE);
        hold(1, NONE, NONE);
    }

    /**
     * Test the start: two heroes in one view, 8 full hearts, no life, face to face on both sides of the middle, no
     * monster.
     */
    @Test
    void testStart()
    {
        final StagePlay play = start();
        assertEquals(2, play.getPlayerCount());
        assertEquals(1, play.getViews().getViewCount());
        assertTrue(play.getViews().isViewShared());
        for (int player = 0; player < 2; player++)
        {
            assertEquals(HEARTS, play.getStock(player).getHearts());
            assertEquals(HEARTS, play.getStock(player).getHitPoints());
            assertEquals(0, play.getStock(player).getLives());
            assertEquals(player == 0, play.getHeroes().get(play.getHero(player)).isRight());
        }
        hold(1, NONE, NONE);
        assertTrue(play.getPlace(0).getX() < play.getPlace(1).getX());
        assertFalse(play.getArena().isDecided());
        assertEquals(PlayArena.NOBODY, play.getArena().getWinner());
        walk.close();
    }

    /**
     * Test the start with another difficulty in the options than the one of the versus: the same fight.
     */
    @Test
    void testDifficulty()
    {
        final StagePlay play = walk.start(GameMode.VERSUS, "lionheart", "1-1", "lionhard").getPlay();
        assertEquals(HEARTS, play.getStock(1).getHitPoints());
        face(play);
        strike(true, false);
        assertEquals(HEARTS - 1, play.getStock(1).getHitPoints());
        walk.close();
    }

    /**
     * Test the gamepad of the second player: it moves his hero alone, and neither pauses nor quits, as his keys.
     */
    @Test
    void testGamepadOfTheSecondPlayer()
    {
        PlayerBindings.bind(walk.getPlayers(), Options.DEFAULT.getBindingsOf(PlayerBindings.PLAYERS));
        final InputState gamepad = walk.getPlayers().get(1).getState();
        final PlayScene scene = walk.start(GameMode.VERSUS, "lionheart", "1-1", "normal");
        final StagePlay play = scene.getPlay();
        update(scene);
        final double first = play.getPlace(0).getX();
        final double second = play.getPlace(1).getX();
        gamepad.press(GamepadButton.START);
        gamepad.press(GamepadButton.DPAD_LEFT);
        update(scene);
        gamepad.release(GamepadButton.START);
        gamepad.release(GamepadButton.DPAD_LEFT);
        update(scene);
        assertEquals(first, play.getPlace(0).getX());
        assertTrue(play.getPlace(1).getX() < second);
    }

    /**
     * Test the keyboard as the game reads it: the keys of each player move his hero only, in the versus and in a mode
     * of one player, whose keyboard has the keys of the other one too.
     */
    @Test
    void testKeyboard()
    {
        PlayerBindings.bind(walk.getPlayers(), Options.DEFAULT.getBindingsOf(PlayerBindings.PLAYERS));
        final Inbox inbox = new GameLoop(Game.loop(Scale.RATE, LoopDriver.UNCAPPED), new Log(), step ->
        {
            // Nothing to update
        }, (alpha, delta) ->
        {
            // Nothing to draw
        }).getInbox();
        final DeviceEvents keyboard = new DeviceEvents(inbox);
        DeviceSet.of(keyboard).assign(walk.getPlayers());
        final PlayScene scene = walk.start(GameMode.VERSUS, "lionheart", "1-1", "normal");
        final StagePlay play = scene.getPlay();
        update(scene);
        final double first = play.getPlace(0).getX();
        final double second = play.getPlace(1).getX();
        keyboard.press(Key.Z);
        inbox.deliverAll();
        update(scene);
        keyboard.release(Key.Z);
        inbox.deliverAll();
        update(scene);
        assertEquals(first, play.getPlace(0).getX());
        assertTrue(play.getPlace(1).getX() < second);

        final double moved = play.getPlace(1).getX();
        keyboard.press(Key.RIGHT);
        inbox.deliverAll();
        update(scene);
        keyboard.release(Key.RIGHT);
        inbox.deliverAll();
        update(scene);
        assertTrue(play.getPlace(0).getX() > first);
        assertEquals(moved, play.getPlace(1).getX());
        walk.close();

        final PlayScene alone = walk.start(GameMode.BATTLE, "lionheart", "1-1", "normal");
        update(alone);
        final double start = alone.getPlay().getPlace(0).getX();
        keyboard.press(Key.Z);
        inbox.deliverAll();
        update(alone);
        keyboard.release(Key.Z);
        inbox.deliverAll();
        assertEquals(start, alone.getPlay().getPlace(0).getX());
        keyboard.press(Key.RIGHT);
        inbox.deliverAll();
        update(alone);
        keyboard.release(Key.RIGHT);
        inbox.deliverAll();
        assertTrue(alone.getPlay().getPlace(0).getX() > start);
        walk.close();
    }

    /**
     * Test what the second player pressed in the menus, which read the first one only: his hero does not play it.
     */
    @Test
    void testPressedBefore()
    {
        final InputState state = walk.getPlayers().get(1).getState();
        state.press(GamepadButton.A);
        state.release(GamepadButton.A);
        final PlayScene scene = walk.start(GameMode.VERSUS, "lionheart", "1-1", "normal");
        final double ground = scene.getPlay().getPlace(1).getY();
        for (int i = 0; i < STROKE; i++)
        {
            scene.update(Scale.STEP_SECONDS);
            assertFalse(scene.getPlay().getPlace(1).getY() > ground, "jumps");
        }
        walk.close();
    }

    /**
     * Run some steps of a play with its devices.
     * 
     * @param scene The play.
     */
    private static void update(PlayScene scene)
    {
        for (int i = 0; i < STROKE; i++)
        {
            scene.update(Scale.STEP_SECONDS);
        }
    }

    /**
     * Test a stroke: it takes 1 heart, throws the other one away and up, and nothing hurts him again for a time; the
     * striker loses nothing.
     */
    @Test
    void testStroke()
    {
        final StagePlay play = start();
        face(play);
        strike(true, false);

        assertEquals(HEARTS, play.getStock(0).getHitPoints());
        assertEquals(HEARTS - 1, play.getStock(1).getHitPoints());
        assertTrue(play.getPlace(1).getX() > MIDDLE + REACH, "thrown away");
        assertTrue(play.getHeroes().get(play.getHero(1)).getPushed() > PUSHED - STROKE);
        assertEquals(0, play.getHeroes().get(play.getHero(0)).getPushed());

        face(play);
        strike(true, false);
        assertEquals(HEARTS - 1, play.getStock(1).getHitPoints(), "no new hit yet");

        hold(PUSHED, NONE, NONE);
        face(play);
        strike(false, true);
        assertEquals(HEARTS - 1, play.getStock(0).getHitPoints(), "the second player hits as the first");
        assertTrue(play.getPlace(0).getX() < MIDDLE);
        walk.close();
    }

    /**
     * Test two strokes in one step: both are hurt, whatever the order of the players.
     */
    @Test
    void testBothStrike()
    {
        final StagePlay play = start();
        face(play);
        strike(true, true);
        assertEquals(HEARTS - 1, play.getStock(0).getHitPoints());
        assertEquals(HEARTS - 1, play.getStock(1).getHitPoints());
        walk.close();
    }

    /**
     * Test the end: the last heart kills, the other player wins and poses while the dead one stays on the ground; the
     * end tells the winner, keeps no time, and a button of any player leads to the launcher menu.
     */
    @Test
    void testVictory()
    {
        final StagePlay play = start();
        play.getStock(0).setHitPoints(1);
        face(play);
        strike(false, true);
        assertEquals(0, play.getStock(0).getHitPoints());
        assertTrue(play.getArena().isDecided());
        assertEquals(1, play.getArena().getWinner());

        int steps = 0;
        while (!play.isEnded() && steps < 2 * PlayArena.POSE)
        {
            hold(1, NONE, NONE);
            assertFalse(play.isGameOver());
            assertTrue(play.getHeroes().get(play.getHero(0)).isDying(), "step " + steps);
            steps++;
        }
        assertTrue(play.isEnded());
        assertTrue(steps > DEATH);
        assertEquals(0, play.getRestarts(0));
        final String text = walk.getEnd();
        assertTrue(text.startsWith("Player 2 wins!\nTime 0:0"), text);
        assertEquals(BestTimes.NO_TIME, walk.createSaves().getBestTimes().get(VERSUS, VERSUS, "normal"));

        hold(ModeRun.DELAY, NONE, NONE);
        assertTrue(walk.switched.isEmpty());
        hold(1, NONE, List.of(Actions.ATTACK));
        assertInstanceOf(LauncherScene.class, walk.switched.get(0));
        walk.close();
    }

    /**
     * Test the draw: both lose their last heart in one step, nobody wins, the end comes with their deaths.
     */
    @Test
    void testDraw()
    {
        final StagePlay play = start();
        play.getStock(0).setHitPoints(1);
        play.getStock(1).setHitPoints(1);
        face(play);
        strike(true, true);
        assertTrue(play.getArena().isDecided());
        assertEquals(PlayArena.NOBODY, play.getArena().getWinner());
        hold(DEATH, NONE, NONE);
        assertTrue(play.isGameOver());
        final String text = walk.getEnd();
        assertTrue(text.startsWith("Draw\nTime 0:0"), text);
        walk.close();
    }

    /**
     * Test the pause and the question of the quit: they are the first player's, no button of the second one answers.
     */
    @Test
    void testPrompts()
    {
        final StagePlay play = start();
        for (final Action asked : List.of(Actions.BACK, Actions.PAUSE))
        {
            hold(1, List.of(asked), NONE);
            final Prompt shown = play.getPrompt();
            assertNotEquals(Prompt.NONE, shown);
            for (final Action pressed : List.of(Actions.ATTACK, Actions.JUMP, Actions.PAUSE, Actions.BACK))
            {
                hold(1, NONE, List.of(pressed));
                hold(1, NONE, NONE);
                assertEquals(shown, play.getPrompt(), pressed.name());
                assertFalse(play.isQuitWanted(), pressed.name());
            }
            hold(1, List.of(asked), NONE);
            assertEquals(Prompt.NONE, play.getPrompt());
            hold(1, NONE, List.of(asked));
            assertEquals(Prompt.NONE, play.getPrompt(), "never asked by the second player");
            hold(1, NONE, NONE);
        }
        hold(1, List.of(Actions.BACK), NONE);
        hold(1, List.of(Actions.ATTACK), NONE);
        assertTrue(play.isQuitWanted());
        walk.close();
    }

    /**
     * Test the view: the heroes who walk away from each other stop before one leaves it, wherever they are, and none
     * is pulled back.
     */
    @Test
    void testTogether()
    {
        final StagePlay play = start();
        double before = play.getPlace(0).getX();
        for (int i = 0; i < 300; i++)
        {
            hold(1, List.of(Actions.LEFT), List.of(Actions.RIGHT));
            assertTrue(play.getPlace(0).getX() <= before);
            before = play.getPlace(0).getX();
            for (int player = 0; player < 2; player++)
            {
                final double x = play.getPlace(player).getX() * 16.0 - play.getCamera(player).getScreenX();
                assertTrue(x > 16.0 && x < 304.0, "player " + player + " at " + x + " in step " + i);
            }
        }
        final double distance = play.getPlace(1).getX() - play.getPlace(0).getX();
        assertEquals(PlayCameras.SPAN, distance, 0.5);

        hold(200, List.of(Actions.LEFT), List.of(Actions.LEFT));
        assertTrue(play.getPlace(0).getX() < before, "both walk together");
        walk.close();
    }

    /**
     * Test the panels: one for each player in the view, the second at the right border, each with the face of its
     * player and no life.
     */
    @Test
    void testPanels()
    {
        final StagePlay play = start();
        for (int player = 0; player < 2; player++)
        {
            final PanelLayout layout = PanelLayout.ofShared(280, player);
            assertEquals(player * (280 - PanelLayout.SHARED_WIDTH), layout.getLeft());
            assertEquals(0, layout.getTop());
            final List<Piece> pieces = play.getPanel(player).getPieces(layout);
            assertEquals(List.of(new Piece(PieceKind.FACE,
                                           player,
                                           "",
                                           PanelLayout.SHARED_FACE_X,
                                           PanelLayout.TOP)),
                         pieces.stream().filter(piece -> piece.kind() == PieceKind.FACE).toList());
            assertTrue(pieces.stream().noneMatch(piece -> piece.kind() == PieceKind.LIVES_DIGIT));
        }
        assertEquals(PanelLayout.SHARED_HEIGHT, PanelLayout.ofShared(280, 2).getTop());
        walk.close();
    }

    /**
     * Test the potion: one comes after the time of the file, no other while it lies, and one again after the time once
     * it is taken; the places are the same in the same play.
     */
    @Test
    void testPotion()
    {
        final List<Double> places = potions();
        assertEquals(2, places.size());
        assertTrue(places.stream().allMatch(x -> x >= 16.0 && x <= 46.0), places.toString());
        assertEquals(places, potions(), "seeded");
    }

    /**
     * Play until two potions came, the first one taken by the first player.
     * 
     * @return The left of each potion, meters.
     */
    private List<Double> potions()
    {
        final StagePlay play = start();
        final List<Double> places = new ArrayList<>();
        hold(SUPPLY - 1, NONE, NONE);
        assertEquals(0, countPotions(play, places));
        hold(2, NONE, NONE);
        assertEquals(1, countPotions(play, places));
        final double x = places.get(0).doubleValue();
        hold(SUPPLY + STROKE, NONE, NONE);
        places.clear();
        assertEquals(1, countPotions(play, places), "one at most");
        assertEquals(x, places.get(0).doubleValue());

        play.getStock(0).setHitPoints(1);
        play.place(1, x < MIDDLE ? x + 5.0 : x - 5.0, GROUND);
        play.place(0, x + 0.5, GROUND);
        hold(STROKE, NONE, NONE);
        assertTrue(play.getStock(0).getHitPoints() > 1, "taken");
        places.clear();
        places.add(Double.valueOf(x));
        hold(SUPPLY + STROKE, NONE, NONE);
        assertEquals(1, countPotions(play, places));
        walk.close();
        return places;
    }

    /**
     * Count the potions of a play.
     * 
     * @param play The play.
     * @param places Where the left of each one is added.
     * @return The count.
     */
    private static int countPotions(StagePlay play, List<Double> places)
    {
        final Actors actors = play.getActors();
        int count = 0;
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && actors.get(id).getType() == PickupRegistry.SMALL_POTION)
            {
                places.add(Double.valueOf(actors.getTransformable(id).getX()));
                count++;
            }
        }
        return count;
    }

    /**
     * Test the same inputs twice in the views and on the original display: the play is the same, whatever is drawn.
     */
    @Test
    void testSamePlay()
    {
        final List<String> plays = new ArrayList<>();
        for (final boolean original : new boolean[]
        {
            false, false, true
        })
        {
            for (final int width : new int[]
            {
                320, 426
            })
            {
                final SpeedrunWalk other = new SpeedrunWalk(new ViewSize(width, 240), original, 2);
                final StagePlay play = other.start(GameMode.VERSUS, "lionheart", "1-1", "normal").getPlay();
                for (int i = 0; i < 1500; i++)
                {
                    final List<Action> first = i % 90 < 40 ? List.of(Actions.RIGHT) : List.of(Actions.ATTACK, Actions.LEFT);
                    final List<Action> second = i % 70 < 40 ? List.of(Actions.ATTACK, Actions.LEFT) : List.of(Actions.JUMP);
                    other.hold(List.of(first, second));
                }
                plays.add(play.getPlace(0).getX()
                          + " "
                          + play.getPlace(1).getX()
                          + " "
                          + play.getStock(0).getHitPoints()
                          + " "
                          + play.getStock(1).getHitPoints());
                other.close();
            }
        }
        assertEquals(1, plays.stream().distinct().count(), plays.toString());
    }
}
