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
package com.b3dgs.lionheart.editor;

import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.file.FileProvider;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.reach.Budget;
import com.b3dgs.lionheart.scene.StageStart;

/**
 * The check of the routes of a stage (requirement E4, "Checks"): each checkpoint and each exit of its level, with the
 * steps of a route of the real hero, or no route found within the budget and the nearest place he reached
 * ({@link StageRoutes}). No route found is a warning, never a proof. It takes seconds to minutes and the editor has no
 * command of an extension that runs apart from its window, so it is asked by {@link #main(String[])}.
 */
public final class ReachCheck
{
    /** Arguments before the version of the levels. */
    private static final int ARGS = 2;
    /** Nanoseconds in a second. */
    private static final double NANOS = 1.0E9;

    /**
     * Print the checkpoints and the exits of a stage, each with the steps of its route or the nearest place reached.
     * 
     * @param args The data folder, the stage file, then the version of the levels, {@code normal} if none.
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        if (args.length < ARGS || args.length > ARGS + 1)
        {
            throw new IllegalArgumentException("Usage: ReachCheck <data folder> <stage file key> [levels]");
        }
        final Resources resources = new Resources(new FileProvider(new File(args[0])));
        final String levels = args.length > ARGS ? args[ARGS] : StageStart.NORMAL;
        final Budget budget = Budget.DEFAULT.withHurts(Stock.HEARTS_NEW_GAME - 1);
        try (PrintStream out = new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8))
        {
            final long start = System.nanoTime();
            final StageRoutes stage = new StageRoutes(resources, new ResourceKey(args[1]), levels, budget);
            final List<StageRoute> routes = stage.search(out::println);
            final long found = routes.stream().filter(route -> route.answer().found()).count();
            out.println(String.format(Locale.ROOT,
                                      "%d of %d reached, %.1f s on %d cores",
                                      Long.valueOf(found),
                                      Integer.valueOf(routes.size()),
                                      Double.valueOf((System.nanoTime() - start) / NANOS),
                                      Integer.valueOf(Runtime.getRuntime().availableProcessors())));
        }
    }

    /**
     * Create the check.
     */
    private ReachCheck()
    {
        throw new UnsupportedOperationException();
    }
}
