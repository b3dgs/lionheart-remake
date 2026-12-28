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
package com.b3dgs.lionheart.hero;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * The names of the poses of the hero: for each picture of the table {@code hero/frames.json}, the first animation of
 * its sheet, {@code hero/hero.json} or {@code hero/hero-hang.json}, that shows it ("run", "stand", "jump", ...). The
 * moves choose the picture of each step themselves, so the durations of the frames of the sheets do not count for them.
 */
public final class PoseNames
{
    /** Key of the table of the pictures. */
    public static final ResourceKey PICTURES = new ResourceKey("hero/frames.json");
    /** Name of a picture that no animation shows. */
    public static final String NONE = "";

    /** Member of the animations of a sheet. */
    private static final String ANIMATIONS = "animations";
    /** Member of the frames of an animation and of the pictures of the table. */
    private static final String FRAMES = "frames";
    /** Folder of the sheets of the hero. */
    private static final String FOLDER = "hero/";
    /** Extension of a sheet. */
    private static final String EXTENSION = ".json";

    /** Name of the pose of each picture. */
    private final Map<Integer, String> names = new HashMap<>();
    /** Every name, in the order of the sheets. */
    private final Set<String> poses = new LinkedHashSet<>();

    /**
     * Read the names from the table of the pictures and the animations of their sheets.
     * 
     * @param table The root of the table of the pictures.
     * @param sheets Gives the root of a sheet from its name in the table.
     * @throws com.b3dgs.lionengine.DefinitionException If a sheet has no animations.
     */
    public PoseNames(JsonValue table, Function<String, JsonValue> sheets)
    {
        super();

        final JsonArray pictures = table.asObject().get(FRAMES).asArray();
        final Map<String, Map<Integer, String>> cells = new HashMap<>();
        for (int i = 0; i < pictures.size(); i++)
        {
            final JsonObject picture = pictures.get(i).asObject();
            final String name = cells.computeIfAbsent(picture.get("sheet").asString(),
                                                      sheet -> readCells(sheets.apply(sheet)))
                                     .get(Integer.valueOf(picture.get("cell").asInt()));
            if (name != null)
            {
                names.put(Integer.valueOf(picture.get("picture").asInt()), name);
            }
        }
    }

    /**
     * Read the name of each cell of a sheet: the first animation that shows it.
     * 
     * @param sheet The root of the sheet.
     * @return The names, by cell.
     */
    private Map<Integer, String> readCells(JsonValue sheet)
    {
        final Map<Integer, String> cells = new HashMap<>();
        final JsonObject animations = sheet.asObject().get(ANIMATIONS).asObject();
        for (int i = 0; i < animations.size(); i++)
        {
            poses.add(animations.getKey(i));
            final JsonArray frames = animations.getValue(i).asObject().get(FRAMES).asArray();
            for (int j = 0; j < frames.size(); j++)
            {
                cells.putIfAbsent(Integer.valueOf(frames.get(j).asInt()), animations.getKey(i));
            }
        }
        return cells;
    }

    /**
     * Read the names of the sheets of the game, or of their overrides.
     * 
     * @param resources The resources of the game.
     * @return The names.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     */
    public static PoseNames load(Resources resources)
    {
        return new PoseNames(DataFiles.read(resources, PICTURES),
                             sheet -> DataFiles.read(resources, new ResourceKey(FOLDER + sheet + EXTENSION)));
    }

    /**
     * Get every pose, the animations of the sheets.
     * 
     * @return The names, in the order of the files.
     */
    public List<String> getPoses()
    {
        return List.copyOf(poses);
    }

    /**
     * Get the name of the pose of a picture.
     * 
     * @param picture The number of the picture in the table.
     * @return The name of the first animation that shows it, {@link #NONE} for none.
     */
    public String getPose(int picture)
    {
        return names.getOrDefault(Integer.valueOf(picture), NONE);
    }
}
