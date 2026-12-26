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
package com.b3dgs.lionheart.debug;

import com.b3dgs.lionengine.camera.CameraView;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.ActorSpawn;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;

/**
 * The window of the logic of a player ({@link Simulation#getWindow(int)}), the area the actors are created and removed
 * around, reduced {@value #REDUCTION} times at the bottom right of his view: it is as large as the widest view, so its
 * edges are never inside a smaller one (owner, 2026-12-25). From the outside: the limit of the usual removal, the one
 * of the creation, the window, the view drawn; then a point by actor alive and by hero. An actor farther than the inset
 * is not drawn. Everything is at the end of the last step, as the creation read it.
 */
final class WindowDrawing
{
    /** Pixels of the map by pixel of the inset. */
    static final int REDUCTION = 8;
    /** Width of the inset: the largest window, 426, its limit of removal and a margin. */
    static final int WIDTH = 80;
    /** Height of the inset: the largest window, 240, its limit of removal and a margin. */
    static final int HEIGHT = 56;
    /** Colour behind the inset. */
    static final int COLOR_BACK = 0xC0000000;
    /** Colour of the limit of the removal. */
    static final int COLOR_REMOVAL = 0xFFFF4040;
    /** Colour of the limit of the creation. */
    static final int COLOR_CREATION = 0xFF40FF40;
    /** Colour of the window of the logic. */
    static final int COLOR_WINDOW = 0xFFFFFF40;
    /** Colour of the view drawn. */
    static final int COLOR_VIEW = 0xFFFFFFFF;
    /** Colour of an actor. */
    static final int COLOR_ACTOR = 0xFFFFA040;
    /** Colour of a hero. */
    static final int COLOR_HERO = 0xFFFF60FF;
    /** Size of a point. */
    private static final int POINT = 2;

    /** The play. */
    private final Simulation simulation;
    /** The actors. */
    private final Actors actors;
    /** The shapes. */
    private final Shapes shapes;
    /** The column of the frame of the left of the map. */
    private double originX;
    /** The line of the frame of the bottom of the map. */
    private double originY;
    /** The left of the inset. */
    private int left;
    /** The top of the inset. */
    private int top;

    /**
     * Create the drawing.
     * 
     * @param play The play.
     * @param shapes The shapes.
     */
    WindowDrawing(DebugPlay play, Shapes shapes)
    {
        super();

        simulation = play.simulation();
        actors = play.actors();
        this.shapes = shapes;
    }

    /**
     * Draw the inset in the view of a player.
     * 
     * @param frame The frame, with the viewport of the view.
     * @param player The player.
     * @param width The width of the view, pixels.
     * @param height The height of the view, pixels.
     */
    void render(CommandBuffer frame, int player, int width, int height)
    {
        left = width - WIDTH;
        top = height - HEIGHT;
        shapes.color(COLOR_BACK).fillRectangle(frame, (float) left, (float) top, WIDTH, HEIGHT);

        final CameraView window = simulation.getWindow(player);
        originX = left + WIDTH / 2.0 - reduce(window.getLeft() + window.getWidth() / 2.0);
        originY = top + HEIGHT / 2.0 + reduce(window.getBottom() + window.getHeight() / 2.0);
        outline(frame, window, ActorSpawn.REMOVAL, COLOR_REMOVAL);
        outline(frame, window, ActorSpawn.CREATION, COLOR_CREATION);
        outline(frame, window, 0.0, COLOR_WINDOW);
        outline(frame, simulation.getView(player), 0.0, COLOR_VIEW);

        shapes.color(COLOR_ACTOR);
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id))
            {
                point(frame, actors.getTransformable(id));
            }
        }
        shapes.color(COLOR_HERO);
        for (int i = 0; i < simulation.getPlayerCount(); i++)
        {
            if (simulation.getHero(i) != World.NO_OBJECT)
            {
                point(frame, simulation.getTransformables().get(simulation.getHero(i)));
            }
        }
    }

    /**
     * Reduce a length.
     * 
     * @param meters The length, meters.
     * @return The length in the inset, pixels.
     */
    private static double reduce(double meters)
    {
        return Scale.toPixels(meters) / REDUCTION;
    }

    /**
     * Draw the outline of an area widened by a margin.
     * 
     * @param frame The frame.
     * @param area The area.
     * @param margin The margin, meters.
     * @param color The colour.
     */
    private void outline(CommandBuffer frame, CameraView area, double margin, int color)
    {
        final double x = originX + reduce(area.getLeft() - margin);
        final double y = originY - reduce(area.getBottom() + area.getHeight() + margin);
        shapes.color(color)
              .rectangle(frame,
                         (float) x,
                         (float) y,
                         (float) reduce(area.getWidth() + margin * 2.0),
                         (float) reduce(area.getHeight() + margin * 2.0));
    }

    /**
     * Draw the point of an object, if it is in the inset.
     * 
     * @param frame The frame.
     * @param place The place of the object.
     */
    private void point(CommandBuffer frame, Transformable place)
    {
        final double x = originX + reduce(place.getX()) - POINT / 2.0;
        final double y = originY - reduce(place.getY()) - POINT / 2.0;
        if (x >= left && x + POINT <= left + WIDTH && y >= top && y + POINT <= top + HEIGHT)
        {
            shapes.fillRectangle(frame, (float) x, (float) y, POINT, POINT);
        }
    }
}
