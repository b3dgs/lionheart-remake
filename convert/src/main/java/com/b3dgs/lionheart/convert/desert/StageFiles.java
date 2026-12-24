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
package com.b3dgs.lionheart.convert.desert;

import java.util.ArrayList;
import java.util.List;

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
import com.b3dgs.lionheart.convert.level.Levels;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.core.Scale;

/**
 * The files of a stage: its level (tiles, the walls of its two ends, start, checkpoints, exit), its placement and its
 * stage file.
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling
final class StageFiles
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /** An empty cell of a tile layer. */
    static final int EMPTY = -1;
    /** Number of the world in the keys of the texts. */
    static final int WORLD_NUMBER = 10;
    /** The hero from his entry, meters to the left of his middle ({@code scene.StagePlay}). */
    private static final double ENTRY_X = 1.0;
    /** The entry over the floor, meters: the hero is put on the floor found under it. */
    private static final double ENTRY_Y = Scale.toMeters(46.0);
    /** Tiles around a checkpoint where it counts. */
    private static final double CHECKPOINT = 4.0;
    /** Tiles around an exit where it counts. */
    private static final double EXIT = 2.0;
    /** Height of the body of the hero, meters: a place is met by his body, here his feet count. */
    private static final double BODY = Scale.toMeters(56.0);
    /** The bit 2 of a ground byte: a wall on the right of a flat cell. */
    private static final int GROUND_RIGHT = 4;
    /** The bit 3 of a ground byte: a wall on the left of a flat cell. */
    private static final int GROUND_LEFT = 8;
    /** The slope of a ground byte, bits 0 and 1. */
    private static final int GROUND_SLOPE = 3;
    /** Column of the kind of an object. */
    private static final int OBJECT_KIND = 0;
    /** Column of the middle of an object. */
    private static final int OBJECT_X = 1;
    /** Column of the ground under an object. */
    private static final int OBJECT_Y = 2;
    /** Extension of a JSON file. */
    private static final String JSON = ".json";
    /** Member of the format. */
    private static final String FORMAT = "format";
    /** Member of the version. */
    private static final String VERSION = "version";
    /** Name of the object layer, and member of the objects. */
    private static final String OBJECTS = "objects";
    /** Name of the levels of a difficulty. */
    private static final String LEVELS = "levels";
    /** Kind of an exit, and its name. */
    private static final String EXIT_KIND = "exit";
    /** Member of the music. */
    private static final String MUSIC = "music";

    /**
     * Get the key of a type file of the sprites of the Desert.
     * 
     * @param name The name of the sheet of the type.
     * @return The key.
     */
    static String getTypeKey(String name)
    {
        return MonsterFiles.SPRITES + name + "-type" + JSON;
    }

    /**
     * Get the key of the level file of a stage.
     * 
     * @param stage The name of the stage.
     * @return The key.
     */
    static String getLevelKey(String stage)
    {
        return DesertStage.getFolder(stage) + "level.json";
    }

    /**
     * Get the tiles of a grid as a tile layer: the tile 0 is an empty cell; the cells of the first and of the last
     * column keep the walls of their ground that their tile lacks, as marks.
     * 
     * @param name The name of the layer.
     * @param tileset The key of the tileset.
     * @param tiles The tiles, rows from the top.
     * @param grounds The grounds of the cells, rows from the top.
     * @param table The usual ground of each tile.
     * @return The layer, rows from the bottom.
     */
    static TileLayer getTiles(String name, String tileset, CellGrid tiles, CellGrid grounds, TileTable table)
    {
        final int width = tiles.width();
        final int height = tiles.height();
        final int[] cells = new int[width * height];
        final int[] marks = new int[cells.length];
        boolean any = false;
        for (int y = 0; y < height; y++)
        {
            final int ty = height - 1 - y;
            for (int x = 0; x < width; x++)
            {
                final int tile = tiles.get(x, y);
                cells[ty * width + x] = tile == 0 ? EMPTY : tile;
                if (x == 0 || x == width - 1)
                {
                    marks[ty * width + x] = getWallMarks(grounds.get(x, y), table.getGround(tile));
                    any |= marks[ty * width + x] != 0;
                }
            }
        }
        final ResourceKey key = new ResourceKey(tileset);
        return any ? new TileLayer(name, key, width, height, cells, null, marks)
                   : new TileLayer(name, key, width, height, cells, null);
    }

    /**
     * Get the marks of the walls of a cell that its tile lacks, for a cell without slope.
     * 
     * @param ground The ground of the cell.
     * @param usual The usual ground of its tile.
     * @return The marks, {@code 0} for none.
     */
    static int getWallMarks(int ground, int usual)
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
     * Write the level file.
     * 
     * @param stage The stage.
     * @param tiles Its tile layer.
     * @param objects The rows of its objects: start, checkpoints and exit are read, the others left to the actors.
     * @return The bytes.
     */
    static byte[] writeLevel(DesertStage stage, TileLayer tiles, List<String[]> objects)
    {
        final List<LevelEntry> entries = new ArrayList<>();
        final List<LevelCheckpoint> checkpoints = new ArrayList<>();
        final List<LevelExit> exits = new ArrayList<>();
        final double mapWidth = tiles.width();
        for (final String[] object : objects)
        {
            final double tx = Scale.toMeters(Double.parseDouble(object[OBJECT_X]));
            final double ty = tiles.height() - Scale.toMeters(Double.parseDouble(object[OBJECT_Y]));
            switch (object[OBJECT_KIND])
            {
                case "start" -> entries.add(new LevelEntry(Levels.START, tx - ENTRY_X, ty + ENTRY_Y));
                case "checkpoint" -> checkpoints.add(getCheckpoint(checkpoints.size(), tx, ty, mapWidth));
                case EXIT_KIND -> exits.add(getExit(stage, tx, ty, mapWidth));
                default ->
                {
                    // An actor: ActorRecords
                }
            }
        }
        final List<LevelLayer> layers = List.of(tiles,
                                                new ObjectLayer(OBJECTS,
                                                                List.<LevelObject>of(),
                                                                List.<LevelShape>of(),
                                                                entries,
                                                                checkpoints,
                                                                exits));
        return new LevelWriter().write(new Level(tiles.width(),
                                                 tiles.height(),
                                                 1.0,
                                                 layers,
                                                 new JsonReader().read("{}", "properties").asObject(),
                                                 LevelReferences.NONE));
    }

    /**
     * Get a checkpoint: its area around its place, its restart at the entry of the same place.
     * 
     * @param order The order of the checkpoint.
     * @param tx The middle of the place.
     * @param ty The feet of the place.
     * @param mapWidth The width of the map.
     * @return The checkpoint.
     */
    private static LevelCheckpoint getCheckpoint(int order, double tx, double ty, double mapWidth)
    {
        return new LevelCheckpoint("checkpoint-" + (order + 1),
                                   getArea(tx - CHECKPOINT / 2.0, CHECKPOINT, ty, CHECKPOINT, mapWidth),
                                   tx - ENTRY_X,
                                   ty + ENTRY_Y,
                                   order);
    }

    /**
     * Get the exit of a stage: its area around its place, to the start of the next stage.
     * 
     * @param stage The stage.
     * @param tx The middle of the place.
     * @param ty The feet of the place.
     * @param mapWidth The width of the map.
     * @return The exit.
     */
    private static LevelExit getExit(DesertStage stage, double tx, double ty, double mapWidth)
    {
        return new LevelExit(EXIT_KIND,
                             getArea(tx - EXIT, 2.0 * EXIT, ty, EXIT, mapWidth),
                             new ResourceKey(getLevelKey(stage.next())),
                             Levels.START,
                             Transition.FADE);
    }

    /**
     * Get the area of a place that the feet of the hero meet, as the area that the body of the hero standing meets,
     * inside the map.
     * 
     * @param x The left.
     * @param width The width.
     * @param y The place.
     * @param distance The distance over and under the place.
     * @param mapWidth The width of the map.
     * @return The area.
     */
    private static LevelArea getArea(double x, double width, double y, double distance, double mapWidth)
    {
        final double bottom = Math.max(0.0, y - distance + BODY);
        final double left = Math.max(0.0, x);
        final double right = Math.min(mapWidth, x + width);
        return new LevelArea(left, bottom, right - left, y + distance - bottom);
    }

    /**
     * Write the placement file: a record for each monster of the file of objects and for the boss
     * ({@link ActorRecords}).
     * 
     * @param tiles The tile layer.
     * @param objects The rows of the file of objects, without its header.
     * @return The bytes.
     */
    static byte[] writePlacement(TileLayer tiles, List<String[]> objects)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value(Levels.PLACEMENT_FORMAT);
        writer.name(VERSION).value(Levels.VERSION);
        writer.name("camera").beginObject();
        writer.name("x").value(0.0);
        writer.name("y").value(0.0);
        writer.name("width").value((double) tiles.width());
        writer.name("height").value((double) tiles.height());
        writer.endObject();
        writer.name(OBJECTS).beginArray();
        ActorRecords.write(writer, ActorRecords.read(objects), tiles.height());
        writer.endArray();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Write the stage file: the same level for every difficulty; the stage of the boss has the head, the parts and the
     * thrown bone after the actors of the other stages ({@link #getBossEnemies(List)}).
     * 
     * @param stage The stage.
     * @param bossParts The parts of the boss, the head first ({@link BossFiles#getParts(java.nio.file.Path)}).
     * @return The bytes.
     */
    static byte[] writeStage(DesertStage stage, List<String> bossParts)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value("lionheart.stage");
        writer.name(VERSION).value(1);
        writer.name("theme").value(DesertStage.WORLD + "theme/" + stage.getTheme(stage.theme()) + JSON);
        writer.name("level").value(getLevelKey(stage.name()));
        writer.name("difficulties").beginArray();
        writer.beginObject().name(LEVELS).value("normal").endObject();
        writer.beginObject().name(LEVELS).value("hard").endObject();
        writer.endArray();
        writeActors(writer, stage, bossParts);
        writer.name(OBJECTS).beginObject();
        writer.name("explosion-big").value(getTypeKey(ActorRecords.ENEMIES.get(ActorRecords.EXPLOSION_BIG)));
        writer.name("explosion-small").value(getTypeKey(ActorRecords.ENEMIES.get(ActorRecords.EXPLOSION_SMALL)));
        writer.endObject();
        writer.name("rules").beginObject();
        if (stage.loading())
        {
            writer.name("loading").value(DesertStage.WORLD + "theme/loading.png");
        }
        writer.name("world").value(WORLD_NUMBER);
        writer.name(MUSIC).value(stage.music());
        writer.name("song").value(0);
        if (stage.hasBoss())
        {
            writer.name("victoryMusic").value(stage.music());
            writer.name("victorySong").value(stage.victory());
        }
        writer.endObject();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Write the set of actors of a stage file: the actors of every stage, then those of the boss in its stage.
     * 
     * @param writer The writer of the stage file.
     * @param stage The stage.
     * @param bossParts The parts of the boss, the head first.
     */
    private static void writeActors(JsonWriter writer, DesertStage stage, List<String> bossParts)
    {
        writer.name("actors").beginObject();
        for (int i = 0; i < ActorRecords.ENEMIES.size(); i++)
        {
            writer.name(String.valueOf(i)).value(getTypeKey(ActorRecords.ENEMIES.get(i)));
        }
        if (stage.hasBoss())
        {
            final List<String> boss = getBossEnemies(bossParts);
            for (int i = 0; i < boss.size(); i++)
            {
                writer.name(String.valueOf(ActorRecords.ENEMIES.size() + i)).value(getTypeKey(boss.get(i)));
            }
        }
        writer.endObject();
    }

    /**
     * Get the sheets of the types of the boss, in the order of their enemy index after {@link ActorRecords#ENEMIES}:
     * the head ({@value ActorRecords#BOSS_SHEET}), each part ({@value BossFiles#PREFIX}{@code <part>}), then the thrown
     * bone ({@value BossFiles#SHOT}).
     * 
     * @param bossParts The parts of the boss, the head first.
     * @return The names of the sheets of the types.
     */
    static List<String> getBossEnemies(List<String> bossParts)
    {
        final List<String> enemies = new ArrayList<>();
        enemies.add(ActorRecords.BOSS_SHEET);
        for (int i = 1; i < bossParts.size(); i++)
        {
            enemies.add(BossFiles.PREFIX + bossParts.get(i));
        }
        enemies.add(BossFiles.SHOT);
        return enemies;
    }

    /**
     * Create the helper, never used.
     */
    private StageFiles()
    {
        throw new UnsupportedOperationException();
    }
}
