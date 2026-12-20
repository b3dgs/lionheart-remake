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
package com.b3dgs.lionheart.convert.picture;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.IntStream;

/**
 * The animations of an actor, from the frames of a chunk of {@code original/animations.tsv}. A chunk is a list of
 * entries, each one step of 1/50 second: a picture (object and frame), or a marker that ends a part. A part gives one
 * animation:
 * 
 * <ul>
 * <li>{@code 0,0}: the part plays once;</li>
 * <li>{@code 0,-n}: the part loops back by {@code n} entries (markers count as entries). {@code n} = 1 holds the last
 * picture: once. Back to the start of the part: loop. Back inside the part: the pictures before play once, then the
 * others loop, as {@code -loop}. Back before the part: the pictures from there to the next marker follow, played
 * once as {@code -loop} when that marker stops ({@code 0,0} or {@code 0,-1}: the closing part of a passive part ends
 * closed, the turn of a fish ends on its swim picture); else the loop is from there, the markers left out;</li>
 * <li>{@code 0,n}: the part plays forward and backward: ping-pong.</li>
 * </ul>
 * 
 * <p>
 * The first part is named as the chunk in lowercase, the next ones with {@code -2}, {@code -3}. Each picture is
 * repeated as many steps as it stays, so a run of the same picture is one frame with its duration.
 * </p>
 */
final class ActorAnimations
{
    /** Value of an animation that plays once. */
    static final String ONCE = "once";
    /** Value of an animation that loops. */
    static final String LOOP = "loop";
    /** Value of an animation that plays forward and backward. */
    static final String PING_PONG = "ping-pong";
    /** Separator of the entries. */
    private static final String SPACE = " ";
    /** Separator of the fields of an entry and of a name. */
    private static final String COMMA = ",";
    /** Separator of a name and the number of a part. */
    private static final String DASH = "-";
    /** Bits of the number of a frame in a key. */
    private static final int FRAME_BITS = 8;
    /** Suffix of the part of an animation that loops after a first part. */
    private static final String LOOP_SUFFIX = "-loop";

    /** The animations, by name. */
    private final Map<String, Animation> animations = new LinkedHashMap<>();
    /** Horizontal offset of the chunk being added. */
    private int chunkX;
    /** Vertical offset of the chunk being added. */
    private int chunkY;
    /** Offset of each entry of the chunk being added, as {@code x,y}. */
    private int[][] entryOffsets = new int[0][];

    /**
     * Create the animations of an actor.
     */
    ActorAnimations()
    {
        super();
    }

    /**
     * Get the animations.
     * 
     * @return The animations by name, in the order of the file.
     */
    Map<String, Animation> getAnimations()
    {
        return animations;
    }

    /**
     * Add the animations of a chunk.
     * 
     * @param chunk The identifier of the chunk, for example {@code MOVE}.
     * @param frames The column {@code frames}: entries {@code object,frame} separated by a space.
     * @param cells The cell of the sheet of each picture, by {@link #key(int, int)}.
     * @throws IOException If the chunk is read twice or has a picture without cell.
     */
    void add(String chunk, String frames, Map<Integer, Integer> cells) throws IOException
    {
        add(chunk, new int[2], frames, "", cells);
    }

    /**
     * Add the animations of a chunk with its offsets.
     * 
     * @param chunk The identifier of the chunk, for example {@code MOVE}.
     * @param chunkOffset The offset of the chunk, {@code x} then {@code y}, pixels, y downwards.
     * @param frames The column {@code frames}: entries {@code object,frame} separated by a space.
     * @param offsets The column {@code offsets}: an entry {@code x,y} per entry of the frames, separated by a space,
     *            may be empty.
     * @param cells The cell of the sheet of each picture, by {@link #key(int, int)}.
     * @throws IOException If the chunk is read twice or has a picture without cell.
     */
    void add(String chunk, int[] chunkOffset, String frames, String offsets, Map<Integer, Integer> cells)
            throws IOException
    {
        chunkX = chunkOffset[0];
        chunkY = chunkOffset[1];
        final String trimmed = offsets.trim();
        if (trimmed.isEmpty())
        {
            entryOffsets = new int[0][];
        }
        else
        {
            final String[] list = trimmed.split(SPACE);
            entryOffsets = new int[list.length][];
            for (int i = 0; i < list.length; i++)
            {
                final String[] pair = list[i].split(COMMA);
                entryOffsets[i] = new int[]
                {
                    Integer.parseInt(pair[0]), Integer.parseInt(pair[1])
                };
            }
        }
        final String[] tokens = frames.trim().split(SPACE);
        final int[][] entries = new int[tokens.length][];
        for (int i = 0; i < tokens.length; i++)
        {
            final String[] pair = tokens[i].split(COMMA);
            entries[i] = new int[]
            {
                Integer.parseInt(pair[0]), Integer.parseInt(pair[1])
            };
        }
        final String name = chunk.toLowerCase(Locale.ROOT);
        int start = 0;
        int part = 1;
        for (int m = 0; m < entries.length; m++)
        {
            if (entries[m][0] == 0)
            {
                final String base = part == 1 ? name : name + DASH + part;
                marker(base, entries, start, m, cells);
                start = m + 1;
                part++;
            }
        }
        if (start < entries.length)
        {
            put(part == 1 ? name : name + DASH + part, run(entries, start, entries.length, cells), ONCE);
        }
    }

    /**
     * Get the key of a picture.
     * 
     * @param object The number of the object, from 1.
     * @param frame The number of the frame.
     * @return The key.
     */
    static int key(int object, int frame)
    {
        return object << FRAME_BITS | frame;
    }

    /**
     * Get the object of a key.
     * 
     * @param key The key of a picture.
     * @return The number of the object.
     */
    static int object(int key)
    {
        return key >> FRAME_BITS;
    }

    /**
     * Get the frame of a key.
     * 
     * @param key The key of a picture.
     * @return The number of the frame.
     */
    static int frame(int key)
    {
        return key & (1 << FRAME_BITS) - 1;
    }

    /**
     * Add the animation of a part from its marker.
     * 
     * @param base The name of the part.
     * @param entries The entries of the chunk.
     * @param start The first entry of the part.
     * @param end The entry of the marker.
     * @param cells The cells of the pictures.
     * @throws IOException If a picture has no cell or the name is used twice.
     */
    private void marker(String base, int[][] entries, int start, int end, Map<Integer, Integer> cells)
            throws IOException
    {
        final int value = entries[end][1];
        if (value == 0 || value == -1)
        {
            put(base, run(entries, start, end, cells), ONCE);
        }
        else if (value > 0)
        {
            put(base, run(entries, start, end, cells), PING_PONG);
        }
        else
        {
            final int target = end + value;
            final int stop = target >= 0 && target < start ? findStop(entries, target, start) : -1;
            if (stop >= 0)
            {
                put(base, run(entries, start, end, cells), ONCE);
                put(base + LOOP_SUFFIX, run(entries, target, stop, cells), ONCE);
            }
            else if (target <= start)
            {
                put(base, run(entries, Math.max(0, target), end, cells), LOOP);
            }
            else
            {
                put(base, run(entries, start, target, cells), ONCE);
                put(base + LOOP_SUFFIX, run(entries, target, end, cells), LOOP);
            }
        }
    }

    /**
     * Find the marker that stops a jump back before its part ({@code UpdateFramePointer}, objects.md): from the target
     * the pictures play forward to the next marker, and a marker {@code 0,0} or {@code 0,-1} keeps the last picture.
     * 
     * @param entries The entries of the chunk.
     * @param target The entry the jump goes back to.
     * @param start The first entry of the part that jumps.
     * @return The entry of the marker that stops, -1 if the next marker does not stop.
     */
    private static int findStop(int[][] entries, int target, int start)
    {
        int marker = target;
        while (marker < start && entries[marker][0] > 0)
        {
            marker++;
        }
        final boolean stops = marker < start && (entries[marker][1] == 0 || entries[marker][1] == -1);
        return stops ? marker : -1;
    }

    /**
     * Get the pictures of some entries as frames: a run of the same picture is one frame.
     * 
     * @param entries The entries.
     * @param from The first entry.
     * @param to The entry after the last.
     * @param cells The cells of the pictures.
     * @return The runs, a cell, its number of steps and its first entry.
     * @throws IOException If a picture has no cell.
     */
    private List<int[]> run(int[][] entries, int from, int to, Map<Integer, Integer> cells) throws IOException
    {
        final List<int[]> runs = new ArrayList<>();
        for (int i = from; i < to; i++)
        {
            if (entries[i][0] > 0)
            {
                final Integer cell = cells.get(Integer.valueOf(key(entries[i][0], entries[i][1])));
                if (cell == null)
                {
                    throw new IOException("Picture without cell: " + entries[i][0] + COMMA + entries[i][1]);
                }
                if (!runs.isEmpty() && runs.get(runs.size() - 1)[0] == cell.intValue()
                    && sameOffset(runs.get(runs.size() - 1)[2], i))
                {
                    runs.get(runs.size() - 1)[1]++;
                }
                else
                {
                    runs.add(new int[]
                    {
                        cell.intValue(), 1, i
                    });
                }
            }
        }
        return runs;
    }

    /**
     * Check if two entries have the same offset.
     * 
     * @param a The first entry.
     * @param b The second entry.
     * @return {@code true} if equal.
     */
    private boolean sameOffset(int a, int b)
    {
        final int[] oa = a < entryOffsets.length ? entryOffsets[a] : new int[2];
        final int[] ob = b < entryOffsets.length ? entryOffsets[b] : new int[2];
        return oa[0] == ob[0] && oa[1] == ob[1];
    }

    /**
     * Add an animation, unless it has no picture.
     * 
     * @param name The name.
     * @param runs The runs, a cell and its number of steps.
     * @param loop How it plays.
     * @throws IOException If the name is used twice.
     */
    private void put(String name, List<int[]> runs, String loop) throws IOException
    {
        if (runs.isEmpty())
        {
            return;
        }
        final List<Integer> cells = new ArrayList<>();
        final List<Integer> steps = new ArrayList<>();
        final List<int[]> frameOffsets = new ArrayList<>();
        boolean any = chunkX != 0 || chunkY != 0;
        for (final int[] r : runs)
        {
            cells.add(Integer.valueOf(r[0]));
            steps.add(Integer.valueOf(r[1]));
            final int[] offset = r[2] < entryOffsets.length ? entryOffsets[r[2]] : new int[2];
            frameOffsets.add(offset);
            any |= offset[0] != 0 || offset[1] != 0;
        }
        final Animation animation = any ? new Animation(cells, steps, loop, new int[]
        {
            chunkX, chunkY
        }, frameOffsets) : new Animation(cells, steps, loop, null, List.of());
        if (animations.put(name, animation) != null)
        {
            throw new IOException("Animation twice: " + name);
        }
    }

    /**
     * An animation.
     * 
     * @param cells The cell of each frame.
     * @param steps The duration of each frame, in steps of 1/50 second.
     * @param loop {@code once}, {@code loop} or {@code ping-pong}.
     * @param chunk The offset of the chunk, {@code x} then {@code y}, or {@code null} if the animation has no offset.
     * @param offsets The offset {@code x,y} of the first entry of each frame, empty if no offset.
     */
    record Animation(List<Integer> cells, List<Integer> steps, String loop, int[] chunk, List<int[]> offsets)
    {
        /**
         * Compare by content, the arrays included.
         * 
         * @param object The other object.
         * @return {@code true} if equal.
         */
        @Override
        public boolean equals(Object object)
        {
            if (this == object)
            {
                return true;
            }
            if (!(object instanceof Animation(var c, var s, var l, var k, var o)))
            {
                return false;
            }
            return cells.equals(c)
                   && steps.equals(s)
                   && Objects.equals(loop, l)
                   && Arrays.equals(chunk, k)
                   && offsets.size() == o.size()
                   && IntStream.range(0, offsets.size())
                               .allMatch(i -> Arrays.equals(offsets.get(i), o.get(i)));
        }

        /**
         * Hash by content, the arrays included.
         * 
         * @return The hash.
         */
        @Override
        public int hashCode()
        {
            int result = Objects.hash(cells, steps, loop) * 31 + Arrays.hashCode(chunk);
            for (final int[] offset : offsets)
            {
                result = result * 31 + Arrays.hashCode(offset);
            }
            return result;
        }

        /**
         * Describe the content, the arrays included.
         * 
         * @return The description.
         */
        @Override
        public String toString()
        {
            return "Animation[cells=" + cells + ", steps=" + steps + ", loop=" + loop + ", chunk="
                   + Arrays.toString(chunk) + ", offsets=" + offsets.stream().map(Arrays::toString).toList() + "]";
        }
    }
}
