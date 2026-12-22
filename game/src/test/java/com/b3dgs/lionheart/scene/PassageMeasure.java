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
import java.util.Locale;
import java.util.concurrent.locks.LockSupport;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;

import com.b3dgs.lionengine.platform.ThreadWorkerPool;

/**
 * The measure of the budget of a passage (docs/remake/passage.md, "Budget"), a tool started by hand: the time of each step of the route from
 * {@code meet-1} to {@code meet-2}, its drawing included, with real workers and at the rate of the game. No test: the time
 * depends on the machine. The structure of the budget is tested by {@link PassageTest}. How to start it is in the
 * document.
 */
final class PassageMeasure
{
    /** The start of the lines printed. */
    static final String TITLE = "PASSAGE";
    /** Runs measured, the first one with a cold machine. */
    private static final int RUNS = 4;
    /** Steps of a run. */
    private static final int STEPS = 900;
    /** Steps left out at the start of a run: the load of the first stage. */
    private static final int START = 5;
    /** Time of a step, nanoseconds. */
    private static final long STEP = 20_000_000L;
    /** Nanoseconds in a millisecond. */
    private static final double MILLI = 1.0E6;

    /**
     * Measure the runs and print them.
     * 
     * @param args Nothing.
     */
    public static void main(String[] args)
    {
        System.out.println(TITLE + " cores " + Runtime.getRuntime().availableProcessors());
        for (int run = 0; run < RUNS; run++)
        {
            measure(run);
        }
    }

    /**
     * Measure a run and print it.
     * 
     * @param run The number of the run.
     */
    private static void measure(int run)
    {
        final long[] times = new long[STEPS];
        final long[] work = new long[STEPS];
        final ThreadMXBean threads = ManagementFactory.getThreadMXBean();
        int first = -1;
        int ready = -1;
        int crossed = -1;
        int last = -1;
        final ThreadWorkerPool pool = new ThreadWorkerPool(2);
        try (PassagePlay test = new PassagePlay(PassagePlay.WIDE, Game.createResources(), pool))
        {
            long next = System.nanoTime();
            for (int i = 0; i < STEPS; i++)
            {
                next += STEP;
                final long start = System.nanoTime();
                final long before = threads.getCurrentThreadCpuTime();
                test.stepAlone();
                final int released = test.getTextures().getReleased();
                test.present(0.5);
                times[i] = System.nanoTime() - start;
                work[i] = threads.getCurrentThreadCpuTime() - before;
                final PassageRun passage = test.getScene().getStage().getPassage();
                first = first < 0 && passage != null && passage.getLoad() != null ? i : first;
                ready = ready < 0 && first >= 0 && passage != null && passage.getLoad().isReady() ? i : ready;
                crossed = crossed < 0 && test.isCrossed() ? i : crossed;
                last = crossed >= 0 && released > 0 ? i : last;
                LockSupport.parkNanos(next - System.nanoTime());
            }
        }
        finally
        {
            pool.close();
        }
        final int from = first;
        final int to = ready;
        final int seam = crossed;
        final int end = last;
        print(run, "before the load, steps " + START + " to " + (from - 1), times, work, i -> i >= START && i < from);
        print(run, "load, steps " + from + " to " + to, times, work, i -> i >= from && i <= to);
        print(run, "change, step " + seam, times, work, i -> i == seam);
        print(run, "first step after it", times, work, i -> i == seam + 1);
        print(run, "release, steps " + (seam + 1) + " to " + end, times, work, i -> i > seam && i <= end);
        print(run, "whole passage", times, work, i -> i >= from && i <= end);
    }

    /**
     * Print the median and the longest of some steps.
     * 
     * @param run The number of the run.
     * @param name The name of the steps.
     * @param times The time of each step, nanoseconds.
     * @param work The time of the processor in each step, nanoseconds: without the waits for the other programs.
     * @param kept Tells the steps.
     */
    private static void print(int run, String name, long[] times, long[] work, IntPredicate kept)
    {
        final long[] shown = IntStream.range(0, times.length).filter(kept).mapToLong(i -> times[i]).sorted().toArray();
        final long[] worked = IntStream.range(0, work.length).filter(kept).mapToLong(i -> work[i]).sorted().toArray();
        System.out.printf(Locale.ROOT,
                          "%s run %d, %s: median %.2f ms, longest %.2f ms; processor %.2f ms, %.2f ms%n",
                          TITLE,
                          Integer.valueOf(run),
                          name,
                          Double.valueOf(shown[shown.length / 2] / MILLI),
                          Double.valueOf(shown[shown.length - 1] / MILLI),
                          Double.valueOf(worked[worked.length / 2] / MILLI),
                          Double.valueOf(worked[worked.length - 1] / MILLI));
    }

    /**
     * Private constructor.
     */
    private PassageMeasure()
    {
        throw new UnsupportedOperationException();
    }
}
