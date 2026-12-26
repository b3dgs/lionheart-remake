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
import static org.junit.jupiter.api.Assertions.assertTrue;


import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The views by step at a switch to a boss part, in its stage (1-e, the swamp of the beginner) and on its own map (5-e,
 * 6-e, the airship of the beginner), at the start of the ride, and the hero at the invisible wall of the arena
 * (docs/remake/views.md, "Decisions", 4 and 7): no view moves by itself, it follows the camera of the logic, whatever
 * its size, the zoom included.
 */
final class SwitchViewsTest
{
    /** Steps followed after the switch. */
    private static final int AFTER = 400;
    /** Most runs of the input of a playtest before the switch: in a wider view the ride meets other hits. */
    private static final int RUNS = 3;
    /** Steps of the start of the ride. */
    private static final int START = 120;
    /** Picture of the hero who stands. */
    private static final int IDLE = 11;
    /** The left of the cage of 1-e plus the half of the hero, pixels. */
    private static final double WALL = 9152.0 + 16.0;

    /**
     * Follow a view step by step.
     */
    private static final class Follower
    {
        /** The play. */
        private final StagePlay play;
        /** The left of the view, pixels of the map. */
        private int left;
        /** The camera of the logic. */
        private int screen;
        /** The middle of the hero, pixels of the map. */
        private double hero;

        /**
         * Create the follower.
         * 
         * @param play The play.
         */
        Follower(StagePlay play)
        {
            super();

            this.play = play;
            read();
        }

        /**
         * Read the places.
         */
        void read()
        {
            left = play.getView(0).getPixelLeft(1.0);
            screen = play.getCamera(0).getScreenX();
            hero = Scale.toPixels(play.getPlace(0).getX());
        }

        /**
         * Check the move of the view in the last step: at a change of the map, where the places are those of another
         * map, the view keeps its place around the camera of the logic; in any other step it moves as this camera, or
         * as the hero when the zoom follows him, one column apart at most.
         * 
         * @param changed {@code true} in the step of a change of the map.
         * @param message The message of a failure.
         */
        void check(boolean changed, String message)
        {
            final int oldLeft = left;
            final int oldScreen = screen;
            final double oldHero = hero;
            read();
            final int moved = left - oldLeft;
            final int apart = left - screen - oldLeft + oldScreen;
            if (changed)
            {
                assertTrue(Math.abs(apart) <= 1, message + ": the view jumped by " + apart);
            }
            else
            {
                final double most = Math.max(Math.abs(screen - oldScreen), Math.abs(hero - oldHero)) + 1.0;
                assertTrue(Math.abs(moved) <= most, message + ": the view moved by " + moved + " for " + most);
            }
        }
    }

    /**
     * Copy the input of a step and keep the hero alive.
     * 
     * @param stage The stage.
     * @param input The input.
     */
    private static void press(DrawnStage stage, ActionFrame input)
    {
        stage.getInput().clear();
        for (final Action action : Actions.LIST)
        {
            stage.getInput()
                 .setDigital(action, input.isDown(action), input.wasPressed(action), input.wasReleased(action));
        }
        stage.getPlay().getStock(0).setHitPoints(stage.getPlay().getStock(0).getHearts());
    }

    /**
     * Test the view at each step around the switch to a boss part.
     * 
     * @param file The playtest that leads to the switch.
     * @param width The width of the view.
     * @param notches The notches of the zoom, negative for farther.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "stage-1-e.json, 280, 0", "stage-1-e.json, 426, 0", "stage-1-3.json, 320, 0", "stage-1-3.json, 426, 0",
        "stage-1-3.json, 426, -1", "stage-1-3.json, 426, 2", "stage-swamp.json, 426, 0", "stage-5-1.json, 280, 0",
        "stage-5-1.json, 320, 0", "stage-5-1.json, 426, 0", "stage-5-1.json, 426, -1", "stage-5-1.json, 426, 2",
        "stage-airship.json, 320, 0", "stage-airship.json, 426, 0", "stage-6-1.json, 426, 0"
    })
    void testSwitch(String file, int width, int notches)
    {
        final PlaytestTrace trace = new PlaytestTrace(Game.createResources(), file);
        final ViewSize size = new ViewSize(width, width == PlayerView.ORIGINAL_WIDTH ? PlayerView.ORIGINAL_HEIGHT : 240);
        try (DrawnStage stage = new DrawnStage(trace.getStage(), size, services -> services))
        {
            for (int i = 0; i < Math.abs(notches); i++)
            {
                stage.zoom(notches < 0 ? Actions.ZOOM_OUT : Actions.ZOOM_IN);
            }
            final StagePlay play = stage.getPlay();
            final Follower follower = new Follower(play);
            int after = 0;
            for (int step = 0; step < RUNS * trace.getSteps() && after < AFTER; step++)
            {
                final int restarts = play.getRestarts(0);
                final int version = play.getStage().getVersion();
                final boolean switched = play.getBossSwitch().isSwitched();
                press(stage, trace.input(step).get(0));
                stage.step(1);
                final boolean now = play.getBossSwitch().isSwitched();
                after += now ? 1 : 0;
                if (now && restarts == play.getRestarts(0))
                {
                    follower.check(!switched || version != play.getStage().getVersion(),
                                   file + " " + stage.getSize() + " step " + step);
                    assertTrue(play.getCamera(0).hasRoom(play.getView(0), stage.getSize()), "the zoom is kept");
                }
                follower.read();
            }
            assertEquals(AFTER, after, "the steps after the switch");
        }
    }

    /**
     * Test the start of the ride: every view moves with the camera of the logic from the first step.
     * 
     * @param id The stage.
     * @param width The width of the view.
     */
    @ParameterizedTest
    @CsvSource({ "5-1, 320", "5-1, 384", "5-1, 426", "airship, 426" })
    void testRideStart(String id, int width)
    {
        try (DrawnStage stage = new DrawnStage(new ResourceKey("worlds/world-5/levels/" + id + "/stage.json"),
                                               new ViewSize(width, 240),
                                               services -> services))
        {
            final StagePlay play = stage.getPlay();
            stage.step(1);
            int left = play.getView(0).getPixelLeft(1.0);
            assertTrue(left >= 0, "inside the map");
            for (int step = 1; step < START; step++)
            {
                stage.step(1);
                final int now = play.getView(0).getPixelLeft(1.0);
                final int moved = now - left;
                assertTrue(moved == 3 || moved == 2, id + " " + width + ": " + moved + " at " + step);
                left = now;
            }
        }
    }

    /**
     * Test the invisible wall at the left of the arena of 1-e: a hero who walks against it stands in his idle pose, as
     * at a wall of the map.
     */
    @Test
    void testInvisibleWall()
    {
        try (DrawnStage stage = new DrawnStage("1-e", new ViewSize(426, 240), services -> services))
        {
            final StagePlay play = stage.getPlay();
            final Hero hero = play.getHeroes().get(play.getHero(0));
            int steps = 0;
            while (Scale.toPixels(play.getPlace(0).getX()) > WALL || !play.getBossSwitch().isSwitched())
            {
                stage.getInput().setDigital(Actions.LEFT, play.getBossSwitch().isSwitched(), false, false);
                stage.step(1);
                steps++;
                assertTrue(steps < AFTER, "the wall is reached");
            }
            for (int step = 0; step < IDLE; step++)
            {
                assertEquals(IDLE, hero.getPicture(), "idle at step " + step);
                assertTrue(!hero.isFacingRight(), "he looks at the wall");
                assertEquals(WALL, Scale.toPixels(play.getPlace(0).getX()), 0.01);
                stage.step(1);
            }
        }
    }
}
