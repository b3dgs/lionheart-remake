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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionheart.theme.SkyColor;
import com.b3dgs.lionheart.theme.ThemeColor;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.theme.ThemeSky;

/**
 * Test the drawing of the optional members of the sky and of the layers of a theme (docs/remake/themes.md).
 */
final class ThemeMembersTest
{
    /** The name of the mountains among the layers of 1-1. */
    private static final String MOUNTAINS = "\"name\": \"mountains\",";
    /** Height of the map of 1-1 over which the camera climbs, pixels. */
    private static final int CLIMB = 80;

    /**
     * Get the index of the mountains.
     * 
     * @param parts The theme.
     * @return The index.
     */
    private static int mountains(ThemeParts parts)
    {
        for (int i = 0; i < parts.layers().list().size(); i++)
        {
            if ("mountains".equals(parts.layers().list().get(i).name()))
            {
                return i;
            }
        }
        throw new IllegalStateException("No mountains");
    }

    /**
     * Get the first line of the mountains of 1-1 for a camera.
     * 
     * @param change The change of the theme.
     * @param climb The pixels from the lowest camera of the original to the camera.
     * @return The line.
     */
    private static int line(UnaryOperator<ThemeParts> change, int climb)
    {
        final ThemeParts parts = change.apply(ThemeVariant.of("{", "").apply(null));
        final int height = 640;
        final Copper copper = new Copper(parts, 4000, height, 280, 208, Copper.HERO_LINE);
        copper.compute(100,
                       height - StageCamera.BOTTOM + StageCamera.TOP - climb,
                       0,
                       0,
                       SkyColor.FIRST,
                       new LayerCounters(parts.layers()),
                       null);
        return copper.getFirst(mountains(parts));
    }

    /**
     * Test the speed of a layer on y: at its place at the bottom of the map, then lower by its part of the climb.
     */
    @Test
    void testRise()
    {
        final UnaryOperator<ThemeParts> rise = ThemeVariant.of(MOUNTAINS, "\"rise\": {\"num\": 1, \"den\": 8},");

        assertEquals(line(UnaryOperator.identity(), 0), line(rise, 0));
        assertEquals(line(UnaryOperator.identity(), CLIMB) + CLIMB / 8, line(rise, CLIMB));
    }

    /**
     * Test a filled sky in the picture: inside the limits of the Amiga, each line has one colour of the 4,096; in full
     * colours most lines have one that the Amiga does not have.
     */
    @Test
    void testFill()
    {
        final ThemeParts full = filled(ThemeColor.FULL_DEPTH);
        final ThemeParts limited = filled(ThemeColor.AMIGA_DEPTH);

        assertEquals(PlayerView.ORIGINAL_HEIGHT, countRounded(limited));
        final int rounded = countRounded(full);
        assertTrue(rounded < PlayerView.ORIGINAL_HEIGHT / 2, String.valueOf(rounded));
    }

    /**
     * Get the theme of 1-1 with a sky of two stops, filled.
     * 
     * @param depth The bits per component of the colours computed.
     * @return The theme.
     */
    private static ThemeParts filled(int depth)
    {
        final ThemeParts parts = ThemeVariant.of("{", "").apply(null);
        final String sky = "{\"fill\": true, \"stops\": [{\"line\": 0, \"first\": \"013\"},"
                           + " {\"line\": 223, \"first\": \"fd8\"}]}";
        return new ThemeParts(ThemeSky.read(new JsonReader().read(sky, "sky"), depth),
                              parts.foreground(),
                              parts.background(),
                              parts.palette(),
                              parts.layers(),
                              parts.ground(),
                              parts.water(),
                              parts.light(),
                              parts.flash());
    }

    /**
     * Count the lines of the start of 1-1 whose sky is one of the 4,096 colours of the Amiga.
     * 
     * @param parts The theme.
     * @return The lines.
     */
    private static int countRounded(ThemeParts parts)
    {
        try (PictureRig rig = ThemeVariant.draw(given -> parts, PictureHook.NONE))
        {
            rig.draw();
            final Copper copper = rig.getPicture().getCopper();
            int rounded = 0;
            for (int line = 0; line < PlayerView.ORIGINAL_HEIGHT; line++)
            {
                final int color = copper.getSky(line);
                rounded += color == ThemeColor.round(color, ThemeColor.AMIGA_DEPTH) ? 1 : 0;
            }
            return rounded;
        }
    }
}
