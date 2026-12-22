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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import java.util.function.UnaryOperator;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the frames of the fight of the boss of the Underworld (docs/remake/underworld.md, "Boss"): it is seen out of
 * its pit, above the bottom of the map only. With the system property {@value StageFramesTest#FRAMES} naming a folder,
 * they are written there.
 */
final class UnderworldBossFramesTest
{
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Steps of the hero at his place before the frame. */
    private static final int LAND = 30;
    /** First pixel under the map: 208 lines. */
    private static final int BOTTOM = 320 * 208;
    /** The white of the eye. */
    private static final int WHITE = 0xCCCCCC;
    /** More pixels of this white than in the arena without the eye. */
    private static final int EYE = 200;

    /**
     * Test a frame.
     * 
     * @param name The end of the name of the file.
     * @param steps The steps before the frame.
     * @param x The place of the hero, tiles.
     * @param feet His feet.
     * @param out {@code true} if the boss is out of the water.
     * @throws IOException If the frame cannot be written.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "wait, 200, 18, 0.5, false", "boss, 606, 17, 0.5, true", "swimmers, 1250, 18, 0.5, false"
    })
    void testFrames(String name, int steps, double x, double feet, boolean out) throws IOException
    {
        try (DrawnStage drawn = new DrawnStage(new ResourceKey("worlds/underworld/levels/u-e/stage.json"),
                                               SIZE,
                                               UnaryOperator.identity()))
        {
            final StagePlay play = drawn.getPlay();
            for (int i = 0; i < steps; i++)
            {
                play.getStock(0).setHitPoints(play.getStock(0).getHearts());
                if (i < steps - LAND)
                {
                    play.place(0, 23.5, 7.0);
                }
                else if (i == steps - LAND)
                {
                    play.place(0, x, feet);
                }
                drawn.step(1);
            }
            final int[] pixels = drawn.draw(1.0);
            drawn.write(pixels, "u-e-" + name + ".png");
            int white = 0;
            final Set<Integer> under = new HashSet<>();
            for (int i = 0; i < pixels.length; i++)
            {
                final int color = pixels[i] & 0xFFFFFF;
                if (i >= BOTTOM)
                {
                    under.add(Integer.valueOf(color));
                }
                else if (color == WHITE)
                {
                    white++;
                }
            }
            assertEquals(Set.of(Integer.valueOf(0)), under, "nothing under the map");
            assertEquals(out, white > EYE, name);
        }
    }
}
