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

import com.b3dgs.lionengine.graphics.Animation;
import com.b3dgs.lionengine.graphics.AnimationLoop;
import com.b3dgs.lionheart.core.Scale;

/**
 * The animation of an actor in the logic, advanced by its behaviour, one call per step at most, as the original does
 * (docs/reference/specs/objects.md, "Animation", "FindChunk", "NextPhase", "UpdateFramePointer"): nothing moves by
 * itself.
 * 
 * <p>
 * An animation of the original (a chunk: {@code MOVE}, {@code TURN}...) is cut in parts by its markers; the sheet has
 * one animation per part, the first named as the chunk in lower case ({@code move}), the next ones with their number
 * ({@code move-2} for part 1). A part that loops back to an entry after its start is {@code <name>} played once, then
 * {@code <name>-loop} (docs/game.md, open point "Sprites of the actors"). Each frame of the sheet lasts its duration in
 * steps ({@link Scale#toSteps(double)}), the repeated entries of the original.
 * 
 * <p>
 * {@link #advance()} gives {@link #RUNNING}, {@link #END} (the part ended, the frame does not change and the next calls
 * give the same) or {@link #LOOPED} (the part looped, or a backward play reached its start).
 */
public final class ActorAnimation
{
    /** Code of an advance: the part goes on. */
    public static final int RUNNING = 0;
    /** Code of an advance: the part ended, at every call from now on. */
    public static final int END = -1;
    /** Code of an advance: the part looped. */
    public static final int LOOPED = 1;
    /** Separator of the name of a part and its number. */
    private static final String PART_SEPARATOR = "-";
    /** Suffix of the animation that follows a part played once and then looped. */
    private static final String LOOP = "-loop";
    /** Frame of no animation. */
    private static final int NO_FRAME = -1;

    /** The sheet of the actor, {@code null} for none. */
    private ActorSheet sheet;
    /** The name of the chunk, {@code null} for none. */
    private String chunk;
    /** The part of the chunk. */
    private int part;
    /** The name of the animation of the sheet played. */
    private String name;
    /** The animation played, {@code null} for none. */
    private Animation animation;
    /** The index of the frame in the animation. */
    private int index;
    /** The steps spent in the frame. */
    private int steps;
    /** Way of a ping-pong animation: 1 forwards, -1 backwards. */
    private int way = 1;
    /** The frame without an animation. */
    private int shown = NO_FRAME;
    /** {@code true} once the part ended. */
    private boolean ended;
    /** {@code true} when the part is played from its last frame to its first one. */
    private boolean backward;

    /**
     * Create an animation without a sheet.
     */
    public ActorAnimation()
    {
        super();
    }

    /**
     * Get the name of the animation of a part.
     * 
     * @param chunk The name of the chunk, lower case.
     * @param part The part, from 0.
     * @return The name of its animation in the sheet.
     */
    public static String getName(String chunk, int part)
    {
        if (part == 0)
        {
            return chunk;
        }
        return chunk + PART_SEPARATOR + (part + 1);
    }

    /**
     * Set the sheet, and stop the animation.
     * 
     * @param sheet The sheet, {@code null} for none.
     */
    public void setSheet(ActorSheet sheet)
    {
        this.sheet = sheet;
        clear();
    }

    /**
     * Stop the animation.
     */
    public void clear()
    {
        shown = NO_FRAME;
        chunk = null;
        part = 0;
        name = null;
        animation = null;
        index = 0;
        steps = 0;
        way = 1;
        ended = false;
        backward = false;
    }

    /**
     * Start part 0 of a chunk (objects.md, "FindChunk"): it starts again even if it is the current one. Nothing changes
     * if the sheet has no such animation.
     * 
     * @param chunk The name of the chunk, lower case.
     * @return {@code true} if it exists.
     */
    public boolean start(String chunk)
    {
        return start(chunk, 0);
    }

    /**
     * Start a part of a chunk (objects.md, "FindChunk", then "NextPhase" part times). Nothing changes if the sheet has
     * no such animation.
     * 
     * @param chunk The name of the chunk, lower case.
     * @param part The part, from 0.
     * @return {@code true} if it exists.
     */
    public boolean start(String chunk, int part)
    {
        final String started = getName(chunk, part);
        final Animation found = sheet != null ? sheet.getAnimation(started) : null;
        if (found == null)
        {
            return false;
        }
        this.chunk = chunk;
        this.part = part;
        play(started, found);
        return true;
    }

    /**
     * Start part 0 of a chunk played backwards, from its last frame to its first one, then again from its last frame
     * if it loops, else it ends on its first frame: the walk of boss 7 to the left (docs/reference/specs/bosses.md,
     * "Boss 7: the demon"). Nothing changes if the sheet has no such animation.
     * 
     * @param chunk The name of the chunk, lower case.
     * @return {@code true} if it exists.
     */
    public boolean startBackward(String chunk)
    {
        final boolean found = start(chunk, 0);
        if (found)
        {
            backward = true;
            index = animation.getFrameCount() - 1;
        }
        return found;
    }

    /**
     * Tell if the part is played backwards ({@link #startBackward(String)}).
     * 
     * @return {@code true} if it is.
     */
    public boolean isBackward()
    {
        return backward;
    }

    /**
     * Go to the next part of the chunk (objects.md, "NextPhase"). Nothing changes if there is none.
     * 
     * @return {@code true} if it exists.
     */
    public boolean nextPart()
    {
        if (chunk == null)
        {
            return false;
        }
        return start(chunk, part + 1);
    }

    /**
     * Advance by one step (objects.md, "UpdateFramePointer").
     * 
     * @return {@link #RUNNING}, {@link #END} or {@link #LOOPED}.
     */
    public int advance()
    {
        if (animation == null || ended)
        {
            return END;
        }
        steps++;
        return steps < getSteps(index) ? RUNNING : nextFrame();
    }

    /**
     * Go to the next frame, at the end of the steps of a frame.
     * 
     * @return The code.
     */
    private int nextFrame()
    {
        steps = 0;
        final AnimationLoop loop = animation.getLoop();
        final int code;
        if (backward)
        {
            code = advanceBackward(loop);
        }
        else if (loop == AnimationLoop.PING_PONG)
        {
            code = advancePingPong();
        }
        else if (index + 1 < animation.getFrameCount())
        {
            index++;
            code = RUNNING;
        }
        else
        {
            code = advanceLast(loop);
        }
        return code;
    }

    /**
     * Advance from the last frame of an animation that does not play back.
     * 
     * @param loop The loop of the animation.
     * @return The code.
     */
    private int advanceLast(AnimationLoop loop)
    {
        final Animation next = sheet.getAnimation(name + LOOP);
        final int code;
        if (loop == AnimationLoop.LOOP)
        {
            index = 0;
            code = LOOPED;
        }
        else if (next != null)
        {
            play(name + LOOP, next);
            code = LOOPED;
        }
        else
        {
            ended = true;
            steps = getSteps(index) - 1;
            code = END;
        }
        return code;
    }

    /**
     * Advance an animation played backwards: to the previous frame, from the first one to the last one if it loops,
     * else it ends.
     * 
     * @param loop The loop of the animation.
     * @return The code.
     */
    private int advanceBackward(AnimationLoop loop)
    {
        final int code;
        if (index > 0)
        {
            index--;
            code = RUNNING;
        }
        else if (loop == AnimationLoop.LOOP || loop == AnimationLoop.PING_PONG)
        {
            index = animation.getFrameCount() - 1;
            code = LOOPED;
        }
        else
        {
            ended = true;
            steps = getSteps(index) - 1;
            code = END;
        }
        return code;
    }

    /**
     * Advance a ping-pong animation: forwards to the last frame, backwards to the first, which is a loop.
     * 
     * @return The code.
     */
    private int advancePingPong()
    {
        final int count = animation.getFrameCount();
        int code = RUNNING;
        if (count > 1)
        {
            if (index + way >= count)
            {
                way = -1;
            }
            index += way;
            if (index == 0)
            {
                way = 1;
                code = LOOPED;
            }
        }
        else
        {
            code = LOOPED;
        }
        return code;
    }

    /**
     * Play an animation from its start.
     * 
     * @param played The name of the animation.
     * @param found The animation.
     */
    private void play(String played, Animation found)
    {
        name = played;
        animation = found;
        index = 0;
        steps = 0;
        way = 1;
        ended = false;
        backward = false;
    }

    /**
     * Get the duration of a frame in steps.
     * 
     * @param frame The index of the frame.
     * @return The steps, 1 at least.
     */
    private int getSteps(int frame)
    {
        return (int) Math.max(1L, Scale.toSteps(animation.getFrameDuration(frame)));
    }

    /**
     * Get the name of the chunk played.
     * 
     * @return The name, lower case, {@code null} for none.
     */
    public String getChunk()
    {
        return chunk;
    }

    /**
     * Tell if a chunk is played.
     * 
     * @param played The name of the chunk.
     * @return {@code true} if it is the current one.
     */
    public boolean is(String played)
    {
        return played.equals(chunk);
    }

    /**
     * Get the part of the chunk played.
     * 
     * @return The part, from 0.
     */
    public int getPart()
    {
        return part;
    }

    /**
     * Get the name of the animation of the sheet played, for the drawing.
     * 
     * @return The name, {@code null} for none.
     */
    public String getName()
    {
        return name;
    }

    /**
     * Get the index of the frame in the animation played.
     * 
     * @return The index, from 0.
     */
    public int getIndex()
    {
        return index;
    }

    /**
     * Get the offsets of the animation played.
     * 
     * @return The offsets, {@link ActorOffsets#NONE} for none.
     */
    private ActorOffsets getOffsets()
    {
        return sheet != null && name != null ? sheet.getOffsets(name) : ActorOffsets.NONE;
    }

    /**
     * Get the horizontal offset of the chunk played ({@code geg_chunkOffX}), added to the picture and the box of every
     * object.
     * 
     * @return The offset, meters.
     */
    public double getChunkOffsetX()
    {
        return Scale.toMeters(getOffsets().getChunkX());
    }

    /**
     * Get the vertical offset of the chunk played ({@code geg_chunkOffY}).
     * 
     * @return The offset, meters, y upwards.
     */
    public double getChunkOffsetY()
    {
        return -Scale.toMeters(getOffsets().getChunkY());
    }

    /**
     * Get the horizontal offset of the frame shown (objects.md, "GetOffset"), which a behaviour adds by its offset.
     * 
     * @return The offset, meters.
     */
    public double getFrameOffsetX()
    {
        return Scale.toMeters(getOffsets().getFrameX(index));
    }

    /**
     * Get the vertical offset of the frame shown (objects.md, "GetOffset").
     * 
     * @return The offset, meters, y upwards.
     */
    public double getFrameOffsetY()
    {
        return -Scale.toMeters(getOffsets().getFrameY(index));
    }

    /**
     * Get the cell of the sheet shown, for the drawing.
     * 
     * @return The cell, -1 for none.
     */
    public int getFrame()
    {
        if (animation == null)
        {
            return shown;
        }
        return animation.getFrame(index);
    }

    /**
     * Show a frame without an animation, the one of the host of a network game.
     * 
     * @param frame The cell of the sheet.
     */
    public void show(int frame)
    {
        shown = frame;
    }

    /**
     * Get the number of frames of the animation played.
     * 
     * @return The number, 0 for none.
     */
    public int getFrameCount()
    {
        if (animation == null)
        {
            return 0;
        }
        return animation.getFrameCount();
    }

    /**
     * Tell if the part ended.
     * 
     * @return {@code true} once {@link #advance()} gave {@link #END}.
     */
    public boolean isEnded()
    {
        return ended;
    }
}
