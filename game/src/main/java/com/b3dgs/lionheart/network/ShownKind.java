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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.b3dgs.lionengine.ecs.TraitType;
import com.b3dgs.lionengine.multiplayer.ReplicatedTrait;
import com.b3dgs.lionengine.network.ContentHash;

/**
 * Kind of state the host shows: its fields in the order of the wire, declared once as constants, and the trait of the
 * engine that carries it.
 */
public final class ShownKind
{
    /** Identifier of the kind. */
    private final String id;
    /** The fields. */
    private final List<ShownField> fields = new ArrayList<>();
    /** The trait. */
    private final ReplicatedTrait<Shown> trait;

    /**
     * Create a kind without field.
     * 
     * @param id The identifier, such as {@code lionheart:hero}.
     */
    ShownKind(String id)
    {
        super();
        this.id = id;
        trait = new ReplicatedTrait<>(id, new Type(this), new ShownCodec(this));
    }

    /**
     * Declare the next field.
     * 
     * @param low The lowest value.
     * @param high The highest value.
     * @return The field.
     */
    ShownField field(int low, int high)
    {
        return add(low, high, false);
    }

    /**
     * Declare the next field, a place in pixels.
     * 
     * @param most The farthest place from 0.
     * @return The field.
     */
    ShownField place(int most)
    {
        return add(-most, most, true);
    }

    /**
     * Add a field.
     * 
     * @param low The lowest value.
     * @param high The highest value.
     * @param smooth <code>true</code> for a place.
     * @return The field.
     */
    private ShownField add(int low, int high, boolean smooth)
    {
        final ShownField field = new ShownField(fields.size(), low, high, smooth);
        fields.add(field);
        return field;
    }

    /**
     * Get the fields.
     * 
     * @return The fields in the order of the wire, as a view.
     */
    public List<ShownField> getFields()
    {
        return Collections.unmodifiableList(fields);
    }

    /**
     * Get the trait of the engine.
     * 
     * @return The trait, to declare in the schema and to register in the worlds.
     */
    public ReplicatedTrait<Shown> getTrait()
    {
        return trait;
    }

    /**
     * Add the identifier and the ranges to a hash, so that two versions that write other fields refuse each other.
     * 
     * @param hash The hash.
     */
    void addTo(ContentHash hash)
    {
        hash.addText(id);
        for (final ShownField field : fields)
        {
            hash.addInt(field.low());
            hash.addInt(field.high());
            hash.addByte(field.smooth() ? 1 : 0);
        }
    }

    /**
     * Type of trait of a kind.
     * 
     * @param kind The kind.
     */
    private record Type(ShownKind kind) implements TraitType<Shown>
    {
        @Override
        public Shown create()
        {
            return new Shown(kind);
        }

        @Override
        public void reset(Shown shown)
        {
            shown.reset();
        }
    }
}
