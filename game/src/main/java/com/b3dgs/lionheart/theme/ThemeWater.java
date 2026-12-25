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
package com.b3dgs.lionheart.theme;

import java.util.Arrays;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;

/**
 * The water or the lava of a stage (docs/reference/specs/camera-display.md, "Water", and formats/copper.md, "Water").
 * 
 * <pre>
 * "water": {"line": -48, "shift": 3, "climb": 0, "color": "014", "fade": "7501",
 *           "surface": ["164", "043", "021"], "steps": 4, "wobble": true, "cover": false, "margin": 64}
 * </pre>
 * 
 * <p>
 * A water may have a tide instead of the wave ({@link Tide}, docs/remake/underworld.md, "Tide"): its member
 * {@code tide}, and no {@code shift}. No stage of the original has one.
 * </p>
 * 
 * <p>
 * Two optional members draw a water of the remake (docs/remake/desert.md, "Quicksand"): {@code waves}, the key of
 * the pictures of its waves instead of {@code panel/waves.png} (7 pictures of 32 x 16 one under the other, in the
 * colours of the converted {@code panel/waves.png}), and {@code bubbles} ({@link ThemeBubbles}). Without them the
 * water is drawn as in the original.
 * </p>
 * 
 * <p>
 * The member {@code period} gives the steps of a whole wave, up and down, where the original has
 * {@value #DEFAULT_PERIOD}: {@code "shift": 2, "period": 400} is a high and slow swell. The pictures of the waves keep
 * their own steps. A water with a tide has none.
 * </p>
 * 
 * @param line The rest line of the surface, in pixels from the bottom of the map, Y down ({@code waterLine} minus
 *            {@code mapH x 16}: -48, -128 in world 3, -46 in world 4, 0 in 7_2).
 * @param shift The shift of the wave, {@code waterHeight}: the wave goes up to {@code 64 >> shift} pixels.
 * @param climb The speed of the rise at each start, {@code waterClimbSpeed} (50 in 7_1, else 0): the surface rises
 *            by {@code climb x 536 / 65536} pixel per step.
 * @param color The colour 0 under the surface, {@code 0xRRGGBB}.
 * @param fade The fade of the other colours under the surface, a word ({@link ThemeColor#fade(int, int)}).
 * @param surface The colours 1 to 3 of the waves, {@code 0xRRGGBB}.
 * @param steps The steps each picture of the waves is shown (4, 8 in world 4).
 * @param wobble {@code true} if the lines under the surface are shifted by groups of 8 (not in world 4).
 * @param cover {@code true} if the colours 9 to 11 of the second playfield take the colour of the water under the
 *            surface (world 4): the background disappears there.
 * @param margin The depth under the surface where the hero is lost, in pixels (64, 20 in 7_2,
 *            camera-display.md, "What the hero feels").
 * @param tide The tide, {@link Tide#NONE} for a water with the wave of the original.
 * @param waves The key of the pictures of the waves, {@code null} for those of the game ({@code panel/waves.png}).
 * @param bubbles The bubbles of the surface, {@code null} for none.
 * @param period The steps of a whole wave, from {@value #MIN_PERIOD} to {@value #MAX_PERIOD}.
 */
public record ThemeWater(int line,
                         int shift,
                         int climb,
                         int color,
                         int fade,
                         int[] surface,
                         int steps,
                         boolean wobble,
                         boolean cover,
                         int margin,
                         Tide tide,
                         String waves,
                         ThemeBubbles bubbles,
                         int period)
{
    /** Number of colours of the waves (docs/reference/formats/copper.md, "Water"). */
    public static final int SURFACE_COLORS = 3;
    /** Steps by picture of the waves by default (copper.md, "Water"). */
    public static final int DEFAULT_STEPS = 4;
    /** Depth where the hero is lost by default (camera-display.md, "What the hero feels"). */
    public static final int DEFAULT_MARGIN = 64;
    /** Steps of a wave by default (camera-display.md, "Level, each step"): 512 entries of the sine, 2 by step. */
    public static final int DEFAULT_PERIOD = 256;
    /** Shortest wave, steps. */
    public static final int MIN_PERIOD = 16;
    /** Longest wave, steps. */
    public static final int MAX_PERIOD = 4096;
    /** Radix of the fade. */
    private static final int HEX = 16;
    /** Member of the fade. */
    private static final String MEMBER_FADE = "fade";
    /** Member of the shift of the wave. */
    private static final String MEMBER_SHIFT = "shift";
    /** Member of the period of the wave. */
    private static final String MEMBER_PERIOD = "period";
    /** Member of the tide. */
    private static final String MEMBER_TIDE = "tide";
    /** Refusal of a wave beside a tide. */
    private static final String NO_WAVE = "A water with a tide has no wave";
    /** Member of the bubbles. */
    private static final String MEMBER_BUBBLES = "bubbles";

    // CHECKSTYLE OFF: ParameterNumber
    /**
     * Create a water without tide.
     * 
     * @param line The rest line of the surface, in pixels from the bottom of the map, Y down.
     * @param shift The shift of the wave.
     * @param climb The speed of the rise at each start.
     * @param color The colour 0 under the surface.
     * @param fade The fade of the other colours under the surface.
     * @param surface The colours 1 to 3 of the waves.
     * @param steps The steps each picture of the waves is shown.
     * @param wobble {@code true} if the lines under the surface are shifted.
     * @param cover {@code true} if the background disappears under the surface.
     * @param margin The depth under the surface where the hero is lost, in pixels.
     */
    public ThemeWater(int line,
                      int shift,
                      int climb,
                      int color,
                      int fade,
                      int[] surface,
                      int steps,
                      boolean wobble,
                      boolean cover,
                      int margin)
    // CHECKSTYLE ON: ParameterNumber
    {
        this(line, shift, climb, color, fade, surface, steps, wobble, cover, margin, Tide.NONE);
    }

    // CHECKSTYLE OFF: ParameterNumber
    /**
     * Create a water drawn with the waves of the game and no bubble.
     * 
     * @param line The rest line of the surface, in pixels from the bottom of the map, Y down.
     * @param shift The shift of the wave.
     * @param climb The speed of the rise at each start.
     * @param color The colour 0 under the surface.
     * @param fade The fade of the other colours under the surface.
     * @param surface The colours 1 to 3 of the waves.
     * @param steps The steps each picture of the waves is shown.
     * @param wobble {@code true} if the lines under the surface are shifted.
     * @param cover {@code true} if the background disappears under the surface.
     * @param margin The depth under the surface where the hero is lost, in pixels.
     * @param tide The tide, {@link Tide#NONE} for a water with the wave of the original.
     */
    public ThemeWater(int line,
                      int shift,
                      int climb,
                      int color,
                      int fade,
                      int[] surface,
                      int steps,
                      boolean wobble,
                      boolean cover,
                      int margin,
                      Tide tide)
    // CHECKSTYLE ON: ParameterNumber
    {
        this(line, shift, climb, color, fade, surface, steps, wobble, cover, margin, tide, null, null, DEFAULT_PERIOD);
    }

    /**
     * Read the water.
     * 
     * @param water The part of the theme file.
     * @return The water.
     * @throws com.b3dgs.lionengine.DefinitionException If the part is refused.
     */
    public static ThemeWater read(JsonValue water)
    {
        final JsonObject object = ThemeJson.object(water);
        final int[] surface = ThemeJson.colors(object, "surface");
        if (surface.length != SURFACE_COLORS)
        {
            throw ThemeJson.refuse(object, "Three colours of the surface are expected");
        }
        final int fade;
        try
        {
            fade = Integer.parseInt(ThemeJson.text(object, MEMBER_FADE), HEX);
        }
        catch (final NumberFormatException exception)
        {
            throw ThemeJson.refuse(object.get(MEMBER_FADE), "A word in hexadecimal is expected");
        }
        final Tide tide = object.has(MEMBER_TIDE) ? Tide.read(object.get(MEMBER_TIDE)) : Tide.NONE;
        final int shift = readShift(object, tide);
        final int steps = ThemeJson.integer(object, "steps", DEFAULT_STEPS);
        if (shift < 0 || steps < 1)
        {
            throw ThemeJson.refuse(object, "The shift must not be negative and the steps positive");
        }
        return new ThemeWater(ThemeJson.integer(object, "line"),
                              shift,
                              ThemeJson.integer(object, "climb", 0),
                              ThemeJson.color(object, "color"),
                              fade,
                              surface,
                              steps,
                              ThemeJson.flag(object, "wobble"),
                              ThemeJson.flag(object, "cover"),
                              ThemeJson.integer(object, "margin", DEFAULT_MARGIN),
                              tide,
                              ThemeJson.optionalText(object, "waves"),
                              object.has(MEMBER_BUBBLES) ? ThemeBubbles.read(object.get(MEMBER_BUBBLES)) : null,
                              readPeriod(object, tide));
    }

    /**
     * Read the period of the wave, that a water with a tide has not.
     * 
     * @param object The part of the theme file.
     * @param tide The tide.
     * @return The period, steps.
     */
    private static int readPeriod(JsonObject object, Tide tide)
    {
        if (!object.has(MEMBER_PERIOD))
        {
            return DEFAULT_PERIOD;
        }
        if (tide.isMoving())
        {
            throw ThemeJson.refuse(object.get(MEMBER_PERIOD), NO_WAVE);
        }
        return ThemeJson.integer(object, MEMBER_PERIOD, MIN_PERIOD, MAX_PERIOD);
    }

    /**
     * Read the shift of the wave, that a water with a tide has not.
     * 
     * @param object The part of the theme file.
     * @param tide The tide.
     * @return The shift, 0 with a tide.
     */
    private static int readShift(JsonObject object, Tide tide)
    {
        if (!tide.isMoving())
        {
            return ThemeJson.integer(object, MEMBER_SHIFT);
        }
        if (object.has(MEMBER_SHIFT))
        {
            throw ThemeJson.refuse(object.get(MEMBER_SHIFT), NO_WAVE);
        }
        return 0;
    }

    @Override
    public boolean equals(Object object)
    {
        return object instanceof ThemeWater other && Arrays.deepEquals(components(), other.components());
    }

    @Override
    public int hashCode()
    {
        return Arrays.deepHashCode(components());
    }

    @Override
    public String toString()
    {
        return "ThemeWater[line=" + line + ", shift=" + shift + ", climb=" + climb + ", color=" + color + ", fade="
               + fade + ", surface=" + Arrays.toString(surface) + ", steps=" + steps + ", wobble=" + wobble
               + ", cover=" + cover + ", margin=" + margin + ", tide=" + tide + ", waves=" + waves + ", bubbles="
               + bubbles + ", period=" + period + "]";
    }

    /**
     * Get the components, compared and hashed with the content of their arrays.
     * 
     * @return The components.
     */
    private Object[] components()
    {
        return new Object[]
        {
            Integer.valueOf(line),
            Integer.valueOf(shift),
            Integer.valueOf(climb),
            Integer.valueOf(color),
            Integer.valueOf(fade),
            surface,
            Integer.valueOf(steps),
            Boolean.valueOf(wobble),
            Boolean.valueOf(cover),
            Integer.valueOf(margin),
            tide,
            waves,
            bubbles,
            Integer.valueOf(period)
        };
    }

    /**
     * A tide: the surface goes up and down around the rest line along a cosine, from its highest place, and may be
     * raised little by little at each start (docs/remake/underworld.md, "Tide").
     * 
     * <pre>
     * "tide": {"depth": 24, "speed": 0.006, "raise": 128, "raiseSpeed": 0.48}
     * </pre>
     * 
     * @param depth The way of the surface on both sides of the rest line, pixels.
     * @param speed The advance in the cosine by step, radians.
     * @param raise The height added to the surface in the end, pixels, 0 by default.
     * @param raiseSpeed The part of this height added by step, pixels; needed with a raise.
     */
    public record Tide(int depth, double speed, int raise, double raiseSpeed)
    {
        /** No tide: the wave of the original. */
        public static final Tide NONE = new Tide(0, 0.0, 0, 0.0);
        /** Member of the raise. */
        private static final String MEMBER_RAISE = "raise";

        /**
         * Read a tide.
         * 
         * @param tide The part of the water.
         * @return The tide.
         * @throws com.b3dgs.lionengine.DefinitionException If the part is refused.
         */
        static Tide read(JsonValue tide)
        {
            final JsonObject object = ThemeJson.object(tide);
            final int depth = ThemeJson.integer(object, "depth");
            final int raise = ThemeJson.integer(object, MEMBER_RAISE, 0);
            if (depth < 1 || raise < 0)
            {
                throw ThemeJson.refuse(object, "The depth must be positive and the raise not negative");
            }
            final double speed = number(object, "speed");
            return new Tide(depth, speed, raise, raise == 0 ? 0.0 : number(object, "raiseSpeed"));
        }

        /**
         * Read a positive number.
         * 
         * @param object The part of the water.
         * @param member The name of the member.
         * @return The number.
         */
        private static double number(JsonObject object, String member)
        {
            final double number = ThemeJson.member(object, member).asDouble();
            if (number <= 0.0)
            {
                throw ThemeJson.refuse(object.get(member), "A positive number is expected");
            }
            return number;
        }

        /**
         * Tell if the water has a tide.
         * 
         * @return {@code true} with a tide.
         */
        public boolean isMoving()
        {
            return depth != 0;
        }
    }
}
