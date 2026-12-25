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

import com.b3dgs.lionengine.graphics.ScreenFlash;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.panel.LoadingFade;
import com.b3dgs.lionheart.panel.PanelView;

/**
 * The black between two stages of a link that names {@link com.b3dgs.lionheart.stage.Passage#FADE}
 * (docs/remake/passage.md, "Cut and fade"): it covers the picture of the stage left, panel included, in {@value #STEPS}
 * steps, then lifts from the next one as long, by {@link #lift()}.
 */
final class StageFade implements AutoCloseable
{
    /** Steps to cover the picture, and to lift: those of a fade of the loading picture (a choice of the remake). */
    static final int STEPS = LoadingFade.FADE_STEPS;
    /** Layer of the black in the frame: over the panel, under the touch controls. */
    static final int LAYER = PanelView.LAYER + 1;
    /** Colour of the black. */
    private static final int BLACK = 0;
    /** Seconds of each fade. */
    private static final double SECONDS = STEPS * Scale.STEP_SECONDS;

    /** The black. */
    private final ScreenFlash flash;
    /** The steps left. */
    private int steps = STEPS;

    /**
     * Start to cover the picture.
     * 
     * @param textures The texture store of the renderer.
     */
    StageFade(TextureStore textures)
    {
        super();

        flash = new ScreenFlash(textures);
        flash.fade(BLACK, SECONDS, 0.0, 1.0);
    }

    /**
     * Start to lift the black.
     */
    void lift()
    {
        steps = STEPS;
        flash.fade(BLACK, SECONDS, 1.0, 0.0);
    }

    /**
     * Run a step.
     * 
     * @return {@code true} once the picture is covered, or the black lifted.
     */
    boolean step()
    {
        steps--;
        // The last step ends the fade, whatever the sum of the seconds of the steps before.
        flash.update(steps > 0 ? Scale.STEP_SECONDS : SECONDS);
        return steps <= 0;
    }

    /**
     * Get the opacity of the black.
     * 
     * @return The opacity, from 0 to 1.
     */
    double getOpacity()
    {
        return flash.getOpacity();
    }

    /**
     * Draw the black over the whole frame.
     * 
     * @param frame The frame.
     */
    void render(CommandBuffer frame)
    {
        flash.render(frame, frame.getLogicalWidth(), frame.getLogicalHeight(), LAYER);
    }

    @Override
    public void close()
    {
        flash.close();
    }
}
