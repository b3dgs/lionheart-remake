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
package com.b3dgs.lionheart.convert.underworld;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionheart.convert.level.Placement;

/**
 * The objects of a stage of the old remake as records of the game (docs/remake/underworld.md, "Records"): each object
 * becomes a kind of the game with the parameters that mean the same. The type of each kind is in {@link #TYPES}, in the
 * order of the actors of the stage file ({@link OldActor#getWithBoss()}).
 * 
 * <p>
 * A picture of the old remake is held by the tile of its place by its top right corner. As in the maps of the original,
 * the cells of the ceiling that a climber walks under get a floor: its search on the ceiling only finds these. The cell
 * under a floor at the bottom of a cell gets it too, as its top.
 * </p>
 */
final class OldObjects
{
    // CHECKSTYLE OFF: MagicNumber
    /** The actor of each kind of object of the old remake. */
    private static final Map<String, Kind> KINDS = Map.of("SeaUrchin", new Kind(0, 1, 1),
                                                          "Boss", new Kind(13, 2, 5),
                                                          "Turtle", new Kind(1, 2, 2),
                                                          "Fish", new Kind(2, 6, 4),
                                                          "Floater1", new Kind(3, 3, 1),
                                                          "Floater2", new Kind(4, 3, 1),
                                                          "Talisment", new Kind(6, 1, 1),
                                                          "PotionLittle", new Kind(7, 1, 1),
                                                          "PotionBig", new Kind(8, 1, 2),
                                                          "Life", new Kind(9, 1, 1));
    /** The type of the actors of a stage, by number. */
    static final List<Integer> TYPES = List.of(27, 102, 102, 22, 22, 0, 5, 38, 39, 40, 10, 11, 11, 103, 104);
    // CHECKSTYLE ON: MagicNumber
    /** Type of the climber. */
    static final int CLIMBER = 27;
    /** Type of the swimmers. */
    static final int SWIMMER = 102;
    /** Type of the boss. */
    static final int BOSS = 103;
    /** Flag of a record removed later. */
    static final int SMALL_WINDOW = 0x4000;
    /** Flag of a record removed much later: a swimmer goes far from its place with the water, the boss stays. */
    static final int LARGE_WINDOW = 0x2000;
    /** Flag of a climber that starts on the ceiling. */
    static final int CEILING = 1;

    /** Pixels of a tile. */
    private static final int TILE = OldMap.TILE;
    /** Speed of a climber of 1 pixel per step. */
    private static final int CLIMBER_SPEED = 16;
    /** Distance at which a climber hunts, pixels. */
    private static final int HUNT = 80;
    /** Rows over the ceiling where a climber starts the search of its ceiling. */
    private static final int SEARCH = 3;
    /** Hit points of a climber: 1 of the old remake. */
    private static final int CLIMBER_POINTS = 10;
    /** Hit points of a swimmer: 2 of the old remake. */
    private static final int SWIMMER_POINTS = 20;
    /** The walk speed of the old remake, pixels per step. */
    private static final double WALK_SPEED = 2.0;
    /** Unit of the speed of a swimmer, 100 for 1 pixel per step. */
    private static final int SWIMMER_SPEED = 100;
    /** The swim of a turtle without patrol. */
    private static final OldStage.Patrol SWIM = new OldStage.Patrol(48, 0, -0.4);

    /** The map. */
    private final OldMap map;
    /** The collision of the tiles. */
    private final OldGroups groups;
    /** The records. */
    private final List<Placement> records = new ArrayList<>();
    /** {@code true} for each cell that gets a floor on its top, in the order of the map. */
    private final boolean[] floors;

    /**
     * Convert the objects.
     * 
     * @param map The map.
     * @param groups The collision of the tiles.
     * @param entities The objects of the old remake.
     */
    OldObjects(OldMap map, OldGroups groups, List<OldStage.Entity> entities)
    {
        super();

        this.map = map;
        this.groups = groups;
        floors = new boolean[map.tiles().length];
        for (int i = map.width(); i < floors.length; i++)
        {
            floors[i - map.width()] = groups.isGround(map.tiles()[i]);
        }
        for (final OldStage.Entity entity : entities)
        {
            add(entity);
        }
    }

    /**
     * Get the records, in the order of the old remake.
     * 
     * @return The records.
     */
    List<Placement> getRecords()
    {
        return List.copyOf(records);
    }

    /**
     * Tell if a cell gets a floor on its top.
     * 
     * @param index The index of the cell in the map.
     * @return {@code true} with a floor.
     */
    boolean hasFloor(int index)
    {
        return floors[index];
    }

    /**
     * Add an object.
     * 
     * @param entity The object of the old remake.
     */
    private void add(OldStage.Entity entity)
    {
        final Kind kind = KINDS.get(entity.kind());
        if (kind == null)
        {
            throw new IllegalArgumentException("Unknown object " + entity.kind());
        }
        switch (TYPES.get(kind.enemy()).intValue())
        {
            case CLIMBER -> addClimber(kind, entity);
            case SWIMMER -> addSwimmer(kind, entity);
            case BOSS -> put(kind, entity, 0, LARGE_WINDOW, 0);
            default -> put(kind, entity, 0, 0, 0);
        }
    }

    /**
     * Add a record: the picture of the object, its top right corner on the one of its tile.
     * 
     * @param kind Its actor.
     * @param entity The object of the old remake.
     * @param shift The shift to the right, pixels.
     * @param flags The flags.
     * @param params The parameters.
     */
    private void put(Kind kind, OldStage.Entity entity, int shift, int flags, int... params)
    {
        final int width = kind.columns() * TILE;
        final int height = kind.rows() * TILE;
        final int x = (int) (entity.tx() * TILE) + TILE - width + shift;
        final int y = (int) ((map.height() - entity.ty() - 1) * TILE);
        records.add(new Placement(records.size() + 1,
                                  kind.enemy(),
                                  x,
                                  y,
                                  x + width,
                                  y + height,
                                  0,
                                  0,
                                  flags,
                                  params));
    }

    /**
     * Add a swimmer: its way, its speed and its hit points.
     * 
     * @param kind Its actor.
     * @param entity The object of the old remake.
     */
    private void addSwimmer(Kind kind, OldStage.Entity entity)
    {
        final OldStage.Patrol patrol = entity.patrol() == null ? SWIM : entity.patrol();
        put(kind,
            entity,
            patrol.offset(),
            LARGE_WINDOW,
            patrol.amplitude(),
            (int) Math.round(patrol.speed() * WALK_SPEED * SWIMMER_SPEED),
            SWIMMER_POINTS);
    }

    /**
     * Add a climber. Its walk of the old remake goes from its place to the right and back: the record starts at the
     * middle of this walk, as its parameter 3 is the half of it.
     * 
     * @param kind Its actor.
     * @param entity The object of the old remake.
     */
    private void addClimber(Kind kind, OldStage.Entity entity)
    {
        if (entity.patrol() != null)
        {
            addPatrol(kind, entity, entity.patrol());
        }
        else if (entity.follow())
        {
            put(kind, entity, 0, SMALL_WINDOW, CLIMBER_SPEED, HUNT, 0, CLIMBER_POINTS);
        }
        else
        {
            put(kind, entity, 0, SMALL_WINDOW, 0, 0, 1, CLIMBER_POINTS);
        }
    }

    /**
     * Add a climber that walks.
     * 
     * @param kind Its actor.
     * @param entity The object of the old remake.
     * @param patrol Its walk.
     */
    private void addPatrol(Kind kind, OldStage.Entity entity, OldStage.Patrol patrol)
    {
        final int tx = (int) entity.tx();
        final int ty = (int) entity.ty();
        final int half = patrol.amplitude() / 2;
        final int shift = half + patrol.offset();
        final int middle = tx * TILE + TILE / 2 + shift;
        final int row = groups.isCeiling(map.get(tx, ty + 1)) ? ty + 1 : ty;
        final boolean ceiling = isClimbable(middle - half, middle + half, row);
        if (ceiling)
        {
            addFloors(middle - half, middle + half, row);
        }
        put(kind,
            new OldStage.Entity(entity.kind(), tx, ceiling ? row - 1 : ty, patrol, entity.follow()),
            shift,
            SMALL_WINDOW | (ceiling ? CEILING : 0),
            (int) Math.round(Math.abs(patrol.speed()) * WALK_SPEED * CLIMBER_SPEED),
            0,
            half,
            CLIMBER_POINTS);
    }

    /**
     * Tell if a climber can walk under a row of cells: a ceiling at its middle, nothing to stand on right under it, and
     * no floor close over it, that its search would find first. The others walk on the ground under it.
     * 
     * @param first The first pixel of its middle.
     * @param last The last one.
     * @param ty The row of the ceiling.
     * @return {@code true} if it can.
     */
    private boolean isClimbable(int first, int last, int ty)
    {
        final int middle = (first + last) / 2 / TILE;
        boolean climbable = groups.isCeiling(map.get(middle, ty)) && !groups.isFloor(map.get(middle, ty - 2));
        for (int i = 0; i < (last / TILE - first / TILE + 1) * SEARCH; i++)
        {
            climbable &= !groups.isFloor(map.get(first / TILE + i / SEARCH, ty + 1 + i % SEARCH));
        }
        return climbable;
    }

    /**
     * Give a floor to the cells of the ceiling over the walk of a climber.
     * 
     * @param first The first pixel of its middle.
     * @param last The last one.
     * @param ty The row of the ceiling.
     */
    private void addFloors(int first, int last, int ty)
    {
        for (int tx = first / TILE; tx <= last / TILE; tx++)
        {
            if (groups.isCeiling(map.get(tx, ty)))
            {
                floors[ty * map.width() + tx] = true;
            }
        }
    }

    /**
     * An actor and the size of its picture in the old remake.
     * 
     * @param enemy The number of the actor ({@link #TYPES}).
     * @param columns The width, tiles.
     * @param rows The height, tiles.
     */
    private record Kind(int enemy, int columns, int rows)
    {
    }
}
