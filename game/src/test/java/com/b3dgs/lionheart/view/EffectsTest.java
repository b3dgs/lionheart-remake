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
package com.b3dgs.lionheart.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.theme.SkyColor;
import com.b3dgs.lionheart.theme.ThemeExample;
import com.b3dgs.lionheart.theme.ThemeLayers;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Test the alternating effects: {@link SkyAlternation} (docs/reference/specs/camera-display.md, "Alternating effects")
 * and the counters of the clouds, {@link LayerCounters} (docs/reference/formats/copper.md, "Clouds").
 */
final class EffectsTest
{
    /**
     * Test the alternation of the sky: {@code interlace} complemented each step, the colour shown with the flicker
     * of the option "Original game", the mean colour without it.
     */
    @Test
    void testAlternation()
    {
        final SkyAlternation alternation = new SkyAlternation(true);
        assertTrue(alternation.isAlternating());
        assertEquals(SkyColor.SECOND, alternation.getShown(true));
        assertEquals(SkyColor.MEAN, alternation.getShown(false));

        alternation.step();
        assertTrue(alternation.isAlternating());
        assertEquals(SkyColor.FIRST, alternation.getShown(true));
        assertEquals(SkyColor.MEAN, alternation.getShown(false));

        alternation.step();
        assertEquals(SkyColor.SECOND, alternation.getShown(true));
    }

    /**
     * Test the key that stops the alternation, and a sky without it.
     */
    @Test
    void testStill()
    {
        final SkyAlternation alternation = new SkyAlternation(true);
        alternation.toggle();
        assertFalse(alternation.isAlternating());
        assertEquals(SkyColor.FIRST, alternation.getShown(true));
        assertEquals(SkyColor.FIRST, alternation.getShown(false));
        alternation.step();
        assertFalse(alternation.isAlternating());
        alternation.toggle();
        assertTrue(alternation.isAlternating());

        final SkyAlternation still = new SkyAlternation(false);
        still.step();
        assertFalse(still.isAlternating());
        assertEquals(SkyColor.FIRST, still.getShown(true));
    }

    /**
     * Test the counters of the bands: 16.16, moved by their speed, wrapped at 160, kept from a stage to the next one.
     */
    @Test
    void testCounters()
    {
        final ThemeLayers layers = ThemeExample.load().layers();
        final LayerCounters counters = new LayerCounters(layers);
        assertFalse(counters.isRide());
        assertEquals(30, counters.getBand(1, 0));
        assertEquals(0, counters.getBand(1, 1));

        for (int i = 0; i < 3; i++)
        {
            counters.step();
        }
        assertEquals(30, counters.getBand(1, 0));
        counters.step();
        assertEquals(31, counters.getBand(1, 0));
        assertEquals(4, counters.getBand(1, 1));

        for (int i = 0; i < 156; i++)
        {
            counters.step();
        }
        assertEquals(0, counters.getBand(1, 1));

        final LayerCounters next = new LayerCounters(layers);
        next.continueFrom(counters);
        assertEquals(counters.getBand(1, 0), next.getBand(1, 0));
        assertEquals(0, next.getRide());
    }

    /**
     * Test the counters kept when the map changes in place (owner's playtest, 2026-12-20, 5_1: "invalid background
     * offset of the ground when reaching the head of the boat"): the counter of the ride goes on, +3 by step
     * (copper.md, "Parallax of the ride"), and the clouds too; a theme with another counter starts its own.
     */
    @Test
    void testKeepRide()
    {
        final ThemeLayers ride = ThemeParts.load(Game.createResources(),
                                                 new ResourceKey("worlds/world-5/theme/5-1.json"))
                                           .layers();
        final LayerCounters counters = new LayerCounters(ride);
        assertTrue(counters.isRide());
        for (int i = 0; i < 14; i++)
        {
            counters.step();
        }
        assertEquals(42, counters.getRide());

        final LayerCounters next = new LayerCounters(ride);
        next.keepFrom(counters);
        assertEquals(42, next.getRide());
        next.step();
        assertEquals(45, next.getRide());

        final LayerCounters other = new LayerCounters(ThemeExample.load().layers());
        other.keepFrom(counters);
        assertEquals(0, other.getRide());
    }
}
