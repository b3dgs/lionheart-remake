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
package com.b3dgs.lionheart.actor;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.IntFunction;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * The kinds of actor of a stage: one per object of the set of pictures of the stage (the {@code enemy} of a record of
 * {@code placement.json}), and the kinds the stage gives to the objects created by the code, by role
 * (docs/reference/specs/objects-common.md, "Constants and tables": explosions, stars, parts). The stage names them in
 * data; the scene loads them with the catalog of the types.
 */
public final class ActorSet
{
    /** Role of the big explosion. */
    public static final String EXPLOSION_BIG = "explosion-big";
    /** Role of the small explosion. */
    public static final String EXPLOSION_SMALL = "explosion-small";
    /** Role of the part to destroy, created on a destructible cell. */
    public static final String PART = "part";
    /** Role of the destroyed part, the debris. */
    public static final String PART_DESTROYED = "part-destroyed";
    /** Role of the stars of a pickup. */
    public static final String CRYSTAL_STARS = "crystal-stars";

    /**
     * Load the kinds of a stage, each type file once.
     * 
     * @param resources The resources of the game.
     * @param enemies The actor type file of each object of the set, by index; a type whose behaviour is only planned
     *            is kept, the spawn leaves it alone.
     * @param roles The actor type file of each role.
     * @param factories The factory of the behaviour of each type, the catalog of the types.
     * @return The set.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is refused.
     */
    public static ActorSet load(Resources resources,
                                Map<Integer, ResourceKey> enemies,
                                Map<String, ResourceKey> roles,
                                IntFunction<ActorFactory> factories)
    {
        final Map<ResourceKey, ActorKind> loaded = new HashMap<>();
        final Map<Integer, ActorKind> byEnemy = new TreeMap<>();
        for (final Map.Entry<Integer, ResourceKey> entry : enemies.entrySet())
        {
            byEnemy.put(entry.getKey(), load(resources, entry.getValue(), factories, loaded));
        }
        final Map<String, ActorKind> byRole = new TreeMap<>();
        for (final Map.Entry<String, ResourceKey> entry : roles.entrySet())
        {
            byRole.put(entry.getKey(), load(resources, entry.getValue(), factories, loaded));
        }
        return new ActorSet(byEnemy, byRole);
    }

    /**
     * Load a kind once.
     * 
     * @param resources The resources of the game.
     * @param key The key of the actor type file.
     * @param factories The factory of the behaviour of each type.
     * @param loaded The kinds already loaded.
     * @return The kind.
     */
    private static ActorKind load(Resources resources,
                                  ResourceKey key,
                                  IntFunction<ActorFactory> factories,
                                  Map<ResourceKey, ActorKind> loaded)
    {
        ActorKind kind = loaded.get(key);
        if (kind == null)
        {
            final ActorTypeFile file = ActorTypeFile.load(resources, key);
            kind = new ActorKind(key, file, ActorSheet.load(resources, file.sheet()), factories.apply(file.type()));
            loaded.put(key, kind);
        }
        return kind;
    }

    /** The kind of each object of the set, by index. */
    private final Map<Integer, ActorKind> enemies;
    /** The kind of each role. */
    private final Map<String, ActorKind> roles;

    /**
     * Create a set.
     * 
     * @param enemies The kind of each object of the set, by index.
     * @param roles The kind of each role.
     */
    public ActorSet(Map<Integer, ActorKind> enemies, Map<String, ActorKind> roles)
    {
        super();

        this.enemies = Collections.unmodifiableMap(new TreeMap<>(enemies));
        this.roles = Collections.unmodifiableMap(new TreeMap<>(roles));
    }

    /**
     * Get the kind of an object of the set.
     * 
     * @param enemy The index of the object, the {@code enemy} of a record.
     * @return The kind, {@code null} if the set has none.
     */
    public ActorKind getEnemy(int enemy)
    {
        return enemies.get(Integer.valueOf(enemy));
    }

    /**
     * Get the kind of a role.
     * 
     * @param role The role, one of the constants of this class.
     * @return The kind, {@code null} if the stage gives none.
     */
    public ActorKind getRole(String role)
    {
        return roles.get(role);
    }

    /**
     * Get the kinds of the objects of the set.
     * 
     * @return The kinds by index, unmodifiable.
     */
    public Map<Integer, ActorKind> getEnemies()
    {
        return enemies;
    }
}
