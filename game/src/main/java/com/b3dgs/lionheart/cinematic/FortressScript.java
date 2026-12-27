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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionheart.core.OriginalRandom;

/**
 * Extro part 1 (specs/cinematics.md 9, 8.4, 8.5): the sky, a colour per line, the dragon that comes
 * near and leaves at the right, then the fortress that explodes and falls. The logic advances one pass at a time; the
 * picture of a pass stays for its measured frames (section 1, rule 2).
 * 
 * <p>
 * The original draws the dragon and its rider from the first pass, once the fade in is over. The remake (owner,
 * 2026-12-27) fades them in with the fortress: the dragon flies the passes that lead to its first distance, without
 * explosion, and the passes of the original follow unchanged.
 * </p>
 * 
 * <p>
 * Pictures: the sky, the fortress (and its ruin), the smoke, the explosion, then the dragon at its 12 sizes. Tables:
 * {@code sky} (colour of each line, 12 bits), {@code fade} (first frame, frames between two steps, steps of the colours
 * of the lines toward the sky, then toward black), {@code approach} (first frame, passes of the same frames, those
 * frames), {@code lead} (passes of the dragon before the approach, during the fade in, of the same frames),
 * {@code late} (frames of each later pass of the approach), {@code fall} (runs of passes and their frames),
 * {@code random} (seed), {@code offsets} (dx, dy of each picture of the dragon, specs/cinematics.md 9.1).
 * </p>
 */
final class FortressScript implements Script
{
    /** First distance of the dragon (specs/cinematics.md 9.1). */
    private static final int DISTANCE = 8000;
    /** First speed of the dragon. */
    private static final int SPEED = 1120;
    /** Speed lost at each pass. */
    private static final int BRAKE = 4;
    /** Shift of the speed to the distance of a pass. */
    private static final int SPEED_SHIFT = 4;
    /** Distance under which the dragon has passed. */
    private static final int PASSED = -150;
    /** Numerator of the scale. */
    private static final int SCALE = 98_304;
    /** Distance added before the division of the scale. */
    private static final int NEAR = 256;
    /** Shift of a size by the scale. */
    private static final int SCALE_SHIFT = 7;
    /** Column of the centre of the dragon. */
    private static final int DRAGON_X = 100;
    /** Row of the centre of the dragon. */
    private static final int DRAGON_Y = 50;
    /** Pictures of the dragon. */
    private static final int DRAGON_FRAMES = 12;
    /** Column of the fortress. */
    private static final int FORTRESS_X = 80;
    /** Shift of the row of the fortress, 1/16 pixel. */
    private static final int FORTRESS_SHIFT = 4;
    /** Mask of the random number of the explosion counter. */
    private static final int RANDOM_MASK = 3;
    /** Least passes between two explosions of the approach, less one. */
    private static final int COUNTER = 5;
    /** Passes of the fall before the ruin. */
    private static final int RUIN = 20;
    /** Last pass of the fall without explosion. */
    private static final int QUIET = 11;
    /** Explosions at each pass of the fall before the ruin. */
    private static final int BURST = 3;
    /** First pass of the fall that moves the fortress. */
    private static final int FALLING = 31;
    /** Passes of a picture of an explosion while falling. */
    private static final int FALL_PERIOD = 4;
    /** Passes of a picture of an explosion before falling. */
    private static final int BLAST_PERIOD = 2;
    /** First picture of the dragon in the pictures of the scene. */
    private static final int FLIGHT = 4;
    /** Index of the explosion in the pictures of the scene. */
    private static final int EXPLOSION = 3;
    /** Index of the smoke in the pictures of the scene. */
    private static final int SMOKE = 2;
    /** Table of the approach. */
    private static final String APPROACH = "approach";

    /** The context. */
    private final ScriptContext context;
    /** First frame of each shown pass, those of the fade in, the approach then the fall. */
    private final int[] starts;
    /** Passes of the fade in. */
    private final int leadPasses;
    /** Passes before the fall: those of the fade in, then those of the approach shown. */
    private final int flightPasses;
    /** Offsets of the dragon. */
    private final int[] offsets;
    /** The colours of the lines. */
    private final LineColors sky;
    /** The explosions. */
    private final Explosions explosions;
    /** The random numbers. */
    private final OriginalRandom random;
    /** The pictures of the last shown pass, over the sky. */
    private final List<Draw> drawn = new ArrayList<>();
    /** The next pass, in {@link #starts}. */
    private int next;
    /** Distance of the dragon. */
    private int gap = DISTANCE;
    /** Speed of the dragon. */
    private int pace = SPEED;
    /** Picture of the dragon. */
    private int dragon;
    /** Explosion counter of the approach. */
    private int booms;
    /** Passes of a picture of an explosion. */
    private int period = 1;
    /** Pass of the fall, from 1. */
    private int fall;
    /** Row of the fortress, 1/16 pixel. */
    private int fortressY;
    /** Speed of the fortress, 1/16 pixel per pass. */
    private int fortressSpeed;

    /**
     * Create the script.
     * 
     * @param context The context.
     */
    FortressScript(ScriptContext context)
    {
        super();

        this.context = context;
        final SceneData scene = context.scene();
        final int[] late = scene.table("late");
        final int[] falls = Durations.expand(scene.table("fall"));
        leadPasses = scene.value("lead", 0);
        final int even = leadPasses + scene.value(APPROACH, 1);
        flightPasses = even + late.length;
        final int[] durations = new int[flightPasses + falls.length];
        Arrays.fill(durations, 0, even, scene.value(APPROACH, 2));
        System.arraycopy(late, 0, durations, even, late.length);
        System.arraycopy(falls, 0, durations, flightPasses, falls.length);
        starts = new int[durations.length];
        int start = scene.value(APPROACH, 0) - leadPasses * scene.value(APPROACH, 2);
        for (int i = 0; i < durations.length; i++)
        {
            starts[i] = start;
            start += durations[i];
        }
        offsets = scene.table("offsets");
        sky = new LineColors(scene.table("sky"), scene.table("fade"));
        random = new OriginalRandom(scene.value("random", 0));
        explosions = new Explosions(random);
        // The passes of the fade in are those of the approach, counted back from its first distance.
        for (int i = 0; i < leadPasses; i++)
        {
            pace += BRAKE;
            gap += pace >> SPEED_SHIFT;
        }
        dragon = Math.floorMod(-leadPasses, DRAGON_FRAMES);
        // The setup draws the fortress before the fade in: the sky and the fortress fade in together, frames 10 to 57
        // (original/timelines/extro.tsv, specs/cinematics.md 9), each pass draws it again.
        drawn.add(Draw.of(context.picture(1), 0, FORTRESS_X, 0));
    }

    @Override
    public void step(int frame)
    {
        sky.step(frame);
        while (next < starts.length && starts[next] <= frame)
        {
            drawn.clear();
            if (next < leadPasses)
            {
                drawn.add(Draw.of(context.picture(1), 0, FORTRESS_X, 0));
                fly();
            }
            else if (next < flightPasses)
            {
                approach();
            }
            else
            {
                if (next == flightPasses)
                {
                    approach();
                    drawn.clear();
                    period = BLAST_PERIOD;
                }
                fall();
            }
            next++;
        }
    }

    /**
     * Play a pass of the approach (specs/cinematics.md 9.1).
     */
    private void approach()
    {
        drawn.add(Draw.of(context.picture(1), 0, FORTRESS_X, 0));
        booms--;
        if (booms < 0)
        {
            booms = (random.next() & RANDOM_MASK) + COUNTER;
            explosions.add(fortressY);
        }
        explosions.draw(fortressSpeed, period, context.picture(SMOKE), context.picture(EXPLOSION), drawn);
        fly();
    }

    /**
     * Draw the dragon and its rider, then move them for the next pass (specs/cinematics.md 9.1, items 4 and 5).
     */
    private void fly()
    {
        final Picture picture = context.picture(FLIGHT + dragon);
        final int scale = SCALE / (gap + NEAR);
        final int width = (picture.width() * scale >> SCALE_SHIFT) + 1;
        final int height = (picture.height() * scale >> SCALE_SHIFT) + 1;
        drawn.add(Draw.of(picture,
                          0,
                          DRAGON_X + offsets[dragon * 2] * width / picture.width(),
                          DRAGON_Y + offsets[dragon * 2 + 1] * height / picture.height())
                      .size(width, height)
                      .zeroTransparent());
        gap -= pace >> SPEED_SHIFT;
        if (gap >= PASSED)
        {
            pace -= BRAKE;
            dragon = (dragon + 1) % DRAGON_FRAMES;
        }
    }

    /**
     * Play a pass of the fall (specs/cinematics.md 9.2).
     */
    private void fall()
    {
        fall++;
        drawn.add(Draw.of(context.picture(1), fall > RUIN ? 1 : 0, FORTRESS_X, fortressY >> FORTRESS_SHIFT));
        if (fall > QUIET && fall <= RUIN)
        {
            for (int i = 0; i < BURST; i++)
            {
                explosions.add(fortressY);
            }
        }
        if (fall > QUIET && (random.next() & RANDOM_MASK) == 0)
        {
            explosions.add(fortressY);
        }
        explosions.draw(fortressSpeed, period, context.picture(SMOKE), context.picture(EXPLOSION), drawn);
        if (fall >= FALLING)
        {
            period = FALL_PERIOD;
            fortressSpeed++;
            fortressY += fortressSpeed;
        }
    }

    /**
     * Get the explosions shown.
     * 
     * @return The explosions.
     */
    Explosions getExplosions()
    {
        return explosions;
    }

    /**
     * Get the distance of the dragon after the last pass.
     * 
     * @return The distance.
     */
    int getDistance()
    {
        return gap;
    }

    /**
     * Fade the colours of the lines with the screen.
     */
    @Override
    public void fadeOut()
    {
        sky.fadeOut();
    }

    @Override
    public void draw(Shot shot)
    {
        final Picture clouds = context.picture(0);
        final int margin = Math.min(context.margin(), clouds.width());
        shot.setMargin(margin);
        shot.setLines(sky.get(), 1);
        shot.add(Draw.of(clouds, 0, 0, 0));
        if (margin > 0)
        {
            final Draw side = Draw.of(clouds, 0, 0, 0).mirrored();
            final int last = clouds.width() - margin;
            shot.add(side.source(0, 0, margin, clouds.height()).at(-margin, 0));
            shot.add(side.source(last, 0, margin, clouds.height()).at(clouds.width(), 0));
        }
        for (final Draw draw : drawn)
        {
            shot.add(draw);
        }
    }
}
