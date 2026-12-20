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

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * The kinds of scenes and their scripts: those of {@link IntroKinds} and {@link PictureKinds}.
 */
public final class Scripts
{
    /** The kinds, by name. */
    private static final Map<String, Function<ScriptContext, Script>> FACTORIES = merge();
    /** The names of the kinds. */
    static final String[] KINDS = FACTORIES.keySet().stream().sorted().toArray(String[]::new);

    /**
     * No instance.
     */
    private Scripts()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Gather the kinds.
     * 
     * @return The kinds, by name.
     */
    private static Map<String, Function<ScriptContext, Script>> merge()
    {
        final Map<String, Function<ScriptContext, Script>> factories = new HashMap<>(IntroKinds.FACTORIES);
        factories.putAll(PictureKinds.FACTORIES);
        factories.putAll(ExtroKinds.FACTORIES);
        return Map.copyOf(factories);
    }

    /**
     * Create the script of a scene.
     * 
     * @param context The scene.
     * @return The script.
     * @throws IllegalArgumentException If the kind is unknown.
     */
    public static Script create(ScriptContext context)
    {
        final Function<ScriptContext, Script> factory = FACTORIES.get(context.scene().kind());
        if (factory == null)
        {
            throw new IllegalArgumentException("No kind " + context.scene().kind());
        }
        return factory.apply(context);
    }
}
