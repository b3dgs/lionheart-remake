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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.StageCamera;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the clamp of the views at the left and the top of a map (docs/remake/views.md, "Left, top and right clamp of
 * the view"): at the start of 1-3 (the swamp, whose first columns are blank tiles: the owner saw at least 16 blank
 * pixels at the left of the wide view) and of 2-1 (16 black columns in the wide view), the hero placed near the left
 * of the map at the height of the start and walking left, the base and the
 * wide views start at the column of the margin and the line 16 at the earliest, the first ones the original shows; the
 * view of the original mode keeps its place, {@code screenX + margin} and {@code screenY + 16}.
 */
final class StageClampTest
{
    /** Steps walked left from the start. */
    private static final int STEPS = 60;
    /** Columns of the hero right of the place that starts the camera at the left of the map. */
    private static final int NEAR = 30;

    /**
     * Walk left from the start of a stage in the three views and check the place of each view at each step.
     * 
     * @param id The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "1-3", "2-1"
    })
    void testLeftAndTop(String id)
    {
        final String world = "worlds/world-" + id.charAt(0) + "/levels/" + id + "/stage.json";
        for (final ViewMode mode : ViewMode.values())
        {
            final ViewSize size = new ViewSize(mode.getMaxWidth(), mode.getHeight());
            try (StagePlay play = RouteSearch.create(new ResourceKey(world), size))
            {
                final ActionFrame input = new ActionFrame(Actions.LIST);
                final int margin = play.getStage().getMargin();
                final int height = play.getStage().getHeightPixels();
                final PlayerView view = play.getView(0);
                final double feet = play.getPlace(0).getY() - play.getPlace(0).getHeight() / 2.0;
                play.place(0, Scale.toMeters(StageCamera.START_X + NEAR), feet);
                int leftmost = Integer.MAX_VALUE;
                for (int step = 0; step < STEPS; step++)
                {
                    input.clear();
                    input.setDigital(Actions.LEFT, true, step == 0, false);
                    play.step(List.of(input));
                    final int left = view.getPixelLeft(1.0);
                    final int top = height - view.getPixelTop(1.0);
                    final StageCamera camera = play.getCamera(0);
                    if (mode == ViewMode.ORIGINAL)
                    {
                        assertEquals(camera.getScreenX() + margin, left, id + " the original unchanged at " + step);
                        assertEquals(camera.getScreenY() + StageCamera.TOP, top, id + " the original unchanged");
                    }
                    else
                    {
                        assertTrue(left >= margin, id + " " + mode + " column " + left + " at " + step);
                        assertTrue(top >= StageCamera.TOP, id + " " + mode + " line " + top + " at " + step);
                    }
                    leftmost = Math.min(leftmost, left);
                }
                assertEquals(margin, leftmost, id + " " + mode + " the view reaches the margin");
            }
        }
    }
}
