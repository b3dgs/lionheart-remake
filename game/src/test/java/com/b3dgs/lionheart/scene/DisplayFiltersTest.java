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

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.ScreenMode;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionengine.render.ScalingPolicy;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.save.Options;

/**
 * Test {@link DisplayFilters} over a renderer whose driver refuses the shader of a filter it supports: the filter is
 * replaced by none with a warning, at the start and after a change of the options.
 */
final class DisplayFiltersTest
{
    /** The filter refused by the driver. */
    private static final OutputFilter REFUSED = OutputFilter.CRT;
    /** Options with the filter refused, and the scaling by whole multiples. */
    private static final Options CRT = Options.DEFAULT.change().filter(REFUSED.id()).wholeScaling(true).build();
    /** Options with a filter accepted. */
    private static final Options BILINEAR = Options.DEFAULT.change().filter(OutputFilter.BILINEAR.id()).build();

    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend(OutputFilter.CRT, OutputFilter.BILINEAR);
    /** What was logged. */
    private final List<String> logged = new ArrayList<>();
    /** The log. */
    private final Log log = new Log((level, message, error) -> logged.add(level + " " + message));

    /**
     * Start a platform as a launcher does, with the filters of the options in its first request.
     * 
     * @param options The options.
     * @return The display of the platform started, no frame run.
     */
    private DisplayFilters start(Options options)
    {
        final HeadlessPlatform platform = new HeadlessPlatform(320, 240, Game.display(options), log.getSink());
        platform.attach(renderer);
        final GameLoop loop = new GameLoop(Game.loop(Scale.RATE, LoopDriver.UNCAPPED), () -> 0L, log, step ->
        {
            // Nothing moves
        }, (alpha, delta) -> assertEquals(true, isShown(platform), "a filter not tried is never shown"));
        final DisplayFilters display = DisplayFilters.start(platform, renderer, log, loop.getInbox());
        platform.start(loop, loop.getInbox());
        return display;
    }

    /**
     * Tell if the filters in effect may be shown.
     * 
     * @param platform The platform.
     * @return {@code true} without the filter refused.
     */
    private static boolean isShown(HeadlessPlatform platform)
    {
        return !platform.getEffectiveResult().effective().filters().contains(REFUSED);
    }

    /**
     * Run frames.
     * 
     * @param display The display.
     * @return The request in effect after them.
     */
    private static DisplayRequest frames(DisplayFilters display)
    {
        final HeadlessPlatform platform = (HeadlessPlatform) display.platform();
        platform.iterate();
        platform.iterate();
        platform.iterate();
        return platform.getEffectiveResult().effective();
    }

    /**
     * Test the filter saved by the player, refused at the start: the game starts without it, the rest of the request is
     * kept.
     */
    @Test
    void testRefusedAtStart()
    {
        renderer.refuse(REFUSED);

        final DisplayRequest shown = frames(start(CRT));

        assertEquals(List.of(), shown.filters());
        assertEquals(ScalingPolicy.INTEGER, shown.scalingPolicy());
        assertEquals(ScreenMode.FULL_WINDOW, shown.screenMode());
        assertEquals(List.of("WARNING " + DisplayFilters.REFUSED + " " + REFUSED.id()), logged);
    }

    /**
     * Test the filter saved by the player, accepted at the start.
     */
    @Test
    void testAcceptedAtStart()
    {
        assertEquals(List.of(OutputFilter.BILINEAR), frames(start(BILINEAR)).filters());
        assertTrue(logged.isEmpty(), logged.toString());
    }

    /**
     * Test a change of the options: the filter refused is replaced by none with the new scaling, the filter accepted is
     * shown.
     */
    @Test
    void testChange()
    {
        renderer.refuse(REFUSED);
        final DisplayFilters display = start(Options.DEFAULT);
        assertEquals(List.of(), frames(display).filters());

        display.apply(BILINEAR);
        assertEquals(List.of(OutputFilter.BILINEAR), frames(display).filters());
        assertTrue(logged.isEmpty(), logged.toString());

        display.apply(CRT);
        final DisplayRequest shown = frames(display);
        assertEquals(List.of(), shown.filters());
        assertEquals(ScalingPolicy.INTEGER, shown.scalingPolicy());
        assertEquals(1, logged.size(), logged.toString());
    }
}
