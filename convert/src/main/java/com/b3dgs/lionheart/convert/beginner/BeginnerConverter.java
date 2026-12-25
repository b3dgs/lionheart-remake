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
package com.b3dgs.lionheart.convert.beginner;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionheart.convert.Converter;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.Provenance;
import com.b3dgs.lionheart.convert.level.CheckpointOrder;
import com.b3dgs.lionheart.convert.level.Exits;
import com.b3dgs.lionheart.convert.level.LevelConverter;
import com.b3dgs.lionheart.convert.level.Levels;
import com.b3dgs.lionheart.convert.level.Material;
import com.b3dgs.lionheart.convert.level.OriginalMap;
import com.b3dgs.lionheart.convert.level.Placement;
import com.b3dgs.lionheart.convert.level.Stage;
import com.b3dgs.lionheart.convert.picture.ActorPictures;

/**
 * The converter {@value #NAME}: the levels of the difficulty beginner (docs/remake/beginner.md), those of the old
 * remake in tiles and objects of the original, one stage per world. Each stage of {@link BeginnerStage#ALL} has its
 * folder {@code worlds/world-<n>/levels/<stage>}:
 * 
 * <ul>
 * <li>{@code level.json}: the tiles of its table ({@link BeginnerTables}), or of its model; its start, its checkpoints
 * and its exits, which lead where the chain {@value #LEVELS} of the story says ({@link Exits});</li>
 * <li>{@code placement.json}: the objects of its table;</li>
 * <li>{@code stage.json}: the theme, the actors, the roles, the songs and the rules of its model. No picture is
 * written.</li>
 * </ul>
 */
public final class BeginnerConverter implements Converter
{
    /** The picture shown while the first stage of a world loads, in the folder of the world. */
    private static final String LOADING = "/theme/loading.png";
    /** Name of the converter, and version of the levels it makes. */
    public static final String NAME = "beginner";
    /** Version of the levels that plays the chain of the story. */
    static final String LEVELS = NAME;
    /** Name of the level file. */
    private static final String LEVEL = "level.json";
    /** Name of the placement file. */
    private static final String PLACEMENT = "placement.json";
    /** Name of the stage file. */
    private static final String STAGE_FILE = "stage.json";
    /** Author of the files of the remake. */
    private static final String OWNER = "Byron 3D Games Studio";
    /** License of the files of the remake. */
    private static final String OWN_LICENSE = "GPL-3.0-or-later";
    /** Suffix of the key of a normal map. */
    private static final String NORMAL = "/0";
    /** Tile of the cells without drawing in the worlds 1 and 2, whose tile 0 is drawn. */
    private static final int BLANK_FIRST = 12;
    /** The last world of the tile {@link #BLANK_FIRST}. */
    private static final int LAST_FIRST = 2;

    /**
     * Create the converter.
     */
    public BeginnerConverter()
    {
        super();
    }

    /**
     * Get the map of a stage.
     * 
     * @param stage The stage.
     * @param material The maps of the original.
     * @return The map of its table, or the map of its model.
     * @throws IOException If the table cannot be read.
     */
    static OriginalMap getMap(BeginnerStage stage, Material material) throws IOException
    {
        if (stage.hasMap())
        {
            return BeginnerTables.readMap(stage, stage.stage().world() <= LAST_FIRST ? BLANK_FIRST : 0);
        }
        return material.maps().get(stage.model().id() + NORMAL);
    }

    @Override
    public String getName()
    {
        return NAME;
    }

    @Override
    public void convert(Path original, Output output) throws IOException
    {
        final Material material = Material.read(original);
        final Map<String, Integer> types = Placement.readTypes(original);
        final Map<String, String> typeFiles = ActorPictures.typeFiles(original);
        final Exits exits = Exits.load(LEVELS, BeginnerStage.getTargets());
        for (final BeginnerStage beginner : BeginnerStage.ALL)
        {
            final Stage stage = beginner.stage();
            final List<Placement> objects = BeginnerTables.readObjects(beginner);
            final Levels levels = new Levels(stage,
                                             getMap(beginner, material),
                                             material.tilesets().get(stage.tileset()),
                                             objects,
                                             types,
                                             exits,
                                             CheckpointOrder.load(stage));
            final String folder = stage.getFolder() + "/";
            output.write(folder + LEVEL, levels.getLevel());
            output.write(folder + PLACEMENT, levels.getPlacement());
            output.write(folder + STAGE_FILE,
                         LevelConverter.stageFile(stage,
                                                  beginner.model(),
                                                  LEVELS,
                                                  beginner.loading() ? stage.getWorldFolder() + LOADING : null,
                                                  typeFiles));
            output.write(folder + "provenance.json", provenance(beginner));
        }
    }

    /**
     * Write the provenance of the files of a stage.
     * 
     * @param beginner The stage.
     * @return The bytes.
     */
    private static byte[] provenance(BeginnerStage beginner)
    {
        final String name = beginner.stage().getName();
        final Map<String, Provenance.Origin> files = new LinkedHashMap<>();
        final Provenance.Origin level;
        if (beginner.hasMap())
        {
            level = new Provenance.Origin(OWNER,
                                          OWN_LICENSE,
                                          "Level of the old remake (branch old) in tiles of the original: "
                                                       + name
                                                       + BeginnerTables.MAP);
        }
        else
        {
            level = Provenance.Origin.ORIGINAL;
        }
        files.put(LEVEL, level);
        files.put(PLACEMENT,
                  new Provenance.Origin(OWNER,
                                        OWN_LICENSE,
                                        "Objects of the old remake (branch old) as records of the original: "
                                                     + name
                                                     + BeginnerTables.OBJECTS));
        files.put(STAGE_FILE, new Provenance.Origin(OWNER, OWN_LICENSE, null));
        return Provenance.bytes(files);
    }
}
