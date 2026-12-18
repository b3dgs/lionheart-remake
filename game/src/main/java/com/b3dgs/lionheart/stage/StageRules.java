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
package com.b3dgs.lionheart.stage;

import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * The rules of a stage, from the flags of the script of the stages that are not part of its theme
 * (docs/reference/formats/stage.md, "Script of the stages"). Batch G13 adds the others.
 * 
 * @param ride {@code true} if the hero rides in the stage (flag {@code REITTIER}).
 * @param loading The key of the picture shown while the stage loads (flag {@code PICTURE}), {@code null} if none.
 */
public record StageRules(boolean ride, ResourceKey loading)
{
    /** The rules of a stage that names none: the hero walks, no picture while it loads. */
    public static final StageRules DEFAULT = new StageRules(false, null);
}
