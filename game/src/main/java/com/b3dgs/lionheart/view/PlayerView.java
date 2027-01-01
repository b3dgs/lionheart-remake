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
package com.b3dgs.lionheart.view;

import com.b3dgs.lionengine.Values;
import com.b3dgs.lionengine.camera.Camera;
import com.b3dgs.lionengine.camera.CameraView;
import com.b3dgs.lionengine.composition.view.View;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.view.ambience.AmbienceView;

/**
 * The view of one player: its own camera, of {@link Scale#PIXELS_PER_METER} pixels per meter, on its part of the
 * frame. One view per player, never a global camera: the scene adds the camera to the
 * {@link com.b3dgs.lionheart.core.Simulation}, which captures it at the start of each step and moves it at its end.
 * 
 * <p>
 * The place of the hero in the view (requirement V3): the original keeps his feet at {@value #HERO_X} of
 * {@value #ORIGINAL_WIDTH} pixels across and at {@code heroCenter} of {@value #ORIGINAL_HEIGHT} down, {@value #HERO_Y}
 * when a stage is loaded (docs/reference/specs/camera-display.md, "State" and "Constants and tables"). A taller or
 * wider view keeps the same proportions of its width and of its height.
 */
public final class PlayerView implements AmbienceView
{
    /** Width of the picture of the original, in pixels (camera-display.md, "Size of the picture"). */
    public static final int ORIGINAL_WIDTH = 280;
    /** Height of the picture of the original, in pixels (camera-display.md, "Size of the picture"). */
    public static final int ORIGINAL_HEIGHT = 208;
    /** Wanted {@code heroX - screenX} of the original, in pixels (camera-display.md, "Constants and tables"). */
    public static final int HERO_X = 150;
    /** Wanted {@code heroY - screenY} of the original when a stage is loaded (camera-display.md, "State"). */
    public static final int HERO_Y = 152;
    /** Error of a place converted from meters, pixels: a place a little under a whole pixel is on it. */
    private static final double EDGE = 1.0E-6;
    /** The part of a step at its start. */
    private static final double START = 0.0;
    /** The part of a step at its end. */
    private static final double END = 1.0;

    /** Index of the player of the view. */
    private final int player;
    /** The camera of the view. */
    private final Camera camera;
    /** The size of the view for the logic, whatever the zoom. */
    private final ViewSize base;
    /** The largest size the view may take ({@link #resize(ViewSize)}). */
    private ViewSize farthest;
    /** The most lines of the frame around the view. */
    private int frameLines;
    /** Pixels of the frame for one of the view, on each axis: 1 but in a play zoomed. */
    private int density = 1;
    /** The panel of the view in its own pixels, {@code null} while they are those of the frame. */
    private Viewport front;
    /** The part of the frame the panel is drawn in, {@code null} while it is drawn in the whole frame. */
    private Viewport frontView;
    /** The view of the engine: the camera and its part of the frame. */
    private final View view;
    /** The reader of the camera at a part of the last step, sampled at each read ({@link #at(double)}). */
    private final CameraView numbers = new CameraView();
    /** The reader of the camera at the start of the last step. */
    private final CameraView stepStart = new CameraView();
    /** The reader of the camera at the end of the last step. */
    private final CameraView stepEnd = new CameraView();
    /** {@code true} while a frame is drawn: the camera does not move, the two readers are sampled once. */
    private boolean drawing;
    /** The options of the pictures of the view (requirements V4 and V5), the default until set. */
    private PictureOptions pictureOptions = PictureOptions.DEFAULT;
    /** Columns of the picture drawn left of the view, in the guard band: 0 for none. */
    private int guardLeft;
    /** Columns of the picture drawn right of the view, in the guard band: 0 for none. */
    private int guardRight;
    /** The viewport of the view the drawn viewport was computed from, {@code null} for none yet. */
    private Viewport drawnFrom;
    /** The viewport of the drawing: the one of the view widened by the guard columns. */
    private Viewport drawn;

    /**
     * Create the view of a player covering the whole frame.
     * 
     * @param player The index of the player.
     * @param frame The size of the logical frame.
     */
    public PlayerView(int player, ViewSize frame)
    {
        this(player, new Viewport(0, 0, frame.width(), frame.height()));
    }

    /**
     * Create the view of a player on a part of the frame.
     * 
     * @param player The index of the player.
     * @param viewport The part of the logical frame, in pixels.
     */
    public PlayerView(int player, Viewport viewport)
    {
        super();

        this.player = player;
        base = new ViewSize(viewport.width(), viewport.height());
        farthest = base;
        frameLines = base.height();
        camera = new Camera(viewport.width(), viewport.height(), Scale.toMeters(viewport.width()));
        view = new View(camera, viewport);
    }

    /**
     * Set the largest size the view may take by the zoom of the picture (docs/remake/views.md, "Zoom"): what is given
     * to the renderer for its picture holds it. Set it before the picture of the view is created.
     * 
     * @param size The size, pixels, its own size until set.
     * @param lines The most lines of the frame around the view, its black borders included: the colours are by line of
     *            the frame.
     */
    public void setFarthest(ViewSize size, int lines)
    {
        farthest = size;
        frameLines = lines;
    }

    /**
     * Get the largest size the view may take.
     * 
     * @return The size, pixels.
     */
    public ViewSize getFarthest()
    {
        return farthest;
    }

    /**
     * Get the largest frame around the view: the columns of its largest size, and the lines of the frame with the black
     * borders over and under it ({@link #place(int, int, int)}).
     * 
     * @return The size, pixels.
     */
    public ViewSize getLargest()
    {
        return new ViewSize(farthest.width(), frameLines);
    }

    /**
     * Put the view at a place of the frame, inside its black borders, in a frame of several pixels for one of the view
     * (docs/remake/views.md, "Zoom"). What is drawn over the picture then keeps the size it has without zoom
     * ({@link #getFront()}).
     * 
     * @param left The columns left of the view, in its pixels.
     * @param top The lines over the view, in its pixels.
     * @param pixels The pixels of the frame for one of the view, on each axis.
     */
    public void place(int left, int top, int pixels)
    {
        density = pixels;
        final int columns = getWidth();
        final int lines = getHeight();
        final int x = left * pixels;
        final int y = top * pixels;
        final int width = columns * pixels;
        final int height = lines * pixels;
        final Viewport placed = new Viewport(x, y, width, height, (float) pixels);
        if (!placed.equals(view.getViewport()))
        {
            view.setViewport(placed);
            // The view of the engine gives the camera the size of the viewport, in pixels of the frame
            camera.setFrameSize(columns, lines);
        }
        if (pixels == 1)
        {
            front = null;
            frontView = null;
        }
        else
        {
            front = new Viewport(0, 0, base.width(), base.height());
            frontView = new Viewport(x, y, width, height, (float) (height / (double) base.height()));
        }
    }

    /**
     * Get the pixels of the frame for one of the view, on each axis.
     * 
     * @return The pixels, 1 but in a play zoomed.
     */
    public int getDensity()
    {
        return density;
    }

    /**
     * Get the line of the first line of the view in the frame, in pixels of the view: the colours of the lines are
     * written by line of the frame seen in these pixels ({@link DenseTextures}).
     * 
     * @return The line.
     */
    public int getFrameLine()
    {
        return view.getViewport().y() / density;
    }

    /**
     * Get the rectangle of the view for what is drawn over its picture, the panel, the clock and the hints, between
     * {@link #openFront(CommandBuffer)} and the end of their drawing: the view in the frame, or its own size without
     * zoom in a frame of several pixels for one of the view.
     * 
     * @return The rectangle, in the pixels of what is drawn.
     */
    public Viewport getFront()
    {
        return front == null ? view.getViewport() : front;
    }

    /**
     * Get the horizontal place of a point of the frame, a finger or the mouse, in the pixels of {@link #getFront()}.
     * 
     * @param x The place, pixels of the frame.
     * @return The place.
     */
    public double toFrontX(double x)
    {
        return frontView == null ? x : (x - frontView.x()) / frontView.zoom();
    }

    /**
     * Get the vertical place of a point of the frame, a finger or the mouse, in the pixels of {@link #getFront()}.
     * 
     * @param y The place, pixels of the frame, y down.
     * @return The place, y down.
     */
    public double toFrontY(double y)
    {
        return frontView == null ? y : (y - frontView.y()) / frontView.zoom();
    }

    /**
     * Draw from now on over the picture of the view, in the pixels of {@link #getFront()}, until the viewport of the
     * frame is reset.
     * 
     * @param commands The buffer of the frame.
     */
    public void openFront(CommandBuffer commands)
    {
        if (frontView == null)
        {
            commands.resetViewport();
        }
        else
        {
            commands.setViewport(frontView);
        }
    }

    /**
     * Change the size of the view, the frame being resized with it (docs/remake/views.md, "Zoom"): its camera shows
     * more or less of the map around the same middle, until it is placed again.
     * {@link #getBase()} does not change.
     * 
     * @param size The size, pixels, {@link #getFarthest()} at most.
     */
    public void resize(ViewSize size)
    {
        camera.setFrameSize(size.width(), size.height());
        camera.setViewWidth(Scale.toMeters(size.width()));
        place(view.getViewport().x() / density, view.getViewport().y() / density, density);
    }

    /**
     * Get the size of the view for the logic: the one it was created with, whatever the zoom of the picture.
     * 
     * @return The size, pixels.
     */
    public ViewSize getBase()
    {
        return base;
    }

    /**
     * Read the camera at both ends of the last step, once for all the places of a frame: the places of the original
     * are made of whole pixels of the start and of the end of the step, so a frame reads both, not its own part of the
     * step only. The camera must not move until {@link #endFrame()}.
     */
    public void beginFrame()
    {
        stepStart.sample(camera, START);
        stepEnd.sample(camera, END);
        drawing = true;
    }

    /**
     * End the drawing of a frame: the camera may move, each place is read from it as it is then.
     */
    public void endFrame()
    {
        drawing = false;
    }

    /**
     * Read the camera at the start of the last step.
     * 
     * @return The reader, the one of the frame while it is drawn.
     */
    private CameraView atStart()
    {
        if (!drawing)
        {
            stepStart.sample(camera, START);
        }
        return stepStart;
    }

    /**
     * Read the camera at the end of the last step.
     * 
     * @return The reader, the one of the frame while it is drawn.
     */
    private CameraView atEnd()
    {
        if (!drawing)
        {
            stepEnd.sample(camera, END);
        }
        return stepEnd;
    }

    /**
     * Read the camera at a part of the last step.
     * 
     * @param alpha The part of a step elapsed since the last step: 0 for its start, 1 for its end.
     * @return The reader, sampled there until the next call.
     */
    private CameraView at(double alpha)
    {
        numbers.sample(camera, alpha);
        return numbers;
    }

    /**
     * Get the horizontal place of the feet of the hero in this view (requirement V3).
     * 
     * @return The place in pixels from the left of the view.
     */
    public double getAnchorX()
    {
        return getAnchorX(getWidth());
    }

    /**
     * Get the horizontal place of the feet of the hero in a view of a width (requirement V3).
     * 
     * @param width The width of the view, pixels.
     * @return The place in pixels from the left of the view.
     */
    public static double getAnchorX(int width)
    {
        return HERO_X * (double) width / ORIGINAL_WIDTH;
    }

    /**
     * Get the vertical place of the feet of the hero in this view (requirement V3).
     * 
     * @param heroCenter The wanted {@code heroY - screenY} of the original, {@link #HERO_Y} when a stage is loaded.
     * @return The place in pixels from the top of the view.
     */
    public double getAnchorY(int heroCenter)
    {
        return getAnchorY(getHeight(), heroCenter);
    }

    /**
     * Get the vertical place of the feet of the hero in a view of a height (requirement V3).
     * 
     * @param height The height of the view, pixels.
     * @param heroCenter The wanted {@code heroY - screenY} of the original, {@link #HERO_Y} when a stage is loaded.
     * @return The place in pixels from the top of the view.
     */
    public static double getAnchorY(int height, int heroCenter)
    {
        return heroCenter * (double) height / ORIGINAL_HEIGHT;
    }

    /**
     * Get the horizontal place where an object is drawn in this view, between its last two steps. As the original
     * draws an object at the whole part of its 16.16 position (objects.md, "Object: one slot": {@code geg_x}), the
     * column of each step is taken without its fraction, then placed against the camera of the same step, as
     * {@link #getColumnX(int, int, double)} does for the hero: rounded, an object at rest stays on its tiles at every
     * part of a step while the camera moves, whatever the fraction of its place.
     * 
     * @param transformable The position of the object.
     * @param alpha The part of a step elapsed since the last step, given by the loop.
     * @return The place in pixels from the left of the view.
     */
    public double getScreenX(Transformable transformable, double alpha)
    {
        final CameraView from = atStart();
        final double previous = getColumn(transformable.getPreviousX() * from.getScale()) + from.getOffsetX();
        final CameraView to = atEnd();
        final double current = getColumn(transformable.getX() * to.getScale()) + to.getOffsetX();
        return Values.lerp(previous, current, alpha);
    }

    /**
     * Get the whole column where an object is drawn.
     * 
     * @param place The object.
     * @return The column, pixels from the left of the level.
     */
    public static int getColumn(Transformable place)
    {
        return (int) getColumn(Scale.toPixels(place.getX()));
    }

    /**
     * Get the whole line where an object is drawn.
     * 
     * @param place The object.
     * @return The line, pixels from the bottom of the level, y upwards.
     */
    public static int getLine(Transformable place)
    {
        return (int) getLine(Scale.toPixels(place.getY()));
    }

    /**
     * Get the whole column of a place: its pixel without the fraction.
     * 
     * @param pixels The place, pixels from the left of the level.
     * @return The column, pixels from the left of the level.
     */
    static double getColumn(double pixels)
    {
        return Math.floor(pixels + EDGE);
    }

    /**
     * Get the whole line of a place: its line of the original, y downwards, without the fraction, so the next whole
     * line upwards.
     * 
     * @param pixels The place, pixels from the bottom of the level, y upwards.
     * @return The line, pixels from the bottom of the level, y upwards.
     */
    static double getLine(double pixels)
    {
        return Math.ceil(pixels - EDGE);
    }

    /**
     * Get the horizontal place where a whole column of the level, moved between the last two steps, is drawn in this
     * view: its distance from the camera at the start of the step and at its end is interpolated, so the column and
     * the camera are always taken from the same step. An object the camera follows pixel by pixel keeps its place in
     * the view at every part of a step, as in the original, which draws every object at whole pixels from the camera
     * of its step (hero.md, "Position" and "Display between steps").
     *
     * @param previousColumn The column at the start of the last step, pixels from the left of the level.
     * @param column The column at the end of the last step, pixels from the left of the level.
     * @param alpha The part of a step elapsed since the last step, given by the loop.
     * @return The place in pixels from the left of the view.
     */
    public double getColumnX(int previousColumn, int column, double alpha)
    {
        return Values.lerp(previousColumn + atStart().getOffsetX(), column + atEnd().getOffsetX(), alpha);
    }

    /**
     * Get the vertical place where a whole line of the level, moved between the last two steps, is drawn in this view,
     * against the camera of the same step as {@link #getColumnX(int, int, double)}.
     *
     * @param previousLine The line at the start of the last step, pixels from the bottom of the level, y upwards.
     * @param line The line at the end of the last step, pixels from the bottom of the level, y upwards.
     * @param alpha The part of a step elapsed since the last step, given by the loop.
     * @return The place in pixels from the top of the view.
     */
    public double getLineY(int previousLine, int line, double alpha)
    {
        return Values.lerp(atStart().getOffsetY() - previousLine, atEnd().getOffsetY() - line, alpha);
    }

    /**
     * Get the column of the level at the left of this view, between the last two steps of the camera, rounded as the
     * sprites are ({@link #getScreenX(Transformable, double)} rounded): a sprite at a whole column {@code x} of the
     * level is drawn at {@code x - getPixelLeft(alpha)}, the column of the tiles there, at every part of a step.
     * 
     * @param alpha The part of a step elapsed since the last step, given by the loop.
     * @return The column, in pixels of the level from its left.
     */
    @Override
    public int getPixelLeft(double alpha)
    {
        return (int) -Math.round(at(alpha).getOffsetX());
    }

    /**
     * Get the line of the level at the top of this view, y upwards, between the last two steps of the camera, rounded
     * as the sprites are: a sprite at a whole line {@code y} of the level is drawn at {@code getPixelTop(alpha) - y}.
     * 
     * @param alpha The part of a step elapsed since the last step, given by the loop.
     * @return The line, in pixels of the level from its bottom, y upwards.
     */
    @Override
    public int getPixelTop(double alpha)
    {
        return (int) Math.round(at(alpha).getOffsetY());
    }

    /**
     * Get the vertical place where a fixed line of the level is drawn in this view, between the last two steps of the
     * camera.
     * 
     * @param y The line, meters, y upwards.
     * @param alpha The part of a step elapsed since the last step, given by the loop.
     * @return The place in pixels from the top of the view.
     */
    public double getScreenY(double y, double alpha)
    {
        return at(alpha).toScreenY(y);
    }

    /**
     * Get the vertical place where an object is drawn in this view, between its last two steps: the whole line of
     * each step, as the original draws it (the line y downwards without its fraction), against the camera of the
     * same step, as {@link #getScreenX(Transformable, double)}.
     * 
     * @param transformable The position of the object.
     * @param alpha The part of a step elapsed since the last step, given by the loop.
     * @return The place in pixels from the top of the view.
     */
    public double getScreenY(Transformable transformable, double alpha)
    {
        final CameraView from = atStart();
        final double previous = from.getOffsetY() - getLine(transformable.getPreviousY() * from.getScale());
        final CameraView to = atEnd();
        final double current = to.getOffsetY() - getLine(transformable.getY() * to.getScale());
        return Values.lerp(previous, current, alpha);
    }

    /**
     * Move the camera with its place at the start of the step: the picture between the two steps stays the same when
     * the world moves by as much (a passage to a stage that meets the one played).
     * 
     * @param x The meters to the right.
     * @param y The meters upwards.
     */
    public void move(double x, double y)
    {
        final double left = camera.getX() + x;
        final double bottom = camera.getY() + y;
        final CameraView from = atStart();
        camera.setPosition(from.getLeft() + from.getWidth() / 2.0 + x,
                           from.getBottom() + from.getHeight() / 2.0 + y);
        camera.capture();
        camera.setPosition(left, bottom);
    }

    /**
     * Set the columns of the picture drawn beyond the edges of the view (lionengine ADR-0452): the line scroll of the
     * water then shifts real pixels of the picture in at these edges, as the Amiga fetched its playfields beyond the
     * visible window (copper.md, "Water", "Wobble"). The picture is drawn in {@link #getDrawnViewport()}, every column
     * of the view moved right by {@link #getGuardLeft()}; the camera and the places of the view do not change. Set it
     * before the picture of the view is created.
     * 
     * @param left The columns drawn left of the view, 0 for none.
     * @param right The columns drawn right of the view, 0 for none.
     * @throws IllegalArgumentException If a value is negative.
     */
    public void setGuard(int left, int right)
    {
        if (left < 0 || right < 0)
        {
            throw new IllegalArgumentException("Guard " + left + " " + right);
        }
        guardLeft = left;
        guardRight = right;
        drawnFrom = null;
    }

    /**
     * Get the columns of the picture drawn left of the view: a column {@code x} of the view is drawn at
     * {@code x + getGuardLeft()} in {@link #getDrawnViewport()}.
     * 
     * @return The columns, 0 for none.
     */
    @Override
    public int getGuardLeft()
    {
        return guardLeft;
    }

    /**
     * Get the columns of the picture drawn right of the view.
     * 
     * @return The columns, 0 for none.
     */
    @Override
    public int getGuardRight()
    {
        return guardRight;
    }

    /**
     * Get the width of the picture drawn: the view and its guard columns.
     * 
     * @return The width in pixels.
     */
    public int getDrawnWidth()
    {
        return getWidth() + guardLeft + guardRight;
    }

    /**
     * Get the largest size of the view ({@link #getFarthest()}) with its guard columns: the one the textures of its
     * picture are made for.
     * 
     * @return The size.
     */
    public ViewSize getLargestDrawn()
    {
        return new ViewSize(farthest.width() + guardLeft + guardRight, farthest.height());
    }

    /**
     * Get the viewport the picture is drawn in: the one of the view widened by its guard columns. It is computed again
     * only when the viewport of the view changes.
     * 
     * @return The viewport, in pixels of the frame.
     */
    public Viewport getDrawnViewport()
    {
        final Viewport viewport = view.getViewport();
        if (viewport != drawnFrom)
        {
            drawnFrom = viewport;
            if (guardLeft == 0 && guardRight == 0)
            {
                drawn = viewport;
            }
            else
            {
                drawn = new Viewport(viewport.x() - guardLeft * density,
                                     viewport.y(),
                                     getDrawnWidth() * density,
                                     viewport.height(),
                                     viewport.zoom());
            }
        }
        return drawn;
    }

    /**
     * Set the options of the pictures of the view, those that the player chose (requirements V4 and V5).
     * 
     * @param options The options.
     */
    public void setPictureOptions(PictureOptions options)
    {
        pictureOptions = options;
    }

    /**
     * Get the options of the pictures of the view (requirements V4 and V5).
     * 
     * @return The options, {@link PictureOptions#DEFAULT} until set.
     */
    public PictureOptions getPictureOptions()
    {
        return pictureOptions;
    }

    /**
     * Get the index of the player of the view.
     * 
     * @return The index of the player.
     */
    public int getPlayer()
    {
        return player;
    }

    /**
     * Get the camera of the view.
     * 
     * @return The camera.
     */
    public Camera getCamera()
    {
        return camera;
    }

    /**
     * Get the view of the engine, to draw with.
     * 
     * @return The view.
     */
    public View getView()
    {
        return view;
    }

    /**
     * Get the width of the view.
     * 
     * @return The width in pixels.
     */
    @Override
    public int getWidth()
    {
        return camera.getFrameWidth();
    }

    /**
     * Tell if this is a view of the original mode, {@link #ORIGINAL_HEIGHT} lines high (the view "Original", whole or
     * split between the players): nothing of the remake changes its play (owner, 2026-12-24, docs/remake/views.md,
     * "Decisions").
     * 
     * @return {@code true} for a view of the original mode.
     */
    public boolean isOriginal()
    {
        return base.height() == ORIGINAL_HEIGHT;
    }

    /**
     * Get the height of the view.
     * 
     * @return The height in pixels.
     */
    @Override
    public int getHeight()
    {
        return camera.getFrameHeight();
    }
}
