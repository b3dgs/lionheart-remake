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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import javax.imageio.ImageIO;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.Converter;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.Provenance;
import com.b3dgs.lionheart.convert.picture.ActorPictures;
import com.b3dgs.lionheart.convert.theme.Loading;
import com.b3dgs.lionheart.convert.theme.Water;

/**
 * The converter {@value #NAME}: the stages of {@code original/levels}, normal and hard, to the level format of the
 * engine, their tilesets, and the stage and world files of the game. For each world, {@code worlds/world-<n>}:
 * 
 * <ul>
 * <li>{@code world.json} and the {@code tilesets/<tileset>.json} and {@code .png} of its tile pictures;</li>
 * <li>{@code levels/<stage>/stage.json}, {@code level.json} (engine format: tiles, marks, entries, checkpoints,
 * exits), {@code placement.json} (the objects but the storage records of {@link StorageRecords}, the limits of the
 * camera);</li>
 * <li>the stage file whole: its levels, the type file of each enemy index of its set of objects that has a sheet
 * ({@link ActorPictures#typeFiles}), the objects of its roles ({@link Roles}) and its rules: ride, loading picture,
 * world, songs ({@link StageMusic}), first line of the hero, line of the water ({@link Water}) and blinking;</li>
 * <li>the hard version: {@code hard.json} (differences, {@link Differences}), or {@code hard/level.json} and
 * {@code hard/placement.json} for a level of its own (1_1, 2_1, 2_2, 3_1, 3_2).</li>
 * </ul>
 * 
 * <p>
 * The exits of the levels lead where the story of the game says ({@link Exits}).
 * </p>
 */
public final class LevelConverter implements Converter
{
    /** Name of the converter. */
    public static final String NAME = "level";
    /** Author of the files made from the original. */
    private static final String THALION = Provenance.THALION;
    /** License of the files made from the original. */
    private static final String ORIGINAL_LICENSE = Provenance.THALION_LICENSE;
    /** Author of the files of the structure of the game. */
    private static final String OWNER = "Byron 3D Games Studio";
    /** License of the files of the structure of the game. */
    private static final String OWN_LICENSE = "GPL-3.0-or-later";
    /** Separator of a stage and its version. */
    private static final String SLASH = "/";
    /** Suffix of the level file. */
    private static final String LEVEL_FILE = "/level.json";
    /** Extension of a JSON file. */
    private static final String JSON = ".json";
    /** Suffix of the placement file. */
    private static final String PLACEMENT_FILE = "/placement.json";
    /** Name of the member of a level of its own. */
    private static final String MEMBER_LEVEL = NAME;
    /** Name of the member of the format. */
    private static final String MEMBER_FORMAT = "format";
    /** Name of the member of the version. */
    private static final String MEMBER_VERSION = "version";
    /** Name of the member of the version of the levels. */
    private static final String MEMBER_LEVELS = "levels";
    /** Name of the folder of the hard version of a level of its own. */
    private static final String HARD_FOLDER = "/hard";
    /** Name of the file of the differences. */
    private static final String HARD_FILE = "/hard.json";
    /** Folder of the themes of a world. */
    private static final String THEME_FOLDER = "/theme/";
    /** Name of the file of a stage. */
    private static final String STAGE_FILE = "/stage.json";
    /** Extension of the pictures. */
    private static final String PNG = ".png";
    /** Width of the tile pictures, in tiles. */
    private static final int COLUMNS = 20;
    /** Size of a tile, in pixels. */
    private static final int TILE = 16;
    /**
     * First line of the hero in the copper list in the worlds 2 and 6 (docs/reference/formats/copper.md, "Lines that
     * lose their colours"; {@code view.Copper}); the others keep the default of the stage file.
     */
    private static final int HERO_LINE_HIGH = 17;
    /** The worlds whose hero starts at {@link #HERO_LINE_HIGH}. */
    private static final Set<Integer> HERO_LINE_WORLDS = Set.of(Integer.valueOf(2), Integer.valueOf(6));
    /** The worlds where a pushed hero does not blink off his dragon (requirement V6): 6-1 and 6-e. */
    private static final Set<Integer> NO_BLINK_WORLDS = Set.of(Integer.valueOf(6));

    /** The files to write, by path. */
    private final Map<String, byte[]> files = new TreeMap<>();
    /** The provenance of the files, by path. */
    private final Map<String, Provenance.Origin> origins = new HashMap<>();

    /**
     * Create the converter.
     */
    public LevelConverter()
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
        files.clear();
        origins.clear();
        final Material material = Material.read(original);
        final Map<String, List<Placement>> placements = Placement.read(original);
        final Map<String, Integer> types = Placement.readTypes(original);
        final Map<String, OriginalMap> maps = material.maps();
        final Map<String, Tilesets> tilesets = material.tilesets();
        final Map<String, String> typeFiles = ActorPictures.typeFiles(original);
        final Exits exits = Exits.load();
        writeTilesets(original, tilesets);
        for (final Stage stage : Stage.ALL)
        {
            final Levels normal = new Levels(stage, maps.get(stage.id() + SLASH + 0), tilesets.get(stage.tileset()),
                                             objects(stage, placements, 0), types, exits,
                                             CheckpointOrder.load(stage));
            Levels hard = null;
            if (stage.hard() != Stage.Hard.NONE)
            {
                hard = new Levels(stage, maps.get(stage.id() + SLASH + 1), tilesets.get(stage.tileset()),
                                  objects(stage, placements, 1), types, exits,
                                  CheckpointOrder.loadHard(stage));
            }
            convert(stage, normal, hard, typeFiles);
        }
        writeWorlds();
        final Set<String> folders = new TreeSet<>();
        for (final String path : files.keySet())
        {
            folders.add(path.substring(0, path.lastIndexOf('/')));
        }
        for (final String folder : folders)
        {
            files.put(folder + "/provenance.json", provenance(folder));
        }
        for (final Map.Entry<String, byte[]> file : files.entrySet())
        {
            output.write(file.getKey(), file.getValue());
        }
    }

    /**
     * Write the tilesets: the picture as it is and its file.
     * 
     * @param original The folder of the original.
     * @param tilesets The usual collisions, by tileset.
     * @throws IOException If a picture cannot be read.
     */
    private void writeTilesets(Path original, Map<String, Tilesets> tilesets) throws IOException
    {
        for (final Stage stage : Stage.ALL)
        {
            final String key = stage.getTilesetKey();
            if (files.containsKey(key))
            {
                continue;
            }
            final byte[] picture = Files.readAllBytes(original.resolve("tiles").resolve(stage.tileset() + PNG));
            final java.awt.image.BufferedImage image = ImageIO.read(new java.io.ByteArrayInputStream(picture));
            if (image.getWidth() != COLUMNS * TILE || image.getHeight() % TILE != 0)
            {
                throw new IOException(stage.tileset() + ".png: " + image.getWidth() + "x" + image.getHeight());
            }
            final String png = key.substring(0, key.length() - JSON.length()) + PNG;
            put(png, picture, THALION, ORIGINAL_LICENSE);
            put(key,
                tilesets.get(stage.tileset()).write(png, COLUMNS, image.getHeight() / TILE),
                THALION,
                ORIGINAL_LICENSE);
        }
    }

    /**
     * Convert a stage.
     * 
     * @param stage The stage.
     * @param normal The normal level.
     * @param hard The hard level, {@code null} for none.
     * @param typeFiles The type file of each actor that has a sheet, by {@code set/enemy}.
     */
    private void convert(Stage stage, Levels normal, Levels hard, Map<String, String> typeFiles)
    {
        final String folder = stage.getFolder();
        put(folder + LEVEL_FILE, normal.getLevel(), THALION, ORIGINAL_LICENSE);
        put(folder + PLACEMENT_FILE, normal.getPlacement(), THALION, ORIGINAL_LICENSE);
        final String[] hardMember = hard != null ? convertHard(stage, normal, hard) : null;
        put(folder + STAGE_FILE, stageFile(stage, hardMember, typeFiles), OWNER, OWN_LICENSE);
    }

    /**
     * Write the hard version of a stage.
     * 
     * @param stage The stage.
     * @param normal The normal level.
     * @param hard The hard level.
     * @return The member of the stage file and its key, {@code null} when the hard level is the normal one.
     */
    private String[] convertHard(Stage stage, Levels normal, Levels hard)
    {
        final String folder = stage.getFolder();
        String[] member = null;
        if (stage.hard() == Stage.Hard.OWN)
        {
            put(folder + HARD_FOLDER + LEVEL_FILE, hard.getLevel(), THALION, ORIGINAL_LICENSE);
            put(folder + HARD_FOLDER + PLACEMENT_FILE, hard.getPlacement(), THALION, ORIGINAL_LICENSE);
            member = new String[]{MEMBER_LEVEL, folder + HARD_FOLDER + LEVEL_FILE};
        }
        else
        {
            final List<byte[]> level = Differences.compare(normal.getLevel(), hard.getLevel());
            final List<byte[]> placement = Differences.compare(normal.getPlacement(), hard.getPlacement());
            if (!level.isEmpty() || !placement.isEmpty())
            {
                put(folder + HARD_FILE, Differences.write(level, placement), THALION, ORIGINAL_LICENSE);
                member = new String[]{"differences", folder + HARD_FILE};
            }
        }
        return member;
    }

    /**
     * Get the objects of a stage.
     * 
     * @param stage The stage.
     * @param placements The objects, by stage and hard flag.
     * @param hard {@code 1} for the hard version.
     * @return The objects, those of the normal version when the stage has no hard objects, without the storage
     *         records ({@link StorageRecords}).
     */
    private static List<Placement> objects(Stage stage, Map<String, List<Placement>> placements, int hard)
    {
        final List<Placement> found = placements.get(stage.id() + SLASH + hard);
        if (found != null)
        {
            return StorageRecords.keep(stage.id(), hard, found);
        }
        return StorageRecords.keep(stage.id(), 0, placements.get(stage.id() + SLASH + 0));
    }

    /**
     * Write a stage file.
     * 
     * @param stage The stage.
     * @param hard The member of the hard difficulty and its key, {@code null} for the same level.
     * @param typeFiles The type file of each actor that has a sheet, by {@code set/enemy}.
     * @return The bytes.
     * @throws IllegalStateException If the object of a role has no type file.
     */
    public static byte[] stageFile(Stage stage, String[] hard, Map<String, String> typeFiles)
    {
        final JsonWriter writer = new JsonWriter();
        writeStart(writer, stage, stage);
        writer.beginObject().name(MEMBER_LEVELS).value("normal").endObject();
        writer.beginObject().name(MEMBER_LEVELS).value("hard");
        if (hard != null)
        {
            writer.name(hard[0]).value(hard[1]);
        }
        writer.endObject();
        writeEnd(writer, stage, Loading.picture(stage), typeFiles);
        return writer.toBytes();
    }

    /**
     * Write the stage file of a level of one version, made with the material of a stage of the original: its theme, its
     * actors, its roles, its songs and its rules.
     * 
     * @param stage The stage, its own level file in its folder.
     * @param model The stage of the original.
     * @param levels The version of the levels that plays it.
     * @param loading The picture shown while it loads, {@code null} for none.
     * @param typeFiles The type file of each actor that has a sheet, by {@code set/enemy}.
     * @return The bytes.
     * @throws IllegalStateException If the object of a role has no type file.
     */
    public static byte[] stageFile(Stage stage, Stage model, String levels, String loading,
                                   Map<String, String> typeFiles)
    {
        final JsonWriter writer = new JsonWriter();
        writeStart(writer, stage, model);
        writer.beginObject().name(MEMBER_LEVELS).value(levels).endObject();
        writeEnd(writer, model, loading, typeFiles);
        return writer.toBytes();
    }

    /**
     * Write the start of a stage file: its theme, its level, the start of its difficulties.
     * 
     * @param writer The writer.
     * @param stage The stage.
     * @param model The stage of its theme.
     */
    private static void writeStart(JsonWriter writer, Stage stage, Stage model)
    {
        writer.beginObject();
        writer.name(MEMBER_FORMAT).value("lionheart.stage");
        writer.name(MEMBER_VERSION).value(1);
        writer.name("theme").value(model.getWorldFolder() + THEME_FOLDER + model.getName() + JSON);
        writer.name(MEMBER_LEVEL).value(stage.getFolder() + LEVEL_FILE);
        writer.name("difficulties").beginArray();
    }

    /**
     * Write the end of a stage file: the end of its difficulties, its actors, its roles and its rules.
     * 
     * @param writer The writer, in the difficulties.
     * @param stage The stage of the actors and of the rules.
     * @param loading The picture shown while it loads, {@code null} for none.
     * @param typeFiles The type file of each actor that has a sheet, by {@code set/enemy}.
     */
    private static void writeEnd(JsonWriter writer, Stage stage, String loading, Map<String, String> typeFiles)
    {
        writer.endArray();
        writeActors(writer, stage, typeFiles);
        writeRoles(writer, stage, typeFiles);
        writeRules(writer, stage, loading);
        writer.endObject();
    }

    /**
     * Write the member {@code actors}: the type file of each enemy index of the set of the stage that has a sheet.
     * 
     * @param writer The writer, in the root object.
     * @param stage The stage.
     * @param typeFiles The type file of each actor that has a sheet, by {@code set/enemy}.
     */
    private static void writeActors(JsonWriter writer, Stage stage, Map<String, String> typeFiles)
    {
        final String prefix = stage.objects() + SLASH;
        final Map<Integer, String> actors = new TreeMap<>();
        for (final Map.Entry<String, String> actor : typeFiles.entrySet())
        {
            if (actor.getKey().startsWith(prefix))
            {
                actors.put(Integer.valueOf(actor.getKey().substring(prefix.length())), actor.getValue());
            }
        }
        writer.name("actors").beginObject();
        for (final Map.Entry<Integer, String> actor : actors.entrySet())
        {
            writer.name(actor.getKey().toString()).value(actor.getValue());
        }
        writer.endObject();
    }

    /**
     * Write the member {@code objects}: the type file of the object of each role of the stage ({@link Roles}).
     * 
     * @param writer The writer, in the root object.
     * @param stage The stage.
     * @param typeFiles The type file of each actor that has a sheet, by {@code set/enemy}.
     * @throws IllegalStateException If the object of a role has no type file.
     */
    private static void writeRoles(JsonWriter writer, Stage stage, Map<String, String> typeFiles)
    {
        writer.name("objects").beginObject();
        for (final Map.Entry<String, Integer> role : Roles.of(stage).entrySet())
        {
            final String actor = stage.objects() + SLASH + role.getValue();
            final String file = typeFiles.get(actor);
            if (file == null)
            {
                throw new IllegalStateException("Stage " + stage.getName() + ": the " + role.getKey() + " " + actor
                                                + " has no sheet");
            }
            writer.name(role.getKey()).value(file);
        }
        writer.endObject();
    }

    /**
     * Write the member {@code rules}.
     * 
     * @param writer The writer, in the root object.
     * @param stage The stage.
     * @param loading The picture shown while it loads, {@code null} for none.
     */
    private static void writeRules(JsonWriter writer, Stage stage, String loading)
    {
        writer.name("rules").beginObject();
        if (stage.ride())
        {
            writer.name("ride").value(true);
        }
        if (loading != null)
        {
            writer.name("loading").value(loading);
        }
        writer.name("world").value(stage.world());
        StageMusic.writeStage(writer, stage);
        if (HERO_LINE_WORLDS.contains(Integer.valueOf(stage.world())))
        {
            writer.name("heroLine").value(HERO_LINE_HIGH);
        }
        if (Water.has(stage))
        {
            writer.name("water").value(Water.line(stage));
        }
        if (NO_BLINK_WORLDS.contains(Integer.valueOf(stage.world())))
        {
            writer.name("blink").value(false);
        }
        StageMusic.writeEvents(writer, stage);
        writer.endObject();
    }

    /**
     * Write the file of each world.
     */
    private void writeWorlds()
    {
        final Map<Integer, List<Stage>> worlds = new LinkedHashMap<>();
        for (final Stage stage : Stage.ALL)
        {
            worlds.computeIfAbsent(Integer.valueOf(stage.world()), key -> new ArrayList<>()).add(stage);
        }
        for (final Map.Entry<Integer, List<Stage>> world : new TreeMap<>(worlds).entrySet())
        {
            final JsonWriter writer = new JsonWriter();
            writer.beginObject();
            writer.name(MEMBER_FORMAT).value("lionheart.world");
            writer.name(MEMBER_VERSION).value(1);
            writer.name("title").value("world." + world.getKey());
            writer.name("stages").beginArray();
            for (final Stage stage : world.getValue())
            {
                writer.value(stage.getFolder() + STAGE_FILE);
            }
            writer.endArray();
            writer.endObject();
            put(world.getValue().get(0).getWorldFolder() + "/world.json", writer.toBytes(), OWNER, OWN_LICENSE);
        }
    }

    /**
     * Add a file.
     * 
     * @param path The path in the resources.
     * @param bytes The content.
     * @param author The author.
     * @param license The license.
     */
    private void put(String path, byte[] bytes, String author, String license)
    {
        files.put(path, bytes);
        final String comment = ORIGINAL_LICENSE.equals(license) ? Provenance.FROM_ORIGINAL : null;
        origins.put(path, new Provenance.Origin(author, license, comment));
    }

    /**
     * Write the provenance of a folder.
     * 
     * @param folder The folder.
     * @return The bytes.
     */
    private byte[] provenance(String folder)
    {
        final Map<String, Provenance.Origin> inside = new TreeMap<>();
        for (final Map.Entry<String, Provenance.Origin> file : origins.entrySet())
        {
            final String path = file.getKey();
            if (path.substring(0, path.lastIndexOf('/')).equals(folder))
            {
                inside.put(path.substring(folder.length() + 1), file.getValue());
            }
        }
        return Provenance.bytes(inside);
    }
}
