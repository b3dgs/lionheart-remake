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
import com.b3dgs.lionengine.render.RenderCommand;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionheart.core.FrameEntries;
import com.b3dgs.lionheart.menu.GameMode;
import com.b3dgs.lionheart.menu.LauncherValues;
import com.b3dgs.lionheart.panel.ClockView;
import com.b3dgs.lionheart.panel.PanelLayout;
import com.b3dgs.lionheart.panel.PanelView;
import com.b3dgs.lionheart.panel.PieceKind;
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
     * @return The entries, in the order they were added.
     */
    private static List<RenderCommand> draw(SpeedrunWalk walk, int layer)
    {
        final CommandBuffer frame = walk.getFrame();
        frame.clear();
        walk.getPlay().render(1.0, 0.0);
        return FrameEntries.ofLayer(frame, layer);
    }

    /**
     * Test the clock in a view: its band in the middle of the top, between the crystals and the amulet, its letters in
     * it, still while it runs.
     * 
     * @param walk The game, a run started.
     * @param top The top expected for the band, from the top of the view.
     */
    private static void assertClock(SpeedrunWalk walk, int top)
    {
        final Viewport view = walk.getPlay().getPlay().getView(0).getView().getViewport();
        final PanelLayout layout = PanelLayout.of(Game.VIEW, view.width());
        final String message = view.width() + " x " + view.height();
        float left = -1.0F;
        for (int step = 0; step < 120; step++)
        {
            walk.step();
            final List<RenderCommand> bands = draw(walk, ClockView.LAYER);
            assertEquals(1, bands.size(), message);
            final RenderCommand band = bands.get(0);
            assertTrue(left < 0.0F || left == band.getX(), message);
            left = band.getX();
            assertEquals(LETTERS, draw(walk, ClockView.LAYER + 1).size(), message);
        }
        final RenderCommand band = draw(walk, ClockView.LAYER).get(0);
        final float right = left + band.getScaleX();
        assertEquals(view.x() + view.width() / 2.0F, (left + right) / 2.0F, 0.5F, message);
        assertTrue(left >= view.x() + PanelLayout.CRYSTAL_TENS_X + DIGITS * PanelLayout.DIGIT_WIDTH, message);
        assertTrue(right <= view.x() + layout.getAmuletX(), message);
        assertEquals(view.y() + top, band.getY(), message);
        for (final RenderCommand entry : draw(walk, ClockView.LAYER + 1))
        {
            final float x = entry.getX();
            assertTrue(x > left && x < right, message);
        }
    }

    /**
     * Test the clock in the three views, under the sword shown by default, and in the original display, where the view is
     * a part of the frame; the place of the longest time that can be read stays clear of the panel.
     */
    @Test
    void testClockInEachView()
    {
        for (final ViewSize size : VIEWS)
        {
            final SpeedrunWalk walk = new SpeedrunWalk(size, false);
            walk.start(GameMode.SPEEDRUN, "lionheart", "1-1", "normal");
            assertClock(walk, ClockView.TOP_UNDER_SWORD);
            walk.close();
        }
        final SpeedrunWalk original = new SpeedrunWalk(new ViewSize(320, 240), true);
        original.start(GameMode.SPEEDRUN, "lionheart", "1-1", "normal");
        assertClock(original, ClockView.TOP);
        original.close();
        assertEquals("599:59.98", LauncherValues.formatTime(1_799_999L));
        assertTrue(9 * ClockView.DIGIT_WIDTH + 2 * ClockView.PADDING_X < 2 * (PanelLayout.AMULET_X - 140),
                   "a time of nine letters");
    }

    /**
     * Test the clock with the sword of the panel: under it in a speedrun and in a battle, in every view; at the top in
     * the original display, which has no sword, and in a versus, whose swords are at the sides.
     */
    @Test
    void testClockUnderSword()
    {
        final List<ViewSize> views = new ArrayList<>(VIEWS);
        views.add(new ViewSize(384, 240));
        for (final GameMode mode : List.of(GameMode.SPEEDRUN, GameMode.BATTLE))
        {
            for (final ViewSize size : views)
            {
                final SpeedrunWalk walk = new SpeedrunWalk(size, false);
                walk.showSword(true);
                walk.start(mode, "lionheart", "1-1", "normal");
                walk.step();
                final PanelLayout layout = PanelLayout.of(Game.VIEW, size.width());
                final RenderCommand band = draw(walk, ClockView.LAYER).get(0);
                final Viewport view = walk.getPlay().getPlay().getView(0).getView().getViewport();
                final String message = mode + " " + size.width();
                assertTrue(walk.getPlay().getPlay().getPanel(0).getPieces(layout).stream()
                                .anyMatch(piece -> piece.kind() == PieceKind.SWORD), message);
                assertEquals(view.y() + ClockView.TOP_UNDER_SWORD, band.getY(), message);
                assertTrue(band.getY() >= view.y() + PanelLayout.SWORD_Y + PanelLayout.SWORD_SIZE, message);
                walk.close();
            }
            final SpeedrunWalk off = new SpeedrunWalk(new ViewSize(426, 240), false);
            off.showSword(false);
            off.start(mode, "lionheart", "1-1", "normal");
            off.step();
            final Viewport view = off.getPlay().getPlay().getView(0).getView().getViewport();
            assertEquals(view.y() + ClockView.TOP, draw(off, ClockView.LAYER).get(0).getY(), mode.toString());
            off.close();
        }
        final SpeedrunWalk original = new SpeedrunWalk(new ViewSize(320, 240), true);
        original.showSword(true);
        original.start(GameMode.SPEEDRUN, "lionheart", "1-1", "normal");
        assertClock(original, ClockView.TOP);
        original.close();

        final SpeedrunWalk versus = new SpeedrunWalk(new ViewSize(426, 240), false, 2);
        versus.showSword(true);
        versus.start(GameMode.VERSUS, "lionheart", "1-1", "normal");
        versus.step();
        final Viewport view = versus.getPlay().getPlay().getView(0).getView().getViewport();
        assertEquals(view.y() + ClockView.TOP, draw(versus, ClockView.LAYER).get(0).getY(), "a versus");
        versus.close();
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
        cheated.getPlay().getCheats().allow(cheated.getPlay(), true);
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
            final List<RenderCommand> bands = draw(walk, ClockView.LAYER);
            assertEquals(2, bands.size(), "the clock and the end");
            final RenderCommand end = bands.get(1);
            assertTrue(end.getX() >= 0.0F && end.getX() + end.getScaleX() <= size.width());
            assertEquals(size.height() / 2.0F, end.getY() + end.getScaleY() / 2.0F, 1.0F);
            walk.leave();
        }
    }
}
