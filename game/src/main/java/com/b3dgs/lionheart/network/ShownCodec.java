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

import com.b3dgs.lionengine.multiplayer.TraitCodec;
import com.b3dgs.lionengine.network.NetReader;
import com.b3dgs.lionengine.network.NetWriter;

/**
 * Wire form of a kind of state: each field as a varint, in order. A value out of its range refuses the whole message,
 * so nothing received can be an index, a size or a place the game does not expect.
 */
final class ShownCodec implements TraitCodec<Shown>
{
    /** Longest way between two steps that is a move, in pixels; a longer one is a jump to another place. */
    static final int LEAP = 48;

    /** The kind. */
    private final ShownKind kind;

    /**
     * Create the wire form.
     * 
     * @param kind The kind.
     */
    ShownCodec(ShownKind kind)
    {
        super();
        this.kind = kind;
    }

    @Override
    public void write(Shown shown, NetWriter writer)
    {
        for (final ShownField field : kind.getFields())
        {
            writer.writeSignedVarInt(shown.get(field));
        }
    }

    @Override
    public void read(NetReader reader, Shown shown)
    {
        for (final ShownField field : kind.getFields())
        {
            final int value = reader.readSignedVarInt();
            if (field.accepts(value))
            {
                shown.set(field, value);
            }
            else
            {
                reader.fail();
            }
        }
    }

    @Override
    public boolean interpolate(Shown from, Shown to, double ratio, Shown out)
    {
        boolean moved = false;
        for (final ShownField field : kind.getFields())
        {
            final int start = from.get(field);
            final int way = to.get(field) - start;
            if (field.smooth() && Math.abs(way) <= LEAP)
            {
                out.set(field, start + (int) Math.round(way * ratio));
                moved = true;
            }
        }
        return moved;
    }
}
