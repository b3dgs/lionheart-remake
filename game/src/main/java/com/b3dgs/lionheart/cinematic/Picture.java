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
package com.b3dgs.lionheart.cinematic;

import java.util.Arrays;
import java.util.Objects;

import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * A picture of a {@link PictureTable}.
 * 
 * @param name The name.
 * @param file The file.
 * @param width The width of a frame, pixels.
 * @param height The height of a frame, pixels.
 * @param frames The number of frames, row by row from the top left.
 * @param palette The colours, 12 bits each.
 * @param lines The colours of each line, as many per line as the palette, empty when the colours are those of the
 *            screen.
 */
public record Picture(String name,
                      ResourceKey file,
                      int width,
                      int height,
                      int frames,
                      int[] palette,
                      int[] lines)
{
    /**
     * Check the picture.
     * 
     * @param name The name.
     * @param file The file.
     * @param width The width of a frame, pixels.
     * @param height The height of a frame, pixels.
     * @param frames The number of frames, row by row from the top left.
     * @param palette The colours, 12 bits each.
     * @param lines The colours of each line, as many per line as the palette, empty when the colours are those
     *            of the screen.
     */
    public Picture
    {
        palette = palette.clone();
        lines = lines.clone();
    }

    /**
     * Get the colours of each line.
     * 
     * @return The colours, as many per line as the palette, a copy, empty when the colours are those of the
     *         screen.
     */
    @Override
    public int[] lines()
    {
        return lines.clone();
    }

    /**
     * Get the colours.
     * 
     * @return The colours, 12 bits each, a copy.
     */
    @Override
    public int[] palette()
    {
        return palette.clone();
    }

    @Override
    public boolean equals(Object object)
    {
        if (this == object)
        {
            return true;
        }
        return object instanceof Picture(String otherName,
                                         ResourceKey otherFile,
                                         int otherWidth,
                                         int otherHeight,
                                         int otherFrames,
                                         int[] otherPalette,
                                         int[] otherLines)
               && name.equals(otherName)
               && file.equals(otherFile)
               && width == otherWidth
               && height == otherHeight
               && frames == otherFrames
               && Arrays.equals(palette, otherPalette)
               && Arrays.equals(lines, otherLines);
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(name, file, Integer.valueOf(width), Integer.valueOf(height), Integer.valueOf(frames))
               * 31 * 31 + Arrays.hashCode(palette) * 31 + Arrays.hashCode(lines);
    }

    @Override
    public String toString()
    {
        return "Picture[name=" + name
               + ", file=" + file
               + ", width=" + width
               + ", height=" + height
               + ", frames=" + frames
               + ", palette=" + Arrays.toString(palette)
               + ", lines=" + Arrays.toString(lines) + "]";
    }
}
