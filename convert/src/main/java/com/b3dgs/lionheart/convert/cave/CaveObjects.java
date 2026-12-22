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
package com.b3dgs.lionheart.convert.cave;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionheart.convert.level.Ground;
import com.b3dgs.lionheart.convert.level.OriginalMap;
import com.b3dgs.lionheart.convert.level.Placement;

/**
 * The objects of the third cave: each object of the old remake ({@link CavePlaces}) becomes a record of the set of
 * objects of world 2, of the kind that is the same object, with the parameters that mean the same
 * (docs/remake/third-cave.md, "Objects"; docs/reference/specs/objects-swamp-tower.md, "Type 27" and "Type 28").
 * 
 * <p>
 * As in the maps of the original, the cells of the ceiling that a spider walks under get a floor: the search of a
 * spider on the ceiling only finds these.
 * </p>
 */
final class CaveObjects
{
    /** Index of the small spider in the set {@code 2_x}, type 27. */
    static final int SPIDER = 0;
    /** Index of the big spider, type 28. */
    static final int BIG_SPIDER = 3;
    /** Index of the small potion, type 38. */
    static final int SMALL_POTION = 6;
    /** Index of the big potion, type 39. */
    static final int BIG_POTION = 7;
    /** Index of the revive point, type 12. */
    static final int REVIVE = 8;
    /** Index of the crystal, type 5. */
    static final int CRYSTAL = 10;
    /** Index of the extra life, type 40. */
    static final int LIFE = 11;
    /** Flag of a record removed later: {@code SMALL_WINDOW}. */
    static final int SMALL_WINDOW = 0x4000;
    /** Flag of a record removed much later: {@code LARGE_WINDOW}, the guard of the exit in 2_2. */
    static final int LARGE_WINDOW = 0x2000;
    /** Flag of a small spider that starts on the ceiling. */
    static final int CEILING = 1;

    /** Name of the big spider in the old remake. */
    private static final String BOSS = "Boss";
    /** Pixels of a tile. */
    private static final int TILE = 16;
    /** Bit of the floor in a ground byte. */
    private static final int FLOOR = 0x20;
    /** Speed of a spider that hunts, 1 pixel per step. */
    private static final int FULL_SPEED = 16;
    /** The walk speed of the old remake, in pixels per step of the same 1/50 second. */
    private static final double WALK_SPEED = 2.0;
    /** Distance at which a spider of the old remake hunts, pixels. */
    private static final int HUNT = 80;
    /** Distance of a spider that never hunts from afar: 0 would make a spider without walk hunt at once. */
    private static final int STILL = 1;
    /** Hit points of a small spider in every record of world 2. */
    private static final int SPIDER_POINTS = 10;
    /** Search of the floor over the place of the old remake, pixels. */
    private static final int STEP_UP = 48;
    /** Width of the area of a big spider. */
    private static final int BIG_WIDTH = 80;
    /** Height of the area of a big spider. */
    private static final int BIG_HEIGHT = 48;
    /** Middle of the big spider from its place in the old remake, pixels: a picture of 96 pixels placed on a tile. */
    private static final int BIG_MIDDLE = -32;
    /** Tiles between the place of the big spider in the old remake and its feet: a picture of 80 pixels on a tile. */
    private static final int BIG_FEET = 4;
    /** Parameters of the big spider of the way, record 2 of 2_2. */
    private static final int[] GUARD =
    {
        150, 70, 220
    };
    /** Parameters of the big spider before the exit, record 118 of 2_2. */
    private static final int[] LAST_GUARD =
    {
        150, 70, 250
    };
    /** Size of the area of a revive point in world 2. */
    private static final int REVIVE_SIZE = 32;
    /** The area of a revive point from the middle of the hero, pixels. */
    private static final int REVIVE_X = -10;
    /** The top of the area of a revive point over the feet of the hero. */
    private static final int REVIVE_Y = 48;
    /** Parameter of the exit of 2_2. */
    private static final int EXIT = -5;

    /** The map. */
    private final OriginalMap map;
    /** The records. */
    private final List<Placement> records = new ArrayList<>();

    /**
     * Convert the objects.
     * 
     * @param source The map of the table.
     * @param places The places of the old remake.
     */
    CaveObjects(OriginalMap source, CavePlaces places)
    {
        super();

        map = new OriginalMap(source.width(),
                              source.height(),
                              source.tiles(),
                              source.flags(),
                              source.grounds().clone());
        for (final CavePlaces.Checkpoint checkpoint : places.checkpoints())
        {
            addRevive(checkpoint);
        }
        final double last = places.entities()
                                  .stream()
                                  .filter(entity -> BOSS.equals(entity.kind()))
                                  .mapToDouble(CavePlaces.Entity::tx)
                                  .max()
                                  .orElse(0.0);
        for (final CavePlaces.Entity entity : places.entities())
        {
            add(entity, last);
        }
    }

    /**
     * Get the map, with the floors of the spiders of the ceiling.
     * 
     * @return The map.
     */
    OriginalMap getMap()
    {
        return map;
    }

    /**
     * Get the records: the start, the checkpoints and the exit, then the objects in the order of the old remake.
     * 
     * @return The records.
     */
    List<Placement> getRecords()
    {
        return List.copyOf(records);
    }

    /**
     * Add a record.
     * 
     * @param enemy The index in the set.
     * @param x The left of the area.
     * @param y The top of the area.
     * @param width The width of the area.
     * @param height The height of the area.
     * @param flags The flags.
     * @param params The parameters.
     */
    // CHECKSTYLE OFF: ParameterNumber
    private void put(int enemy, int x, int y, int width, int height, int flags, int... params)
    // CHECKSTYLE ON: ParameterNumber
    {
        records.add(new Placement(records.size() + 1, enemy, x, y, x + width, y + height, 0, 0, flags, params));
    }

    /**
     * Get the line of the feet of a place, pixels from the top of the map.
     * 
     * @param ty The y of the place, tiles from the bottom.
     * @return The line.
     */
    private int getFeet(double ty)
    {
        return (int) ((map.height() - ty) * TILE);
    }

    /**
     * Add the start, a checkpoint or the exit.
     * 
     * @param checkpoint The checkpoint of the old remake.
     */
    private void addRevive(CavePlaces.Checkpoint checkpoint)
    {
        final int param;
        if (records.isEmpty())
        {
            param = Placement.START;
        }
        else
        {
            param = checkpoint.next() ? EXIT : 0;
        }
        put(REVIVE,
            (int) (checkpoint.tx() * TILE) + REVIVE_X,
            getFeet(checkpoint.ty()) - REVIVE_Y,
            REVIVE_SIZE,
            REVIVE_SIZE,
            param == Placement.START ? SMALL_WINDOW : 0,
            param);
    }

    /**
     * Add an object.
     * 
     * @param entity The object of the old remake.
     * @param last The x of the last big spider, the guard of the exit.
     */
    private void add(CavePlaces.Entity entity, double last)
    {
        switch (entity.kind())
        {
            case "Spider1" -> addSpider(entity);
            case BOSS -> addBigSpider(entity, Double.compare(entity.tx(), last) == 0);
            case "Talisment" -> addPickup(CRYSTAL, entity, 1);
            case "PotionLittle" -> addPickup(SMALL_POTION, entity, 1);
            case "Life" -> addPickup(LIFE, entity, 1);
            case "PotionBig" -> addPickup(BIG_POTION, entity, 2);
            default -> throw new IllegalArgumentException("Unknown object " + entity.kind());
        }
    }

    /**
     * Add a pickup.
     * 
     * @param enemy The index in the set.
     * @param entity The object of the old remake.
     * @param rows Its height in tiles: its top is in the row of its place.
     */
    private void addPickup(int enemy, CavePlaces.Entity entity, int rows)
    {
        put(enemy, (int) (entity.tx() * TILE), getFeet(entity.ty()) - TILE, TILE, rows * TILE, 0, 0);
    }

    /**
     * Add a small spider. Its walk of the old remake goes from its place to the left and back: the record starts at the
     * middle of this walk, as its parameter 3 is the half of it.
     * 
     * @param entity The object of the old remake.
     */
    private void addSpider(CavePlaces.Entity entity)
    {
        final int left = (int) (entity.tx() * TILE);
        final int feet = getFeet(entity.ty());
        final CavePlaces.Patrol patrol = entity.patrol();
        if (patrol == null)
        {
            put(SPIDER,
                left,
                feet - TILE,
                TILE,
                TILE,
                SMALL_WINDOW,
                FULL_SPEED,
                entity.follow() ? HUNT : STILL,
                0,
                SPIDER_POINTS);
        }
        else
        {
            final int half = patrol.amplitude() / 2;
            final int x = left - half + patrol.offset();
            final int speed = (int) Math.round(Math.abs(patrol.speed()) * WALK_SPEED * FULL_SPEED);
            final boolean ceiling = isUnderCeiling(left / TILE, feet / TILE - 1);
            if (ceiling)
            {
                addCeiling(x + TILE / 2 - half, x + TILE / 2 + half, feet / TILE - 2);
            }
            put(SPIDER,
                x,
                (ceiling ? feet : findFloor(x + TILE / 2, feet)) - TILE,
                TILE,
                TILE,
                SMALL_WINDOW | (ceiling ? CEILING : 0),
                speed,
                0,
                half,
                SPIDER_POINTS);
        }
    }

    /**
     * Add a big spider, on the floor.
     * 
     * @param entity The object of the old remake.
     * @param guard {@code true} for the one before the exit.
     */
    private void addBigSpider(CavePlaces.Entity entity, boolean guard)
    {
        final int middle = (int) (entity.tx() * TILE) + BIG_MIDDLE;
        put(BIG_SPIDER,
            middle - BIG_WIDTH / 2,
            findFloor(middle, getFeet(entity.ty() - BIG_FEET)) - BIG_HEIGHT,
            BIG_WIDTH,
            BIG_HEIGHT,
            guard ? LARGE_WINDOW : SMALL_WINDOW,
            guard ? LAST_GUARD : GUARD);
    }

    /**
     * Tell if a cell is under a ceiling, without floor under it.
     * 
     * @param tx The column.
     * @param ty The row from the top.
     * @return {@code true} if it is.
     */
    private boolean isUnderCeiling(int tx, int ty)
    {
        return (getGround(tx, ty - 1).sides() & Ground.BOTTOM) != 0 && !getGround(tx, ty + 1).hasFloor();
    }

    /**
     * Add the floor of the cells of the ceiling over the walk of a spider.
     * 
     * @param first The first pixel of the middle of the spider.
     * @param last The last one.
     * @param ty The row of the ceiling.
     */
    private void addCeiling(int first, int last, int ty)
    {
        for (int tx = first / TILE; tx <= last / TILE; tx++)
        {
            map.grounds()[map.index(tx, ty)] |= FLOOR;
        }
    }

    /**
     * Find the floor of a column at the feet of a place, or above within the step that a spider climbs.
     * 
     * @param x The column, pixels.
     * @param feet The line of the feet.
     * @return The line of the highest floor, the feet if none.
     */
    private int findFloor(int x, int feet)
    {
        final int tx = x / TILE;
        for (int ty = (feet - STEP_UP) / TILE; ty <= feet / TILE; ty++)
        {
            final Ground ground = getGround(tx, ty);
            if (ground.hasFloor())
            {
                final double part = (double) (x % TILE) / TILE;
                final double up = ground.slope() ? ground.left() + (ground.right() - ground.left()) * part : 1.0;
                return (int) Math.round((ty + 1 - up) * TILE);
            }
        }
        return feet;
    }

    /**
     * Get the collision of a cell.
     * 
     * @param tx The column.
     * @param ty The row from the top.
     * @return The collision.
     */
    private Ground getGround(int tx, int ty)
    {
        return Ground.decode(map.grounds()[map.index(tx, ty)]);
    }
}
