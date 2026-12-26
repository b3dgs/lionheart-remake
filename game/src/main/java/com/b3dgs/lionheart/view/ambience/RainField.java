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

import java.util.Arrays;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.physics.TileSides;
import com.b3dgs.lionengine.tilemap.TileCollision;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionengine.tilemap.Tileset;
import com.b3dgs.lionheart.core.Scale;

/**
 * The drops of a depth of the rain. Those at the depth of the level end on its ground and on its water, and are not
 * seen under a roof.
 */
final class RainField extends DriftField
{
    /** The drops of the background. */
    static final Depth FAR = new Depth(0.6, 5.0, 0.6, 7, 0.35, false);
    /** The drops at the depth of the tiles. */
    static final Depth NEAR = new Depth(1.0, 7.5, 1.0, 11, 0.45, true);
    /** Number of pictures of a splash. */
    static final int SPLASHES = 3;
    /** Steps of a picture of a splash. */
    private static final int SPLASH_STEPS = 3;
    /** Splashes held at once. */
    private static final int SPLASH_COUNT = 48;
    /** Tiles above a drop that comes where a ground is a roof for it: more than a view. */
    private static final int ROOF = 18;
    /** Largest part added to the speed of a drop. */
    private static final double SPREAD = 0.25;

    /** The depth. */
    private final Depth look;
    /** The source of the drops. */
    private final RandomSource random;
    /** The speed of each drop, a part of the one of the depth. */
    private final double[] vigour;
    /** {@code true} for a drop that falls, not one that ended or that waits. */
    private final boolean[] shown;
    /** The columns of the splashes in the air. */
    private final double[] splashX = new double[SPLASH_COUNT];
    /** The lines of the splashes in the air. */
    private final double[] splashY = new double[SPLASH_COUNT];
    /** The steps since each splash. */
    private final int[] splashSteps = new int[SPLASH_COUNT];
    /** The next splash. */
    private int splash;

    /**
     * Create the drops of a depth.
     * 
     * @param setup What the ambience is drawn from.
     * @param density The drops by square meter.
     * @param look The depth.
     * @param random The source of the drops.
     */
    RainField(AmbienceSetup setup, double density, Depth look, RandomSource random)
    {
        super(setup, density, look.depth(), random);

        this.look = look;
        this.random = random;
        vigour = new double[getCount()];
        shown = new boolean[getCount()];
        Arrays.fill(splashSteps, SPLASHES * SPLASH_STEPS);
    }

    @Override
    protected void enter(Air air, int index)
    {
        vigour[index] = 1.0 + random.nextDouble(0.0, SPREAD);
        final boolean covered = look.lands() && isSheltered(air, getX(index), getY(index));
        shown[index] = random.nextDouble() < air.getStrength() && !covered;
    }

    @Override
    protected void move(Air air, int index)
    {
        move(index, air.getWind() * look.wind() * vigour[index], look.fall() * vigour[index]);
        if (look.lands() && shown[index])
        {
            final double ground = Math.min(air.getSurface(), getGround(air, getX(index), getY(index)));
            if (getY(index) >= ground)
            {
                shown[index] = false;
                splashX[splash] = getX(index);
                splashY[splash] = ground;
                splashSteps[splash] = 0;
                splash = (splash + 1) % SPLASH_COUNT;
            }
        }
    }

    /**
     * Get the ground in the tile of a place.
     * 
     * @param air The air.
     * @param x The column in the air.
     * @param y The line in the air, y downwards.
     * @return The line of the ground in the air, {@link Double#POSITIVE_INFINITY} without ground in the tile.
     */
    private static double getGround(Air air, double x, double y)
    {
        final TileMap map = air.getMap();
        final double column = Scale.toMeters(air.getLevelX(x));
        final int tx = (int) Math.floor(column);
        final int ty = (int) Math.floor(Scale.toMeters(air.getLevelY(y)));
        if (!isGround(map, tx, ty))
        {
            return Double.POSITIVE_INFINITY;
        }
        final Tileset tileset = map.getTileset();
        final int tile = map.get(tx, ty);
        double height = 1.0;
        if (tileset.getCollision(tile) == TileCollision.SLOPE)
        {
            height = Scale.interpolate(tileset.getSlopeLeft(tile), tileset.getSlopeRight(tile), column - tx);
        }
        return y + air.getLevelY(y) - Scale.toPixels(ty + height);
    }

    /**
     * Tell if a tile has a ground.
     * 
     * @param map The tiles.
     * @param tx The column of the tile.
     * @param ty The row of the tile, from the bottom.
     * @return {@code true} if something can stand on it.
     */
    private static boolean isGround(TileMap map, int tx, int ty)
    {
        final boolean inside = Math.clamp(tx, 0, map.getWidth() - 1) == tx
                               && Math.clamp(ty, 0, map.getHeight() - 1) == ty;
        if (!inside || map.isEmpty(tx, ty))
        {
            return false;
        }
        final Tileset tileset = map.getTileset();
        final int tile = map.get(tx, ty);
        final boolean flat = (tileset.getSides(tile) & TileSides.TOP) != 0;
        return flat || tileset.getCollision(tile) != TileCollision.EMPTY;
    }

    /**
     * Tell if a place is under the water or a roof: in a tile of the ground, or under one of the {@value #ROOF} next
     * ones upwards.
     * 
     * @param air The air.
     * @param x The column in the air.
     * @param y The line in the air, y downwards.
     * @return {@code true} if it is.
     */
    private static boolean isSheltered(Air air, double x, double y)
    {
        final int tx = (int) Math.floor(Scale.toMeters(air.getLevelX(x)));
        final int ty = (int) Math.floor(Scale.toMeters(air.getLevelY(y)));
        boolean sheltered = y >= air.getSurface();
        for (int i = 0; i <= ROOF && !sheltered; i++)
        {
            sheltered = isGround(air.getMap(), tx, ty + i);
        }
        return sheltered;
    }

    /**
     * Go one step further in the splashes.
     */
    void stepSplashes()
    {
        for (int i = 0; i < SPLASH_COUNT; i++)
        {
            if (splashSteps[i] < SPLASHES * SPLASH_STEPS)
            {
                splashSteps[i]++;
            }
        }
    }

    /**
     * Get the number of splashes held.
     * 
     * @return The number, ended or not.
     */
    int getSplashCount()
    {
        return SPLASH_COUNT;
    }

    /**
     * Get the picture of a splash.
     * 
     * @param index The index of the splash.
     * @return The index of the picture, {@value #SPLASHES} for one that ended.
     */
    int getSplashPicture(int index)
    {
        return splashSteps[index] / SPLASH_STEPS;
    }

    /**
     * Get the column where a splash is drawn.
     * 
     * @param air The air.
     * @param index The index of the splash.
     * @return The column, pixels from the left of the drawing.
     */
    double getSplashX(Air air, int index)
    {
        return air.getDrawnX(splashX[index], look.depth());
    }

    /**
     * Get the line where a splash is drawn.
     * 
     * @param air The air.
     * @param index The index of the splash.
     * @return The line, pixels from the top of the view.
     */
    double getSplashY(Air air, int index)
    {
        return air.getDrawnY(splashY[index], look.depth());
    }

    /**
     * Get the lean of the drops with the wind.
     * 
     * @param air The air.
     * @return The columns to the right for a line downwards.
     */
    double getLean(Air air)
    {
        return air.getWind() * look.wind() / look.fall();
    }

    /**
     * Tell if a drop is seen.
     * 
     * @param index The index of the drop.
     * @return {@code true} if it falls.
     */
    boolean isShown(int index)
    {
        return shown[index];
    }

    /**
     * Get the depth.
     * 
     * @return How its drops look.
     */
    Depth getLook()
    {
        return look;
    }

    /**
     * How the drops of a depth look.
     * 
     * @param depth The part of the way of the camera that they follow.
     * @param fall The speed of a slow drop, pixels by step.
     * @param wind The part of the wind that carries them.
     * @param length Their length, pixels.
     * @param opacity Their opacity.
     * @param lands {@code true} if they end on the ground of the level.
     */
    record Depth(double depth, double fall, double wind, int length, double opacity, boolean lands)
    {
        // Values only
    }
}
