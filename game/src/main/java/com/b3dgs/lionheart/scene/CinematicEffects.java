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
package com.b3dgs.lionheart.scene;

import java.util.function.BooleanSupplier;

import com.b3dgs.lionengine.render.RenderBackend;

/**
 * The dynamic effects of the cinematics, those of the option of the remake on by default
 * ({@code save.Options.dynamicEffects}): the renderer that draws them and the choice of the player, read each time a
 * cinematic starts. Without them a cinematic is drawn as the original, by the same commands as before the option.
 * 
 * @param renderer The renderer the effects are registered on ({@code cinematic.effect.EffectFilter.register}),
 *            {@code null} for none.
 * @param chosen Tells if the player chose the effects.
 */
public record CinematicEffects(RenderBackend renderer, BooleanSupplier chosen)
{
    /** No effect: the pictures of the original alone. */
    public static final CinematicEffects NONE = new CinematicEffects(null, () -> false);

    /**
     * Tell if a cinematic that starts shows the effects.
     * 
     * @return {@code true} with a renderer, when the player chose them.
     */
    public boolean isShown()
    {
        return renderer != null && chosen.getAsBoolean();
    }
}
