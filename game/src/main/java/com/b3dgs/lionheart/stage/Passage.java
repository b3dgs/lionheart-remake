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

import java.util.Locale;

/**
 * How the game passes from a stage to the next one on a link that names it (requirement T5, docs/remake/passage.md,
 * "Which links"). A link that names none passes as the original does.
 */
public enum Passage
{
    /** The next picture at once after the load: no loading picture, no black step. */
    CUT,
    /** The picture fades to black, the next stage is loaded, its picture fades in from black: no loading picture. */
    FADE,
    /** Without any interruption: the next stage loaded before, where the ground of both stages meets. */
    SEAMLESS;

    /**
     * Get the name of the passage in a file: lowercase.
     * 
     * @return The name in a file.
     */
    public String getFileName()
    {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * Get the names of every passage in a file.
     * 
     * @return The names, in the order of the passages.
     */
    static String[] getFileNames()
    {
        final Passage[] passages = values();
        final String[] names = new String[passages.length];
        for (int i = 0; i < passages.length; i++)
        {
            names[i] = passages[i].getFileName();
        }
        return names;
    }

    /**
     * Get the passage of a name in a file.
     * 
     * @param name The name in a file.
     * @return The passage.
     * @throws IllegalArgumentException If no passage has this name.
     */
    static Passage fromFileName(String name)
    {
        return valueOf(name.toUpperCase(Locale.ROOT));
    }
}
