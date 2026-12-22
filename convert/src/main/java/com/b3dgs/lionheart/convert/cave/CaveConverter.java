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

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import com.b3dgs.lionheart.convert.Converter;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.Provenance;
import com.b3dgs.lionheart.convert.level.LevelConverter;
import com.b3dgs.lionheart.convert.level.Levels;
import com.b3dgs.lionheart.convert.level.Material;
import com.b3dgs.lionheart.convert.level.Placement;
import com.b3dgs.lionheart.convert.level.Stage;
import com.b3dgs.lionheart.convert.picture.ActorPictures;

/**
 * The converter {@value #NAME}: the third spider cave (requirement W4, docs/remake/third-cave.md), the stage
 * {@code 2-3} of world 2, that the original does not have. It has the tileset and the objects of 2-2, in shifted
 * colours, and no picture of its own:
 * 
 * <ul>
 * <li>{@code levels/2-3/level.json}: the tiles of {@code cave3-map.tsv} ({@link CaveMap}), the start, the checkpoints
 * and the exit of the old remake ({@link CavePlaces});</li>
 * <li>{@code levels/2-3/placement.json}: the objects of the old remake as records of world 2
 * ({@link CaveObjects});</li>
 * <li>{@code levels/2-3/stage.json}: the actors, the roles and the rules of 2-2;</li>
 * <li>{@code theme/2-3.json}: the palette of 2-2 and its shift ({@link CaveTheme}). Its provenance is in the override
 * of the folder, written by hand: the converter {@code theme} writes the one of the other themes.</li>
 * </ul>
 */
public final class CaveConverter implements Converter
{
    /** Name of the converter. */
    public static final String NAME = "cave";
    /** The stage: the tileset and the set of objects of 2_2, one version for every difficulty. */
    static final Stage STAGE = new Stage("2_3", 2, "2_1", "cave3-map", Stage.Hard.NONE, 4, "2_x", false);
    /** Folder of the tables, from the folder that holds {@code original}. */
    private static final String FORMATS = "docs/reference/formats";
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

    /**
     * Create the converter.
     */
    public CaveConverter()
    {
        super();
    }

    /**
     * Get the folder of the tables measured on the old remake.
     * 
     * @param original The folder of the original material, beside {@code docs}.
     * @return The folder.
     */
    static Path getFormats(Path original)
    {
        return original.toAbsolutePath().normalize().resolveSibling(FORMATS);
    }

    @Override
    public String getName()
    {
        return NAME;
    }

    @Override
    public void convert(Path original, Output output) throws IOException
    {
        final Path formats = getFormats(original);
        final CaveObjects objects = new CaveObjects(CaveMap.read(formats), CavePlaces.load());
        final Levels levels = Levels.alone(STAGE,
                                           objects.getMap(),
                                           Material.read(original).tilesets().get(STAGE.tileset()),
                                           objects.getRecords(),
                                           Placement.readTypes(original));
        final String folder = STAGE.getFolder() + "/";
        output.write(folder + LEVEL, levels.getLevel());
        output.write(folder + PLACEMENT, levels.getPlacement());
        output.write(folder + STAGE_FILE, LevelConverter.stageFile(STAGE, null, ActorPictures.typeFiles(original)));
        output.write(folder + "provenance.json", provenance());
        output.write(STAGE.getWorldFolder() + "/theme/" + STAGE.getName() + ".json",
                     CaveTheme.write(original, formats));
    }

    /**
     * Write the provenance of the folder of the level.
     * 
     * @return The bytes.
     */
    private static byte[] provenance()
    {
        final Map<String, Provenance.Origin> files = new LinkedHashMap<>();
        files.put(LEVEL,
                  new Provenance.Origin(OWNER,
                                        OWN_LICENSE,
                                        "Level of the old remake (branch old) in tiles of 2_2, from"
                                                     + " docs/reference/formats/cave3-map.tsv; its places from "
                                                     + CavePlaces.SOURCE));
        files.put(PLACEMENT,
                  new Provenance.Origin(OWNER,
                                        OWN_LICENSE,
                                        "Places of the objects of the old remake (branch old), " + CavePlaces.SOURCE));
        files.put(STAGE_FILE, new Provenance.Origin(OWNER, OWN_LICENSE, null));
        return Provenance.bytes(files);
    }
}
