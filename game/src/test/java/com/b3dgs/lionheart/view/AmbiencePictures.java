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
package com.b3dgs.lionheart.view;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Write pictures of a stage with its ambience, for the eye: what the tests cannot judge. A tool, run by hand from the
 * classes of the tests (docs/remake/themes.md, "Tests").
 */
public final class AmbiencePictures
{
    /** The arguments. */
    private static final String USAGE = "folder stage width height heroX heroY first every count [plain]";
    /** Number of arguments without the last one. */
    private static final int COUNT = 9;

    /**
     * Write the pictures {@code stage-width-heroX-heroY-step.png}.
     * 
     * @param args The folder, the stage as {@code 1-1}, the width and the height of the view, the place of the hero in
     *            pixels from the left and from the top of the map, that the camera shows, the first step drawn, the
     *            steps between two pictures and their number; then {@code plain} for the stage without its ambience.
     */
    public static void main(String[] args)
    {
        if (args.length < COUNT)
        {
            throw new IllegalArgumentException(USAGE);
        }
        final Path folder = Path.of(args[0]);
        final int[] values = new int[COUNT];
        for (int i = 2; i < COUNT; i++)
        {
            values[i] = Integer.parseInt(args[i]);
        }
        final ViewSize size = new ViewSize(values[2], values[3]);
        final PictureOptions options = args.length > COUNT ? ThemeVariant.PLAIN : PictureOptions.DEFAULT;
        try (PictureRig rig = new PictureRig(args[1], size, options, Copper.HERO_LINE))
        {
            Files.createDirectories(folder);
            rig.lookAt(values[4], values[5]);
            final int last = values[6] + values[7] * (values[8] - 1);
            for (int step = 1; step <= last; step++)
            {
                rig.getPicture().step();
                if (step >= values[6] && (step - values[6]) % values[7] == 0)
                {
                    rig.draw();
                    rig.write(folder.resolve(args[1] + "-" + args[2] + "-" + args[4] + "-" + args[5] + "-"
                                             + String.format("%05d", step)
                                             + ".png"));
                }
            }
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    /**
     * No instance.
     */
    private AmbiencePictures()
    {
        throw new UnsupportedOperationException();
    }
}
