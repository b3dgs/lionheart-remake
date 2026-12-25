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
 * The corridor of the first part of the intro (specs/cinematics.md 4.4, 8.3): the camera moves forward between
 * pictures placed in depth, each drawn at the size of its distance, its colours lit by steps.
 * 
 * <p>
 * Pictures: those of the objects, by number. Tables: {@code heights} (world height of each picture),
 * {@code transparent} (1 for a picture whose colour 0 is left out), {@code objects} (picture, x, y, z, by four, in
 * the order drawn), {@code camera} (camera at pass 1, move per pass, passes, first pass shown at the first frame),
 * {@code durations} (runs of passes from the first shown: number of passes, frames of each; the last pass is held
 * after them), {@code lights} (passes with a step of the colours toward the first target). Targets: the palette of
 * the corridor.
 * </p>
 * 
 * <p>
 * Effects of the remake: {@code candle}, {@code haze} and {@code dust}, over the objects ({@link SceneEffects}).
 * </p>
 */
final class CorridorScript implements Script
{
    /** Numbers of an object. */
    private static final int OBJECT = 4;
    /** Distance of the screen: the divisor of the projection. */
    private static final int SCREEN = 256;
    /** Middle of the screen. */
    private static final int CENTER_X = 160;
    /** Middle of the lines of the screen. */
    private static final int CENTER_Y = 72;
    /** Index of the z in an object. */
    private static final int Z = 3;
    /** Index of the first pass shown in the camera. */
    private static final int FIRST_SHOWN = 3;
    /** Table of the camera. */
    private static final String CAMERA = "camera";

    /** The scene. */
    private final ScriptContext context;
    /** The frames of each pass from the first shown. */
    private final int[] durations;
    /** The passes with a step of the colours. */
    private final int[] lights;
    /** The colours of the corridor. */
    private final int[] target;
    /** The pass shown, from 1, 0 before the first. */
    private int pass;

    /**
     * Create the script.
     * 
     * @param context The scene.
     */
    CorridorScript(ScriptContext context)
    {
        super();

        this.context = context;
        durations = Durations.expand(context.scene().table("durations"));
        lights = context.scene().table("lights");
        target = context.palette(context.scene().targets().get(0));
    }

    @Override
    public void step(int frame)
    {
        final int time = frame - context.scene().first();
        final int first = context.scene().value(CAMERA, FIRST_SHOWN);
        final int last = context.scene().value(CAMERA, 2);
        final int shown;
        if (time < Durations.sum(durations))
        {
            shown = first + Durations.indexOf(durations, time);
        }
        else
        {
            shown = last;
        }
        while (pass < shown)
        {
            pass++;
            for (final int light : lights)
            {
                if (light == pass)
                {
                    context.colors().step(target, 0, target.length);
                }
            }
        }
    }

    /**
     * Get the camera of the pass shown.
     * 
     * @return The camera, in units of the world.
     */
    int getCamera()
    {
        return context.scene().value(CAMERA, 0) + context.scene().value(CAMERA, 1) * (pass - 1);
    }

    /**
     * Get the pass shown.
     * 
     * @return The pass, from 1.
     */
    int getPass()
    {
        return pass;
    }

    /**
     * Get the picture of an object as the camera sees it.
     * 
     * @param objects The objects.
     * @param i The index of the object in the objects.
     * @param camera The camera, in units of the world.
     * @return The picture, {@code null} when the object is behind the camera or too far to show.
     */
    private Draw project(int[] objects, int i, int camera)
    {
        final int distance = objects[i + Z] - camera;
        if (distance < 0)
        {
            return null;
        }
        final int number = objects[i];
        final Picture picture = context.picture(number);
        final int d = distance + SCREEN;
        final int center = CENTER_X + objects[i + 1] * SCREEN / d;
        final int height = context.scene().value("heights", number) * SCREEN / d;
        final int top = CENTER_Y - objects[i + 2] * SCREEN / d - height;
        final int width = height * picture.width() / picture.height();
        Draw draw = null;
        if (width > 0 && height > 0)
        {
            draw = Draw.of(picture, 0, center - width / 2, top).size(width, height);
            if (context.scene().value("transparent", number) != 0)
            {
                draw = draw.zeroTransparent();
            }
        }
        return draw;
    }

    @Override
    public void draw(Shot shot)
    {
        shot.setMargin(context.margin());
        final int camera = getCamera();
        final int[] objects = context.scene().table("objects");
        final int[] flame = context.scene().effect(SceneEffects.CANDLE);
        Draw candle = null;
        for (int i = 0; i < objects.length; i += OBJECT)
        {
            final Draw draw = project(objects, i, camera);
            if (draw != null)
            {
                shot.add(draw);
            }
            if (flame.length > 0 && flame[0] * OBJECT == i)
            {
                candle = draw;
            }
        }
        SceneEffects.addHall(shot, context, candle, new int[]
        {
            CENTER_X, CENTER_Y, SCREEN
        }, camera);
    }
}
