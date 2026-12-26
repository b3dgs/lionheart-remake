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

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.Converter;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.Provenance;
import com.b3dgs.lionheart.convert.picture.IndexedPicture;

/**
 * The converter {@value #NAME}: the world Underworld of the old remake (requirement W3, docs/remake/underworld.md),
 * from {@code original/underworld} to {@code worlds/underworld}: the world file, one tileset, three stages with their
 * level, placement and theme, the sheets of the actors and the picture of the loading. The maps are the large ones of
 * the old remake for every difficulty. The type files of the actors are written by hand beside the sheets.
 */
public final class UnderworldConverter implements Converter
{
    /** Name of the converter. */
    public static final String NAME = "underworld";
    /** Number of the world in the keys of the texts. */
    static final int WORLD_NUMBER = 9;
    /** Extension of a picture. */
    private static final String PNG = ".png";
    /** Extension of a JSON file. */
    private static final String JSON = ".json";
    /** Folder of the stage files of the old remake, and name of ours. */
    private static final String STAGE = "stage";
    /** Folder of the sheets. */
    private static final String SPRITES = UnderworldStage.WORLD + "sprites/";
    /** Folder of the themes. */
    private static final String THEME = UnderworldStage.WORLD + "theme/";
    /** The tileset without extension. */
    private static final String TILESET = UnderworldStage.WORLD + "tilesets/" + UnderworldStage.TILESET;
    /** Origin of the files made from the old remake. */
    private static final Provenance.Origin OLD = new Provenance.Origin("Byron 3D Games Studio, old remake of Lionheart."
                                                                       + " Author of the drawings to be confirmed",
                                                                       "GPL-3.0-or-later",
                                                                       "Converted from original/underworld (old remake,"
                                                                                           + " branch old, commit"
                                                                                           + " 46c2eeb)");

    /** The files written, by path. */
    private final Map<String, byte[]> files = new TreeMap<>();

    /**
     * Create the converter.
     */
    public UnderworldConverter()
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
        final Path source = original.resolve(NAME);
        final OldGroups groups = new OldGroups(source.resolve("level/groups.xml"));
        final IndexedPicture tiles = IndexedPicture.read(source.resolve("level/0.png"));
        final int[] palette = readPalette(source, tiles);
        final IndexedPicture water = IndexedPicture.read(source.resolve("raster/water.png"));
        for (final UnderworldStage stage : UnderworldStage.ALL)
        {
            final OldMap map = OldMap.read(source.resolve("level")
                                                 .resolve(stage.set())
                                                 .resolve(stage.file() + ".lvl"));
            final OldStage places = OldStage.read(source.resolve(STAGE)
                                                        .resolve(stage.set())
                                                        .resolve(stage.places() + ".xml"));
            final OldObjects objects = new OldObjects(map, groups, places.entities());
            final String folder = UnderworldStage.getFolder(stage.name());
            files.put(folder + "level.json", LevelFiles.writeLevel(stage, map, places, objects));
            files.put(folder + "placement.json", LevelFiles.writePlacement(map, objects.getRecords()));
            files.put(folder + "stage.json", LevelFiles.writeStage(stage));
            files.put(THEME + stage.name() + JSON,
                      ThemeFiles.write(places.tide(),
                                       palette,
                                       water,
                                       TileGradation.of(stage),
                                       map.height() * OldMap.TILE));
        }
        final IndexedPicture sheet = OldSheets.drawTiles(tiles);
        files.put(TILESET + PNG, sheet.toPng());
        files.put(TILESET + JSON,
                  groups.write(TILESET + PNG, OldSheets.TILE_COLUMNS, sheet.getHeight() / OldMap.TILE));
        for (final OldActor actor : OldActor.getWithBoss())
        {
            final IndexedPicture picture = OldSheets.draw(actor, readPicture(source, actor.picture()));
            final String image = SPRITES + actor.name() + PNG;
            files.put(image, picture.toPng());
            files.put(SPRITES + actor.name() + JSON, OldSheets.write(actor, picture, image));
        }
        files.put(THEME + "loading" + PNG, OldSheets.drawLoading(readPicture(source, "pic7")).toPng());
        files.put(UnderworldStage.WORLD + "world" + JSON, writeWorld());
        write(output);
    }

    /**
     * Read a picture.
     * 
     * @param source The folder of the old remake.
     * @param name The name of the picture, without extension.
     * @return The picture.
     * @throws IOException If it cannot be read.
     */
    private static IndexedPicture readPicture(Path source, String name) throws IOException
    {
        return IndexedPicture.read(source.resolve(name + PNG));
    }

    /**
     * Read the colours of the registers: those of the tiles, of the actors, then of the boss.
     * 
     * @param source The folder of the old remake.
     * @param tiles The sheet of the tiles.
     * @return The colours.
     * @throws IOException If a picture cannot be read.
     */
    private static int[] readPalette(Path source, IndexedPicture tiles) throws IOException
    {
        final List<IndexedPicture> pictures = new ArrayList<>(List.of(tiles));
        for (final OldActor actor : OldActor.getWithBoss())
        {
            pictures.add(readPicture(source, actor.picture()));
        }
        return OldColours.getPalette(pictures);
    }

    /**
     * Write the file of the world.
     * 
     * @return The bytes.
     */
    private static byte[] writeWorld()
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name("format").value("lionheart.world");
        writer.name("version").value(1);
        writer.name("title").value("world." + WORLD_NUMBER);
        writer.name("stages").beginArray();
        for (final UnderworldStage stage : UnderworldStage.ALL)
        {
            writer.value(UnderworldStage.getFolder(stage.name()) + STAGE + JSON);
        }
        writer.endArray();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Write the files, with the provenance of each folder.
     * 
     * @param output The output.
     * @throws IOException If a file cannot be written.
     */
    private void write(Output output) throws IOException
    {
        final Map<String, List<String>> folders = new TreeMap<>();
        for (final Map.Entry<String, byte[]> file : files.entrySet())
        {
            final int slash = file.getKey().lastIndexOf('/') + 1;
            folders.computeIfAbsent(file.getKey().substring(0, slash), key -> new ArrayList<>())
                   .add(file.getKey().substring(slash));
            output.write(file.getKey(), file.getValue());
        }
        for (final Map.Entry<String, List<String>> folder : folders.entrySet())
        {
            output.write(folder.getKey() + "provenance.json", Provenance.bytes(folder.getValue(), OLD));
        }
    }
}
