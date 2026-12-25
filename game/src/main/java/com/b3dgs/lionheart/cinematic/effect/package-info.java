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
/**
 * The dynamic effects of the cinematics, an option of the remake: each one is a custom post filter of the engine run
 * after a layer of the frame, with a fragment shader for the renderers drawing on the GPU and the same arithmetic on
 * the CPU for the others. It calls the engine only; {@code cinematic} places the effects, {@code scene} registers
 * them on the renderer. The numbers of the effects come from no spec: they are choices of the remake
 * (docs/remake/cinematic-effects.md).
 */
package com.b3dgs.lionheart.cinematic.effect;
