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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionheart.menu.GameMode;
import com.b3dgs.lionheart.menu.LauncherValues;
import com.b3dgs.lionheart.panel.ClockView;
import com.b3dgs.lionheart.panel.PanelLayout;
import com.b3dgs.lionheart.panel.PanelView;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the drawing of the speedrun ({@link SpeedrunDrawing}, {@link ClockView}): its place in each view, clear of the
 * panel, and nothing outside the mode.
 */
final class SpeedrunDrawingTest
{
    /** The views of the game: original, base, wide. */
    private static final List<ViewSize> VIEWS = List.of(new ViewSize(280, 208),
                                                        new ViewSize(320, 240),
                                                        new ViewSize(426, 240));
    /** Digits of the crystals of the panel, at the left of the clock. */
    private static final int DIGITS = 2;
    /** Letters of the clock under ten minutes. */
    private static final int LETTERS = 7;

    /**
     * Draw the play and get the entries of its frame on a layer.
     * 
     * @param walk The game.
     * @param layer The layer.
     * @return The indices of the entries, in the order they were added.
     */
    private static List<Integer> draw(SpeedrunWalk walk, int layer)
    {
        final CommandBuffer frame = walk.getFrame();
        frame.clear();
        walk.getPlay().render(1.0, 0.0);
        final List<Integer> entries = new ArrayList<>();
        for (int i = 0; i < frame.size(); i++)
        {
            if (frame.getLayer(i) == layer)
            {
                entries.add(Integer.valueOf(i));
            }
        }
        return entries;
    }

    /**
     * Test the clock in a view: its band in the middle of the top, between the crystals and the amulet, its letters in
     * it, still while it runs.
     * 
     * @param walk The game, a run started.
     */
    private static void assertClock(SpeedrunWalk walk)
    {
        final CommandBuffer frame = walk.getFrame();
        final Viewport view = walk.getPlay().getPlay().getView(0).getView().getViewport();
        final PanelLayout layout = PanelLayout.of(Game.VIEW, view.width());
        final String message = view.width() + " x " + view.height();
        float left = -1.0F;
        for (int step = 0; step < 120; step++)
        {
            walk.step();
            final List<Integer> bands = draw(walk, ClockView.LAYER);
            assertEquals(1, bands.size(), message);
            final int band = bands.get(0).intValue();
            assertTrue(left < 0.0F || left == frame.getX(band), message);
            left = frame.getX(band);
            assertEquals(LETTERS, draw(walk, ClockView.LAYER + 1).size(), message);
        }
        final int band = draw(walk, ClockView.LAYER).get(0).intValue();
        final float right = left + frame.getScaleX(band);
        assertEquals(view.x() + view.width() / 2.0F, (left + right) / 2.0F, 0.5F, message);
        assertTrue(left >= view.x() + PanelLayout.CRYSTAL_TENS_X + DIGITS * PanelLayout.DIGIT_WIDTH, message);
        assertTrue(right <= view.x() + layout.getAmuletX(), message);
        assertEquals(view.y() + PanelLayout.TOP, frame.getY(band), message);
        for (final Integer entry : draw(walk, ClockView.LAYER + 1))
        {
            final float x = frame.getX(entry.intValue());
            assertTrue(x > left && x < right, message);
        }
    }

    /**
     * Test the clock in the three views and in the original display, where the view is a part of the frame; the place of
     * the longest time that can be read stays clear of the panel.
     */
    @Test
    void testClockInEachView()
    {
        for (final ViewSize size : VIEWS)
        {
            final SpeedrunWalk walk = new SpeedrunWalk(size, false);
            walk.start(GameMode.SPEEDRUN, "lionheart", "1-1", "normal");
            assertClock(walk);
            walk.close();
        }
        final SpeedrunWalk original = new SpeedrunWalk(new ViewSize(320, 240), true);
        original.start(GameMode.SPEEDRUN, "lionheart", "1-1", "normal");
        assertClock(original);
        original.close();
        assertEquals("599:59.98", LauncherValues.formatTime(1_799_999L));
        assertTrue(9 * ClockView.DIGIT_WIDTH + 2 * ClockView.PADDING_X < 2 * (PanelLayout.AMULET_X - 140),
                   "a time of nine letters");
    }

    /**
     * Test the play without a time: no clock in another mode, in the story, nor once the cheat mode was on.
     */
    @Test
    void testNoClock()
    {
        final SpeedrunWalk walk = new SpeedrunWalk(new ViewSize(320, 240), false);
        walk.start(GameMode.RANDOM, "custom", "dusk", "normal");
        walk.step();
        assertTrue(draw(walk, ClockView.LAYER).isEmpty(), "a random level");
        walk.close();

        final PlayScene story = walk.startStory();
        assertFalse(story.isLoading());
        assertFalse(story.getPlay().isBlack());
        assertFalse(draw(walk, PanelView.LAYER).isEmpty(), "the panel of the story");
        assertTrue(draw(walk, ClockView.LAYER).isEmpty(), "the story");
        walk.close();

        final PlayScene cheated = walk.start(GameMode.SPEEDRUN, "custom", "dusk", "normal");
        walk.step();
        assertFalse(draw(walk, ClockView.LAYER).isEmpty());
        cheated.getPlay().getCheats().toggle(cheated.getPlay());
        walk.step();
        assertTrue(draw(walk, ClockView.LAYER).isEmpty(), "the cheat mode");
        walk.close();
    }

    /**
     * Test the end of a run: its text in the middle of the view under the clock, which stands still.
     */
    @Test
    void testEnd()
    {
        for (final ViewSize size : VIEWS)
        {
            final SpeedrunWalk walk = new SpeedrunWalk(size, false);
            walk.start(GameMode.SPEEDRUN, "custom", "dusk", "normal");
            walk.replay("dusk", step -> true);
            final List<Integer> bands = draw(walk, ClockView.LAYER);
            assertEquals(2, bands.size(), "the clock and the end");
            final CommandBuffer frame = walk.getFrame();
            final int end = bands.get(1).intValue();
            assertTrue(frame.getX(end) >= 0.0F && frame.getX(end) + frame.getScaleX(end) <= size.width());
            assertEquals(size.height() / 2.0F, frame.getY(end) + frame.getScaleY(end) / 2.0F, 1.0F);
            walk.leave();
        }
    }
}
