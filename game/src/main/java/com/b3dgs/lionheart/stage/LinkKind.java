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
 * The kind of a link between two stages of a story: the arrows of the stage map of the editor (requirement E4).
 */
public enum LinkKind
{
    /** The exit to the next stage. */
    NEXT,
    /** A secret exit. */
    SECRET,
    /** The way back from a secret stage. */
    RETURN,
    /** The end of the stage at the victory over its boss. */
    BOSS_VICTORY,
    /** An exit open under a condition, such as the amulet: the link names it. */
    CONDITION;

    /**
     * Get the name of the kind in a file: lowercase, words joined by a hyphen.
     * 
     * @return The name in a file.
     */
    public String getFileName()
    {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /**
     * Get the names of every kind in a file.
     * 
     * @return The names, in the order of the kinds.
     */
    static String[] getFileNames()
    {
        final LinkKind[] kinds = values();
        final String[] names = new String[kinds.length];
        for (int i = 0; i < kinds.length; i++)
        {
            names[i] = kinds[i].getFileName();
        }
        return names;
    }

    /**
     * Get the kind of a name in a file.
     * 
     * @param name The name in a file.
     * @return The kind.
     * @throws IllegalArgumentException If no kind has this name.
     */
    static LinkKind fromFileName(String name)
    {
        return valueOf(name.toUpperCase(Locale.ROOT).replace('-', '_'));
    }
}
