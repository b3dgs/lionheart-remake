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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.traits.Collidable;

/**
 * Test the collision layers.
 */
final class CollisionLayersTest
{
    /**
     * Test the constructor.
     * 
     * @throws ReflectiveOperationException If the constructor is not found.
     */
    @Test
    void testConstructorPrivate() throws ReflectiveOperationException
    {
        final Constructor<CollisionLayers> constructor = CollisionLayers.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        final InvocationTargetException exception = assertThrows(InvocationTargetException.class,
                                                                 constructor::newInstance);
        assertInstanceOf(UnsupportedOperationException.class, exception.getCause());
    }

    /**
     * Test the layers: one bit each, none the default layer of the engine.
     */
    @Test
    void testLayers()
    {
        final int[] layers = {CollisionLayers.HERO,
                              CollisionLayers.ENEMY,
                              CollisionLayers.PICKUP,
                              CollisionLayers.PLATFORM,
                              CollisionLayers.SHOT,
                              CollisionLayers.STROKE,
                              CollisionLayers.DEVICE};
        int all = 0;
        for (final int layer : layers)
        {
            assertEquals(1, Integer.bitCount(layer));
            assertEquals(0, all & layer);
            all |= layer;
        }
        assertEquals(0, all & Collidable.DEFAULT_LAYER);
    }
}
