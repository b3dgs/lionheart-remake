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
package com.b3dgs.lionheart.view.ambience;

import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;

/**
 * What a kind of ambience moves and draws in the {@link Air} of a view.
 */
interface AmbienceEffect
{
    /**
     * Give the renderer the next piece of what the effect is drawn with.
     * 
     * @return {@code true} if one was given, {@code false} once all are: the effect can move and be drawn.
     */
    boolean makeNext();

    /**
     * Move by one step.
     * 
     * @param air The air, at the end of the step.
     */
    void step(Air air);

    /**
     * Draw between the last two steps.
     * 
     * @param commands The buffer of the frame, with the viewport of the view.
     * @param air The air, at the part of the step drawn.
     */
    void render(CommandBuffer commands, Air air);

    /**
     * Get the light that the effect throws on the scene, as a lightning does.
     * 
     * @param alpha The part of the step drawn, from 0 to 1.
     * @return The part of the light in the colours of the scene, from 0, none.
     */
    default double getFlash(double alpha)
    {
        return 0.0;
    }

    /**
     * Tell what the last step did that is heard, nothing by default.
     * 
     * @param air The air, at the end of the step.
     * @param ear Hears it.
     */
    default void tell(Air air, AmbienceEar ear)
    {
        // Silent.
    }

    /**
     * Get the releases of what the renderer was given and of what it will be, one handle each.
     * 
     * @return The releases.
     */
    List<Runnable> getReleases();
}
