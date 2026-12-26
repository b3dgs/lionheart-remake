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
import com.b3dgs.lionengine.debug.drawing.CollisionBoxes;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.HeroBody;
import com.b3dgs.lionheart.core.Simulation;

/**
 * The boxes of the heroes and of the actors, drawn by {@link CollisionBoxes}: the solid ones (the heroes against the
 * tiles, the platforms) and the triggers (the other actors); then the body of each hero, the one the actors touch and
 * the places of the level are reached with ({@link HeroBody}), which is not the box of his collision.
 */
final class BoxesDrawing
{
    /** Colour of the body of a hero. */
    static final int COLOR_BODY = 0xFFFF60FF;

    /** The play. */
    private final Simulation simulation;
    /** The body of the heroes. */
    private final HeroBody body;
    /** The shapes. */
    private final Shapes shapes;
    /** The boxes of every object. */
    private final CollisionBoxes boxes;

    /**
     * Create the drawing.
     * 
     * @param play The play.
     * @param shapes The shapes.
     */
    BoxesDrawing(DebugPlay play, Shapes shapes)
    {
        super();

        simulation = play.simulation();
        body = play.fights().getHeroBody();
        this.shapes = shapes;
        boxes = new CollisionBoxes(simulation.getWorld(),
                                   simulation.getTransformables(),
                                   simulation.getCollidables(),
                                   shapes);
    }

    /**
     * Draw the boxes in a view.
     * 
     * @param frame The frame, with the viewport of the view.
     * @param view What the view shows.
     * @param width The width of the view, pixels.
     * @param height The height of the view, pixels.
     * @param alpha The part of a step elapsed since the last step.
     */
    void render(CommandBuffer frame, CameraView view, int width, int height, double alpha)
    {
        boxes.draw(frame, view, width, height, alpha);
        shapes.color(COLOR_BODY);
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            final long hero = simulation.getHero(player);
            if (hero != World.NO_OBJECT && body.isTouching(hero))
            {
                final Transformable place = simulation.getTransformables().get(hero);
                final double moveX = place.getX(alpha) - place.getX();
                final double moveY = place.getY(alpha) - place.getY();
                final double left = view.toScreenX(body.getLeft(hero) + moveX);
                final double right = view.toScreenX(body.getRight(hero) + moveX);
                final double top = view.toScreenY(body.getTop(hero) + moveY);
                final double bottom = view.toScreenY(body.getBottom(hero) + moveY);
                shapes.rectangle(frame, (float) left, (float) top, (float) (right - left), (float) (bottom - top));
            }
        }
    }
}
