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
package com.b3dgs.lionheart.convert.arena;

import java.io.IOException;

import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.ShotParams;
import com.b3dgs.lionheart.actor.pickup.Pickup;
import com.b3dgs.lionheart.actor.shooter.Shot;
import com.b3dgs.lionheart.convert.level.Placement;

/**
 * The objects of the waves of the old remake as records of the actors of world 1 (docs/remake/battle.md, "Actors"): the
 * enemies of the set {@value #SET} of the original, and two of the set of its boss with their own numbers.
 * 
 * <p>
 * The places of the old remake are read as those of its other files (docs/remake/underworld.md, "Units"): a picture of
 * {@code w} x {@code h} pixels at {@code tx}, {@code ty} has its middle at {@code 16 tx + 16 - w / 2} and its feet at
 * {@code 16 ty + 16 - h}, y upwards; a speed is 2 pixels per step for 1.
 * </p>
 */
final class WaveRecords
{
    /** The set of the types of the stages of the swamp. */
    static final String SET = "1_x";
    /** Number of the heavy walker in the set. */
    static final int WALKER = 3;
    /** Number of the small potion in the set. */
    static final int POTION = 5;
    /** Number of the wasp in the set. */
    static final int WASP = 23;
    /** Number of the jumping shooter in the set. */
    static final int SHOOTER = 25;
    /** Number of the straight flyer in the set. */
    static final int FLYER = 30;
    /** Number given to the egg, after those of the set. */
    static final int EGG = 36;
    /** Number given to the hatchling, after those of the set. */
    static final int HATCHLING = 37;

    /** Pixels of a tile. */
    private static final int TILE = 16;
    /** Size of the picture of a small object. */
    private static final int SMALL = 16;
    /** Size of the picture of a flyer. */
    private static final int MEDIUM = 32;
    /** Size of the picture of a walker or a shooter. */
    private static final int LARGE = 48;
    /** Size of the picture of the shooter in the old remake. */
    private static final int SHOOTER_OLD = 64;
    /** Speed of a walker for a speed of 1 in the old remake, hundredths of pixel per step. */
    private static final double WALK = 200.0;
    /** Hit points of a walker: two strokes of the first sword, as in the old remake. */
    private static final int WALKER_HITS = 15;
    /** Speed of a flyer for a speed of 1 in the old remake, sixteenths of pixel per step. */
    private static final double FLY = 32.0;
    /** Distance of the target of a flyer, which it never reaches, tiles. */
    private static final double FAR = 200.0;
    /** Distance of the hero at which a flyer starts, pixels: at once, then it never turns. */
    private static final int AT_ONCE = 9999;
    /** Homing strength of a wasp, that of most nests. */
    private static final int WASP_STRENGTH = 3;
    /** Highest speed of a wasp, that of the nests, hundredths of pixel per step. */
    private static final int WASP_SPEED = 100;
    /** Parameters of the shooter: those of 1_1 and 1_3, walk, hit points, distance, shots, pauses. */
    private static final int[] SHOOTER_PARAMS =
    {
        100, 15, 160, 100, 200, 50
    };
    /** Rows of the bottom of the picture of a flyer that comes from the top, at least. */
    private static final int FROM_TOP = 31;

    /** Width of the map, pixels. */
    private final int width;
    /** Height of the map, pixels. */
    private final int height;
    /** Left and right of the flat ground, pixels. */
    private final int[] floor;
    /** Number of the last record given. */
    private int count;

    /**
     * Create the records of an arena.
     * 
     * @param width The width of the map, pixels.
     * @param height The height of the map, pixels.
     * @param floor The left and the right of its flat ground, pixels.
     * @param before The number of the last record of the level: a record of a wave never has the number of one of the
     *            level, which its removal would create again.
     */
    WaveRecords(int width, int height, int[] floor, int before)
    {
        super();

        this.width = width;
        this.height = height;
        this.floor = floor.clone();
        count = before;
    }

    /**
     * Get the record of an object, numbered after the one before.
     * 
     * @param entity The object.
     * @return Its record.
     * @throws IOException If its kind has no actor.
     */
    Placement get(OldWaves.Entity entity) throws IOException
    {
        count++;
        return switch (entity.kind())
        {
            case "Dino" -> getWalker(entity);
            case "Bee" -> getFlyer(entity);
            case "FlyTrack" -> getWasp(entity);
            case "Egg" -> getDrop(entity, EGG, 0);
            case "PotionLittle" -> getDrop(entity, POTION, Pickup.FALLS);
            case "Grasshopper" -> getShooter(entity);
            default -> throw new IOException(OldWaves.FILE + ": no actor for " + entity.kind());
        };
    }

    /**
     * Get the middle of an object.
     * 
     * @param entity The object.
     * @param size The size of its picture in the old remake.
     * @return The x, pixels.
     */
    private static int getMiddle(OldWaves.Entity entity, int size)
    {
        return (int) Math.round(entity.tx() * TILE) + TILE - size / 2;
    }

    /**
     * Get the feet of an object.
     * 
     * @param entity The object.
     * @param size The size of its picture in the old remake.
     * @return The y, pixels downwards from the top of the map.
     */
    private int getFeet(OldWaves.Entity entity, int size)
    {
        return height - ((int) Math.round(entity.ty() * TILE) + TILE - size);
    }

    /**
     * Create a record.
     * 
     * @param enemy The number of the object.
     * @param size The size of its picture.
     * @param middle The middle of its picture, pixels.
     * @param feet The bottom of its picture, pixels downwards.
     * @param flags The flags.
     * @param params The parameters.
     * @return The record.
     */
    private Placement create(int enemy, int size, int middle, int feet, int flags, int... params)
    {
        final int x = middle - size / 2;
        return new Placement(count, enemy, x, feet - size, x + size, feet, 0, 0, flags, params);
    }

    /**
     * Get the heavy walker of a walker: on the ground of the edge, its middle over the map, so that it finds the
     * ground.
     * 
     * @param entity The walker.
     * @return The record.
     */
    private Placement getWalker(OldWaves.Entity entity)
    {
        final int middle = Math.clamp(getMiddle(entity, LARGE), TILE / 2, width - TILE - TILE / 2);
        return create(WALKER,
                      LARGE,
                      middle,
                      getFeet(entity, LARGE),
                      0,
                      (int) Math.round(Math.abs(entity.sh()) * WALK),
                      entity.sh() > 0.0 ? 1 : 0,
                      WALKER_HITS);
    }

    /**
     * Get the straight flyer of a flyer: it starts out of the map, at the side it comes from, and leaves it at the
     * other one.
     * 
     * @param entity The flyer.
     * @return The record.
     */
    private Placement getFlyer(OldWaves.Entity entity)
    {
        int middle = getMiddle(entity, MEDIUM);
        int feet = getFeet(entity, MEDIUM);
        if (entity.ty() > FROM_TOP)
        {
            feet = Math.min(feet, 0);
        }
        else if (entity.sh() > 0.0)
        {
            middle = Math.min(middle, -MEDIUM / 2);
        }
        else
        {
            middle = Math.max(middle, width + MEDIUM / 2);
        }
        final double speed = Math.hypot(entity.sh(), entity.sv());
        final double toX = (middle - MEDIUM / 2.0) / TILE + entity.sh() / speed * FAR;
        final double toY = (feet - MEDIUM) / (double) TILE - entity.sv() / speed * FAR;
        return create(FLYER,
                      MEDIUM,
                      middle,
                      feet,
                      0,
                      (int) Math.round(toX),
                      (int) Math.round(toY),
                      (int) Math.round(speed * FLY),
                      AT_ONCE);
    }

    /**
     * Get the wasp of a fly that hunts the hero: the one of the nests, through the walls, that a stroke destroys.
     * 
     * @param entity The fly.
     * @return The record.
     */
    private Placement getWasp(OldWaves.Entity entity)
    {
        return create(WASP,
                      SMALL,
                      getMiddle(entity, SMALL),
                      getFeet(entity, SMALL),
                      Placed.FORE_ENEMY | ShotParams.DESTRUCTIBLE | Shot.THROUGH_WALLS,
                      ShotParams.of(0, 0, WASP_STRENGTH, WASP_SPEED));
    }

    /**
     * Get what falls from the top of the map: its picture just over it.
     * 
     * @param entity The object.
     * @param enemy The number of its object.
     * @param flags The flags.
     * @return The record.
     */
    private Placement getDrop(OldWaves.Entity entity, int enemy, int flags)
    {
        return create(enemy, SMALL, getMiddle(entity, SMALL), Math.min(0, getFeet(entity, SMALL)), flags);
    }

    /**
     * Get the jumping shooter of a shooter: it falls from over the map to the flat ground, as it jumps again and again
     * on a slope and would leave the arena.
     * 
     * @param entity The shooter.
     * @return The record.
     */
    private Placement getShooter(OldWaves.Entity entity)
    {
        return create(SHOOTER,
                      LARGE,
                      Math.clamp(getMiddle(entity, SHOOTER_OLD), floor[0] + LARGE, floor[1] - LARGE * 2),
                      Math.min(0, getFeet(entity, SHOOTER_OLD)),
                      0,
                      SHOOTER_PARAMS);
    }
}
