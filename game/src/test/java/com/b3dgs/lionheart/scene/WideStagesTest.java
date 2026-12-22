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

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Draw the stages that {@code view.StageViewsTest} cannot compare with a screen of the original in the wide view of 426
 * x 240 (requirement V2): the ride 5-1, the last boss 7-2 and the boss parts 1-e, 5-e and 6-e on their map. With the
 * system property {@value StageFramesTest#FRAMES} naming a folder, the frames are written there as PNG.
 */
final class WideStagesTest
{
    /** Steps before the switch to the map of a boss part, at most. */
    private static final int SWITCH_STEPS = 2000;
    /** Steps played before the frame, after the switch of a boss part. */
    private static final int STEPS = 100;
    /** First line under the panel. */
    private static final int UNDER_PANEL = 32;

    /**
     * Test that a stage is drawn on the whole wide view: no column is black under the panel, but those of the first
     * column of tiles of the map of 7-2, blank in the map itself: the original starts its picture past it (margin of
     * {@code StageCamera.MARGIN_TWO} pixels), a view of 426 pixels in a map of 432 cannot leave it out.
     * 
     * @param id The stage.
     * @param blank The columns of the view, from its left, on the blank tiles of the map.
     * @throws IOException If the frame cannot be written.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "5-1, 0", "7-2, 16", "1-e, 0", "5-e, 0", "6-e, 0"
    })
    void testNoBlackColumn(String id, int blank) throws IOException
    {
        final ViewSize size = ViewMode.WIDE.size(1920, 1080);
        assertEquals(new ViewSize(426, 240), size);
        try (DrawnStage stage = new DrawnStage(id, size, services -> services))
        {
            final BossSwitch boss = stage.getPlay().getBossSwitch();
            for (int i = 0; id.endsWith("e") && !boss.isSwitched() && i < SWITCH_STEPS; i++)
            {
                stage.step(1);
            }
            assertEquals(id.endsWith("e"), boss.isSwitched());
            stage.step(STEPS);
            final int[] pixels = stage.draw(1.0);
            stage.write(pixels, "wide-" + id + ".png");
            for (int x = 0; x < size.width(); x++)
            {
                int drawn = 0;
                for (int y = UNDER_PANEL; y < size.height(); y++)
                {
                    drawn += (pixels[y * size.width() + x] & 0xFFFFFF) == 0 ? 0 : 1;
                }
                final int column = x;
                assertEquals(x >= blank, drawn > 0, () -> id + ": column " + column);
            }
        }
    }
}
