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

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.Argb;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.stage.ThemeChange;
import com.b3dgs.lionheart.theme.ThemeColor;
import com.b3dgs.lionheart.theme.ThemeGroups;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.theme.ThemePulse;
import com.b3dgs.lionheart.theme.ThemePulse.Stop;
import com.b3dgs.lionheart.theme.ThemeTint;

/**
 * Test the pulse of a theme ({@link ThemePulse}) with the other members that change the colours of the tiles: a tint
 * and the depth of its colours, the list by line, the slide to another theme. The theme of 1-1 takes a pulse of two
 * colours for the test, a step each.
 */
final class PulsePictureTest
{
    /** Mask of the colour of a pixel. */
    private static final int RGB = 0xFFFFFF;
    /** The first colour of the pulse. */
    private static final int FIRST = 0xFF00FF;
    /** The second colour of the pulse. */
    private static final int SECOND = 0x00FF88;
    /** The register of the black of the tiles, that no list changes. */
    private static final int BLACK = 7;
    /** A register that the list of the tiles changes. */
    private static final int LISTED = 3;
    /** Least pixels of the register in the view. */
    private static final int LEAST = 1000;
    /** Steps of the slide before its picture. */
    private static final int SLID = 30;
    /** The theme of the dusk. */
    private static final ResourceKey DUSK = new ResourceKey("worlds/custom/theme/dusk.json");
    /** The colour of the register 7 in the theme of the dusk, that no list changes there. */
    private static final int DUSK_BLACK = 0x332222;

    /**
     * Give a theme a pulse and a tint of its tiles.
     * 
     * @param parts The theme.
     * @param register The register of the pulse.
     * @param tint The tint.
     * @return The theme with them.
     */
    private static ThemeParts with(ThemeParts parts, int register, ThemeTint tint)
    {
        return new ThemeParts(parts.sky(),
                              parts.foreground(),
                              parts.background(),
                              parts.palette(),
                              parts.layers(),
                              parts.ground(),
                              parts.water(),
                              parts.light(),
                              parts.flash(),
                              parts.objects(),
                              new ThemeGroups(ThemeTint.NONE, tint, ThemeTint.NONE),
                              parts.ambience(),
                              new ThemePulse(register, 1.0, 2, List.of(new Stop(0, FIRST), new Stop(1, SECOND))));
    }

    /**
     * Load the start of 1-1 with a pulse.
     * 
     * @param register The register of the pulse.
     * @param tint The tint of the tiles.
     * @param other The other theme of the stage, {@code null} for none.
     * @return The stage, to close.
     */
    private static PictureRig load(int register, ThemeTint tint, ThemeChange other)
    {
        return new PictureRig("1-1",
                              new ViewSize(PlayerView.ORIGINAL_WIDTH, PlayerView.ORIGINAL_HEIGHT),
                              ThemeVariant.PLAIN,
                              Copper.HERO_LINE,
                              parts -> with(parts, register, tint),
                              PictureHook.NONE,
                              other);
    }

    /**
     * Draw the two colours of the pulse, and check that the same pixels have the first then the second, and that no
     * other one changes.
     * 
     * @param rig The stage.
     * @param first The first colour, as it is shown.
     * @param second The second colour, as it is shown.
     */
    private static void check(PictureRig rig, int first, int second)
    {
        rig.getPicture().setSteps(4L);
        final int[] before = rig.draw().clone();
        rig.getPicture().setSteps(5L);
        final int[] after = rig.draw();
        int count = 0;
        for (int i = 0; i < before.length; i++)
        {
            if (before[i] != after[i])
            {
                assertEquals(first, before[i] & RGB, "pixel " + i);
                assertEquals(second, after[i] & RGB, "pixel " + i);
                count++;
            }
        }
        final int changed = count;
        assertTrue(changed > LEAST, () -> changed + " pixels");
    }

    /**
     * Test the pulse alone: the pixels of the tiles of its register, in its colours as the file has them.
     */
    @Test
    void testTiles()
    {
        try (PictureRig rig = load(BLACK, ThemeTint.NONE, null))
        {
            check(rig, FIRST, SECOND);
        }
    }

    /**
     * Test that a tint of the tiles is given to the colour of the step, rounded to the depth of the theme.
     */
    @Test
    void testTint()
    {
        for (final int depth : new int[]{ThemeColor.AMIGA_DEPTH, ThemeColor.FULL_DEPTH})
        {
            final ThemeTint tint = new ThemeTint(0x404040, 0.3, depth);
            try (PictureRig rig = load(BLACK, tint, null))
            {
                check(rig, tint.apply(FIRST), tint.apply(SECOND));
            }
        }
    }

    /**
     * Test that the colours of a slide are those of the step mixed with those of the other theme, which has no pulse.
     */
    @Test
    void testSlide()
    {
        try (PictureRig rig = load(BLACK, ThemeTint.NONE, new ThemeChange(DUSK, 0.0, Double.POSITIVE_INFINITY)))
        {
            check(rig, FIRST, SECOND);
            rig.getPicture().followHero(1.0);
            for (int step = 0; step < SLID; step++)
            {
                rig.getPicture().step();
            }
            final double part = rig.getPicture().getChange();
            assertTrue(part > 0.0 && part < 1.0, () -> "part " + part);
            check(rig, Argb.mix(FIRST, DUSK_BLACK, part), Argb.mix(SECOND, DUSK_BLACK, part));
        }
    }

    /**
     * Test that the list of the tiles, which writes a register on a line of the map, has the last word on it from
     * there: the pulse of such a register is not seen.
     */
    @Test
    void testList()
    {
        try (PictureRig plain = ThemeVariant.draw(parts -> parts, PictureHook.NONE);
             PictureRig rig = load(LISTED, ThemeTint.NONE, null))
        {
            plain.draw();
            rig.draw();
            for (int line = 0; line < PlayerView.ORIGINAL_HEIGHT; line++)
            {
                assertEquals(plain.getPicture().getCopper().getForeground(line, LISTED),
                             rig.getPicture().getCopper().getForeground(line, LISTED),
                             "line " + line);
            }
        }
    }
}
