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

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionheart.convert.Converter;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.Provenance;
import com.b3dgs.lionheart.convert.Tables;
import com.b3dgs.lionheart.convert.picture.IndexedPicture;
import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * The converter {@value #NAME}: the world Desert drawn for the remake (requirement W5, docs/remake/desert.md), from
 * {@code original/desert} to {@code worlds/desert}: the world file, the tileset, three stages with their level,
 * placement and stage file, the nine themes (each stage in each of the three themes) and their pictures, the picture
 * of the loading, the blocks and the catalogue of the editor, the records of the monsters and their sheets
 * ({@link MonsterFiles}); the type files of the actors are made by hand. The boss is written by batch G39.
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling|ClassFanOutComplexity
public final class DesertConverter implements Converter
// CHECKSTYLE ON: ClassDataAbstractionCoupling|ClassFanOutComplexity
{
    /** Name of the converter. */
    public static final String NAME = "desert";
    /** Width of the loading picture. */
    static final int LOADING_WIDTH = 320;
    /** Height of the loading picture. */
    static final int LOADING_HEIGHT = 169;
    /** Number of the colours of the sun and of the moon. */
    private static final int LIGHT_COLORS = 3;
    /** Number of the colours of the tiles. */
    private static final int TILE_COLORS = 6;
    /** Extension of a picture. */
    private static final String PNG = ".png";
    /** Extension of a JSON file. */
    private static final String JSON = ".json";
    /** Extension of a table. */
    private static final String TSV = ".tsv";
    /** Folder of the themes. */
    private static final String THEME = DesertStage.WORLD + "theme/";
    /** Folder of the files of the editor. */
    private static final String BRUSH = DesertStage.WORLD + "brush/";
    /** The tileset without extension. */
    private static final String TILESET = DesertStage.WORLD + "tilesets/" + DesertStage.TILESET;
    /** Folder of the layers in {@code original/desert}. */
    private static final String LAYERS = "layers/";
    /** The picture of the tiles. */
    private static final String TILES = "tiles.png";
    /**
     * Colours 1 to 3 of the pictures of the waves of the game as converted, {@code panel/waves.png}: the waves and the
     * bubbles of the quicksand are written in them, so that the game gives them the colours of the surface of the
     * theme.
     */
    private static final String[] WAVE_COLOURS =
    {
        "164", "043", "021"
    };
    /** Name of the tile layer. */
    private static final String GROUND = "ground";
    /** The layer pictures of a theme: name in the game, picture in {@code layers/}, key of its colours. */
    private static final String[][] PICTURES =
    {
        {
            ThemeFiles.CLOUDS, ThemeFiles.CLOUDS, ThemeFiles.CLOUDS
        },
        {
            ThemeFiles.FAR, "mountains_far", ThemeFiles.MOUNTAINS
        },
        {
            ThemeFiles.NEAR, "mountains_near", ThemeFiles.MOUNTAINS
        },
        {
            ThemeFiles.PLAIN, ThemeFiles.PLAIN, ThemeFiles.PLAIN
        },
    };
    /** Origin of the files made from {@code original/desert}. */
    private static final Provenance.Origin DRAWN = new Provenance.Origin("Drawn with Claude for the owner of this"
                                                                         + " repository, 2026, by the program"
                                                                         + " original/desert/Desert.java",
                                                                         "GPL-3.0-or-later",
                                                                         "Converted from original/desert. Licence of"
                                                                                             + " the code of the"
                                                                                             + " remake, by decision"
                                                                                             + " of the repository"
                                                                                             + " owner");

    /** The files written, by path. */
    private final Map<String, byte[]> files = new TreeMap<>();
    /** The files made from the pictures of the original game, by path. */
    private final Set<String> fromGame = new HashSet<>();

    /**
     * Create the converter.
     */
    public DesertConverter()
    {
        super();
    }

    /**
     * Get the colours 1 to 3 of the picture of a sun or a moon, those that take the colours of the sky.
     * 
     * @param picture The picture.
     * @return The colours, three hexadecimal digits each.
     */
    static String[] getLightColours(IndexedPicture picture)
    {
        final String[] colours = new String[LIGHT_COLORS];
        for (int i = 0; i < colours.length; i++)
        {
            colours[i] = ThemeColor.name(picture.getPalette()[i + 1]);
        }
        return colours;
    }

    /**
     * Draw a picture again with other colours: the index {@code k} from 1 takes the colour {@code k - 1}, the index 0
     * stays transparent.
     * 
     * @param source The picture.
     * @param colours The new colours, three hexadecimal digits each.
     * @return The picture.
     */
    static IndexedPicture recolour(IndexedPicture source, String[] colours)
    {
        final int[] palette = new int[colours.length + 1];
        for (int i = 0; i < colours.length; i++)
        {
            palette[i + 1] = ThemeColor.parse(colours[i]);
        }
        final IndexedPicture picture = new IndexedPicture(source.getWidth(), source.getHeight(), palette, 0);
        picture.copy(source, 0, 0, source.getWidth(), source.getHeight(), 0, 0);
        return picture;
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
        final TileTable table = new TileTable(source.resolve("tiles.tsv"));
        final IndexedPicture tiles = IndexedPicture.read(source.resolve(TILES));
        files.put(TILESET + PNG, tiles.toPng());
        files.put(TILESET + JSON, table.write(TILESET + PNG, tiles.getHeight() / TileTable.CELL));
        for (final DesertStage stage : DesertStage.ALL)
        {
            final TileLayer layer = StageFiles.getTiles(GROUND,
                                                        TILESET + JSON,
                                                        CellGrid.read(source.resolve(stage.file() + TSV),
                                                                      CellGrid.DECIMAL),
                                                        CellGrid.read(source.resolve(stage.file() + "-ground" + TSV),
                                                                      CellGrid.HEXADECIMAL),
                                                        table);
            final String folder = DesertStage.getFolder(stage.name());
            final List<String[]> objects = Tables.rows(source.resolve(stage.file() + "-objects" + TSV));
            files.put(folder + "level.json", StageFiles.writeLevel(stage, layer, objects));
            files.put(folder + "placement.json", StageFiles.writePlacement(layer, objects));
            files.put(folder + "stage.json", StageFiles.writeStage(stage, BossFiles.getParts(original)));
        }
        convertThemes(source);
        files.put(ThemeFiles.WAVES,
                  recolour(IndexedPicture.read(source.resolve(LAYERS + "waves" + PNG)), WAVE_COLOURS).toPng());
        files.put(ThemeFiles.BUBBLES,
                  recolour(IndexedPicture.read(source.resolve(LAYERS + "bubble" + PNG)), WAVE_COLOURS).toPng());
        fromGame.clear();
        fromGame.addAll(MonsterFiles.write(original, tiles.getPalette(), files));
        BossFiles.write(original, files);
        final ThemeColours drawn = ThemeColours.read(source, DesertStage.THEMES.get(1));
        final String[] colours = new String[TILE_COLORS];
        for (int i = 0; i < colours.length; i++)
        {
            colours[i] = ThemeColor.name(tiles.getPalette()[i + 1]);
        }
        files.put(THEME + DesertStage.TILESET + JSON, ThemeFiles.writeDrawn(drawn.sky().get(0)[1], colours));
        files.put(THEME + "loading" + PNG, drawLoading(IndexedPicture.read(source.resolve("loading.png"))).toPng());
        files.put(BRUSH + "blocks.json",
                  BrushFiles.writeBlocks(TILESET + JSON, Tables.rows(source.resolve("pieces.tsv"))));
        files.put(BRUSH + "catalogue.json",
                  BrushFiles.writeCatalogue(StageFiles.getTiles(GROUND,
                                                                TILESET + JSON,
                                                                CellGrid.read(source.resolve("catalogue.tsv"),
                                                                              CellGrid.DECIMAL),
                                                                CellGrid.read(source.resolve("catalogue-ground.tsv"),
                                                                              CellGrid.HEXADECIMAL),
                                                                table)));
        files.put(DesertStage.WORLD + "world" + JSON, writeWorld());
        write(output);
    }

    /**
     * Convert the three themes: the theme of each stage in each of them, their layer pictures, the sun and the moon.
     * 
     * @param source The folder of the Desert.
     * @throws IOException If a file cannot be read.
     */
    private void convertThemes(Path source) throws IOException
    {
        final Map<String, String[]> lights = new TreeMap<>();
        for (final String body : List.of("sun", "moon"))
        {
            final IndexedPicture picture = IndexedPicture.read(source.resolve(LAYERS + body + PNG));
            files.put(THEME + body + PNG, picture.toPng());
            lights.put(body, getLightColours(picture));
        }
        for (final String name : DesertStage.THEMES)
        {
            final ThemeColours colours = ThemeColours.read(source, name);
            for (final DesertStage stage : DesertStage.ALL)
            {
                files.put(THEME + stage.getTheme(name) + JSON,
                          ThemeFiles.write(stage, colours, lights.get(colours.get("body"))));
            }
            for (final String[] picture : PICTURES)
            {
                final IndexedPicture layer = IndexedPicture.read(source.resolve(LAYERS + picture[1] + PNG));
                files.put(THEME + ThemeFiles.picture(name, picture[0]),
                          recolour(layer, colours.colours(picture[2])).toPng());
            }
        }
    }

    /**
     * Check the loading picture, copied as it is: it holds the golden frame of the loading pictures of the game, at
     * their size.
     * 
     * @param source The picture.
     * @return The picture.
     * @throws IllegalArgumentException If it is not of the size of the loading pictures.
     */
    private static IndexedPicture drawLoading(IndexedPicture source)
    {
        if (source.getWidth() != LOADING_WIDTH || source.getHeight() != LOADING_HEIGHT)
        {
            throw new IllegalArgumentException(String.format("Loading picture of %d x %d expected: %d x %d",
                                                             LOADING_WIDTH,
                                                             LOADING_HEIGHT,
                                                             source.getWidth(),
                                                             source.getHeight()));
        }
        return source;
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
        writer.name("title").value("world." + StageFiles.WORLD_NUMBER);
        writer.name("stages").beginArray();
        for (final DesertStage stage : DesertStage.ALL)
        {
            writer.value(DesertStage.getFolder(stage.name()) + "stage" + JSON);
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
        final Map<String, Map<String, Provenance.Origin>> folders = new TreeMap<>();
        for (final Map.Entry<String, byte[]> file : files.entrySet())
        {
            final int slash = file.getKey().lastIndexOf('/') + 1;
            final Provenance.Origin origin = fromGame.contains(file.getKey()) ? Provenance.Origin.ORIGINAL : DRAWN;
            folders.computeIfAbsent(file.getKey().substring(0, slash), key -> new TreeMap<>())
                   .put(file.getKey().substring(slash), origin);
            output.write(file.getKey(), file.getValue());
        }
        for (final Map.Entry<String, Map<String, Provenance.Origin>> folder : folders.entrySet())
        {
            output.write(folder.getKey() + "provenance.json", Provenance.bytes(folder.getValue()));
        }
    }
}
