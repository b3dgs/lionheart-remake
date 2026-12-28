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

import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.LogicalSize;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.ScalingPolicy;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionheart.menu.FrameResize;
import com.b3dgs.lionheart.view.DenseTextures;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The switch of the logical frame size of the platform, with the frame of the scenes, that of the engine wiring:
 * the menu in high resolution asks for twice the frame of the play, the play and the cinematics get their own size
 * back (engine area 160, "Switch the logical frame size between two scenes"). The platform applies a size at once,
 * or refuses one larger than both the screen and the size of its creation and keeps the current one; the frame of the
 * scenes is resized to the size applied, which is returned.
 * 
 * <p>
 * The one of the frames drawn ({@link FrameRender}) also gives the window its scaling: the one of the options, or a
 * frame stretched over the whole window while the play is zoomed ({@link #follow(Scene)}), since a scaling by whole
 * multiples, or the proportion of the frame rounded to whole pixels, would change the size of the picture at each notch
 * (docs/remake/views.md, "Zoom").
 * </p>
 */
final class FrameSwitch implements FrameResize
{
    /** The platform owning the logical frame. */
    private final Platform platform;
    /** The frame of the scenes. */
    private final CommandBuffer frame;
    /** The scaling of the options, the last one asked by another than the zoom. */
    private ScalingPolicy scaling = ViewSize.SCALING;
    /** {@code true} from the frame that asks for the whole window to the one that gives the scaling back. */
    private boolean asked;
    /** {@code true} while the window stretches the frame: the platform applies a scaling between two frames. */
    private boolean stretched;

    /**
     * Create the switch.
     * 
     * @param platform The platform owning the logical frame.
     * @param frame The frame of the scenes, resized with the logical frame.
     */
    FrameSwitch(Platform platform, CommandBuffer frame)
    {
        super();

        this.platform = platform;
        this.frame = frame;
    }

    /**
     * Get the frame of the scenes of a start, its logical size switched by the platform.
     * 
     * @param platform The platform owning the logical frame.
     * @param frame The frame of the scenes, resized with the logical frame.
     * @param size The logical size of the frame of the play.
     * @return The frame of the scenes, for the {@link MenuScenes}.
     */
    static MenuScenes.Frame frame(Platform platform, CommandBuffer frame, ViewSize size)
    {
        return new MenuScenes.Frame(frame, size, new FrameSwitch(platform, frame));
    }

    /**
     * Get the logical frame size of the platform.
     * 
     * @return The size, pixels.
     */
    ViewSize getSize()
    {
        return new ViewSize(platform.getLogicalWidth(), platform.getLogicalHeight());
    }

    /**
     * Give the window the scaling of the scene, before the scene is drawn: the whole window for a play zoomed, which
     * draws the black borders of the picture without zoom itself, else the one of the options. The platform gives the
     * scaling back between two frames, so the first frame of another scene after a play zoomed would be drawn out of
     * its proportion.
     * 
     * @param scene The scene, {@code null} for none.
     * @return {@code false} if the scene must not be seen in this frame, black instead.
     */
    boolean follow(Scene scene)
    {
        final PlayScene play = scene instanceof final PlayScene active ? active : null;
        final boolean zoomed = play != null && play.isZoomed();
        final boolean left = asked && !isPlay(play);
        if (zoomed || asked || stretched)
        {
            stretch(zoomed);
        }
        if (play != null)
        {
            play.present(stretched ? scaling : null,
                         platform.getSurfaceWidth(),
                         platform.getSurfaceHeight(),
                         getDensest());
        }
        return !left || !stretched;
    }

    /**
     * Get the most pixels of the frame for one of the picture: a filter draws from the pixels of the frame, so those of
     * the picture stay one for one with it.
     * 
     * @return The pixels, 1 with a filter.
     */
    private int getDensest()
    {
        return platform.getDisplayRequest().filters().isEmpty() ? DenseTextures.DENSEST : 1;
    }

    /**
     * Tell if a play is drawn.
     * 
     * @param play The play, {@code null} for another scene.
     * @return {@code true} if it is.
     */
    private static boolean isPlay(PlayScene play)
    {
        return play != null && play.isShown();
    }

    /**
     * Stretch the frame over the whole window, or give the window the scaling of the options back.
     * 
     * @param wanted {@code true} to stretch it.
     */
    private void stretch(boolean wanted)
    {
        final DisplayRequest request = platform.getDisplayRequest();
        if (request.scalingPolicy() != ScalingPolicy.STRETCH)
        {
            scaling = request.scalingPolicy();
        }
        final ScalingPolicy policy = wanted ? ScalingPolicy.STRETCH : scaling;
        if (request.scalingPolicy() != policy)
        {
            platform.apply(request.withScalingPolicy(policy));
        }
        asked = wanted;
        stretched = platform.getEffectiveResult().effective().scalingPolicy() == ScalingPolicy.STRETCH;
    }

    @Override
    public ViewSize apply(ViewSize wanted)
    {
        if (wanted.equals(getSize()))
        {
            return wanted;
        }
        final LogicalSize applied = platform.setLogicalSize(new LogicalSize(wanted.width(), wanted.height()));
        frame.resize(applied.width(), applied.height());
        return new ViewSize(applied.width(), applied.height());
    }
}
