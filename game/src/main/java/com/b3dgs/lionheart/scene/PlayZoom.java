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

import java.util.List;

import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.platform.PresentationGeometry;
import com.b3dgs.lionengine.render.ScalingPolicy;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.view.DenseTextures;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.StageCamera;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The zoom of the picture of the play by the wheel of the mouse (docs/remake/views.md, "Zoom"): the frame takes fewer
 * or more lines of the map, at the proportion of the view, and the window shows it as large as before, whatever its
 * scaling ({@link #present(ScalingPolicy, int, int, int)}). Every pixel of the map stays a whole number of pixels of
 * the frame, so the layers, the colours of the lines, the water and the effects are drawn as without zoom, and the
 * panel keeps its own size ({@link #getDensity()}). It changes the size of the view drawn only: neither the simulation,
 * nor the camera of the logic, nor its window. Only the view of one player in the base and the wide modes zooms. The
 * notch is kept from a stage to the next.
 * 
 * <p>
 * The wheel is read in the step ({@link #step(StagePlay, ActionFrame)}), the view then has the size of its notch. The
 * picture slides to it by the time of the frames drawn ({@link #slide(StagePlay, double)}), by even numbers of lines,
 * slow at both ends, and goes on at its speed when the wheel turns again.
 * </p>
 */
final class PlayZoom
{
    /**
     * The lines of the frame of each notch, from the farthest: they divide 1080 or 2160, so a full screen of these
     * heights shows whole pixels. The farthest shows a little more than the window of the logic
     * ({@link StageCamera#WINDOW}), as far as the actors are created without being seen to.
     */
    private static final int[] NOTCHES =
    {
        StageCamera.FARTHEST.height(), 240, 216, 180, 160
    };
    /** The notch without zoom, {@link ViewMode#BASE} and {@link ViewMode#WIDE}. */
    private static final int OWN = 1;
    /** Rate of the slide to a notch, by second: a notch takes about 0.35 s. */
    private static final double RATE = 16.0;
    /** Lines from the size of a notch, its speed counted, where the slide ends. */
    private static final double END = 2.0;
    /** The picture is at least this many times as high as the black over and under it together. */
    private static final int BORDER = 2;

    /** The view zoomed. */
    private final PlayerView view;
    /** The size of the frame without zoom. */
    private final ViewSize base;
    /** The notch asked for, {@link #OWN} without zoom. */
    private int notch = OWN;
    /** The first notch the platform and the mode allow. */
    private int first;
    /** The last notch the mode allows. */
    private final int last;
    /** The size of the view. */
    private ViewSize size;
    /** The lines of the picture in its slide. */
    private double lines;
    /** The speed of the slide, lines by second. */
    private double speed;
    /** How the window shows the picture without zoom, {@code null} while the frame has no border of its own. */
    private ScalingPolicy scaling;
    /** The width of the window, pixels. */
    private int surfaceWidth;
    /** The height of the window, pixels. */
    private int surfaceHeight;
    /** The most pixels of the frame for one of the picture that the window and its filter allow. */
    private int densest = 1;
    /** The pixels of the frame for one of the picture, on each axis. */
    private int density = 1;
    /** The size of the frame, the view and its borders. */
    private ViewSize frame;

    /**
     * Create the zoom, the picture at its own size.
     * 
     * @param views The view of each player.
     * @param base The size of the frame without zoom.
     * @param allowed {@code true} if the frame can change its size and is not the one of the original display.
     */
    PlayZoom(List<PlayerView> views, ViewSize base, boolean allowed)
    {
        super();

        this.base = base;
        view = views.get(0);
        size = base;
        frame = base;
        lines = base.height();
        final boolean zooms = allowed && views.size() == 1 && base.height() == NOTCHES[OWN] && !view.isOriginal();
        first = zooms ? 0 : OWN;
        last = zooms ? NOTCHES.length - 1 : OWN;
        if (zooms)
        {
            final ViewSize farthest = getSize(NOTCHES[0]);
            view.setFarthest(farthest, farthest.height() + farthest.height() / BORDER);
        }
    }

    /**
     * Get the size of the view of a number of lines, at the proportion of the frame without zoom: even numbers, so
     * the middle of the view is a whole pixel.
     * 
     * @param height The lines.
     * @return The size, the one without zoom for its lines.
     */
    private ViewSize getSize(int height)
    {
        if (height == base.height())
        {
            return base;
        }
        final double half = height * (double) base.width() / base.height() / 2.0;
        return new ViewSize(2 * Math.toIntExact(Math.round(half)), height);
    }

    /**
     * Get the size of the view.
     * 
     * @return The size, pixels.
     */
    ViewSize getSize()
    {
        return size;
    }

    /**
     * Get the size of the frame: the view, and the black borders around it while the frame covers the whole window, by
     * the pixels of the frame for one of the picture ({@link #getDensity()}).
     * 
     * @return The size, pixels.
     */
    ViewSize getFrame()
    {
        return frame;
    }

    /**
     * Get the pixels of the frame for one of the picture, on each axis: as many as the window has room for while the
     * picture is zoomed, so what is drawn over the picture keeps its size with all its pixels.
     * 
     * @return The pixels, 1 to {@link DenseTextures#DENSEST}.
     */
    int getDensity()
    {
        return density;
    }

    /**
     * Tell if the picture is zoomed, or slides to its own size.
     * 
     * @return {@code true} if it is.
     */
    boolean isZoomed()
    {
        return notch != OWN || Double.compare(lines, base.height()) != 0;
    }

    /**
     * Set how the window shows the picture without zoom: the frame then covers the whole window, with black borders
     * that leave the picture the part of it that it has without zoom, at any size of the view, a scaling by whole
     * multiples included.
     * 
     * @param policy The scaling of the picture without zoom, {@code null} if the window does not stretch the frame:
     *            the frame then has no border of its own.
     * @param width The width of the window, pixels.
     * @param height The height of the window, pixels.
     * @param most The most pixels of the frame for one of the picture: 1 with a filter, which reads the pixels of the
     *            frame.
     */
    void present(ScalingPolicy policy, int width, int height, int most)
    {
        final boolean resized = width != surfaceWidth || height != surfaceHeight || most != densest;
        if (policy != scaling || policy != null && resized)
        {
            scaling = policy;
            densest = most;
            surfaceWidth = width;
            surfaceHeight = height;
            setBorders();
        }
    }

    /**
     * Compute the black borders for the size of the view, and put the view inside them.
     */
    private void setBorders()
    {
        // The black columns at each side of the view, and the black lines over and under it.
        int left = 0;
        int top = 0;
        if (scaling != null)
        {
            final PresentationGeometry shown = PresentationGeometry.of(scaling,
                                                                       base.width(),
                                                                       base.height(),
                                                                       surfaceWidth,
                                                                       surfaceHeight);
            left = Math.toIntExact(Math.round(shown.x() * (double) size.width() / shown.width()));
            top = Math.min(Math.toIntExact(Math.round(shown.y() * (double) size.height() / shown.height())),
                           size.height() / (2 * BORDER));
        }
        final int width = size.width() + 2 * left;
        final int height = size.height() + 2 * top;
        density = scaling == null
            ? 1
            : Math.clamp(Math.min(surfaceWidth / width, surfaceHeight / height), 1, densest);
        frame = new ViewSize(width * density, height * density);
        view.place(left, top, density);
    }

    /**
     * Read the wheel, before the step of the play, the pause included. The view takes the size of a new notch at once;
     * a picture drawn after it slides there ({@link #slide(StagePlay, double)}).
     * 
     * @param play The play.
     * @param input The actions of the player.
     */
    void step(StagePlay play, ActionFrame input)
    {
        final int before = notch;
        if (input.wasPressed(Actions.ZOOM_RESET))
        {
            notch = OWN;
        }
        if (input.wasPressed(Actions.ZOOM_IN))
        {
            notch = Math.min(notch + 1, last);
        }
        if (input.wasPressed(Actions.ZOOM_OUT))
        {
            notch = Math.max(notch - 1, hasRoom(play) ? first : Math.min(notch, OWN));
        }
        if (notch != before)
        {
            resize(play, getSize(NOTCHES[notch]));
        }
    }

    /**
     * Move the picture towards the size of its notch, before a frame is drawn: a spring that never goes past it.
     * 
     * @param play The play.
     * @param seconds The time since the last frame, seconds.
     */
    void slide(StagePlay play, double seconds)
    {
        final int target = last == OWN ? base.height() : NOTCHES[notch];
        final double gap = lines - target;
        final double pull = (speed + RATE * gap) * seconds;
        final double fade = Math.exp(-RATE * seconds);
        speed = (speed - RATE * pull) * fade;
        lines = target + (gap + pull) * fade;
        if (Math.abs(lines - target) + Math.abs(speed) / RATE < END)
        {
            settle(target);
        }
        final int height = 2 * Math.toIntExact(Math.round(lines / 2.0));
        if (height != size.height() && last != OWN)
        {
            resize(play, getSize(height));
        }
    }

    /**
     * End the slide.
     * 
     * @param height The lines of the picture.
     */
    private void settle(int height)
    {
        lines = height;
        speed = 0.0;
    }

    /**
     * Give the picture its own size back at once where the map has no room for a larger one, after the step of the
     * play: another map, or the arena of a boss.
     * 
     * @param play The play.
     */
    void fit(StagePlay play)
    {
        if ((notch < OWN || size.height() > base.height()) && !hasRoom(play))
        {
            reset(play);
        }
    }

    /**
     * Take the size without zoom back: the platform refused the present one, larger than its window. A larger one is
     * not asked again.
     * 
     * @param play The play.
     */
    void refuse(StagePlay play)
    {
        first = OWN;
        reset(play);
    }

    /**
     * Give the picture its own size at once.
     * 
     * @param play The play.
     */
    private void reset(StagePlay play)
    {
        notch = OWN;
        settle(base.height());
        resize(play, base);
    }

    /**
     * Tell if the map has room for the largest size.
     * 
     * @param play The play.
     * @return {@code true} if it has.
     */
    private boolean hasRoom(StagePlay play)
    {
        return play.getCamera(0).hasRoom(view, view.getFarthest());
    }

    /**
     * Change the size.
     * 
     * @param play The play.
     * @param wanted The size.
     */
    private void resize(StagePlay play, ViewSize wanted)
    {
        size = wanted;
        play.getViews().resizeView(0, wanted);
        setBorders();
    }
}
