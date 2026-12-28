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
package com.b3dgs.lionheart.actor;

import java.util.function.DoubleSupplier;

import com.b3dgs.lionengine.physics.Box;
import com.b3dgs.lionengine.physics.ShapeQuery;
import com.b3dgs.lionengine.physics.SidedBox;
import com.b3dgs.lionengine.physics.Slope;
import com.b3dgs.lionengine.physics.TileShapes;
import com.b3dgs.lionengine.physics.TileSides;
import com.b3dgs.lionengine.traits.CollisionSystem;
import com.b3dgs.lionengine.traits.GroundContact;
import com.b3dgs.lionengine.traits.GroundKind;
import com.b3dgs.lionengine.traits.GroundProbe;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.core.Scale;

/**
 * The search of the ground of an actor on one column (docs/reference/specs/objects.md, "EnemyGroundCheck",
 * "Objects on the ground"), on the tiles the stage gave to the collision of the engine: the height of the first floor
 * from a cell downwards, its value as in the original and the walls seen on either side.
 * 
 * <p>
 * The value: the low byte is the slope code of the original (collisions.md, "Height of the ground"): 0 flat, 2 and 3
 * for 30 degrees, 4 and 5 for 45 degrees, 6 and 7 for 60 degrees, even when it goes down to the right; plus
 * {@link #WALL_RIGHT}, {@link #WALL_LEFT} and {@link #HURTS}. Units: meters, y upwards.
 *
 * <p>
 * The cells: the first one searched is the row {@code y >> 4} of the original, y downwards, the row of the pixel line
 * of the start, so a start on a cell boundary searches the cell under it ({@link #getTop(double)}). A ground at the
 * bottom of the last cell is the top of the next one: not found, as the heights in a cell of the original are 0 to 15
 * pixels under its top.
 * </p>
 *
 * <p>
 * On the ride (5_1, 5_e) the objects also find {@code realFakeGround} where the map has no ground
 * (objects-castle-flight.md, "State"): {@link #setRide(double)} at each load, read by {@link #findLine(double, double,
 * int)}; the scene gives the left of the screen of the first player they compare to at each step
 * ({@link #setScreenX(double)}). The scene also gives the line of the water ({@link #setWater(DoubleSupplier)}).
 * </p>
 */
public final class ActorGround
{
    /** Slope code of a flat ground. */
    public static final int FLAT = 0;
    /** Slope code of the 30 degrees slope going down to the right; + 1 when it goes down to the left. */
    public static final int SLOPE_30 = 2;
    /** Slope code of the 45 degrees slope going down to the right; + 1 when it goes down to the left. */
    public static final int SLOPE_45 = 4;
    /** Slope code of the 60 degrees slope going down to the right; + 1 when it goes down to the left. */
    public static final int SLOPE_60 = 6;
    /** Mask of the slope code in the value. */
    public static final int SLOPE = 0xFF;
    /** Bit of a wall on the right: the cell on the right has a wall on its left side. */
    public static final int WALL_RIGHT = 1 << 8;
    /** Bit of a wall on the left: the cell on the left has a wall on its right side. */
    public static final int WALL_LEFT = 1 << 9;
    /** Bit of a ground that hurts or kills. */
    public static final int HURTS = 1 << 15;
    /**
     * Gradient under which a slope is of 30 degrees (0.5 per meter)
     * (a threshold of the remake between the slopes of collisions.md, "Height of the ground").
     */
    private static final double GRADIENT_30 = 0.75;
    /** Width of the picture of the original, m (docs/reference/specs/camera-display.md, "Size of the picture"). */
    private static final double ORIGINAL_WIDTH = Scale.toMeters(280.0);
    /**
     * Gradient under which a slope is of 45 degrees (1 per meter), above of 60 degrees (2 per meter)
     * (a threshold of the remake between the slopes of collisions.md, "Height of the ground").
     */
    private static final double GRADIENT_45 = 1.5;
    /** Size of the area that finds a slope or a wall at a point. */
    private static final double POINT = 0.125;
    /** Results of a query. */
    private static final int RESULTS = 8;
    /**
     * Distance under a rope where the search goes on: a rope is no ground for the objects (objects.md,
     * "EnemyGroundCheck", point 2).
     */
    private static final double ROPE_SKIP = 1.0E-6;
    /** Error of the sums of the positions, m: a start that far over a cell boundary is on it. */
    private static final double EPSILON = 1.0E-6;
    /**
     * Height of {@code realFakeGround} over the bottom of the map on the ride, m: {@code fakeGround} + 16, 64 pixels
     * (objects-castle-flight.md, "State").
     */
    public static final double RIDE = Scale.toMeters(64.0);

    /** The collision of the world. */
    private final CollisionSystem collision;
    /** The probe of the ground. */
    private final GroundProbe probe;
    /** The ground found. */
    private final GroundContact contact = new GroundContact();
    /** The area of a query. */
    private final Box area = new Box();
    /** The slopes found. */
    private final Slope[] slopes = new Slope[RESULTS];
    /** The sided cells found. */
    private final SidedBox[] sides = new SidedBox[RESULTS];
    /** The solid boxes found. */
    private final Box[] boxes = new Box[RESULTS];
    /** Height of the ground found. */
    private double height;
    /** Value of the ground found. */
    private int value;
    /** {@code true} if a ground was found. */
    private boolean found;
    /** The line of {@code realFakeGround}, m, y upwards, {@link Double#NaN} for none. */
    private double rideLine = Double.NaN;
    /** The left of the screen of the first player, m. */
    private double screenX;
    /** {@code true} once the window of the logic of the first player is set. */
    private boolean window;
    /** The left of the window of the logic of the first player, m. */
    private double windowLeft;
    /** The right of the window of the logic of the first player, m. */
    private double windowRight;
    /** The columns of the map left of the picture of the original, m. */
    private double margin;
    /** The line of the water with its wave ({@code realWaterLine}), m, y upwards, {@link Double#NaN} for none. */
    private DoubleSupplier water = () -> Double.NaN;

    /**
     * Create the search.
     * 
     * @param collision The collision of the world, with the tiles of the stage once given.
     */
    public ActorGround(CollisionSystem collision)
    {
        super();

        this.collision = collision;
        probe = new GroundProbe(collision);
        for (int i = 0; i < RESULTS; i++)
        {
            slopes[i] = new Slope();
            sides[i] = new SidedBox();
            boxes[i] = new Box();
        }
    }

    /**
     * Search the ground on a column, from the cell that holds a point down over a number of cells
     * (objects.md, "EnemyGroundCheck"): a rope is no ground, the search goes on under it, and a rope that hurts
     * still tells it.
     * 
     * @param x The column, meters.
     * @param y The height where the search starts, meters, y upwards: its cell ({@link #getTop(double)}) is the first
     *            searched.
     * @param cells The number of cells searched.
     * @return {@code true} if a ground was found.
     */
    public boolean find(double x, double y, int cells)
    {
        final double top = getTop(y);
        final double limit = top - cells * Scale.TILE_METERS;
        value = 0;
        height = Double.NEGATIVE_INFINITY;
        found = false;
        double from = top;
        for (int i = 0; i <= cells && from >= limit; i++)
        {
            probe.probe(x, from, 0.0, 0.0, from - limit, contact);
            from = step(x, limit);
        }
        final double bottom = found ? height : limit;
        value |= getWalls(x, top, bottom);
        return found;
    }

    /**
     * Search the line of the ground on a column as {@link #find(double, double, int)}; on the ride, when nothing is
     * found and the line reached, the bottom of the last cell searched, is under {@code realFakeGround}, its line
     * (objects-castle-flight.md, "State"; objects.md, "EnemyGroundCheck", point 4).
     *
     * @param x The column, m.
     * @param y The line where the search starts, m, y upwards.
     * @param cells The cells searched.
     * @return The line of the ground, m, y upwards, {@link Double#NaN} for none.
     */
    public double findLine(double x, double y, int cells)
    {
        double line = Double.NaN;
        if (find(x, y, cells))
        {
            line = height;
        }
        if (!Double.isNaN(rideLine) && Double.isNaN(line) && getTop(y) - cells * Scale.TILE_METERS < rideLine)
        {
            line = rideLine;
        }
        return line;
    }

    /**
     * Get the top of the first cell of a search: the cell of the original row {@code y >> 4}, y downwards, so the cell
     * under a line on a cell boundary (objects.md, "EnemyGroundCheck", point 1).
     *
     * @param y The line where the search starts, m, y upwards.
     * @return The top of its cell, m, y upwards.
     */
    public static double getTop(double y)
    {
        return Math.ceil(y - EPSILON);
    }

    /**
     * Set the line of {@code realFakeGround}: the ground of the objects where the map has none on the ride.
     *
     * @param rideLine The line, m, y upwards ({@link #RIDE} over the bottom of the map), {@link Double#NaN} for none.
     */
    public void setRide(double rideLine)
    {
        this.rideLine = rideLine;
    }

    /**
     * Get the line of {@code realFakeGround}.
     *
     * @return The line, m, y upwards, {@link Double#NaN} for none.
     */
    public double getRide()
    {
        return rideLine;
    }

    /**
     * Set the line of the water the objects read ({@code realWaterLine}, camera-display.md, "Water"): a falling object
     * explodes under it (objects.md, "GegnerHitCheck", C).
     *
     * @param water The line of the step, m, y upwards, {@link Double#NaN} for none.
     */
    public void setWater(DoubleSupplier water)
    {
        this.water = water;
    }

    /**
     * Get the line of the water of the step.
     *
     * @return The line, m, y upwards, {@link Double#NaN} for none.
     */
    public double getWater()
    {
        return water.getAsDouble();
    }

    /**
     * Set the left of the screen of the first player, after the cameras moved.
     *
     * @param screenX The left of the screen of the original, m.
     */
    public void setScreenX(double screenX)
    {
        this.screenX = screenX;
    }

    /**
     * Get the left of the screen of the first player.
     *
     * @return The left of the screen of the original, m, 0 until set.
     */
    public double getScreenX()
    {
        return screenX;
    }

    /**
     * Set the window of the logic of the first player, after the cameras moved: the same in every view drawn, which
     * lies inside it (docs/remake/views.md, "Decisions", 1 and 3). The objects tied to the screen of the original count
     * their limits from its edges ({@link #getScreenLeft()}, {@link #getScreenRight()}).
     *
     * @param left The left of the window, m.
     * @param right The column after the right of the window, m.
     * @param margin The columns of the map left of the picture of the original, m.
     */
    public void setWindow(double left, double right, double margin)
    {
        window = true;
        windowLeft = left;
        windowRight = right;
        this.margin = margin;
    }

    /**
     * Get {@code screenX} of a picture of the original whose left is the left of the window of the logic: the limits of
     * the original counted from the left of the screen are counted from it (docs/remake/views.md, "Decisions", 3).
     *
     * @return The x, m, {@link #getScreenX()} until the window is set.
     */
    public double getScreenLeft()
    {
        return window ? windowLeft - margin : screenX;
    }

    /**
     * Get {@code screenX} of a picture of the original whose right is the right of the window of the logic: the limits
     * of the original counted from the right of the screen are counted from it (docs/remake/views.md, "Decisions", 3).
     *
     * @return The x, m, {@link #getScreenX()} until the window is set.
     */
    public double getScreenRight()
    {
        return window ? windowRight - margin - ORIGINAL_WIDTH : screenX;
    }

    /**
     * Get the column after the right of the window of the logic of the first player.
     *
     * @return The column, m, 0 until the window is set.
     */
    public double getWindowRight()
    {
        return window ? windowRight : 0.0;
    }

    /**
     * Read the last probe: the ground found ends the search, a rope goes on under it; a ground at the bottom of the
     * last cell is the top of the next one, out of the search.
     * 
     * @param x The column, meters.
     * @param limit The bottom of the last cell searched, meters.
     * @return The height of the next probe, {@link Double#NaN} to stop the search.
     */
    private double step(double x, double limit)
    {
        final int foot = contact.isFound(GroundContact.LEFT) ? GroundContact.LEFT : GroundContact.RIGHT;
        double next = Double.NaN;
        if (contact.isFound(foot) && contact.getHeight(foot) > limit + EPSILON)
        {
            final int marks = contact.getMarks(foot);
            if ((marks & (Marks.DAMAGING | Marks.DEADLY)) != 0)
            {
                value |= HURTS;
            }
            if ((marks & Marks.ROPE) == 0)
            {
                found = true;
                height = contact.getHeight(foot);
                value |= contact.getKind(foot) == GroundKind.SLOPE ? getSlope(x, height) : 0;
            }
            else
            {
                next = contact.getHeight(foot) - ROPE_SKIP;
            }
        }
        return next;
    }

    /**
     * Get the code of the slope under a point.
     * 
     * @param x The column, meters.
     * @param y The height of the floor, meters.
     * @return The slope code, {@link #FLAT} if none is found.
     */
    private int getSlope(double x, double y)
    {
        int code = FLAT;
        if (collision.getTiles() instanceof final TileShapes tiles)
        {
            area.set(x, y, POINT, POINT);
            final int count = Math.min(RESULTS, tiles.querySlopes(area, slopes));
            for (int i = 0; i < count; i++)
            {
                final Slope slope = slopes[i];
                if (x >= slope.getMinX() && x <= slope.getMaxX())
                {
                    code = getCode(slope.getGradient());
                }
            }
        }
        return code;
    }

    /**
     * Get the slope code of a gradient.
     * 
     * @param gradient The gradient, meters up per meter to the right.
     * @return The slope code.
     */
    private static int getCode(double gradient)
    {
        final double steep = Math.abs(gradient);
        final int code;
        if (steep < GRADIENT_30)
        {
            code = SLOPE_30;
        }
        else if (steep < GRADIENT_45)
        {
            code = SLOPE_45;
        }
        else
        {
            code = SLOPE_60;
        }
        return gradient > 0.0 ? code + 1 : code;
    }

    /**
     * Get the walls on either side of the cells searched above the ground.
     * 
     * @param x The column, meters.
     * @param top The top of the first cell searched, meters.
     * @param bottom The bottom of the search, meters.
     * @return The bits of the walls.
     */
    private int getWalls(double x, double top, double bottom)
    {
        final double column = Math.floor(x) + Scale.TILE_METERS / 2.0;
        int walls = 0;
        for (double row = top - Scale.TILE_METERS / 2.0; row > bottom; row -= Scale.TILE_METERS)
        {
            if (isWall(column + Scale.TILE_METERS, row, TileSides.LEFT))
            {
                walls |= WALL_RIGHT;
            }
            if (isWall(column - Scale.TILE_METERS, row, TileSides.RIGHT))
            {
                walls |= WALL_LEFT;
            }
        }
        return walls;
    }

    /**
     * Tell if a cell is a wall on one side.
     * 
     * @param x The center of the cell, meters.
     * @param y The center of the cell, meters.
     * @param side The side of the cell that faces the column.
     * @return {@code true} if it stops on this side.
     */
    private boolean isWall(double x, double y, int side)
    {
        area.set(x, y, POINT, POINT);
        boolean wall = false;
        final ShapeQuery shapes = collision.getTiles();
        if (shapes instanceof final TileShapes tiles)
        {
            final int count = Math.min(RESULTS, tiles.querySides(area, sides));
            for (int i = 0; i < count; i++)
            {
                wall |= sides[i].has(side);
            }
        }
        if (shapes != null)
        {
            wall |= shapes.query(area, boxes) > 0;
        }
        return wall;
    }

    /**
     * Tell if the cell of a point has any ground value: a ground, a slope, a wall or a ceiling (the ground byte of the
     * original is not 0, as read by the shots: objects-swamp-tower.md, "Type 19: shot", point 4). The last search is
     * kept.
     * 
     * @param x The column, m.
     * @param y The line, m, y upwards: its cell is the first one of a search from there ({@link #getTop(double)}).
     * @return {@code true} if the cell stops something from any side.
     */
    public boolean isFilled(double x, double y)
    {
        final double half = Scale.TILE_METERS / 2.0;
        area.set(Math.floor(x) + half, getTop(y) - half, half, half);
        final ShapeQuery shapes = collision.getTiles();
        boolean filled = shapes != null && shapes.query(area, boxes) > 0;
        if (!filled && shapes instanceof final TileShapes tiles)
        {
            filled = tiles.queryPlatforms(area, boxes) > 0
                     || tiles.querySides(area, sides) > 0
                     || tiles.querySlopes(area, slopes) > 0;
        }
        return filled;
    }

    /**
     * Get the height of the ground found by the last search.
     * 
     * @return The top of the floor, meters, y upwards; negative infinity if none.
     */
    public double getHeight()
    {
        return height;
    }

    /**
     * Get the value of the ground found by the last search.
     * 
     * @return The slope code in the low byte, with {@link #WALL_RIGHT}, {@link #WALL_LEFT}, {@link #HURTS}.
     */
    public int getValue()
    {
        return value;
    }

    /**
     * Get the slope code of the ground found by the last search.
     * 
     * @return The slope code, {@link #FLAT} for a flat ground.
     */
    public int getSlope()
    {
        return value & SLOPE;
    }

    /**
     * Tell if the ground found by the last search hurts.
     * 
     * @return {@code true} if it is marked damaging or deadly.
     */
    public boolean isHurting()
    {
        return (value & HURTS) != 0;
    }

    /**
     * Tell if the last search found a ground.
     * 
     * @return {@code true} if found.
     */
    boolean isFound()
    {
        return found;
    }
}
