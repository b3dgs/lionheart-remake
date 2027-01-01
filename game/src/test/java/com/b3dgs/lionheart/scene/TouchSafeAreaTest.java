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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.FakeSafeArea;
import com.b3dgs.lionengine.platform.SafeArea;
import com.b3dgs.lionengine.platform.ScreenMode;
import com.b3dgs.lionengine.platform.WindowSize;
import com.b3dgs.lionengine.render.ScalingPolicy;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.TouchControls;
import com.b3dgs.lionheart.input.TouchLayout;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the touch controls clear of the gestures of the system: the frame is shown twice as large between two bars of
 * 20 pixels of the screen.
 */
final class TouchSafeAreaTest
{
    /** The frame. */
    private static final ViewSize FRAME = new ViewSize(320, 240);
    /** Width of the screen. */
    private static final int WIDTH = 680;
    /** Height of the screen. */
    private static final int HEIGHT = 480;

    /** The gestures of the system. */
    private final FakeSafeArea gestures = new FakeSafeArea();
    /** The input state of the player. */
    private final InputState state = new InputState(Actions.createDefaultBindings());
    /** The actions of a step. */
    private final ActionFrame actions = new ActionFrame(Actions.LIST);

    /**
     * Create the controls of a play on a platform.
     * 
     * @param layout The layout.
     * @param area The gestures of the system, {@code null} for a platform without any.
     * @return The controls.
     */
    private static PlayTouch create(TouchLayout layout, SafeArea area)
    {
        final HeadlessPlatform platform = new HeadlessPlatform(FRAME.width(),
                                                               FRAME.height(),
                                                               new DisplayRequest(ScreenMode.WINDOWED,
                                                                                  null,
                                                                                  new WindowSize(WIDTH, HEIGHT),
                                                                                  ScalingPolicy.FIT,
                                                                                  List.of()),
                                                               new Log().getSink());
        platform.setCapability(SafeArea.class, area);
        return new PlayTouch(layout, FRAME, new RecordingBackend(), TouchSafeArea.of(platform));
    }

    /**
     * Run a step with a finger.
     * 
     * @param touch The controls.
     * @param x The place of the finger in the frame.
     * @param y The place of the finger in the frame.
     */
    private void step(PlayTouch touch, double x, double y)
    {
        state.setPointer(0, x, y, true);
        state.press(PointerButton.LEFT);
        state.advance();
        actions.clear();
        touch.apply(state, actions);
    }

    /**
     * Check the places of the controls after a step.
     * 
     * @param layout The layout.
     * @param touch The controls.
     * @param x The pixels by which the pad, then the buttons are moved to the right.
     * @param y The pixels by which all of them are moved upwards.
     */
    private void assertMoved(TouchLayout layout, PlayTouch touch, double[] x, double y)
    {
        // A finger in a corner without control: only the places are read.
        step(touch, 0.0, 0.0);
        final TouchControls controls = touch.getControls();
        assertEquals(layout.getPadX(FRAME.width()) + x[0], controls.getPadX());
        assertEquals(layout.getPadY(FRAME.height()) - y, controls.getPadY());
        assertEquals(layout.getStrokeX(FRAME.width()) + x[1], controls.getStrokeX());
        assertEquals(layout.getStrokeY(FRAME.height()) - y, controls.getStrokeY());
        assertEquals(layout.getJumpX(FRAME.width()) + x[1], controls.getJumpX());
        assertEquals(layout.getJumpY(FRAME.height()) - y, controls.getJumpY());
    }

    /**
     * Test a platform without gestures, then one that has none now, then gestures that end in the bars: no control
     * moves.
     * 
     * @param left {@code true} for the pad on the right.
     */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void testNothing(boolean left)
    {
        final TouchLayout layout = new TouchLayout(76, 36, 10, left);
        final double[] still = {0.0, 0.0};
        assertNull(TouchSafeArea.of(new HeadlessPlatform(FRAME.width(), FRAME.height())));
        assertMoved(layout, create(layout, null), still, 0.0);
        final PlayTouch touch = create(layout, gestures);
        assertMoved(layout, touch, still, 0.0);
        gestures.setInsets(20, 60, 15, 0);
        assertMoved(layout, touch, still, 0.0);
    }

    /**
     * Test the gestures of each side: the control of the side moves by the pixels of the frame they take, whole ones,
     * and comes back with them.
     */
    @Test
    void testSides()
    {
        final TouchLayout right = TouchLayout.DEFAULT;
        final TouchLayout left = new TouchLayout(right.pad(), right.button(), right.margin(), true);
        final PlayTouch touch = create(right, gestures);
        final PlayTouch other = create(left, gestures);

        gestures.setInsets(60, 0, 0, 0);
        assertMoved(right, touch, new double[] {20.0, 0.0}, 0.0);
        assertMoved(left, other, new double[] {0.0, 20.0}, 0.0);
        gestures.setInsets(0, 0, 51, 33);
        assertMoved(right, touch, new double[] {0.0, -16.0}, 17.0);
        assertMoved(left, other, new double[] {-16.0, 0.0}, 17.0);
        gestures.setInsets(0, 0, 0, 0);
        assertMoved(right, touch, new double[] {0.0, 0.0}, 0.0);
    }

    /**
     * Test a finger on the stroke where it is drawn, clear of the gestures, then in the corner it left, still held by
     * the nearer button.
     */
    @Test
    void testTouch()
    {
        final PlayTouch touch = create(TouchLayout.DEFAULT, gestures);
        gestures.setInsets(100, 0, 100, 80);
        step(touch, FRAME.width() - 1.0, FRAME.height() - 1.0);
        final TouchControls controls = touch.getControls();

        step(touch, controls.getStrokeX(), controls.getStrokeY());
        assertTrue(actions.isDown(Actions.ATTACK));

        step(touch, TouchLayout.DEFAULT.getStrokeX(FRAME.width()), TouchLayout.DEFAULT.getStrokeY(FRAME.height()));
        assertTrue(actions.isDown(Actions.ATTACK));
    }
}
