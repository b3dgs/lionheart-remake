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

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.view.PlayerView;

/**
 * The hit points of the actors that can be hit, above each one, kept inside the view.
 */
final class HitPointsDrawing
{
    /** Colour of the hit points. */
    static final int COLOR = 0xFFFF6060;
    /** Lines above an actor of its hit points. */
    private static final int ABOVE = 8;

    /** The actors. */
    private final Actors actors;
    /** The texts. */
    private final DebugText text;
    /** The actors drawn, grown when needed. */
    private long[] drawn = new long[0];

    /**
     * Create the drawing.
     * 
     * @param play The play.
     * @param text The texts.
     */
    HitPointsDrawing(DebugPlay play, DebugText text)
    {
        super();

        actors = play.actors();
        this.text = text;
    }

    /**
     * Draw the hit points in a view.
     * 
     * @param frame The frame, with the viewport of the whole frame.
     * @param view The view.
     * @param alpha The part of a step elapsed since the last step.
     */
    void render(CommandBuffer frame, PlayerView view, double alpha)
    {
        if (drawn.length < actors.getCount())
        {
            drawn = new long[actors.getCount() * 2];
        }
        final Viewport viewport = view.getView().getViewport();
        final int count = actors.copyDrawn(drawn);
        for (int i = 0; i < count; i++)
        {
            final Actor actor = actors.get(drawn[i]);
            if (actor.isHittable())
            {
                final Transformable place = actors.getTransformable(drawn[i]);
                text.start().append(actor.getHitPoints());
                final double right = (double) viewport.x() + viewport.width() - text.getWidth();
                final double x = Math.clamp(viewport.x() + view.getScreenX(place, alpha), viewport.x(), right);
                final double bottom = (double) viewport.y() + viewport.height() - text.getLineHeight();
                final double y = Math.clamp(viewport.y() + view.getScreenY(place, alpha) - ABOVE, viewport.y(), bottom);
                text.draw(frame, x, y, COLOR);
            }
        }
    }
}
