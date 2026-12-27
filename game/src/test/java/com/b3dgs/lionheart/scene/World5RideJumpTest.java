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

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.LayerCounters;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the drawing of the hero on the mount of world 5 between two steps (owner, 2026-12-27: "hero on boat rendering
 * feels unperfect, quirky, especially on jump"): he keeps his place on the mount, and his jump has the heights of a
 * jump of the other stages, without the moves of the mount he left.
 */
final class World5RideJumpTest
{
    /** The ride. */
    private static final ResourceKey RIDE = new ResourceKey("worlds/world-5/levels/5-1/stage.json");
    /** A stage without a ride. */
    private static final ResourceKey SWAMP = new ResourceKey("worlds/world-1/levels/1-1/stage.json");
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Parts of a step drawn. */
    private static final double[] ALPHAS =
    {
        0.0, 0.25, 0.5, 0.75, 1.0
    };
    /** Steps before the first jump. */
    private static final int LAND = 60;
    /** Plays: their jumps start and land at many pictures of the mount. */
    private static final int PLAYS = 5;
    /** Jumps of a play, before the first obstacles over the ride. */
    private static final int JUMPS = 2;
    /** Steps between the first jumps of two plays. */
    private static final int SHIFT = 5;
    /** Steps between two jumps: a jump, the landing and some steps on the mount. */
    private static final int PERIOD = 57;
    /** Steps holding the jump. */
    private static final int HOLD = 20;
    /** Most difference between the lowest and the highest offset of the mount, pixels: -4 and 1. */
    private static final double SEATS = 5.0;
    /** Precision of a place, pixels. */
    private static final double PRECISION = 1.0E-6;
    /** Speed of the ride, pixels by step. */
    private static final int SPEED = 3;

    /**
     * A play with its drawing, stepped with one action.
     */
    private static final class Drawn implements AutoCloseable
    {
        /** The play. */
        private final StagePlay play;
        /** Its drawing. */
        private final PlayDrawing drawing;
        /** The input. */
        private final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
        /** The jump is held. */
        private boolean held;

        /**
         * Create the play.
         * 
         * @param stage The stage.
         */
        private Drawn(ResourceKey stage)
        {
            super();

            final RecordingBackend backend = new RecordingBackend();
            final ImageCache cache = new ImageCache(RESOURCES, backend);
            final ViewSize size = new ViewSize(320, 240);
            play = new StagePlay(RESOURCES,
                                 new SheetGroup(cache),
                                 StageStart.of(stage),
                                 Actions.createPlayers(1),
                                 PlayTouch.split(size, 1),
                                 Strings.load(RESOURCES, Strings.REFERENCE));
            drawing = new PlayDrawing(play, RESOURCES, cache, new SheetGroup(cache), backend, size.height());
        }

        /**
         * Run a step, the hero kept safe.
         * 
         * @param jump {@code true} to hold the jump.
         */
        private void step(boolean jump)
        {
            play.getHeroes().get(play.getHero(0)).setPushed(1);
            final Action action = Actions.JUMP;
            inputs.get(0).clear();
            inputs.get(0).setDigital(action, jump, jump && !held, !jump && held);
            held = jump;
            play.step(inputs);
            drawing.step();
        }

        /**
         * Get the hero.
         * 
         * @return The hero.
         */
        private Hero hero()
        {
            return play.getHeroes().get(play.getHero(0));
        }

        /**
         * Get the line where the hero is drawn, from the bottom of the map.
         * 
         * @param alpha The part of a step.
         * @return The line, pixels, y upwards.
         */
        private double line(double alpha)
        {
            final PlayerView view = play.getView(0);
            final double top = view.getScreenY(0.0, alpha);
            return top - drawing.getHeroFeet(view, 0, alpha) - drawing.getMountOffset(0, alpha);
        }

        @Override
        public void close()
        {
            drawing.close();
            play.close();
        }
    }

    /**
     * Get the heights of a jump over the place where it started, at the end of each step until the landing.
     * 
     * @param drawn The play, the hero on the ground.
     * @return The heights drawn, pixels, without the step of the landing.
     */
    private static List<Double> jump(Drawn drawn)
    {
        final double start = drawn.line(1.0);
        final List<Double> heights = new ArrayList<>();
        double last = start;
        boolean falls = false;
        for (int i = 0; i < PERIOD; i++)
        {
            drawn.step(i < HOLD);
            if (drawn.hero().isInAir())
            {
                heights.add(Double.valueOf(drawn.line(1.0) - start));
            }
            for (final double alpha : ALPHAS)
            {
                final double line = drawn.line(alpha);
                final boolean lands = !drawn.hero().isInAir();
                falls |= line < last - PRECISION;
                assertTrue(lands || !falls || line <= last + PRECISION, "no step back in the fall " + i);
                last = line;
            }
        }
        assertFalse(drawn.hero().isInAir(), "landed");
        return heights;
    }

    /**
     * Test the jumps of the ride: their heights are those of a jump of 1-1, step by step, from the place where the
     * hero sat; near the ground he does not go under the saddle, which moves.
     */
    @Test
    void testJumpAsOtherStages()
    {
        final List<Double> swamp;
        try (Drawn drawn = new Drawn(SWAMP))
        {
            for (int i = 0; i < LAND; i++)
            {
                drawn.step(false);
            }
            swamp = jump(drawn);
        }
        for (int i = 0; i < PLAYS; i++)
        {
            checkRide(LAND + i * SHIFT, swamp);
        }
    }

    /**
     * Check the jumps of a play of the ride.
     * 
     * @param steps The steps before the first one.
     * @param wanted The heights of a jump, pixels.
     */
    private static void checkRide(int steps, List<Double> wanted)
    {
        try (Drawn drawn = new Drawn(RIDE))
        {
            for (int i = 0; i < steps; i++)
            {
                drawn.step(false);
            }
            for (int j = 0; j < JUMPS; j++)
            {
                assertTrue(drawn.hero().isRiding(), "on the mount");
                final List<Double> ride = jump(drawn);
                assertEquals(wanted.size(), ride.size(), "steps of the jump");
                for (int i = 0; i < ride.size(); i++)
                {
                    final double height = wanted.get(i).doubleValue();
                    final double slack = i > ride.size() / 2 && height < SEATS * 2 ? SEATS : PRECISION;
                    assertEquals(height, ride.get(i).doubleValue(), slack, "after " + steps + " steps, step " + i);
                }
            }
        }
    }

    /**
     * Test the hero on the mount: he has its offset at every part of a step, and his column stays in the view.
     */
    @Test
    void testSitsOnTheMount()
    {
        try (Drawn drawn = new Drawn(RIDE))
        {
            for (int i = 0; i < LAND; i++)
            {
                drawn.step(false);
            }
            final PlayerView view = drawn.play.getView(0);
            final double column = drawn.drawing.getHeroX(view, 0, 1.0);
            for (int i = 0; i < PERIOD; i++)
            {
                drawn.step(false);
                final int seat = drawn.play.getLook(0).getMountHeight();
                for (final double alpha : ALPHAS)
                {
                    assertEquals(seat, drawn.drawing.getMountOffset(0, alpha), 0.0, "the offset of the mount");
                    assertEquals(column, drawn.drawing.getHeroX(view, 0, alpha), PRECISION, "his column");
                }
            }
        }
    }

    /**
     * Test the layers of the ride between two steps: their counter goes on by 3 pixels a step without a halt.
     */
    @Test
    void testLayersBetweenSteps()
    {
        try (Drawn drawn = new Drawn(RIDE))
        {
            drawn.step(false);
            drawn.step(false);
            final LayerCounters counters = drawn.drawing.getPicture(0).getCounters();
            final int end = counters.getRide();
            counters.setPart(0.0);
            assertEquals(end - SPEED, counters.getRide());
            counters.setPart(1.0 / SPEED);
            assertEquals(end - SPEED + 1, counters.getRide());
            counters.setPart(1.0);
            assertEquals(end, counters.getRide());
        }
    }
}
