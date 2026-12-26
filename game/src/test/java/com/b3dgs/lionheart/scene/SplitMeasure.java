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

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.UnaryOperator;

import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Measures the cost of a frame of one player, of two players on one view and of two players each with his view, on the
 * renderer of the desktop without a window (docs/remake/coop.md, "Cost of a frame"): a program run by hand, not a test.
 */
public final class SplitMeasure
{
    /** Name of the tool in its lines. */
    private static final String TITLE = "SplitMeasure";
    /** The views measured. */
    private static final List<ViewSize> SIZES = List.of(new ViewSize(320, 240), new ViewSize(426, 240));
    /** The stages: a swamp with its ambience, the ride, the flight, a tower in the lava. */
    private static final List<String> STAGES = List.of("1-1", "5-1", "6-1", "7-1");
    /** Capacity of the buffer of the frame. */
    private static final int CAPACITY = 16384;
    /** Steps of a run. */
    private static final int STEPS = 1000;
    /** Steps not counted at its start. */
    private static final int START = 100;
    /** Runs of each case, the first ones to warm the Java machine. */
    private static final int RUNS = 3;
    /** Steps a hero walks one way. */
    private static final int WALK = 60;
    /** Nanoseconds in a millisecond. */
    private static final double MILLI = 1_000_000.0;

    /**
     * Measure every case and print the last run of each.
     * 
     * @param args None.
     */
    public static void main(String[] args)
    {
        for (int run = 1; run <= RUNS; run++)
        {
            for (final ViewSize size : SIZES)
            {
                for (final String stage : STAGES)
                {
                    measure(stage, size, 1, 1, run);
                    measure(stage, size, 2, 1, run);
                    measure(stage, size, 2, 2, run);
                }
            }
        }
    }

    /**
     * Measure a run: the heroes walk to and fro, their hit points full, one of a split screen far from the other in
     * the first stage.
     * 
     * @param id The stage.
     * @param size The size of the frame.
     * @param players The players.
     * @param views The views.
     * @param run The number of the run.
     */
    private static void measure(String id, ViewSize size, int players, int views, int run)
    {
        final ResourceKey key = new ResourceKey("worlds/world-" + id.charAt(0) + "/levels/" + id + "/stage.json");
        final long[] steps = new long[STEPS - START];
        final long[] frames = new long[STEPS - START];
        final ThreadMXBean threads = ManagementFactory.getThreadMXBean();
        final CommandBuffer commands = new CommandBuffer(size.width(), size.height(), CAPACITY);
        try (DrawnStage stage = new DrawnStage(key, size, UnaryOperator.identity(), players, views))
        {
            final StagePlay play = stage.getPlay();
            if (views > 1 && "1-1".equals(id))
            {
                play.place(1, SplitScreenTest.FAR, play.getStarts().getStartFeet(SplitScreenTest.FAR, SplitScreenTest.FAR_FEET));
            }
            for (int step = 0; step < STEPS; step++)
            {
                for (int player = 0; player < players; player++)
                {
                    play.getStock(player).setHitPoints(play.getStock(player).getHearts());
                    final ActionFrame input = stage.getInput(player);
                    final boolean right = step / WALK % 2 == 0;
                    input.setDigital(Actions.RIGHT, right, right && step % WALK == 0, !right && step % WALK == 0);
                    input.setDigital(Actions.LEFT, !right, !right && step % WALK == 0, right && step % WALK == 0);
                }
                final long before = threads.getCurrentThreadCpuTime();
                stage.step(1);
                final long middle = threads.getCurrentThreadCpuTime();
                stage.present(commands, 0.5);
                final long after = threads.getCurrentThreadCpuTime();
                if (step >= START)
                {
                    steps[step - START] = middle - before;
                    frames[step - START] = after - middle;
                }
            }
        }
        if (run == RUNS)
        {
            print(id + " " + size.width() + ", " + players + " players, " + views + " views", steps, frames);
        }
    }

    /**
     * Print the median of the steps and of the frames, and the time that 99 of 100 do not pass.
     * 
     * @param name The name of the case.
     * @param steps The time of the processor of each step, nanoseconds.
     * @param frames The time of the processor of each frame, nanoseconds.
     */
    private static void print(String name, long[] steps, long[] frames)
    {
        Arrays.sort(steps);
        Arrays.sort(frames);
        final int most = steps.length * 99 / 100;
        System.out.printf(Locale.ROOT,
                          "%s %s: step median %.2f ms, 99 %% %.2f ms; frame median %.2f ms, 99 %% %.2f ms%n",
                          TITLE,
                          name,
                          Double.valueOf(steps[steps.length / 2] / MILLI),
                          Double.valueOf(steps[most] / MILLI),
                          Double.valueOf(frames[frames.length / 2] / MILLI),
                          Double.valueOf(frames[most] / MILLI));
    }

    /**
     * Private constructor.
     */
    private SplitMeasure()
    {
        throw new UnsupportedOperationException();
    }
}
