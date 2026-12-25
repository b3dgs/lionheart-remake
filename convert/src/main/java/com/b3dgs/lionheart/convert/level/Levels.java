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
package com.b3dgs.lionheart.convert.level;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelArea;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelEntry;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.LevelObject;
import com.b3dgs.lionengine.level.LevelReferences;
import com.b3dgs.lionengine.level.LevelShape;
import com.b3dgs.lionengine.level.LevelWriter;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.level.Transition;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.core.Scale;

/**
 * One level of a stage: its level file of the engine (tiles with their marks, starts, checkpoints, exits) and its
 * placement file of the game (the objects with their parameters, the limits of the camera).
 * 
 * <p>
 * Positions are meters from the bottom left of the map, through {@link Scale}. The hero is put at the pixel
 * {@code x - 6, y + 2} of the record of a revive point (docs/reference/specs/game-loop.md, "Start position and
 * checkpoints"). A stage without a start record starts at the screen {@code 0, 0}, the hero 144 pixels to the right
 * and 152 down. An exit leads where the story of the game says ({@link Exits}), not to the stage of the script that
 * the original names.
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling
public final class Levels
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /** Name of the entry where the hero starts. */
    public static final String START = "start";
    /** Name of the entry where the hero comes back from the secret stage. */
    public static final String RETURN = "amulet";
    /** Name of the format of a placement file. */
    public static final String PLACEMENT_FORMAT = "lionheart.placement";
    /** Version of the format of a placement file. */
    public static final int VERSION = 1;
    /** Parameter of the points of the water. */
    private static final int WATER_HIGH = -9999;
    /** Parameter of the points of the water, in hard. */
    private static final int WATER_LOW = -9998;
    /** Offset of the hero from the revive point, pixels. */
    private static final int HERO_X = -6;
    /** Offset of the hero from the revive point, pixels. */
    private static final int HERO_Y = 2;
    /** Start of the hero from the screen 0, 0, pixels. */
    private static final int SCREEN_X = 144;
    /** Start of the hero from the screen 0, 0, pixels. */
    private static final int SCREEN_Y = 152;
    /**
     * Left limit of the camera of the stages that have one, pixels: 1_e, and the boss part of the swamp of the
     * beginner, whose arena is the one of 1_e moved to the end of a map of 381 tiles (docs/remake/beginner.md, "Boss
     * of the swamp").
     */
    private static final Map<String, Integer> CAMERA_LEFT = Map.of("1_e",
                                                                   Integer.valueOf(9136),
                                                                   "swamp_boss",
                                                                   Integer.valueOf(5472));
    /** Name of the tile layer. */
    private static final String GROUND = "ground";
    /** The slope of a ground byte, bits 0 and 1 (docs/reference/formats/map.md, "Height of the ground"). */
    private static final int GROUND_SLOPE = 3;
    /** The bit 3 of a ground byte: a slope down to the left, or a wall on the left of a flat cell. */
    private static final int GROUND_LEFT = 8;
    /**
     * The stages whose cells keep the walls of the original that the usual collision of their tile lacks
     * ({@link #wallMarks(int, int)}): 3_3, where the hero walked out of the red pit of the start through the ground
     * (owner's playtest of 2026-12-21). Requirements section 7 replaces the walls by those of the tile; the 926 cells
     * of all the maps that lose a wall are listed for the owner, the playtests of 1-1, 2-2, 3-1 and 3-2 fail with them.
     */
    private static final Set<String> KEPT_WALLS = Set.of("3_3");
    /**
     * The stages whose first column of tiles, blank, is drawn with the tiles of the next columns: the map of 7_2 is 432
     * pixels wide, the wide view of 426 cannot leave it out and showed 16 black columns (owner, 2026-12-24,
     * docs/remake/views.md, "Map narrower than the wide view"). The original never shows the column; its collision is
     * the one of the blank tile, kept.
     */
    private static final Set<String> FILLED_FIRST_COLUMN = Set.of("7_2");
    /** The columns read to fill the first one: the second, then the third. */
    private static final int FILL_COLUMNS = 3;
    /** The bit 2 of a ground byte: a wall on the right of a flat cell. */
    private static final int GROUND_RIGHT = 4;
    /** The bit 5 of a ground byte: a floor on the top of the cell, or the half of a slope. */
    private static final int GROUND_HALF = 32;
    /** Name of the object layer. */
    private static final String OBJECTS = "objects";

    /** The bytes of the level file. */
    private final byte[] level;
    /** The bytes of the placement file. */
    private final byte[] placement;

    /**
     * Convert a level.
     * 
     * @param stage The stage.
     * @param map The map, normal or hard.
     * @param tilesets The usual collision of the tileset of the stage.
     * @param objects The objects, in the order of the records.
     * @param types The types of the objects, {@link Placement#readTypes}.
     * @param exits Where the exits lead.
     * @param order The order of the checkpoints of the level.
     * @throws IllegalStateException If the story has no link for an exit of the level.
     */
    public Levels(Stage stage, OriginalMap map, Tilesets tilesets, List<Placement> objects, Map<String, Integer> types,
                  Exits exits, CheckpointOrder order)
    {
        super();

        final double heightPixels = (double) map.height() * Scale.TILE_PIXELS;
        final List<LevelEntry> entries = new ArrayList<>();
        final List<LevelExit> found = new ArrayList<>();
        final List<Placement> points = places(stage, heightPixels, objects, types, exits, entries, found);
        final List<LevelCheckpoint> checkpoints = checkpoints(points, order, heightPixels);
        final List<LevelLayer> layers = new ArrayList<>();
        layers.add(tiles(stage, map, tilesets));
        layers.add(new ObjectLayer(OBJECTS, List.<LevelObject>of(), List.<LevelShape>of(), entries, checkpoints,
                                   found));
        final JsonObject properties = new JsonReader().read("{}", "properties").asObject();
        final Level written = new Level(map.width(), map.height(), 1.0, layers, properties, LevelReferences.NONE);
        level = new LevelWriter().write(written);
        placement = placement(stage, map, objects, types);
    }

    /**
     * Convert a level that is alone in its story: its exit ends the story.
     * 
     * @param stage The stage.
     * @param map The map.
     * @param tilesets The usual collision of the tileset of the stage.
     * @param objects The objects, in the order of the records.
     * @param types The types of the objects, {@link Placement#readTypes}.
     * @return The level.
     */
    public static Levels alone(Stage stage, OriginalMap map, Tilesets tilesets, List<Placement> objects,
                               Map<String, Integer> types)
    {
        return new Levels(stage, map, tilesets, objects, types, Exits.ALONE, CheckpointOrder.NONE);
    }

    /**
     * Get the level file.
     * 
     * @return The bytes.
     */
    public byte[] getLevel()
    {
        return level.clone();
    }

    /**
     * Get the placement file.
     * 
     * @return The bytes.
     */
    public byte[] getPlacement()
    {
        return placement.clone();
    }

    /**
     * Make the tile layer, with the marks of the cells that the marks of their tile do not give, and the floor of the
     * original that a cell keeps where the usual collision of its tile would change it ({@link #floorMarks(int)}).
     * 
     * @param stage The stage.
     * @param map The map.
     * @param tilesets The usual collision.
     * @return The layer, rows from the bottom.
     */
    private static TileLayer tiles(Stage stage, OriginalMap map, Tilesets tilesets)
    {
        final int width = map.width();
        final int height = map.height();
        final int[] tiles = new int[width * height];
        final int[] marks = new int[width * height];
        boolean any = false;
        for (int ty = 0; ty < height; ty++)
        {
            for (int tx = 0; tx < width; tx++)
            {
                final int from = map.index(tx, height - 1 - ty);
                final int tile = map.tiles()[from];
                tiles[ty * width + tx] = tile;
                final int ground = map.grounds()[from];
                final int usual = tilesets.getGround(tile);
                final boolean inside = tx > 0 && tx < width - 1;
                final int own = (map.flags()[from] & ~tilesets.getMarks(tile))
                                | cellMarks(inside, KEPT_WALLS.contains(stage.id()), ground, usual);
                marks[ty * width + tx] = own;
                any |= own != 0;
            }
        }
        if (FILLED_FIRST_COLUMN.contains(stage.id()))
        {
            fillFirstColumn(tiles, width, height, tilesets);
        }
        final ResourceKey tileset = new ResourceKey(stage.getTilesetKey());
        return any ? new TileLayer(GROUND, tileset, width, height, tiles, null, marks)
                   : new TileLayer(GROUND, tileset, width, height, tiles, null);
    }

    /**
     * Tell if a stage draws its blank first column with the tiles of the next columns ({@link #FILLED_FIRST_COLUMN}).
     * 
     * @param stage The id of the stage.
     * @return {@code true} if its first column is filled.
     */
    static boolean fillsFirstColumn(String stage)
    {
        return FILLED_FIRST_COLUMN.contains(stage);
    }

    /**
     * Draw the blank cells of the first column with the tile of the same row in the second column, or in the third when
     * that tile has a collision of its own, so that the collision of the column stays the one of its blank tiles (its
     * marks are computed before, from the blank tile): a drawing only.
     * 
     * @param tiles The tiles, rows from the bottom, changed.
     * @param width The width of the map, tiles.
     * @param height The height of the map, tiles.
     * @param tilesets The usual collision.
     */
    private static void fillFirstColumn(int[] tiles, int width, int height, Tilesets tilesets)
    {
        for (int ty = 0; ty < height; ty++)
        {
            final int row = ty * width;
            if (tiles[row] == 0)
            {
                tiles[row] = fillingTile(tiles, row, width, tilesets);
            }
        }
    }

    /**
     * Get the tile that draws the blank first cell of a row: the first of the next columns without a collision of its
     * own.
     * 
     * @param tiles The tiles, rows from the bottom.
     * @param row The index of the first cell of the row.
     * @param width The width of the map, tiles.
     * @param tilesets The usual collision.
     * @return The tile, {@code 0} for none.
     */
    private static int fillingTile(int[] tiles, int row, int width, Tilesets tilesets)
    {
        int filling = 0;
        for (int tx = 1; tx < Math.min(width, FILL_COLUMNS) && filling == 0; tx++)
        {
            final int tile = tiles[row + tx];
            if (tilesets.getGround(tile) == 0 && tilesets.getMarks(tile) == 0)
            {
                filling = tile;
            }
        }
        return filling;
    }

    /**
     * Get the marks that a cell adds to those of its tile: the floor and the walls of the original that it keeps.
     * 
     * @param inside {@code true} if the cell is not in the first or last column.
     * @param keptWalls {@code true} if the walls of the cells inside are kept in the stage.
     * @param ground The ground byte of the original.
     * @param usual The usual ground byte of the tile.
     * @return The marks, {@code 0} for none.
     */
    private static int cellMarks(boolean inside, boolean keptWalls, int ground, int usual)
    {
        int own = 0;
        if (inside)
        {
            if (Replacements.changesFloor(ground, usual))
            {
                own |= floorMarks(ground);
            }
            if (keptWalls)
            {
                own |= wallMarks(ground, usual);
            }
        }
        else
        {
            own |= wallMarks(ground, usual);
        }
        return own;
    }

    /**
     * Get the marks of the walls of the original that a cell keeps: those of a cell without slope that the usual
     * collision of its tile lacks (bit 2 on the right, bit 3 on the left; the original ignores the walls of a cell with
     * a slope, so a tile usually with a slope has none). Without them the hero walks into the ground (3_3, the walls of
     * the red pit of the start, owner's playtest of 2026-12-21).
     * 
     * @param ground The ground byte of the original.
     * @param usual The usual ground byte of the tile.
     * @return The marks, {@code 0} for none.
     */
    static int wallMarks(int ground, int usual)
    {
        int marks = 0;
        if ((ground & GROUND_SLOPE) == 0)
        {
            final int kept = (usual & GROUND_SLOPE) == 0 ? usual : 0;
            if ((ground & GROUND_LEFT) != 0 && (kept & GROUND_LEFT) == 0)
            {
                marks |= Marks.WALL_LEFT;
            }
            if ((ground & GROUND_RIGHT) != 0 && (kept & GROUND_RIGHT) == 0)
            {
                marks |= Marks.WALL_RIGHT;
            }
        }
        return marks;
    }

    /**
     * Get the marks of the floor of the original that a cell keeps (requirements section 7, "Collision from the tile"):
     * {@link Marks#FLOOR} with the bits of its ground byte that make its floor, the slope (bits 0 and 1), its side
     * (bit 3, for a slope only: the bit 3 of a flat cell is a wall) and the half or top (bit 5).
     * 
     * @param ground The ground byte of the original.
     * @return The marks.
     */
    static int floorMarks(int ground)
    {
        int marks = Marks.FLOOR;
        final int slope = ground & GROUND_SLOPE;
        if ((slope & 1) != 0)
        {
            marks |= Marks.FLOOR_SLOPE_LOW;
        }
        if ((slope & 2) != 0)
        {
            marks |= Marks.FLOOR_SLOPE_HIGH;
        }
        if (slope != 0 && (ground & GROUND_LEFT) != 0)
        {
            marks |= Marks.FLOOR_TO_LEFT;
        }
        if ((ground & GROUND_HALF) != 0)
        {
            marks |= Marks.FLOOR_HALF;
        }
        return marks;
    }

    // CHECKSTYLE OFF: CyclomaticComplexity
    /**
     * Find the start, the revive points of the checkpoints and the exits among the objects.
     * 
     * @param stage The stage.
     * @param heightPixels The height of the map in pixels.
     * @param objects The objects.
     * @param types The types of the objects.
     * @param story Where the exits lead.
     * @param entries Receives the entries.
     * @param exits Receives the exits.
     * @return The revive points, in the order of the objects.
     */
    private static List<Placement> places(Stage stage, double heightPixels, List<Placement> objects,
                                          Map<String, Integer> types, Exits story, List<LevelEntry> entries,
                                          List<LevelExit> exits)
    {
        Placement start = null;
        final List<Placement> points = new ArrayList<>();
        for (final Placement object : objects)
        {
            if (type(stage, object, types) != Placement.REVIVE)
            {
                continue;
            }
            final int first = object.first();
            if (first == Placement.START)
            {
                start = object;
            }
            else if (first >= 0)
            {
                points.add(object);
            }
            else if (first == Placement.SECRET)
            {
                entries.add(new LevelEntry(RETURN, hero(object.x(), HERO_X), heroY(object.y(), heightPixels)));
                exits.add(exit(object, heightPixels, story.of(stage, true)));
            }
            else if (first != WATER_HIGH && first != WATER_LOW && first != -1)
            {
                exits.add(exit(object, heightPixels, story.of(stage, false)));
            }
        }
        entries.add(0, startEntry(start, heightPixels));
        return points;
    }
    // CHECKSTYLE ON: CyclomaticComplexity

    /**
     * Make the entry where the hero starts.
     * 
     * @param start The start object, {@code null} for the default position.
     * @param heightPixels The height of the map in pixels.
     * @return The entry.
     */
    private static LevelEntry startEntry(Placement start, double heightPixels)
    {
        if (start == null)
        {
            return new LevelEntry(START, Scale.toMeters(SCREEN_X), Scale.toMetersY(SCREEN_Y, heightPixels));
        }
        return new LevelEntry(START, hero(start.x(), HERO_X), heroY(start.y(), heightPixels));
    }

    /**
     * Make the checkpoints, in the order of the stage ({@link CheckpointOrder}): the order of the first touch of its
     * playtest, then by position.
     * 
     * @param points The revive points, sorted in place.
     * @param order The order of the stage.
     * @param heightPixels The height of the map in pixels.
     * @return The checkpoints, their {@code order} from 0.
     */
    static List<LevelCheckpoint> checkpoints(List<Placement> points, CheckpointOrder order, double heightPixels)
    {
        order.sort(points);
        final List<LevelCheckpoint> checkpoints = new ArrayList<>();
        int rank = 0;
        for (final Placement point : points)
        {
            checkpoints.add(new LevelCheckpoint("checkpoint-" + point.number(), area(point, heightPixels),
                                                hero(point.x(), HERO_X), heroY(point.y(), heightPixels), rank));
            rank++;
        }
        return checkpoints;
    }

    /**
     * Make the exit of an object.
     * 
     * @param object The object.
     * @param heightPixels The height of the map.
     * @param target Where it leads.
     * @return The exit.
     */
    private static LevelExit exit(Placement object, double heightPixels, Exits.Target target)
    {
        return new LevelExit("exit-" + object.number(), area(object, heightPixels), target.level(), target.entry(),
                             Transition.FADE);
    }

    /**
     * Get the position of the hero from the x of a revive point.
     * 
     * @param pixels The x of the object.
     * @param offset The offset of the hero.
     * @return The position in meters.
     */
    private static double hero(int pixels, int offset)
    {
        return Scale.toMeters((double) pixels + offset);
    }

    /**
     * Get the position of the hero from the y of a revive point.
     * 
     * @param pixels The y of the object, down.
     * @param heightPixels The height of the map.
     * @return The position in meters, up.
     */
    private static double heroY(int pixels, double heightPixels)
    {
        return Scale.toMetersY((double) pixels + HERO_Y, heightPixels);
    }

    /**
     * Get the area of an object, one meter wide at least.
     * 
     * @param object The object.
     * @param heightPixels The height of the map.
     * @return The area, its bottom left corner and its size.
     */
    private static LevelArea area(Placement object, double heightPixels)
    {
        final double width = Scale.toMeters((double) object.x2() - object.x());
        final double height = Scale.toMeters((double) object.y2() - object.y());
        if (width > 0.0 && height > 0.0)
        {
            return new LevelArea(Scale.toMeters(object.x()), Scale.toMetersY(object.y2(), heightPixels), width, height);
        }
        return new LevelArea(Scale.toMeters(object.x()), Scale.toMetersY(object.y(), heightPixels) - 1.0, 1.0, 1.0);
    }

    /**
     * Get the type of an object.
     * 
     * @param stage The stage.
     * @param object The object.
     * @param types The types.
     * @return The type, {@code -1} for a place without an object.
     */
    private static int type(Stage stage, Placement object, Map<String, Integer> types)
    {
        if (object.enemy() < 0)
        {
            return -1;
        }
        final Integer type = types.get(stage.objects() + "/" + object.enemy());
        if (type == null)
        {
            throw new IllegalArgumentException("No object " + object.enemy() + " in " + stage.objects());
        }
        return type.intValue();
    }

    // CHECKSTYLE OFF: ExecutableStatementCount
    /**
     * Write the placement file.
     * 
     * @param stage The stage.
     * @param map The map.
     * @param objects The objects.
     * @param types The types.
     * @return The bytes.
     */
    private static byte[] placement(Stage stage, OriginalMap map, List<Placement> objects, Map<String, Integer> types)
    {
        final double heightPixels = (double) map.height() * Scale.TILE_PIXELS;
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name("format").value(PLACEMENT_FORMAT);
        writer.name("version").value(VERSION);
        final double left = Scale.toMeters(CAMERA_LEFT.getOrDefault(stage.id(), Integer.valueOf(0)).intValue());
        writer.name("camera").beginObject();
        writer.name("x").value(left);
        writer.name("y").value(0.0);
        writer.name("width").value(map.width() - left);
        writer.name("height").value((double) map.height());
        writer.endObject();
        writer.name(OBJECTS).beginArray();
        for (final Placement object : objects)
        {
            writer.beginObject();
            writer.name("record").value(object.number());
            writer.name("enemy").value(object.enemy());
            writer.name("type").value(type(stage, object, types));
            writer.name("area").beginArray();
            writer.value(Scale.toMeters(object.x()));
            writer.value(Scale.toMetersY(object.y2(), heightPixels));
            writer.value(Math.max(0.0, Scale.toMeters((double) object.x2() - object.x())));
            writer.value(Math.max(0.0, Scale.toMeters((double) object.y2() - object.y())));
            writer.endArray();
            writer.name("attached").value(object.attached());
            writer.name("delay").value(Scale.toSeconds(object.delay()));
            writer.name("flags").value(object.flags());
            writer.name("params").beginArray();
            for (final int param : object.params())
            {
                writer.value(param);
            }
            writer.endArray();
            writer.endObject();
        }
        writer.endArray();
        writer.endObject();
        return writer.toBytes();
    }
    // CHECKSTYLE ON: ExecutableStatementCount
}
