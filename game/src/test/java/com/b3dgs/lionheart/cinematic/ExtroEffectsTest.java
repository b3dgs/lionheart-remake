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
package com.b3dgs.lionheart.cinematic;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionheart.cinematic.effect.EffectFilter;

/**
 * Test the dynamic effects of the remake over the extro: off, the shots are those of the original; on, the same
 * pictures with the breaths of wind over the plain, behind the dragon and the hero, as strong as the plain is lit.
 */
final class ExtroEffectsTest
{
    /** Tolerance of a place or a value. */
    private static final double DELTA = 0.001;
    /** Width of the screen. */
    private static final int WIDTH = 320;
    /** First frame of the plain. */
    private static final int FIRST = 1193;
    /** A frame of the credits, which wait for a press: the extro is played until it. */
    private static final int LAST = 9700;

    /**
     * Test the extro without the option: no shot holds an effect.
     */
    @Test
    void testNoneWithoutTheOption()
    {
        final CinematicPlayer player = Extro.player(true);
        while (player.getFrame() < LAST)
        {
            player.step(false);
            assertTrue(player.getShot().getEffects().isEmpty(), () -> "Step " + player.getStep());
        }
    }

    /**
     * Test that the effects change nothing of the original: the same pictures and texts in the same order, the same
     * colours, the same frames; they are in the scene of the plain only.
     */
    @Test
    void testSamePictures()
    {
        final CinematicPlayer plain = Extro.player(true);
        final CinematicPlayer dynamic = Extro.effects(WIDTH);
        int effects = 0;
        while (plain.getFrame() < LAST)
        {
            plain.step(false);
            dynamic.step(false);
            final Shot shot = dynamic.getShot();
            final List<Item> pictures = shot.getItems().stream().filter(item -> !(item instanceof Effect)).toList();
            assertEquals(plain.getShot().getItems(), pictures, () -> "Step " + plain.getStep());
            assertArrayEquals(plain.getShot().getColors(), shot.getColors());
            assertEquals(plain.getFrame(), dynamic.getFrame());
            assertTrue(shot.getEffects().isEmpty() || "plain".equals(dynamic.getScene().name()));
            effects += shot.getEffects().size();
        }
        assertTrue(effects > 500, "Effects " + effects);
    }

    /**
     * Test the breaths of wind: over every line of the plain and before the dragon and the hero, on the whole screen
     * with the columns at its sides, as many lines by its area as in the sixth world, faster than the flight.
     * 
     * @param width The width of the frame.
     * @param margin The columns at each side of the screen.
     * @param lines The most lines at once.
     */
    @ParameterizedTest
    @CsvSource({"320, 0, 9", "426, 53, 12"})
    void testBreeze(int width, int margin, int lines)
    {
        final CinematicPlayer player = Extro.effects(width);
        Extro.until(player, FIRST + 200);
        final Shot shot = player.getShot();
        assertEquals(1, shot.getEffects().size());
        final Effect breeze = shot.getEffects().get(0);
        assertEquals(EffectFilter.BREEZE, breeze.filter());
        assertEquals(-margin, breeze.x(), DELTA);
        assertEquals(0.0, breeze.y(), DELTA);
        assertEquals(1.0, breeze.strength(), DELTA);
        assertEquals(width, breeze.value("width"), DELTA);
        assertEquals(shot.getLines(), breeze.value("height"), DELTA);
        assertEquals(lines, breeze.value("lines"), DELTA);
        assertEquals(112.0, breeze.value("wind"), DELTA);
        assertEquals(50.0, breeze.value("flight"), DELTA);

        final int index = shot.getItems().indexOf(breeze);
        assertEquals(List.of("dragon", "hero"),
                     shot.getItems()
                         .subList(index + 1, shot.getItems().size())
                         .stream()
                         .map(item -> ((Draw) item).name())
                         .toList());
        assertTrue(shot.getItems().subList(0, index).stream().allMatch(item -> "plain".equals(((Draw) item).name())));
    }

    /**
     * Test the fades: the wind comes with the colours of the plain, never less from a frame to the next, is whole, then
     * goes with them to nothing.
     */
    @Test
    void testFades()
    {
        final CinematicPlayer player = Extro.effects(WIDTH);
        Extro.until(player, FIRST);
        assertTrue(player.getShot().getEffects().isEmpty());
        double last = 0.0;
        int steps = 0;
        while (player.getFrame() < FIRST + 100)
        {
            player.step(false);
            final double level = getLevel(player);
            assertTrue(level >= last);
            steps += level > last ? 1 : 0;
            last = level;
        }
        assertEquals(1.0, last, DELTA);
        assertTrue(steps > 8, "Steps " + steps);

        Extro.until(player, FIRST + 500);
        assertEquals(1.0, getLevel(player), DELTA);
        while (player.getFrame() < FIRST + 562)
        {
            player.step(false);
            assertTrue(getLevel(player) <= last);
            last = getLevel(player);
        }
        assertEquals(0.0, last, DELTA);
    }

    /**
     * Test a press: the wind goes with the colours of the plain, to nothing.
     */
    @Test
    void testFadeAfterAPress()
    {
        final CinematicPlayer player = Extro.effects(WIDTH);
        Extro.until(player, FIRST + 200);
        player.step(true);
        assertTrue(player.isSkipped());
        double last = 1.0;
        while (!player.isFinished() && getLevel(player) > 0.0)
        {
            assertTrue(getLevel(player) <= last);
            last = getLevel(player);
            player.step(false);
        }
        assertTrue(last < 0.5, "Last " + last);
        assertFalse(player.isFinished());
    }

    /**
     * Get the strength of the wind.
     * 
     * @param player The player.
     * @return The strength, 0 for no wind.
     */
    private static double getLevel(CinematicPlayer player)
    {
        return player.getShot().getEffects().stream().mapToDouble(Effect::strength).findFirst().orElse(0.0);
    }
}
