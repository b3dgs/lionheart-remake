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
package com.b3dgs.lionheart.input;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;

/**
 * Draws the touch controls over the frame: the pad and its held directions, the jump, the stroke and the pause,
 * brighter while held. It changes nothing of the controls.
 * 
 * <p>
 * The colours and sizes are choices of the remake, no spec of the original gives them.
 * </p>
 */
public final class TouchView
{
    /** Layer of the controls, above the picture and the panel. */
    public static final int LAYER = 60;
    /** Colour of a control. */
    public static final int IDLE = 0x50FFFFFF;
    /** Colour of a held control. */
    public static final int HELD = 0xA0FFFFFF;
    /** Width of the outlines. */
    private static final float OUTLINE = 2.0F;
    /** Part of the radius of the pad of the mark of a direction. */
    private static final double MARK = 0.6;
    /** Radius of the mark of a direction, pixels. */
    private static final float MARK_RADIUS = 5.0F;
    /** Radius of the inner disc of a button, as a part of its radius. */
    private static final float INNER = 0.5F;

    /** Width of a bar of the pause, pixels. */
    private static final float BAR_WIDTH = 2.0F;
    /** Height of a bar of the pause, pixels. */
    private static final float BAR_HEIGHT = 8.0F;
    /** Pixels between the centre of the pause and each bar. */
    private static final float BAR_GAP = 1.0F;

    /** The shapes. */
    private final Shapes shapes;

    /**
     * Create the drawing.
     * 
     * @param shapes The shapes of the scene.
     */
    public TouchView(Shapes shapes)
    {
        super();

        this.shapes = shapes;
    }

    /**
     * Draw the controls.
     * 
     * @param commands The buffer of the whole frame.
     * @param controls The controls.
     */
    public void render(CommandBuffer commands, TouchControls controls)
    {
        final TouchLayout layout = controls.getLayout();
        final double padX = controls.getPadX();
        final double padY = controls.getPadY();
        final double padRadius = layout.pad() / 2.0;
        shapes.layer(LAYER).width(OUTLINE).color(IDLE);
        shapes.circle(commands, (float) padX, (float) padY, (float) padRadius);
        final double shift = padRadius * MARK;
        mark(commands, controls.isHeld(Actions.LEFT), padX - shift, padY);
        mark(commands, controls.isHeld(Actions.RIGHT), padX + shift, padY);
        mark(commands, controls.isHeld(Actions.UP), padX, padY - shift);
        mark(commands, controls.isHeld(Actions.DOWN), padX, padY + shift);
        final double radius = layout.button() / 2.0;
        button(commands, controls.isHeld(Actions.JUMP), controls.getJumpX(), controls.getJumpY(), radius);
        button(commands, controls.isHeld(Actions.ATTACK), controls.getStrokeX(), controls.getStrokeY(), radius);
        pause(commands, controls.isHeld(Actions.PAUSE), controls.getPauseX(), TouchLayout.PAUSE_Y);
    }

    /**
     * Draw the pause: two bars in a circle.
     * 
     * @param commands The buffer.
     * @param held {@code true} if held.
     * @param x The centre.
     * @param y The centre.
     */
    private void pause(CommandBuffer commands, boolean held, double x, double y)
    {
        shapes.color(held ? HELD : IDLE).circle(commands, (float) x, (float) y, (float) (TouchLayout.PAUSE / 2.0));
        final float top = (float) (y - BAR_HEIGHT / 2.0);
        shapes.fillRectangle(commands, (float) (x - BAR_GAP - BAR_WIDTH), top, BAR_WIDTH, BAR_HEIGHT);
        shapes.fillRectangle(commands, (float) (x + BAR_GAP), top, BAR_WIDTH, BAR_HEIGHT);
    }

    /**
     * Draw the mark of a direction.
     * 
     * @param commands The buffer.
     * @param held {@code true} if held.
     * @param x The centre.
     * @param y The centre.
     */
    private void mark(CommandBuffer commands, boolean held, double x, double y)
    {
        shapes.color(held ? HELD : IDLE).fillCircle(commands, (float) x, (float) y, MARK_RADIUS);
    }

    /**
     * Draw a button.
     * 
     * @param commands The buffer.
     * @param held {@code true} if held.
     * @param x The centre.
     * @param y The centre.
     * @param radius The radius.
     */
    private void button(CommandBuffer commands, boolean held, double x, double y, double radius)
    {
        shapes.color(held ? HELD : IDLE).circle(commands, (float) x, (float) y, (float) radius);
        shapes.fillCircle(commands, (float) x, (float) y, (float) (radius * INNER));
    }
}
