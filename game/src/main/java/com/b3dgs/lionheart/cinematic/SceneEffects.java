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
import java.util.Iterator;
import java.util.List;

import com.b3dgs.lionheart.cinematic.effect.EffectFilter;
import com.b3dgs.lionheart.core.Scale;

/**
 * The dynamic effects of the remake over the scenes of the original (docs/remake/cinematic-effects.md), whose numbers
 * come from no spec. An option, on by default: each scene names its
 * effects and their numbers in its member {@code effects} of the timeline, and its script adds them to its shots where
 * they belong among its pictures. Without the option ({@link ScriptContext#effects()}), nothing is added.
 * 
 * <p>
 * Numbers of the effects, by name:
 * </p>
 * <ul>
 * <li>{@code rim} (red, green and blue, from 0 to 255, of the top colour of the lit border of the clouds): the pixels
 * of that colour and of those next to it on the ramp glow, crests of light run along them, and they light those
 * beside them;</li>
 * <li>{@code rays} (x and y of the light in its picture, angle of its rays in degrees, counter-clockwise from the
 * right, half the length and half the width of the lit oval, tone: 0 for a warm light, 100 for the pale grey rays that
 * cross the clouds; by six, every light that reaches the screen is shown): shafts of light brighten in turn along
 * its rays, and a light runs along them;</li>
 * <li>{@code fall} (x and y of the middle of the lintel of the gate, half its width, height of the seam of the gate
 * under it, frames the dust falls): dust falls from the lintel and the seam of the gate, shut for long, as it
 * opens;</li>
 * <li>{@code candle} (number of the object in the objects of the corridor, x and y of the foot of its flame in its
 * picture, height of the flame): the flame dances, glows, and its light flickers on the hall;</li>
 * <li>{@code haze} and {@code dust} (height of the camera over the floor of the hall, then from the middle of the hall
 * the pillars at its sides and its walls, in units of the world; they fall into the dark from the pillars to the walls,
 * so that the hall is no wider than its pillars show it): a low
 * fog lies on the floor and motes of dust float just over it, both lit by the flame; they come to the camera and pass
 * under it as it moves forward, as the floor does, which shows the way made;</li>
 * <li>{@code wind} (x and y of the start of the wind in the picture of the ride, angle of the wind in degrees, half
 * the angle of its fan, how far it goes) and {@code gusts} (first pass, passes and strength in percent of each gust, by
 * three): the wind of the beats of the wings of the dragon as it takes off;</li>
 * <li>{@code blown} (x of the middle of the ground and y of its far edge in the picture of the castle, half its width,
 * passes until the last grain is gone, by four, one for each gust): the dust and the earth a gust raises from the
 * ground and carries to the left, more with a strong one;</li>
 * <li>{@code breeze} (lines in a hundred square meters, speed of the wind and speed of the flight in pixels per
 * second): the breaths of wind of the sixth world, against a flight.</li>
 * </ul>
 * 
 * <p>
 * Every effect is as strong as the screen is lit ({@link #level(ScriptContext)}): it fades with the colours of the
 * scene, at its start, its end and after a press.
 * </p>
 */
final class SceneEffects
{
    /** Effect of the lit border of the clouds. */
    static final String RIM = "rim";
    /** Effect of the rays. */
    static final String RAYS = "rays";
    /** Effect of the fall. */
    static final String FALL = "fall";
    /** Effect of the candle. */
    static final String CANDLE = "candle";
    /** Effect of the haze. */
    static final String HAZE = "haze";
    /** Effect of the dust. */
    static final String DUST = "dust";
    /** Effect of the wind. */
    static final String WIND = "wind";
    /** Gusts of the wind. */
    static final String GUSTS = "gusts";
    /** Effect of the dust blown from the ground. */
    static final String BLOWN = "blown";
    /** Effect of the breaths of wind. */
    static final String BREEZE = "breeze";
    /** Numbers of the lit border of the clouds. */
    private static final int RIM_NUMBERS = 3;
    /** Highest value of a channel of a colour. */
    private static final double CHANNEL = 255.0;
    /** Numbers of a light of the rays. */
    private static final int RAY = 6;
    /** Index of the tone in a light. */
    private static final int TONE = 5;
    /** Tone of a pale light. */
    private static final double PALE = 100.0;
    /** Index of the angle in a light, and in the wind. */
    private static final int ANGLE = 2;
    /** Index of the reach in a light, and of the fan in the wind. */
    private static final int REACH = 3;
    /** Index of the spread in a light, and of the reach in the wind. */
    private static final int SPREAD = 4;
    /** Numbers of the fall. */
    private static final int FALL_NUMBERS = 5;
    /** Index of the frames in the fall. */
    private static final int FALL_FRAMES = 4;
    /** Last frames of the fall, over which it fades. */
    private static final double FALL_FADE = 15.0;
    /** Numbers of the candle. */
    private static final int CANDLE_NUMBERS = 4;
    /** Index of the height of the flame in the candle. */
    private static final int FLAME = 3;
    /** Numbers of the haze, and of the dust. */
    private static final int HALL_NUMBERS = 3;
    /** Smallest flame, pixels. */
    private static final double SMALLEST = 0.5;
    /** Reach of the light of the candle on the haze and the dust, in heights of the flame. */
    private static final double LIGHT = 9.0;
    /** Shortest reach of the light of the hall on the haze and the dust, pixels. */
    private static final double HALL_LIGHT = 130.0;
    /** Numbers of the wind. */
    private static final int WIND_NUMBERS = 5;
    /** Numbers of a gust. */
    private static final int GUST = 3;
    /** Numbers of the dust blown by a gust. */
    private static final int BLOWN_NUMBERS = 4;
    /** Index of the passes in the dust blown by a gust. */
    private static final int BLOWN_PASSES = 3;
    /** Numbers of the breaths of wind. */
    private static final int BREEZE_NUMBERS = 3;
    /** Full strength of a gust, percent, and area of the count of the breaths of wind, square meters. */
    private static final double FULL = 100.0;
    /** Share of a gust in which it rises. */
    private static final double RISE = 0.15;
    /** Width of the screen. */
    private static final int WIDTH = 320;
    /** Bits of a component of a colour. */
    private static final int NIBBLE = 4;
    /** Light of the flame at rest. */
    private static final double REST = 0.5;
    /** Shares of the three waves of the flicker of the flame. */
    private static final double[] FLICKER_SHARES = {0.25, 0.15, 0.1};
    /** Speeds of the three waves of the flicker of the flame, radians per second. */
    private static final double[] FLICKER_SPEEDS = {11.3, 17.9, 29.3};
    /** Phases of the three waves of the flicker of the flame, radians. */
    private static final double[] FLICKER_PHASES = {0.0, 1.3, 0.5};

    /**
     * Get the sum of the components of a colour.
     * 
     * @param color The colour, 12 bits.
     * @return The sum.
     */
    private static int light(int color)
    {
        return (color >> NIBBLE * 2 & Palettes.MAX) + (color >> NIBBLE & Palettes.MAX) + (color & Palettes.MAX);
    }

    /**
     * Get how lit some colours are: their light over that of the same colours at rest.
     * 
     * @param colors The colours shown, 12 bits each.
     * @param rest The colours at rest, as many.
     * @return The level, from 0 for black to 1 for the colours as lit as at rest, or more.
     */
    static double level(int[] colors, int[] rest)
    {
        int lit = 0;
        int full = 0;
        for (int i = 0; i < rest.length; i++)
        {
            lit += light(colors[i]);
            full += light(rest[i]);
        }
        return ratio(lit, full);
    }

    /**
     * Get the level of a light over another one.
     * 
     * @param lit The light of the colours shown.
     * @param full The light of the colours at rest.
     * @return The level, from 0 to 1.
     */
    private static double ratio(int lit, int full)
    {
        return full == 0 ? 0.0 : Math.min(1.0, lit / (double) full);
    }

    /**
     * Get how lit the screen is: the light of its colours over that of the palette of the first picture of the scene.
     * 
     * @param context The scene.
     * @return The level, from 0 for a black screen to 1 for the picture as lit as its palette, or more.
     */
    static double level(ScriptContext context)
    {
        final int[] palette = context.picture(0).palette();
        int lit = 0;
        int full = 0;
        for (int i = 0; i < Math.min(palette.length, Palettes.COLORS); i++)
        {
            lit += light(context.colors().get(i));
            full += light(palette[i]);
        }
        return ratio(lit, full);
    }

    /**
     * Get the light of a flame at a step: three waves that never meet twice the same way within a scene.
     * 
     * @param step The step of the cinematic.
     * @return The light, from 0 to 1, 0.5 at rest.
     */
    static double flicker(int step)
    {
        final double time = step * Scale.STEP_SECONDS;
        double light = REST;
        for (int i = 0; i < FLICKER_SHARES.length; i++)
        {
            light += FLICKER_SHARES[i] * Math.sin(time * FLICKER_SPEEDS[i] + FLICKER_PHASES[i]);
        }
        return light;
    }

    /**
     * Tell if the oval of a light of a scrolled picture reaches the screen.
     * 
     * @param light The numbers of the light.
     * @param scroll The column of the picture at the left of the screen.
     * @param margin The columns shown at each side of the screen.
     * @return {@code true} if some of it can show.
     */
    private static boolean reaches(int[] light, int scroll, int margin)
    {
        final int x = light[0] - scroll;
        return x + light[REACH] > -margin && x - light[REACH] < WIDTH + margin;
    }

    /**
     * Add the glow of the lit border of the clouds of a scrolled picture. Call it after the picture, before its rays:
     * the border is found by the colours of the picture.
     * 
     * @param shot The shot.
     * @param context The scene.
     * @param scroll The column of the picture at the left of the screen.
     */
    private static void addRim(Shot shot, ScriptContext context, int scroll)
    {
        final int[] rim = context.scene().effect(RIM);
        final double level = context.effects() ? level(context) : 0.0;
        if (level > 0.0 && rim.length == RIM_NUMBERS)
        {
            shot.add(new Effect(EffectFilter.RIM,
                                -scroll,
                                0.0,
                                level,
                                Arrays.stream(rim).mapToObj(channel -> Double.valueOf(channel / CHANNEL)).toList()));
        }
    }

    /**
     * Add the effects of the light of a scrolled picture: the glow of the lit border of its clouds, then the rays of
     * the lights that reach the screen, in their order, so that a light starts and ends out of the screen, never in
     * it: there is a filter for each light that can reach it at once ({@link EffectFilter#lights()}). Call it after
     * the picture, before what is drawn over it.
     * 
     * @param shot The shot.
     * @param context The scene.
     * @param scroll The column of the picture at the left of the screen.
     */
    static void addRays(Shot shot, ScriptContext context, int scroll)
    {
        addRim(shot, context, scroll);
        final int[] rays = context.scene().effect(RAYS);
        final double level = context.effects() ? level(context) : 0.0;
        final Iterator<EffectFilter> filters = EffectFilter.lights().iterator();
        for (int i = 0; level > 0.0 && i + RAY <= rays.length; i += RAY)
        {
            final int[] light = Arrays.copyOfRange(rays, i, i + RAY);
            if (reaches(light, scroll, shot.getMargin()) && filters.hasNext())
            {
                final double angle = Math.toRadians(light[ANGLE]);
                shot.add(new Effect(filters.next(),
                                    (double) light[0] - scroll,
                                    light[1],
                                    level,
                                    List.of(Double.valueOf(Math.cos(angle)),
                                            Double.valueOf(-Math.sin(angle)),
                                            Double.valueOf(light[REACH]),
                                            Double.valueOf(light[SPREAD]),
                                            Double.valueOf(light[TONE] / PALE))));
            }
        }
    }

    /**
     * Add the dust that falls from a gate as it opens, for the frames it lasts; it fades over its last frames. Call
     * it after the pictures of the gate.
     * 
     * @param shot The shot.
     * @param context The scene.
     * @param frames The frames since the gate moved, negative before.
     */
    static void addFall(Shot shot, ScriptContext context, int frames)
    {
        final int[] fall = context.scene().effect(FALL);
        if (context.effects() && fall.length == FALL_NUMBERS && frames >= 0 && frames < fall[FALL_FRAMES])
        {
            final double strength = level(context) * Math.min(1.0, (fall[FALL_FRAMES] - frames) / FALL_FADE);
            shot.add(new Effect(EffectFilter.FALL,
                                fall[0],
                                fall[1],
                                strength,
                                List.of(Double.valueOf(frames * Scale.STEP_SECONDS),
                                        Double.valueOf(fall[2]),
                                        Double.valueOf(fall[REACH]))));
        }
    }

    /**
     * Add the effects of a hall seen from a point: the candle, if it is drawn, then the haze on the floor and the dust
     * over it, lit from the flame, or from the end of the hall while the candle is not drawn. Call it after the
     * pictures of the hall.
     * 
     * @param shot The shot.
     * @param context The scene.
     * @param candle The picture of the candle as drawn, {@code null} when it is not.
     * @param hall The vanishing point of the hall on the screen (x, y) and the distance of the screen, pixels.
     * @param camera The way of the camera, in units of the world.
     */
    static void addHall(Shot shot, ScriptContext context, Draw candle, int[] hall, int camera)
    {
        final double level = context.effects() ? level(context) : 0.0;
        final int[] flame = context.scene().effect(CANDLE);
        final int[] haze = context.scene().effect(HAZE);
        final int[] dust = context.scene().effect(DUST);
        final double travel = camera / (double) hall[2];
        double lightX = 0.0;
        double lightY = 0.0;
        double reach = HALL_LIGHT;
        if (level > 0.0 && candle != null && flame.length == CANDLE_NUMBERS)
        {
            final double size = Math.max(SMALLEST, flame[FLAME] * candle.height() / (double) candle.sh());
            final double x = candle.x() + flame[1] * candle.width() / (double) candle.sw();
            final double y = candle.y() + flame[2] * candle.height() / (double) candle.sh();
            lightX = x - hall[0];
            lightY = y - hall[1];
            reach = Math.max(HALL_LIGHT, size * LIGHT);
            shot.add(new Effect(EffectFilter.CANDLE,
                                x,
                                y,
                                level,
                                List.of(Double.valueOf(size), Double.valueOf(flicker(shot.getStep())))));
        }
        if (level > 0.0 && haze.length == HALL_NUMBERS)
        {
            shot.add(new Effect(EffectFilter.HAZE,
                                hall[0],
                                hall[1],
                                level,
                                List.of(Double.valueOf(travel),
                                        Double.valueOf(haze[0]),
                                        Double.valueOf(hall[2]),
                                        Double.valueOf(lightX),
                                        Double.valueOf(lightY),
                                        Double.valueOf(reach),
                                        Double.valueOf(haze[1]),
                                        Double.valueOf(haze[2]))));
        }
        if (level > 0.0 && dust.length == HALL_NUMBERS)
        {
            shot.add(new Effect(EffectFilter.DUST,
                                hall[0],
                                hall[1],
                                level,
                                List.of(Double.valueOf(travel),
                                        Double.valueOf(dust[0]),
                                        Double.valueOf(lightX),
                                        Double.valueOf(lightY),
                                        Double.valueOf(reach),
                                        Double.valueOf(dust[1]),
                                        Double.valueOf(dust[2]))));
        }
    }

    /**
     * Get the strength of a gust at a pass: it rises fast, then falls to its end.
     * 
     * @param pass The pass, from the first of the gust.
     * @param passes The passes of the gust.
     * @return The strength, from 0 to 1.
     */
    private static double gust(int pass, int passes)
    {
        final double time = pass / (double) passes;
        final double strength;
        if (time < 0.0 || time >= 1.0)
        {
            strength = 0.0;
        }
        else
        {
            strength = Math.min(1.0, time / RISE) * (1.0 - time);
        }
        return strength;
    }

    /**
     * Add the wind of the wings of a ride, while one of its gusts blows. Call it before the picture of the ride: the
     * wind passes behind it.
     * 
     * @param shot The shot.
     * @param context The scene.
     * @param x The left of the picture of the ride on the screen.
     * @param y The top of the picture of the ride on the screen.
     * @param pass The pass of the flight.
     */
    static void addWind(Shot shot, ScriptContext context, int x, int y, int pass)
    {
        final int[] wind = context.scene().effect(WIND);
        final int[] gusts = context.scene().effect(GUSTS);
        double strength = 0.0;
        for (int i = 0; context.effects() && wind.length == WIND_NUMBERS && i + GUST <= gusts.length; i += GUST)
        {
            strength = Math.max(strength, gust(pass - gusts[i], gusts[i + 1]) * gusts[i + 2] / FULL);
        }
        strength *= level(context);
        if (strength > 0.0)
        {
            final double angle = Math.toRadians(wind[ANGLE]);
            shot.add(new Effect(EffectFilter.WIND,
                                (double) x + wind[0],
                                (double) y + wind[1],
                                strength,
                                List.of(Double.valueOf(Math.cos(angle)),
                                        Double.valueOf(-Math.sin(angle)),
                                        Double.valueOf(Math.toRadians(wind[REACH])),
                                        Double.valueOf(wind[SPREAD]))));
        }
    }

    /**
     * Add the dust the last gust that blew raised from the ground, until its last grain is gone. Call it after the
     * picture of the ground, before the wind and the picture of the ride: the dust passes behind them.
     * 
     * @param shot The shot.
     * @param context The scene.
     * @param view The column of the picture of the ground at the left of the screen.
     * @param pass The pass of the flight.
     */
    static void addBlown(Shot shot, ScriptContext context, int view, int pass)
    {
        final int[] blown = context.scene().effect(BLOWN);
        final int[] gusts = context.scene().effect(GUSTS);
        final double level = context.effects() ? level(context) : 0.0;
        for (int i = 0; level > 0.0 && (i + 1) * GUST <= gusts.length && (i + 1) * BLOWN_NUMBERS <= blown.length; i++)
        {
            final int since = pass - gusts[i * GUST];
            final int ground = i * BLOWN_NUMBERS;
            final int passes = blown[ground + BLOWN_PASSES];
            if (since >= 0 && since < passes)
            {
                shot.add(new Effect(EffectFilter.BLOWN,
                                    (double) blown[ground] - view,
                                    blown[ground + 1],
                                    level,
                                    List.of(Double.valueOf(since * Scale.STEP_SECONDS),
                                            Double.valueOf(passes * Scale.STEP_SECONDS),
                                            Double.valueOf(gusts[i * GUST + 2] / FULL),
                                            Double.valueOf(blown[ground + 2]))));
            }
        }
    }

    /**
     * Add the breaths of wind of a flight over the whole screen, the columns at its sides with it: as many lines by
     * its area as in the sixth world. Call it after the picture of the ground, before what flies.
     * 
     * @param shot The shot.
     * @param context The scene.
     * @param level How lit the ground is, from 0 to 1.
     */
    static void addBreeze(Shot shot, ScriptContext context, double level)
    {
        final int[] breeze = context.scene().effect(BREEZE);
        if (context.effects() && level > 0.0 && breeze.length == BREEZE_NUMBERS)
        {
            final double width = WIDTH + 2.0 * shot.getMargin();
            final double area = Scale.toMeters(width) * Scale.toMeters(shot.getLines());
            shot.add(new Effect(EffectFilter.BREEZE,
                                -shot.getMargin(),
                                0.0,
                                level,
                                List.of(Double.valueOf(width),
                                        Double.valueOf(shot.getLines()),
                                        Double.valueOf(Math.ceil(breeze[0] * area / FULL)),
                                        Double.valueOf(breeze[1]),
                                        Double.valueOf(breeze[2]))));
        }
    }

    /**
     * No instance.
     */
    private SceneEffects()
    {
        throw new UnsupportedOperationException();
    }
}
