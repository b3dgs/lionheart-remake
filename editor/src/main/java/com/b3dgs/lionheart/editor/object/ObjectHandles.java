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
package com.b3dgs.lionheart.editor.object;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.editor.LevelPen;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;

/**
 * What the parameters of the selected object draw over the level ({@link ObjectShape}), and the points of it the mouse
 * moves, each one giving the parameters its place means.
 */
final class ObjectHandles
{
    /** Colour of what the object does: green. */
    static final int WAY = 0xFF40FF60;
    /** Colour of a point to move: white. */
    static final int HANDLE = 0xFFFFFFFF;
    /** Radius of a point to move, tiles. */
    static final double RADIUS = 0.2;
    /** The first parameter of the points of a way. */
    private static final int FIRST_POINT = 2;
    /** The parameters of a point of a way. */
    private static final int POINT = 3;
    /** The first parameter of the moves of a crawler. */
    private static final int FIRST_MOVE = 3;
    /** The number of ways of a crawler. */
    private static final int WAYS = 4;
    /** The height of a piece of a fountain, tiles. */
    private static final double PIECE = 2.0;
    /** Half a tile. */
    private static final double HALF = 0.5;
    /** The steps of an angle for a whole turn. */
    private static final int TURN = 512;
    /** The speed of a crawler that goes one pixel for each step. */
    private static final double WHOLE_SPEED = 100.0;

    /** The height of the level, tiles. */
    private final double height;
    /** The record. */
    private final Placed placed;
    /** Its type. */
    private final ObjectKind kind;
    /** The places of the handles: x then y, tiles. */
    private final List<double[]> places = new ArrayList<>();

    /**
     * Create the handles of a record.
     * 
     * @param placed The record.
     * @param kind Its type.
     * @param height The height of the level, tiles.
     */
    ObjectHandles(Placed placed, ObjectKind kind, double height)
    {
        super();
        this.placed = placed;
        this.kind = kind;
        this.height = height;
        createPlaces();
    }

    /**
     * Find the places of the handles.
     */
    private void createPlaces()
    {
        final double middle = getMiddleY();
        switch (kind.shape())
        {
            case WAYPOINTS -> places.addAll(getPoints());
            case COLUMN -> places.add(place(placed.getParam(2) + HALF, middle));
            case TARGET -> places.add(place(placed.getParam(1) + HALF, height - placed.getParam(2) - HALF));
            case RANGE, RIGHT -> places.add(place(getMiddleX() + getDistance(), middle));
            case LEFT, REACH -> places.add(place(getMiddleX() - getDistance(), middle));
            case ENDS ->
            {
                places.add(place(Scale.toMeters(placed.getParam(2)), middle));
                places.add(place(Scale.toMeters(placed.getParam(POINT)), middle));
            }
            default ->
            {
                // Nothing to move
            }
        }
    }

    /**
     * Find the handle at a place.
     * 
     * @param x The horizontal place, tiles.
     * @param y The vertical place, tiles.
     * @param tolerance The distance allowed beyond the radius, tiles.
     * @return The index of the handle, -1 for none.
     */
    int find(double x, double y, double tolerance)
    {
        for (int i = places.size() - 1; i >= 0; i--)
        {
            if (Math.hypot(x - places.get(i)[0], y - places.get(i)[1]) <= RADIUS + tolerance)
            {
                return i;
            }
        }
        return -1;
    }

    /**
     * Get the parameters of the record with a handle at another place.
     * 
     * @param handle The index of the handle.
     * @param x The horizontal place, tiles.
     * @param y The vertical place, tiles.
     * @param free {@code true} for any pixel, {@code false} for half a tile at a time.
     * @return The parameters.
     */
    List<Integer> move(int handle, double x, double y, boolean free)
    {
        final List<Integer> values;
        switch (kind.shape())
        {
            case WAYPOINTS -> values = movePoint(handle, snap(x, free), snap(y, free));
            case COLUMN -> values = PlacementEdits.with(placed, 2, (int) Math.floor(x));
            case TARGET ->
            {
                values = PlacementEdits.with(placed, 2, (int) Math.floor(height - y));
                values.set(0, Integer.valueOf((int) Math.floor(x)));
            }
            case ENDS -> values = PlacementEdits.with(placed, 2 + handle, toPixels(snap(x, free)));
            default -> values = PlacementEdits.with(placed,
                                                    kind.handle(),
                                                    Math.abs(toPixels(snap(x - getMiddleX(), free))));
        }
        return values;
    }

    /**
     * Get the parameters with a point of the way at another place, the other points staying where they are.
     * 
     * @param index The index of the point.
     * @param x The horizontal place, tiles.
     * @param y The vertical place, tiles.
     * @return The parameters.
     */
    private List<Integer> movePoint(int index, double x, double y)
    {
        final List<Integer> values = PlacementEdits.getParameters(placed);
        final int dx = toPixels(x - places.get(index)[0]);
        final int dy = -toPixels(y - places.get(index)[1]);
        final int first = FIRST_POINT - 1 + index * POINT;
        add(values, first, dx);
        add(values, first + 1, dy);
        if (index + 1 < places.size())
        {
            add(values, first + POINT, -dx);
            add(values, first + POINT + 1, -dy);
        }
        return values;
    }

    /**
     * Draw what the object does, and the handles.
     * 
     * @param pen The pen.
     */
    void draw(LevelPen pen)
    {
        pen.setColor(WAY);
        final double x = getMiddleX();
        final double y = getMiddleY();
        final double distance = getDistance();
        switch (kind.shape())
        {
            case WAYPOINTS -> drawPoints(pen);
            case COLUMN, TARGET -> pen.line(x, y, places.get(0)[0], places.get(0)[1]);
            case RANGE -> pen.line(x - distance, y, x + distance, y);
            case RIGHT -> pen.line(x, y, x + distance, y);
            case LEFT -> pen.line(x - distance, y, x, y);
            case REACH -> drawReach(pen, x, y, distance);
            case ENDS -> pen.line(places.get(0)[0], y, places.get(1)[0], y);
            default -> drawMachine(pen, x, y);
        }
        pen.setColor(HANDLE);
        for (int i = 0; i < places.size(); i++)
        {
            pen.circle(places.get(i)[0], places.get(i)[1], RADIUS);
            pen.circle(places.get(i)[0], places.get(i)[1], RADIUS * HALF);
        }
    }

    /**
     * Draw what an object without a point to move does.
     * 
     * @param pen The pen.
     * @param x The middle of the object.
     * @param y The middle of the object.
     */
    private void drawMachine(LevelPen pen, double x, double y)
    {
        switch (kind.shape())
        {
            case MOVES -> drawMoves(pen);
            case CHAIN -> pen.circle(x, y, Scale.toMeters((double) placed.getParam(2) * placed.getParam(FIRST_MOVE)));
            case SWING -> drawSwing(pen);
            case FOUNTAIN -> pen.rectangle(placed.getX(),
                                           placed.getTop(),
                                           placed.getWidth(),
                                           PIECE * placed.getParam(FIRST_MOVE));
            default ->
            {
                // Nothing to draw
            }
        }
    }

    /**
     * Draw the distance to the hero.
     * 
     * @param pen The pen.
     * @param x The middle of the object.
     * @param y The middle of the object.
     * @param distance The distance, tiles.
     */
    private static void drawReach(LevelPen pen, double x, double y, double distance)
    {
        pen.line(x - distance, y, x + distance, y);
        pen.line(x - distance, y - 1.0, x - distance, y + 1.0);
        pen.line(x + distance, y - 1.0, x + distance, y + 1.0);
    }

    /**
     * Draw the way of a platform.
     * 
     * @param pen The pen.
     */
    private void drawPoints(LevelPen pen)
    {
        double x = getMiddleX();
        double y = getMiddleY();
        for (int i = 0; i < places.size(); i++)
        {
            final double[] next = places.get(i);
            pen.line(x, y, next[0], next[1]);
            pen.text(String.valueOf(i + 1), next[0] + RADIUS, next[1] + RADIUS);
            x = next[0];
            y = next[1];
        }
    }

    /**
     * Draw the way of a crawler.
     * 
     * @param pen The pen.
     */
    private void drawMoves(LevelPen pen)
    {
        double x = getMiddleX();
        double y = getMiddleY();
        final double speed = placed.getParam(1) / WHOLE_SPEED;
        int way = Math.floorMod(placed.getParam(2), WAYS);
        for (int i = 0; i < kind.parameters().getGroups(placed.getParamCount()); i++)
        {
            final double length = Scale.toMeters(placed.getParam(FIRST_MOVE + 2 * i) * speed);
            final double signed = way < 2 ? length : -length;
            final boolean level = way % 2 == 0;
            final double nextX = level ? x + signed : x;
            final double nextY = level ? y : y - signed;
            pen.line(x, y, nextX, nextY);
            pen.circle(nextX, nextY, RADIUS * HALF);
            way = Math.floorMod(way + placed.getParam(FIRST_MOVE + 2 * i + 1), WAYS);
            x = nextX;
            y = nextY;
        }
    }

    /**
     * Draw the chain of a swinging platform: its circle and its start.
     * 
     * @param pen The pen.
     */
    private void drawSwing(LevelPen pen)
    {
        final double x = getMiddleX();
        final double y = getMiddleY();
        final double length = Scale.toMeters((double) placed.getParam(4) * placed.getParam(6));
        final double angle = placed.getParam(1) * 2.0 * Math.PI / TURN;
        pen.circle(x, y, length);
        pen.line(x, y, x + length * Math.cos(angle), y - length * Math.sin(angle));
    }

    /**
     * Get the points of a platform, where its middle goes.
     * 
     * @return The places, tiles.
     */
    private List<double[]> getPoints()
    {
        final List<double[]> points = new ArrayList<>();
        double x = getMiddleX();
        double y = getMiddleY();
        for (int i = 0; i < kind.parameters().getGroups(placed.getParamCount()); i++)
        {
            x += Scale.toMeters(placed.getParam(FIRST_POINT + i * POINT));
            y -= Scale.toMeters(placed.getParam(FIRST_POINT + i * POINT + 1));
            points.add(place(x, y));
        }
        return points;
    }

    /**
     * Get the distance drawn.
     * 
     * @return The distance, tiles; 0 without one.
     */
    private double getDistance()
    {
        return kind.handle() > 0 ? Scale.toMeters(placed.getParam(kind.handle())) : 0.0;
    }

    /**
     * Get the middle of the area.
     * 
     * @return The horizontal place, tiles.
     */
    private double getMiddleX()
    {
        return placed.getX() + placed.getWidth() * HALF;
    }

    /**
     * Get the middle of the area.
     * 
     * @return The vertical place, tiles.
     */
    private double getMiddleY()
    {
        return placed.getY() + placed.getHeight() * HALF;
    }

    /**
     * Keep half a tile at a time.
     * 
     * @param value The value, tiles.
     * @param free {@code true} to keep the value.
     * @return The value.
     */
    private static double snap(double value, boolean free)
    {
        return free ? value : Math.round(value / HALF) * HALF;
    }

    /**
     * Convert tiles to pixels.
     * 
     * @param tiles The tiles.
     * @return The pixels, the nearest.
     */
    private static int toPixels(double tiles)
    {
        return (int) Math.round(Scale.toPixels(tiles));
    }

    /**
     * Add to a value.
     * 
     * @param values The values.
     * @param index The index of the value.
     * @param more What is added.
     */
    private static void add(List<Integer> values, int index, int more)
    {
        values.set(index, Integer.valueOf(values.get(index).intValue() + more));
    }

    /**
     * Create a place.
     * 
     * @param x The horizontal place, tiles.
     * @param y The vertical place, tiles.
     * @return The place.
     */
    private static double[] place(double x, double y)
    {
        return new double[]
        {
            x, y
        };
    }
}
