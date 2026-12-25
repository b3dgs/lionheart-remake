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
package com.b3dgs.lionheart.scene;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Test what a launch adds for a developer.
 */
final class DeveloperModeTest
{
    /**
     * Test what each mode has: the debug view in both, the gallery and the test level in a development build only.
     */
    @Test
    void testFeatures()
    {
        assertFalse(DeveloperMode.OFF.hasDebug());
        assertTrue(DeveloperMode.DEBUG.hasDebug());
        assertTrue(DeveloperMode.DEVELOPMENT.hasDebug());
        assertFalse(DeveloperMode.OFF.isDevelopment());
        assertFalse(DeveloperMode.DEBUG.isDevelopment());
        assertTrue(DeveloperMode.DEVELOPMENT.isDevelopment());
    }
}
