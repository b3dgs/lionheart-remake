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

/**
 * Extro part 2 (specs/cinematics.md 10): the flight over the plain, one pass per frame. Each line of
 * the plain moves to the left by its own speed, the clouds and the ground with one step, the horizon with another, its
 * 16 lines with one shift; the dragon on the second playfield, the hero as a sprite bouncing with the dragon.
 * 
 * <p>
 * Pictures: the plain (colours of each line), the dragon, the hero. Tables: {@code passes} (frame of pass 1, passes),
 * {@code zones} (lines, speed of the first line, change of speed per line; clouds, horizon, ground), {@code steps}
 * (passes of a cycle of the clouds and of the horizon), {@code dragon} and {@code hero} (x, y, passes of a picture),
 * {@code bounce} (rows of the hero for each picture of the dragon, specs/cinematics.md 10), {@code fade} (first
 * frame, frames between two steps, steps of the colours of the lines toward the plain, then toward black).
 * </p>
 * 
 * <p>
 * Effect of the remake: {@code breeze}, over the plain and behind the dragon and the hero ({@link SceneEffects}).
 * </p>
 */
final class PlainScript implements Script
{
    /** Values of a zone. */
    private static final int ZONE = 3;
    /** Shift of the speed by the step to pixels. */
    private static final int SHIFT = 8;
    /** Index of the horizon in the zones. */
    private static final int HORIZON = 1;
    /** First colour of the second playfield. */
    private static final int PLAYFIELD = 8;
    /** First colour of the sprites. */
    private static final int SPRITE = 16;
    /** Width of the screen. */
    private static final int WIDTH = 320;
    /** Index of the passes of a picture, in the tables dragon and hero. */
    private static final int PERIOD = 2;
    /** Table of the dragon. */
    private static final String DRAGON = "dragon";
    /** Table of the hero. */
    private static final String HERO = "hero";
    /** Table of the passes. */
    private static final String PASSES = "passes";

    /** The context. */
    private final ScriptContext context;
    /** The zones. */
    private final int[] zones;
    /** The colours of the lines. */
    private final LineColors colors;
    /** The pass shown, from 1, 0 before the first. */
    private int pass;

    /**
     * Create the script.
     * 
     * @param context The context.
     */
    PlainScript(ScriptContext context)
    {
        super();

        this.context = context;
        zones = context.scene().table("zones");
        colors = new LineColors(context.picture(0).lines(), context.scene().table("fade"));
    }

    @Override
    public void step(int frame)
    {
        colors.step(frame);
        final int last = context.scene().value(PASSES, 1);
        pass = Math.clamp((long) frame - context.scene().value(PASSES, 0) + 1, 0, Math.max(0, last));
    }

    /**
     * Get the passes after which the lines of a zone are the same.
     * 
     * @param zone The zone.
     * @return The passes.
     */
    private int getSteps(int zone)
    {
        return context.scene().value("steps", zone == HORIZON ? 1 : 0);
    }

    /**
     * Get the shift of a line, pixels to the left.
     * 
     * @param speed The speed of the line.
     * @param zone The zone of the line.
     * @return The shift.
     */
    int getShift(int speed, int zone)
    {
        final int step = pass % getSteps(zone);
        return speed * step >> SHIFT;
    }

    /**
     * Get the shift after which a line is the same.
     * 
     * @param speed The speed of the line.
     * @param zone The zone of the line.
     * @return The shift.
     */
    private int getPeriod(int speed, int zone)
    {
        return speed * getSteps(zone) >> SHIFT;
    }

    /**
     * Add lines of the plain, from the left margin of the shot to its right one. The picture has the columns at the
     * right; those at the left that it has not are the ones one period further.
     * 
     * @param shot The shot.
     * @param line The first line.
     * @param lines The number of lines.
     * @param shift The shift of the lines.
     * @param period The shift after which they are the same.
     */
    private void addLines(Shot shot, int line, int lines, int shift, int period)
    {
        final Draw plain = Draw.of(context.picture(0), 0, 0, line);
        final int margin = shot.getMargin();
        final int before = Math.min(margin, shift);
        if (before < margin)
        {
            final int missing = margin - before;
            shot.add(plain.source(period - missing, line, missing, lines).at(-margin, line));
        }
        shot.add(plain.source(shift - before, line, before + WIDTH + margin, lines).at(-before, line));
    }

    /**
     * Get the pass shown.
     * 
     * @return The pass, from 1, 0 before the first.
     */
    int getPass()
    {
        return pass;
    }

    /**
     * Fade the colours of the lines with the screen.
     */
    @Override
    public void fadeOut()
    {
        colors.fadeOut();
    }

    @Override
    public void draw(Shot shot)
    {
        if (pass == 0)
        {
            return;
        }
        shot.setLines(colors.get(), context.picture(0).palette().length);
        shot.setMargin(context.margin());
        int line = 0;
        for (int zone = 0; zone < zones.length / ZONE; zone++)
        {
            final int lines = zones[zone * ZONE];
            if (zone == HORIZON)
            {
                final int speed = zones[zone * ZONE + 1];
                addLines(shot, line, lines, getShift(speed, zone), getPeriod(speed, zone));
            }
            else
            {
                for (int j = 0; j < lines; j++)
                {
                    final int speed = zones[zone * ZONE + 1] + zones[zone * ZONE + 2] * j;
                    addLines(shot, line + j, 1, getShift(speed, zone), getPeriod(speed, zone));
                }
            }
            line += lines;
        }
        SceneEffects.addBreeze(shot, context, colors.getLevel());
        final int dragon = (pass - 1) / context.scene().value(DRAGON, PERIOD) % context.picture(1).frames();
        shot.add(Draw.of(context.picture(1),
                         dragon,
                         context.scene().value(DRAGON, 0),
                         context.scene().value(DRAGON, 1))
                     .colors(PLAYFIELD)
                     .zeroTransparent());
        final int hero = (pass - 1) / context.scene().value(HERO, PERIOD) % context.picture(2).frames();
        shot.add(Draw.of(context.picture(2),
                         hero,
                         context.scene().value(HERO, 0),
                         context.scene().value(HERO, 1) + context.scene().value("bounce", dragon))
                     .colors(SPRITE)
                     .zeroTransparent());
    }
}
