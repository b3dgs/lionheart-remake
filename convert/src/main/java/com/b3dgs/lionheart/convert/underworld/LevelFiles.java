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
import com.b3dgs.lionheart.convert.level.Placement;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.core.Scale;

/**
 * The files of a stage: its level (tiles, start, checkpoints, exit), its placement and its stage file.
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling
final class LevelFiles
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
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
    /** Marks of a cell with a floor on its top. */
    private static final int FLOOR = Marks.FLOOR | Marks.FLOOR_HALF;
    /** Extension of a JSON file. */
    private static final String JSON = ".json";
    /** Member of the format. */
    private static final String FORMAT = "format";
    /** Member of the version. */
    private static final String VERSION = "version";
    /** Member of the level, and name of its file. */
    private static final String LEVEL = "level";
    /** Name of the object layer, and member of the objects. */
    private static final String OBJECTS = "objects";
    /** Name of the levels of a difficulty. */
    private static final String LEVELS = "levels";

    /**
     * Get the key of the level of a stage.
     * 
     * @param stage The name of the stage.
     * @return The key.
     */
    private static String getLevelKey(String stage)
    {
        return UnderworldStage.getFolder(stage) + "level.json";
    }

    /**
     * Write the level file.
     * 
     * @param stage The stage.
     * @param map Its map.
     * @param places Its places.
     * @param objects Its objects.
     * @return The bytes.
     */
    static byte[] writeLevel(UnderworldStage stage, OldMap map, OldStage places, OldObjects objects)
    {
        final List<LevelEntry> entries = new ArrayList<>();
        final List<LevelCheckpoint> checkpoints = new ArrayList<>();
        final List<LevelExit> exits = new ArrayList<>();
        for (final OldStage.Checkpoint place : places.checkpoints())
        {
            final double x = place.tx() - ENTRY_X;
            final double y = place.ty() + ENTRY_Y;
            if (place.next())
            {
                exits.add(new LevelExit("exit",
                                        getArea(place.tx() - EXIT, 2.0 * EXIT, place.ty(), EXIT),
                                        new ResourceKey(getLevelKey(stage.next())),
                                        Levels.START,
                                        Transition.FADE));
            }
            else if (entries.isEmpty())
            {
                entries.add(new LevelEntry(Levels.START, x, y));
            }
            else
            {
                final int order = checkpoints.size();
                checkpoints.add(new LevelCheckpoint("checkpoint-" + (order + 1),
                                                    getArea(place.tx(), CHECKPOINT, place.ty(), CHECKPOINT),
                                                    x,
                                                    y,
                                                    order));
            }
        }
        final List<LevelLayer> layers = List.of(getTiles(map, objects),
                                                new ObjectLayer(OBJECTS,
                                                                List.<LevelObject>of(),
                                                                List.<LevelShape>of(),
                                                                entries,
                                                                checkpoints,
                                                                exits));
        return new LevelWriter().write(new Level(map.width(),
                                                 map.height(),
                                                 1.0,
                                                 layers,
                                                 new JsonReader().read("{}", "properties").asObject(),
                                                 LevelReferences.NONE));
    }

    /**
     * Get the area of a place of the old remake, that the feet of the hero meet, as the area that the body of the hero
     * standing meets.
     * 
     * @param x The left.
     * @param width The width.
     * @param y The place.
     * @param distance The distance over and under the place.
     * @return The area.
     */
    private static LevelArea getArea(double x, double width, double y, double distance)
    {
        final double bottom = Math.max(0.0, y - distance + BODY);
        return new LevelArea(x, bottom, width, y + distance - bottom);
    }

    /**
     * Get the tiles, with the marks of the cells that get a floor.
     * 
     * @param map The map.
     * @param objects The objects.
     * @return The layer.
     */
    private static TileLayer getTiles(OldMap map, OldObjects objects)
    {
        final int[] marks = new int[map.tiles().length];
        boolean any = false;
        for (int i = 0; i < marks.length; i++)
        {
            if (objects.hasFloor(i))
            {
                marks[i] = FLOOR;
                any = true;
            }
        }
        return new TileLayer("ground",
                             new ResourceKey(UnderworldStage.WORLD + "tilesets/" + UnderworldStage.TILESET + JSON),
                             map.width(),
                             map.height(),
                             map.tiles().clone(),
                             null,
                             any ? marks : null);
    }

    // CHECKSTYLE OFF: ExecutableStatementCount
    /**
     * Write the placement file.
     * 
     * @param map The map.
     * @param records The records.
     * @return The bytes.
     */
    static byte[] writePlacement(OldMap map, List<Placement> records)
    {
        final double height = (double) map.height() * OldMap.TILE;
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value(Levels.PLACEMENT_FORMAT);
        writer.name(VERSION).value(Levels.VERSION);
        writer.name("camera").beginObject();
        writer.name("x").value(0.0);
        writer.name("y").value(0.0);
        writer.name("width").value((double) map.width());
        writer.name("height").value((double) map.height());
        writer.endObject();
        writer.name(OBJECTS).beginArray();
        for (final Placement placed : records)
        {
            writer.beginObject();
            writer.name("record").value(placed.number());
            writer.name("enemy").value(placed.enemy());
            writer.name("type").value(OldObjects.TYPES.get(placed.enemy()).intValue());
            writer.name("area").beginArray();
            writer.value(Scale.toMeters(placed.x()));
            writer.value(Scale.toMetersY(placed.y2(), height));
            writer.value(Scale.toMeters((double) placed.x2() - placed.x()));
            writer.value(Scale.toMeters((double) placed.y2() - placed.y()));
            writer.endArray();
            writer.name("attached").value(placed.attached());
            writer.name("delay").value(Scale.toSeconds(placed.delay()));
            writer.name("flags").value(placed.flags());
            writer.name("params").beginArray();
            for (final int param : placed.params())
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

    /**
     * Write the stage file: the same level for every difficulty that plays the stage.
     * 
     * @param stage The stage.
     * @return The bytes.
     */
    static byte[] writeStage(UnderworldStage stage)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value("lionheart.stage");
        writer.name(VERSION).value(1);
        writer.name("theme").value(UnderworldStage.WORLD + "theme/" + stage.name() + JSON);
        writer.name(LEVEL).value(getLevelKey(stage.name()));
        writer.name("difficulties").beginArray();
        for (final String levels : stage.getLevels())
        {
            writer.beginObject().name(LEVELS).value(levels).endObject();
        }
        writer.endArray();
        writer.name("actors").beginObject();
        final List<OldActor> actors = stage.hasBoss() ? OldActor.getWithBoss() : OldActor.ALL;
        for (int i = 0; i < actors.size(); i++)
        {
            writer.name(Integer.toString(i)).value(getTypeKey(actors.get(i).name()));
        }
        writer.endObject();
        writer.name(OBJECTS).beginObject();
        writer.name("explosion-big").value(getTypeKey("explosion"));
        writer.name("explosion-small").value(getTypeKey("explosion-2"));
        writer.name("crystal-stars").value(getTypeKey("explosion-3"));
        writer.endObject();
        writer.name("rules").beginObject();
        if (stage.loading())
        {
            writer.name("loading").value(UnderworldStage.WORLD + "theme/loading.png");
        }
        writer.name("world").value(UnderworldConverter.WORLD_NUMBER);
        writer.name("music").value(stage.music());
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
    // CHECKSTYLE ON: ExecutableStatementCount

    /**
     * Get the key of the type file of an actor, written by hand.
     * 
     * @param name The name of the actor.
     * @return The key.
     */
    private static String getTypeKey(String name)
    {
        return UnderworldStage.WORLD + "sprites/" + name + "-type.json";
    }

    /**
     * Create the helper, never used.
     */
    private LevelFiles()
    {
        throw new UnsupportedOperationException();
    }
}
