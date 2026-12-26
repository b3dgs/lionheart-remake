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
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.Converter;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.Provenance;
import com.b3dgs.lionheart.convert.level.Levels;
import com.b3dgs.lionheart.convert.level.MapTable;
import com.b3dgs.lionheart.convert.level.Material;
import com.b3dgs.lionheart.convert.level.OriginalMap;
import com.b3dgs.lionheart.convert.level.Placement;
import com.b3dgs.lionheart.convert.level.Stage;
import com.b3dgs.lionheart.convert.picture.ActorPictures;

/**
 * The converter {@value #NAME}: the arena of the battle (docs/remake/battle.md), that the original does not have, in
 * tiles and actors of world 1. No picture is written:
 * 
 * <ul>
 * <li>{@code levels/battle/level.json}: the tiles of {@value #MAP}, the map of the old remake matched with the tiles
 * of 1_1, and the start of the hero;</li>
 * <li>{@code levels/battle/waves.json}: the waves of the old remake ({@link OldWaves}) as records of world 1
 * ({@link WaveRecords});</li>
 * <li>{@code levels/battle/stage.json}: the theme of 1-1, the actors, the songs and the rules of the arena;</li>
 * <li>{@code sprites/egg-type.json} and {@code hatchling-type.json}: the egg and the hatchling of the boss of world 1
 * with the ground of the arena.</li>
 * </ul>
 */
public final class ArenaConverter implements Converter
{
    // CHECKSTYLE OFF: MultipleStringLiterals
    /** Name of the converter. */
    public static final String NAME = "arena";
    /** Folder of the arenas. */
    static final String FOLDER = "worlds/arena/";
    /** Name of the table of the map. */
    static final String MAP = "arena-map.tsv";
    /** Width of the map, tiles. */
    static final int WIDTH = 62;
    /** Height of the map, tiles. */
    static final int HEIGHT = 32;
    /** Row of the flat ground, from the top. */
    static final int GROUND_ROW = 27;
    /** Time after the last wave until the victory, milliseconds: the last enemies cross the arena. */
    static final int LAST = 13700;
    /** Most live enemies of one type before the next one waits. */
    static final int MOST = 8;
    /** Hearts of a fighter of the arena. */
    static final int HEARTS = 8;
    /** The stage of the tiles and of the types of the objects. */
    private static final Stage STAGE = new Stage(NAME, 1, "1_1", NAME, Stage.Hard.NONE, WaveRecords.SET, false);
    /** Folder of the level. */
    private static final String LEVELS = FOLDER + "levels/battle/";
    /** Folder of the types. */
    private static final String SPRITES = FOLDER + "sprites/";
    /** Name of the level file. */
    private static final String LEVEL = "level.json";
    /** Name of the member of the format of a file. */
    private static final String FORMAT = "format";
    /** Name of the member of its version. */
    private static final String VERSION = "version";
    /** Name of the placement file. */
    private static final String PLACEMENT = "placement.json";
    /** Name of the file of the waves. */
    private static final String WAVES = "waves.json";
    /** Name of the stage file. */
    private static final String STAGE_FILE = "stage.json";
    /** Name of the provenance file. */
    private static final String PROVENANCE = "provenance.json";
    /** Name of the type file of the egg. */
    private static final String EGG = "egg-type.json";
    /** Name of the type file of the hatchling. */
    private static final String HATCHLING = "hatchling-type.json";
    /** Author of the files of the remake. */
    private static final String OWNER = "Byron 3D Games Studio";
    /** License of the files of the remake. */
    private static final String LICENSE = "GPL-3.0-or-later";
    /** Tile of the cells without drawing. */
    private static final int BLANK = 12;
    /** Pixels of a tile. */
    private static final int TILE = 16;
    /** Number of the record of the start, the only one of the level. */
    private static final int START = 1;
    /** Number of the revive point in the set. */
    private static final int REVIVE = 15;
    /** The area of a revive point from the middle of the hero, pixels. */
    private static final int REVIVE_X = 6;
    /** The top of the area of a revive point over the feet of the hero, pixels. */
    private static final int REVIVE_Y = 2;
    /** Flat ground of the arena, the foot of its slopes, tiles. */
    private static final int[] FLOOR =
    {
        15, 47
    };
    /** Type of the egg. */
    private static final int EGG_TYPE = 46;
    /** Type of the hatchling. */
    private static final int HATCHLING_TYPE = 47;
    /** Hit points of the hatchling. */
    private static final int HATCHLING_HITS = 10;
    /** Base line of the egg, pixels. */
    private static final int EGG_LINE = 60;
    /** Steps of the egg on the ground. */
    private static final int HATCH_DELAY = 52;
    /** The hatchling above the egg, pixels. */
    private static final int HATCH_RISE = 19;
    /** Line of the water, pixels over the bottom, as in 1_1. */
    private static final int WATER = 48;
    /** The other actors of the set that the arena uses: its explosions and its stars. */
    private static final int[] EFFECTS =
    {
        13, 14, 35
    };
    /** The roles of {@link #EFFECTS}. */
    private static final String[] ROLES =
    {
        "explosion-big", "explosion-small", "crystal-stars"
    };
    /** Milliseconds of a second. */
    private static final double SECOND = 1000.0;

    /**
     * Create the converter.
     */
    public ArenaConverter()
    {
        super();
    }

    @Override
    public String getName()
    {
        return NAME;
    }

    @Override
    public void convert(Path original, Output output) throws IOException
    {
        final OriginalMap map = MapTable.read(ArenaConverter.class, MAP, WIDTH, HEIGHT, BLANK);
        final OldWaves waves = OldWaves.load();
        final Map<String, Integer> types = Placement.readTypes(original);
        final Levels levels = Levels.alone(STAGE,
                                           map,
                                           Material.read(original).tilesets().get(STAGE.tileset()),
                                           List.of(getStart(waves)),
                                           types);
        output.write(LEVELS + LEVEL, levels.getLevel());
        output.write(LEVELS + PLACEMENT, levels.getPlacement());
        output.write(LEVELS + WAVES, getWaves(waves, types));
        output.write(LEVELS + STAGE_FILE, getStage(ActorPictures.typeFiles(original)));
        output.write(LEVELS + PROVENANCE, getProvenance());
        output.write(SPRITES + EGG, getEgg());
        output.write(SPRITES + HATCHLING, getHatchling());
        output.write(SPRITES + PROVENANCE,
                     Provenance.bytes(List.of(EGG, HATCHLING),
                                      new Provenance.Origin(OWNER,
                                                            LICENSE,
                                                            "The type file of worlds/world-1/sprites with the ground"
                                                                     + " of the arena")));
    }

    /**
     * Get the start of the hero, on the flat ground.
     * 
     * @param waves The file of the old remake.
     * @return The record.
     */
    private static Placement getStart(OldWaves waves)
    {
        final int x = (int) (waves.x() * TILE) + REVIVE_X;
        final int y = GROUND_ROW * TILE - REVIVE_Y;
        return new Placement(START, REVIVE, x, y, x + TILE, y + TILE, 0, 0, 0, new int[]
        {
            Placement.START
        });
    }

    /**
     * Write the waves.
     * 
     * @param old The waves of the old remake.
     * @param types The types of the objects.
     * @return The bytes.
     * @throws IOException If a kind has no actor.
     */
    private static byte[] getWaves(OldWaves old, Map<String, Integer> types) throws IOException
    {
        final WaveRecords records = new WaveRecords(WIDTH * TILE, HEIGHT * TILE, new int[]
        {
            FLOOR[0] * TILE, FLOOR[1] * TILE
        }, START);
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value("lionheart.waves");
        writer.name(VERSION).value(1);
        writer.name("end").value((old.waves().get(old.waves().size() - 1).delay() + LAST) / SECOND);
        writer.name("most").value(MOST);
        writer.name("waves").beginArray();
        for (final OldWaves.Wave wave : old.waves())
        {
            writer.beginObject();
            writer.name("time").value(wave.delay() / SECOND);
            writer.name("objects").beginArray();
            for (final OldWaves.Entity entity : wave.entities())
            {
                final Placement placement = records.get(entity);
                Levels.writeRecord(writer, placement, getType(placement.enemy(), types), (double) HEIGHT * TILE);
            }
            writer.endArray();
            writer.endObject();
        }
        writer.endArray();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Get the type of an object of the arena.
     * 
     * @param enemy Its number.
     * @param types The types of the objects.
     * @return The type.
     */
    private static int getType(int enemy, Map<String, Integer> types)
    {
        return switch (enemy)
        {
            case WaveRecords.EGG -> EGG_TYPE;
            case WaveRecords.HATCHLING -> HATCHLING_TYPE;
            default -> types.get(WaveRecords.SET + "/" + enemy).intValue();
        };
    }

    /**
     * Write the stage file.
     * 
     * @param typeFiles The type file of each actor that has a sheet, by {@code set/enemy}.
     * @return The bytes.
     */
    private static byte[] getStage(Map<String, String> typeFiles)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value("lionheart.stage");
        writer.name(VERSION).value(1);
        writer.name("theme").value("worlds/world-1/theme/1-1.json");
        writer.name("level").value(LEVELS + LEVEL);
        writer.name("difficulties").beginArray();
        writer.beginObject().name("levels").value("normal").endObject();
        writer.endArray();
        writer.name("actors").beginObject();
        for (final int enemy : getEnemies())
        {
            writer.name(Integer.toString(enemy)).value(typeFiles.get(WaveRecords.SET + "/" + enemy));
        }
        writer.name(Integer.toString(WaveRecords.EGG)).value(SPRITES + EGG);
        writer.name(Integer.toString(WaveRecords.HATCHLING)).value(SPRITES + HATCHLING);
        writer.endObject();
        writer.name("objects").beginObject();
        for (int i = 0; i < ROLES.length; i++)
        {
            writer.name(ROLES[i]).value(typeFiles.get(WaveRecords.SET + "/" + EFFECTS[i]));
        }
        writer.endObject();
        writeRules(writer);
        writer.name(NAME).beginObject();
        writer.name("hearts").value(HEARTS);
        writer.name("waves").value(LEVELS + WAVES);
        writer.endObject();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Write the rules of the stage: the songs of the boss of world 1, the battle against everyone.
     * 
     * @param writer The writer, in the root object.
     */
    private static void writeRules(JsonWriter writer)
    {
        writer.name("rules").beginObject();
        writer.name("world").value(1);
        writer.name("music").value("1-e");
        writer.name("song").value(0);
        writer.name("water").value(WATER);
        writer.name("victoryMusic").value("1-e");
        writer.name("victorySong").value(2);
        writer.endObject();
    }

    /**
     * Get the numbers of the objects of the set that the arena uses.
     * 
     * @return The numbers, sorted.
     */
    private static List<Integer> getEnemies()
    {
        final List<Integer> enemies = new ArrayList<>(List.of(Integer.valueOf(WaveRecords.WALKER),
                                                              Integer.valueOf(WaveRecords.POTION),
                                                              Integer.valueOf(REVIVE),
                                                              Integer.valueOf(WaveRecords.WASP),
                                                              Integer.valueOf(WaveRecords.SHOOTER),
                                                              Integer.valueOf(WaveRecords.FLYER)));
        for (final int effect : EFFECTS)
        {
            enemies.add(Integer.valueOf(effect));
        }
        enemies.sort(null);
        return enemies;
    }

    /**
     * Write the type file of the egg.
     * 
     * @return The bytes.
     */
    private static byte[] getEgg()
    {
        final JsonWriter writer = startType(EGG_TYPE, "egg");
        writeBox(writer, 0);
        writer.name("baseLine").value(EGG_LINE);
        writer.name("values").beginObject();
        writer.name("ground").value((GROUND_ROW - 1L) * TILE);
        writer.name("hatchlingEnemy").value(WaveRecords.HATCHLING);
        writer.name("hatchDelay").value(HATCH_DELAY);
        writer.name("hatchRise").value(HATCH_RISE);
        writer.endObject();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Write the type file of the hatchling: it turns at the foot of the slopes.
     * 
     * @return The bytes.
     */
    private static byte[] getHatchling()
    {
        final JsonWriter writer = startType(HATCHLING_TYPE, "hatchling");
        writer.name("hits").value(HATCHLING_HITS);
        writeBox(writer, TILE);
        writer.name("baseLine").value(2L * TILE);
        writer.name("values").beginObject();
        writer.name("ground").value((GROUND_ROW - 2L) * TILE);
        writer.name("limits").beginArray();
        writer.value((long) FLOOR[0] * TILE);
        writer.value((FLOOR[1] - 1L) * TILE);
        writer.endArray();
        writer.name("turns").value(1);
        writer.endObject();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Write the start of a type file.
     * 
     * @param type The type.
     * @param sheet The name of its sheet in world 1.
     * @return The writer, in the root object.
     */
    private static JsonWriter startType(int type, String sheet)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value("lionheart.actor");
        writer.name(VERSION).value(1);
        writer.name("type").value(type);
        writer.name("sheet").value("worlds/world-1/sprites/" + sheet + ".json");
        return writer;
    }

    /**
     * Write the hit box of a small object.
     * 
     * @param writer The writer, in the root object.
     * @param top The top of the box in the picture, pixels.
     */
    private static void writeBox(JsonWriter writer, int top)
    {
        writer.name("box").beginObject();
        writer.name("x").value(0);
        writer.name("y").value(top);
        writer.name("width").value(TILE);
        writer.name("height").value(TILE);
        writer.endObject();
    }

    /**
     * Write the provenance of the folder of the level.
     * 
     * @return The bytes.
     */
    private static byte[] getProvenance()
    {
        final Map<String, Provenance.Origin> files = new LinkedHashMap<>();
        files.put(LEVEL,
                  new Provenance.Origin(OWNER,
                                        LICENSE,
                                        "Level of the old remake (branch old, level/swamp/coop/stage1) in tiles of the"
                                                 + " original: "
                                                 + MAP));
        files.put(PLACEMENT, new Provenance.Origin(OWNER, LICENSE, "The start of the hero"));
        files.put(WAVES,
                  new Provenance.Origin(OWNER,
                                        LICENSE,
                                        "Waves of the old remake (branch old, stage/battle/stage1.xml) as records of"
                                                 + " the original: "
                                                 + OldWaves.FILE));
        files.put(STAGE_FILE, new Provenance.Origin(OWNER, LICENSE, null));
        return Provenance.bytes(files);
    }
    // CHECKSTYLE ON: MultipleStringLiterals
}
