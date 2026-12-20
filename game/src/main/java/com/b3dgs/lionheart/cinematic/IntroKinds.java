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

import java.util.Map;
import java.util.function.Function;

/**
 * The kinds of scenes of the first part of the intro (specs/cinematics.md 4).
 */
final class IntroKinds
{
    /** The kinds, by name. */
    static final Map<String, Function<ScriptContext, Script>> FACTORIES = Map.of("landscape",
                                                                                 LandscapeScript::new,
                                                                                 "gate",
                                                                                 GateScript::new,
                                                                                 "zoom",
                                                                                 ZoomScript::new,
                                                                                 "corridor",
                                                                                 CorridorScript::new,
                                                                                 "walk",
                                                                                 WalkScript::new);

    /**
     * No instance.
     */
    private IntroKinds()
    {
        throw new UnsupportedOperationException();
    }
}
