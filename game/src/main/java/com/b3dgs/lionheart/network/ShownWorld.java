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

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Function;

import com.b3dgs.lionengine.ecs.GameSystem;
import com.b3dgs.lionengine.ecs.Query;
import com.b3dgs.lionengine.ecs.TraitStorage;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.multiplayer.ReplicatedTrait;
import com.b3dgs.lionengine.multiplayer.ServerWorld;

/**
 * What the host shows of one stage, as objects that the engine copies to the guest. The host creates, writes and
 * removes them; the guest only reads them. The play itself is never in this world.
 */
public final class ShownWorld
{
    /** The world. */
    private final World world = new World();
    /** The states of each kind. */
    private final Map<ShownKind, TraitStorage<Shown>> storages = new IdentityHashMap<>();
    /** The objects of each kind. */
    private final Map<ShownKind, Query> queries = new IdentityHashMap<>();
    /** The side of the host, <code>null</code> on the guest. */
    private ServerWorld server;

    /**
     * Create an empty world.
     */
    ShownWorld()
    {
        super();
    }

    /**
     * Get the world of the engine.
     * 
     * @return The world.
     */
    World getWorld()
    {
        return world;
    }

    /**
     * Open the world.
     * 
     * @param register Registers the trait of a kind on this side of the session.
     */
    void open(Function<ReplicatedTrait<Shown>, TraitStorage<Shown>> register)
    {
        for (final ShownKind kind : NetworkSchema.KINDS)
        {
            final TraitStorage<Shown> storage = register.apply(kind.getTrait());
            storages.put(kind, storage);
            queries.put(kind, world.createQuery(storage));
        }
    }

    /**
     * Open the side of the host.
     * 
     * @param host The side of the engine.
     * @param system The step of the host, between what it receives and what it sends.
     */
    void open(ServerWorld host, GameSystem system)
    {
        server = host;
        world.addSystem(system, 0);
        open(host::register);
    }

    /**
     * Create an object, on the host.
     * 
     * @param type The type of object.
     * @return The object.
     */
    public long create(String type)
    {
        return server.create(type, 0);
    }

    /**
     * Add a state to an object just created, on the host.
     * 
     * @param object The object.
     * @param kind The kind.
     * @return The state, to write.
     */
    public Shown add(long object, ShownKind kind)
    {
        return storages.get(kind).add(object);
    }

    /**
     * Remove an object, on the host.
     * 
     * @param object The object.
     */
    public void remove(long object)
    {
        world.remove(object);
    }

    /**
     * Get the number of objects.
     * 
     * @return The number, of every type.
     */
    int count()
    {
        return world.getObjectCount();
    }

    /**
     * Get the number of objects of a kind.
     * 
     * @param kind The kind.
     * @return The number.
     */
    public int count(ShownKind kind)
    {
        return queries.get(kind).getCount();
    }

    /**
     * Get an object.
     * 
     * @param kind The kind.
     * @param index The index, lower than {@link #count(ShownKind)}.
     * @return The object, whose number is given again to another one only once it is removed.
     */
    public long getObject(ShownKind kind, int index)
    {
        return queries.get(kind).getId(index);
    }

    /**
     * Get the state of an object.
     * 
     * @param object The object.
     * @param kind The kind.
     * @return The state, <code>null</code> when it has none.
     */
    public Shown get(long object, ShownKind kind)
    {
        final TraitStorage<Shown> storage = storages.get(kind);
        return storage.has(object) ? storage.get(object) : null;
    }

    /**
     * Get the only state of a kind.
     * 
     * @param kind The kind.
     * @return The state of the first object, <code>null</code> before any.
     */
    public Shown getFirst(ShownKind kind)
    {
        return count(kind) == 0 ? null : get(getObject(kind, 0), kind);
    }
}
