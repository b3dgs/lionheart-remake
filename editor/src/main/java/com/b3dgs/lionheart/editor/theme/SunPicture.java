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
package com.b3dgs.lionheart.editor.theme;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngEncoder;

/**
 * Draws the sun of the themes of the day, {@value #IMAGE}: a disc of three colours that go out to nothing through an
 * ordered dithering, as the pictures of the Amiga do it. The game replaces the three colours by those of the sky
 * ({@link com.b3dgs.lionheart.theme.ThemeLight}), so the sun is as pale as the theme.
 * 
 * <p>
 * Run {@code java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.theme.SunPicture
 * game/src/main/resources} from the root to write it again.
 * </p>
 */
public final class SunPicture
{
    /** Key of the picture. */
    public static final String IMAGE = "worlds/custom/theme/sun.png";
    /** Side of the picture. */
    static final int SIZE = 40;

    /** Mask of a colour. */
    private static final int RGB = 0xFFFFFF;
    /** The colours of the picture, from the edge to the middle, ARGB, the first one seen through. */
    private static final int[] COLORS =
    {
        0x00000000, 0xFFFFCC77, 0xFFFFEE99, 0xFFFFFFFF
    };
    /** Radius of the plain middle, pixels. */
    private static final double PLAIN = 7.5;
    /** Side of the pattern of the dithering. */
    private static final int PATTERN = 4;
    /** Order of the pixels of the pattern. */
    private static final int[] ORDER =
    {
        0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5
    };

    /**
     * Write the picture.
     * 
     * @param args The data folder of the game.
     * @throws UncheckedIOException If it cannot be written.
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        if (args.length != 1)
        {
            throw new IllegalArgumentException("Usage: SunPicture <data folder>");
        }
        try (OutputStream output = Files.newOutputStream(new File(args[0], IMAGE).toPath()))
        {
            new PngEncoder().encode(draw(), output);
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    /**
     * Get the colours of the picture that the game replaces.
     * 
     * @return The colours, {@code 0xRRGGBB}, from the edge to the middle.
     */
    static int[] getSources()
    {
        final int[] sources = new int[COLORS.length - 1];
        for (int i = 0; i < sources.length; i++)
        {
            sources[i] = COLORS[i + 1] & RGB;
        }
        return sources;
    }

    /**
     * Draw the picture.
     * 
     * @return The pixels.
     */
    static PixelBuffer draw()
    {
        final PixelBuffer pixels = new PixelBuffer(SIZE, SIZE);
        final double middle = (SIZE - 1) / 2.0;
        for (int y = 0; y < SIZE; y++)
        {
            for (int x = 0; x < SIZE; x++)
            {
                final double distance = Math.sqrt((x - middle) * (x - middle) + (y - middle) * (y - middle));
                final double light = (COLORS.length - 1) * (middle - distance) / (middle - PLAIN);
                final double threshold = (ORDER[y % PATTERN * PATTERN + x % PATTERN] + 0.5) / ORDER.length;
                pixels.setPixel(x, y, COLORS[Math.clamp((int) Math.floor(light + threshold), 0, COLORS.length - 1)]);
            }
        }
        return pixels;
    }

    /**
     * No instance.
     */
    private SunPicture()
    {
        throw new UnsupportedOperationException();
    }
}
