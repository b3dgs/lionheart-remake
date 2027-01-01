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
package com.b3dgs.lionheart.editor.object;

import com.b3dgs.lionengine.editor.swing.EditorIcon;

/**
 * The groups of the types, in the order of the palette.
 */
public enum ObjectGroup
{
    /** What walks, flies and swims against the hero. */
    ENEMIES("Enemies", EditorIcon.OBJECT),
    /** The bosses. */
    BOSSES("Bosses", EditorIcon.ERROR),
    /** What the hero stands on. */
    PLATFORMS("Platforms", EditorIcon.FLOORS),
    /** What hurts without moving by itself. */
    TRAPS("Traps", EditorIcon.EFFECT),
    /** What the hero takes. */
    BONUSES("Bonuses", EditorIcon.VALID),
    /** What is not seen. */
    DEVICES("Devices", EditorIcon.TECHNICAL),
    /** What other objects make: rarely placed by hand. */
    PARTS("Parts of others", EditorIcon.BLOCK);

    /** The name shown. */
    private final String label;
    /** The icon of an object without picture. */
    private final EditorIcon icon;

    /**
     * Create a group.
     * 
     * @param label The name shown.
     * @param icon The icon of an object without picture.
     */
    ObjectGroup(String label, EditorIcon icon)
    {
        this.label = label;
        this.icon = icon;
    }

    /**
     * Get the name shown.
     * 
     * @return The name.
     */
    public String getLabel()
    {
        return label;
    }

    /**
     * Get the icon of an object without picture.
     * 
     * @return The icon.
     */
    public EditorIcon getIcon()
    {
        return icon;
    }
}
