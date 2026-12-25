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
package com.b3dgs.lionheart.actor;

/**
 * The offsets of an animation of the original (docs/reference/formats/nmy.md, "Animation"): the offset of its chunk,
 * added to the position of the object for its picture and its box in every step ({@code geg_chunkOffX},
 * {@code geg_chunkOffY}, docs/reference/specs/objects.md, "One object in the step", 7), and the offset of each frame,
 * which only the types that read it add (objects.md, "GetOffset"). Pixels, y downwards, as in the original.
 */
public final class ActorOffsets
{
    /** No offset. */
    public static final ActorOffsets NONE = new ActorOffsets(0, 0, new int[0], new int[0]);

    /** Horizontal offset of the chunk, pixels. */
    private final int chunkX;
    /** Vertical offset of the chunk, pixels, downwards. */
    private final int chunkY;
    /** Horizontal offset of each frame, pixels. */
    private final int[] framesX;
    /** Vertical offset of each frame, pixels, downwards. */
    private final int[] framesY;

    /**
     * Create the offsets.
     * 
     * @param chunkX The horizontal offset of the chunk, pixels.
     * @param chunkY The vertical offset of the chunk, pixels, downwards.
     * @param framesX The horizontal offset of each frame, pixels, copied.
     * @param framesY The vertical offset of each frame, pixels, downwards, copied.
     */
    public ActorOffsets(int chunkX, int chunkY, int[] framesX, int[] framesY)
    {
        super();

        this.chunkX = chunkX;
        this.chunkY = chunkY;
        this.framesX = framesX.clone();
        this.framesY = framesY.clone();
    }

    /**
     * Get the horizontal offset of the chunk.
     * 
     * @return The offset, pixels.
     */
    public int getChunkX()
    {
        return chunkX;
    }

    /**
     * Get the vertical offset of the chunk.
     * 
     * @return The offset, pixels, downwards.
     */
    public int getChunkY()
    {
        return chunkY;
    }

    /**
     * Get the horizontal offset of a frame.
     * 
     * @param frame The index of the frame in the animation.
     * @return The offset, pixels, 0 if the frame has none.
     */
    public int getFrameX(int frame)
    {
        return frame >= 0 && frame < framesX.length ? framesX[frame] : 0;
    }

    /**
     * Get the vertical offset of a frame.
     * 
     * @param frame The index of the frame in the animation.
     * @return The offset, pixels, downwards, 0 if the frame has none.
     */
    public int getFrameY(int frame)
    {
        return frame >= 0 && frame < framesY.length ? framesY[frame] : 0;
    }
}
