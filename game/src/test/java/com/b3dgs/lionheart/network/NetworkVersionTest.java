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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test the version of the network game.
 */
final class NetworkVersionTest
{
    /**
     * Create the test.
     */
    NetworkVersionTest()
    {
        super();
    }

    /**
     * Test that the same files give the same version, and one file of the player another one.
     * 
     * @throws IOException If the file cannot be written.
     */
    @Test
    void testCompute() throws IOException
    {
        final Resources resources = Game.createResources();
        final int version = NetworkVersion.compute(resources);
        assertEquals(version, NetworkVersion.compute(Game.createResources()));
        final ResourceKey level = new ResourceKey("worlds/world-1/levels/1-1/level.json");
        final MemoryProvider own = new MemoryProvider();
        try (OutputStream output = own.openWrite(level))
        {
            output.write(resources.readBytes(level, 1 << 24));
            output.write('\n');
        }
        assertNotEquals(version, NetworkVersion.compute(Game.createResources(own)));
        assertTrue(resources.exists(NetworkStories.VERSUS));
        assertEquals(NetworkStories.VERSUS,
                     NetworkStories.load(resources).get(NetworkStories.load(resources).size() - 1));
    }
}
