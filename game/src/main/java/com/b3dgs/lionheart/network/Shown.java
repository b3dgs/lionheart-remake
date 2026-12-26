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
package com.b3dgs.lionheart.network;

/**
 * What the host shows of one thing at one step: a whole number for each field of its {@link ShownKind}, always in the
 * range of the field.
 */
public final class Shown
{
    /** The kind. */
    private final ShownKind kind;
    /** The value of each field. */
    private final int[] values;

    /**
     * Create a state with the first values.
     * 
     * @param kind The kind, whose fields are all known.
     */
    Shown(ShownKind kind)
    {
        super();
        this.kind = kind;
        values = new int[kind.getFields().size()];
        reset();
    }

    /**
     * Take the first values: 0, or the nearest value of the range.
     */
    void reset()
    {
        for (final ShownField field : kind.getFields())
        {
            values[field.index()] = field.clamp(0);
        }
    }

    /**
     * Get a value.
     * 
     * @param field The field, of this kind.
     * @return The value.
     */
    public int get(ShownField field)
    {
        return values[field.index()];
    }

    /**
     * Set a value, brought in the range of the field.
     * 
     * @param field The field, of this kind.
     * @param value The value.
     */
    public void set(ShownField field, int value)
    {
        values[field.index()] = field.clamp(value);
    }

    /**
     * Check a flag of a field.
     * 
     * @param field The field, of this kind.
     * @param flag The bit of the flag.
     * @return <code>true</code> if set.
     */
    public boolean has(ShownField field, int flag)
    {
        return (get(field) & flag) != 0;
    }
}
