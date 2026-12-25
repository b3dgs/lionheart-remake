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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionheart.save.Progress;

/**
 * Test the end of a stage on a link that names {@code cut} or {@code fade}, and on one that names none (requirement T5,
 * docs/remake/passage.md, "Cut and fade"): the first two stages of the test joined by each of them.
 */
final class LinkPassageTest
{
    /** Most steps to the exit of the first stage. */
    private static final int ROUTE = 900;
    /** The passage of the story. */
    private static final String SEAMLESS = ",\n          \"passage\": \"seamless\"";

    /**
     * Play the first stage to its exit.
     * 
     * @param passage The member of the passage of the link to the second stage, empty for none.
     * @return The play, in the step that follows the link.
     */
    private static PassagePlay end(String passage)
    {
        final PassagePlay test = new PassagePlay(PassagePlay.WIDE,
                                                 new ChangedFiles().with(PassagePlay.STORY, SEAMLESS, passage)
                                                                   .toResources());
        test.cross(ROUTE);
        assertTrue(test.isCrossed());
        assertEquals(new Progress("meet-2", LevelProgress.NO_ORDER, 4, 4, 3, 2, 3, 1, 0L, false), test.getProgress());
        return test;
    }

    /**
     * Get the name of the passage of a link in a story file.
     * 
     * @param name The name.
     * @return The member.
     */
    private static String named(String name)
    {
        return SEAMLESS.replace("seamless", name);
    }

    /**
     * Get the brightest component of a picture.
     * 
     * @param picture The picture.
     * @return The component, 0 for a black picture.
     */
    private static int brightest(PixelBuffer picture)
    {
        return Arrays.stream(picture.copyPixels())
                     .map(rgb -> Math.max(rgb >> 16 & 0xFF, Math.max(rgb >> 8 & 0xFF, rgb & 0xFF)))
                     .max()
                     .orElseThrow();
    }

    /**
     * Test a link that names none: the next stage at once, 3 steps without the game then 10 black ones, as the stages
     * of the original without loading picture.
     */
    @Test
    void testNone()
    {
        try (PassagePlay test = end(""))
        {
            assertEquals(2, test.getScene().getLoads());
            int black = 0;
            while (test.getPlay().isBlack())
            {
                assertEquals(0, brightest(test.draw(1.0)));
                test.step();
                black++;
            }
            assertEquals(StagePlay.LOAD_WAIT + StagePlay.BLACK_STEPS, black);
            assertEquals(StagePlay.BLACK_STEPS, test.getPlay().getSimulation().getStepCount());
        }
    }

    /**
     * Test a cut: the picture of the next stage is there in the step of the exit, and its first step follows.
     */
    @Test
    void testCut()
    {
        try (PassagePlay test = end(named("cut")))
        {
            assertEquals(2, test.getScene().getLoads());
            assertFalse(test.getPlay().isBlack());
            assertTrue(brightest(test.draw(1.0)) > 0);
            assertEquals(0, test.getPlay().getSimulation().getStepCount());
            test.step();
            assertEquals(1, test.getPlay().getSimulation().getStepCount());
        }
    }

    /**
     * Test a fade: the last picture darkens to black in 30 steps, the next stage is loaded behind the black, which lifts
     * in 30 steps; no stage is stepped meanwhile, then the play goes on.
     */
    @Test
    void testFade()
    {
        try (PassagePlay test = end(named("fade")))
        {
            final StagePlay left = test.getPlay();
            final long steps = left.getSimulation().getStepCount();
            assertEquals(1, test.getScene().getLoads());
            int light = brightest(test.drawScene());
            for (int i = 1; i < StageFade.STEPS; i++)
            {
                test.step();
                final int next = brightest(test.drawScene());
                assertTrue(next <= light && next > 0, "step " + i);
                light = next;
                assertSame(left, test.getPlay());
            }
            assertEquals(steps, left.getSimulation().getStepCount());
            test.step();
            assertNotSame(left, test.getPlay());
            assertEquals(2, test.getScene().getLoads());
            assertEquals(0, brightest(test.drawScene()));
            for (int i = 1; i <= StageFade.STEPS; i++)
            {
                test.step();
                final int next = brightest(test.drawScene());
                assertTrue(next >= light || i == 1 && next > 0, "step " + i);
                light = next;
                assertEquals(0, test.getPlay().getSimulation().getStepCount());
            }
            assertArrayEquals(test.draw(1.0).copyPixels(), test.drawScene().copyPixels());
            test.step();
            assertEquals(1, test.getPlay().getSimulation().getStepCount());
            assertFalse(test.getPlay().isBlack());
        }
    }

    /**
     * Test a play left while the picture darkens and while the black lifts: nothing stays with the renderer.
     */
    @Test
    void testClosed()
    {
        final int[] left = new int[3];
        for (int i = 0; i < left.length; i++)
        {
            final PassagePlay test = end(named(i == 0 ? "cut" : "fade"));
            for (int j = 0; j < i * StageFade.STEPS - StageFade.STEPS / 2; j++)
            {
                test.step();
            }
            test.close();
            left[i] = test.getTextures().getAlive();
        }
        assertEquals(left[0], left[1]);
        assertEquals(left[0], left[2]);
    }
}
