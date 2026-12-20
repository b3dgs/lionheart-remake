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

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the layers of the ride across the switch of 5_1 to its airship (owner's playtest, 2026-12-20: "invalid
 * background offset of the ground when reaching the head of the boat"): the map changes in place, nothing is loaded
 * (bosses.md, "Metal dragon and airship"), so the counter of the ride that places the layers goes on by 3 pixels a
 * step (copper.md, "Parallax of the ride") instead of starting again from 0.
 */
final class RideSwitchDrawingTest
{
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Most steps before the switch. */
    private static final int SWITCH_STEPS = 400;
    /** Steps checked after the switch. */
    private static final int AFTER = 20;
    /** Advance of the counter of the ride by step. */
    private static final int RIDE_SPEED = 3;

    /**
     * Test that the horizontal camera of the layers goes on through the switch.
     */
    @Test
    void testLayersGoOn()
    {
        final RecordingBackend backend = new RecordingBackend();
        final ImageCache cache = new ImageCache(RESOURCES, backend);
        final ViewSize size = new ViewSize(320, 240);
        try (StagePlay play = new StagePlay(RESOURCES,
                                            new SheetGroup(cache),
                                            StageStart.of(World5AirshipTest.AIRSHIP),
                                            Actions.createPlayers(1),
                                            PlayTouch.split(size, 1),
                                            Strings.load(RESOURCES, Strings.REFERENCE));
             PlayDrawing drawing = new PlayDrawing(play, RESOURCES, cache, new SheetGroup(cache), backend, size.height()))
        {
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            int steps = 0;
            int layers = drawing.getPicture(0).getCounters().getRide();
            while (!play.getBossSwitch().isSwitched() && steps < SWITCH_STEPS)
            {
                layers = drawing.getPicture(0).getCounters().getRide();
                play.step(inputs);
                drawing.step();
                steps++;
            }
            assertTrue(steps < SWITCH_STEPS, "switched at the boss point");
            for (int i = 0; i < AFTER; i++)
            {
                assertEquals(layers + RIDE_SPEED * (i + 1), drawing.getPicture(0).getCounters().getRide(), "step " + i);
                play.step(inputs);
                drawing.step();
            }
        }
    }
}
