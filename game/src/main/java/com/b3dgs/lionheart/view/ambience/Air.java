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
package com.b3dgs.lionheart.view.ambience;

import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.core.Scale;

/**
 * The air of a view, where its ambience floats: the place of the middle of the view in it, in pixels, y downwards, the
 * wind and the strength of the ambience now.
 * 
 * <p>
 * The air follows the level, so the ambience stays in the world while the camera moves, each depth by its own part of
 * the way. It is not the level: when the camera jumps by more than {@value #CUT} pixels in a step, as at a restart, at
 * the map of a boss part or in the next stage of a passage, the air goes on as if it had not moved.
 * </p>
 */
final class Air
{
    /** Largest way of a camera that follows the play in a step, pixels: more is a cut. */
    static final int CUT = 48;
    /** Lines from the top of the waves to the surface of the water: the middle of the waves. */
    private static final int SURFACE_LINE = 8;

    /** The tiles of the stage. */
    private TileMap map;
    /** The places of the stage from which the ambience comes. */
    private Places places;
    /** The middle of the view in the air at the end of the step. */
    private double x;
    /** The middle of the view in the air at the end of the step, y downwards. */
    private double y;
    /** The middle of the view in the level at the end of the step. */
    private double levelX;
    /** The middle of the view in the level at the end of the step, y downwards from its bottom. */
    private double levelY;
    /** The middle of the view in the air, where it is drawn. */
    private double shownX;
    /** The middle of the view in the air, where it is drawn, y downwards. */
    private double shownY;
    /** The width of the view. */
    private int width;
    /** The height of the view. */
    private int height;
    /** The columns drawn left of the view. */
    private int guardLeft;
    /** The columns drawn right of the view. */
    private int guardRight;
    /** The part of the step drawn. */
    private double alpha = 1.0;
    /** The line palette of the tiles of the view. */
    private int palette;
    /** The surface of the water in the air at the depth of the level, y downwards. */
    private double surface = Double.POSITIVE_INFINITY;
    /** The speed of the wind, pixels by step, positive to the right. */
    private double wind;
    /** The strength of the ambience, from 0 to 1. */
    private double strength = 1.0;
    /** The part of the ambience shown while another theme comes or goes, from 0 to 1. */
    private double part = 1.0;
    /** The number of times that the level changed under the air. */
    private int cuts;
    /** {@code true} once the view was placed. */
    private boolean placed;

    /**
     * Create the air, the view not placed yet.
     * 
     * @param setup What the ambience is drawn from.
     */
    Air(AmbienceSetup setup)
    {
        super();

        enter(setup);
    }

    /**
     * Go on over the tiles of another stage.
     * 
     * @param setup What the ambience is drawn from there.
     */
    void enter(AmbienceSetup setup)
    {
        map = setup.map();
        places = setup.places();
        cuts++;
    }

    /**
     * Follow the view to the end of a step.
     * 
     * @param view The view.
     * @param water The top of the waves, pixels of the level from its bottom, y upwards;
     *            {@link Double#NEGATIVE_INFINITY} without water.
     */
    void follow(AmbienceView view, double water)
    {
        resize(view);
        final double nextX = view.getPixelLeft(1.0) + width / 2.0;
        final double nextY = height / 2.0 - view.getPixelTop(1.0);
        if (!placed)
        {
            x = nextX;
            y = nextY;
            placed = true;
        }
        else if (isNear(nextX - levelX, nextY - levelY))
        {
            x += nextX - levelX;
            y += nextY - levelY;
        }
        else
        {
            cuts++;
        }
        levelX = nextX;
        levelY = nextY;
        surface = y - levelY - water + SURFACE_LINE;
        shownX = x;
        shownY = y;
    }

    /**
     * Set the place where the view is drawn.
     * 
     * @param view The view.
     * @param time The part of the step drawn, from 0 to 1.
     * @param tiles The line palette of the tiles of the view.
     */
    void show(AmbienceView view, double time, int tiles)
    {
        resize(view);
        alpha = time;
        palette = tiles;
        final double backX = view.getPixelLeft(time) + width / 2.0 - levelX;
        final double backY = height / 2.0 - view.getPixelTop(time) - levelY;
        final boolean near = isNear(backX, backY);
        shownX = near ? x + backX : x;
        shownY = near ? y + backY : y;
    }

    /**
     * Take the size of the view.
     * 
     * @param view The view.
     */
    private void resize(AmbienceView view)
    {
        width = view.getWidth();
        height = view.getHeight();
        guardLeft = view.getGuardLeft();
        guardRight = view.getGuardRight();
    }

    /**
     * Tell if a move is one of the camera that follows the play.
     * 
     * @param moveX The move, pixels.
     * @param moveY The move, pixels.
     * @return {@code false} for a cut.
     */
    private static boolean isNear(double moveX, double moveY)
    {
        return Math.abs(moveX) <= CUT && Math.abs(moveY) <= CUT;
    }

    /**
     * Set the wind and the strength of the ambience.
     * 
     * @param metersPerSecond The speed of the wind, positive to the right.
     * @param now The strength, from 0 to 1.
     */
    void blow(double metersPerSecond, double now)
    {
        wind = Scale.toPixels(metersPerSecond) * Scale.STEP_SECONDS;
        strength = now;
    }

    /**
     * Set the part of the ambience shown while another theme comes or goes.
     * 
     * @param shown The part, from 0 to 1.
     */
    void setPart(double shown)
    {
        part = shown;
    }

    /**
     * Get the tiles of the stage.
     * 
     * @return The tiles.
     */
    TileMap getMap()
    {
        return map;
    }

    /**
     * Get the places of the stage from which the ambience comes.
     * 
     * @return The ceilings of the drops, the trees of the leaves or the grounds under the fireflies, none for the other
     *         kinds.
     */
    Places getPlaces()
    {
        return places;
    }

    /**
     * Get the number of times that the level changed under the air: a jump of the camera or another map. A place
     * that was in the open before may be in a wall or under the water since.
     * 
     * @return The number, only to be compared with the one of another step.
     */
    int getCuts()
    {
        return cuts;
    }

    /**
     * Get the middle of the view at the end of the step.
     * 
     * @return The column of the air at the depth of the level.
     */
    double getX()
    {
        return x;
    }

    /**
     * Get the middle of the view at the end of the step.
     * 
     * @return The line of the air at the depth of the level, y downwards.
     */
    double getY()
    {
        return y;
    }

    /**
     * Get the column of the level of a column of the air at the depth of the level.
     * 
     * @param column The column of the air.
     * @return The column, pixels from the left of the level.
     */
    double getLevelX(double column)
    {
        return column - x + levelX;
    }

    /**
     * Get the line of the level of a line of the air at the depth of the level.
     * 
     * @param line The line of the air, y downwards.
     * @return The line, pixels from the bottom of the level, y upwards.
     */
    double getLevelY(double line)
    {
        return y - levelY - line;
    }

    /**
     * Get the place in the view, at the end of the step, of a column of the air at the depth of the level.
     * 
     * @param column The column of the air.
     * @return 0 in the middle of the view, -1 at its left, 1 at its right, more outside.
     */
    double getSideX(double column)
    {
        return (column - x) * 2.0 / width;
    }

    /**
     * Get the place in the view, at the end of the step, of a line of the air at the depth of the level.
     * 
     * @param line The line of the air, y downwards.
     * @return 0 in the middle of the view, -1 at its bottom, 1 at its top, more outside.
     */
    double getSideY(double line)
    {
        return (y - line) * 2.0 / height;
    }

    /**
     * Get the column of the drawing of a column of the air.
     * 
     * @param column The column of the air.
     * @param depth The part of the way of the camera that the depth follows, 1 with the level.
     * @return The column, pixels from the left of the drawing.
     */
    double getDrawnX(double column, double depth)
    {
        return column - shownX * depth + width / 2.0 + guardLeft;
    }

    /**
     * Get the line of the drawing of a line of the air.
     * 
     * @param line The line of the air, y downwards.
     * @param depth The part of the way of the camera that the depth follows, 1 with the level.
     * @return The line, pixels from the top of the view.
     */
    double getDrawnY(double line, double depth)
    {
        return line - shownY * depth + height / 2.0;
    }

    /**
     * Get the width of the drawing.
     * 
     * @return The width of the view with its guard columns, pixels.
     */
    int getDrawnWidth()
    {
        return width + guardLeft + guardRight;
    }

    /**
     * Get the left of the drawing in the air at the end of the step.
     * 
     * @return The column of the air at the depth of the level.
     */
    double getLeft()
    {
        return x - width / 2.0 - guardLeft;
    }

    /**
     * Get the height of the view.
     * 
     * @return The height, pixels.
     */
    int getHeight()
    {
        return height;
    }

    /**
     * Get the part of the step drawn.
     * 
     * @return The part, from 0 to 1.
     */
    double getAlpha()
    {
        return alpha;
    }

    /**
     * Get the line palette of the tiles of the view: the colours of the registers by line of the screen, those of the
     * tiles beside what is drawn.
     * 
     * @return The handle, for {@link TilePictures}.
     */
    int getPalette()
    {
        return palette;
    }

    /**
     * Get the surface of the water.
     * 
     * @return The line of the air at the depth of the level, y downwards, {@link Double#POSITIVE_INFINITY} without
     *         water.
     */
    double getSurface()
    {
        return surface;
    }

    /**
     * Get the wind.
     * 
     * @return The speed, pixels by step, positive to the right.
     */
    double getWind()
    {
        return wind;
    }

    /**
     * Get the strength of the ambience.
     * 
     * @return The strength, from 0 to 1.
     */
    double getStrength()
    {
        return strength;
    }

    /**
     * Get the part of the ambience shown while another theme comes or goes.
     * 
     * @return The part, from 0 to 1.
     */
    double getPart()
    {
        return part;
    }
}
