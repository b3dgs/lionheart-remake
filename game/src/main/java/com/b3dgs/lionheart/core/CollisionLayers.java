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
package com.b3dgs.lionheart.core;

/**
 * The collision layers of the objects of a play, as the masks of the engine {@code Collidable} ({@code setLayer} with
 * one of them, {@code setMask} with the layers met): the hero, the actors and the fight agree on them without calling
 * each other. A batch that needs another layer asks the lead.
 */
public final class CollisionLayers
{
    /** A hero, one per player ({@link Simulation#setHero(int, long)}). */
    public static final int HERO = 1 << 1;
    /** An enemy: touching it hurts the hero, a stroke hits it. */
    public static final int ENEMY = 1 << 2;
    /** A thing the hero picks up by touching it. */
    public static final int PICKUP = 1 << 3;
    /** A solid object or a platform: it blocks and carries the hero and the actors. */
    public static final int PLATFORM = 1 << 4;
    /** A shot of an enemy. */
    public static final int SHOT = 1 << 5;
    /** The box of a stroke of the sword. */
    public static final int STROKE = 1 << 6;
    /** A device of the stage: checkpoint, generator, target, breakable part. */
    public static final int DEVICE = 1 << 7;

    /**
     * Private constructor.
     * 
     * @throws UnsupportedOperationException Always.
     */
    private CollisionLayers()
    {
        throw new UnsupportedOperationException();
    }
}
