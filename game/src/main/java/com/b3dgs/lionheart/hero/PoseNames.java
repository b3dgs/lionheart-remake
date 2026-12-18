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

import java.util.Arrays;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * The names of the poses of the hero: for each picture, the first animation of the sheet {@code hero/hero.json} that
 * shows it ("run", "stand", "jump", ...). The moves choose the picture of each step themselves, so the durations of
 * the frames of the sheet do not count for them.
 */
public final class PoseNames
{
    /** Key of the sheet of the hero. */
    public static final ResourceKey SHEET = new ResourceKey("hero/hero.json");
    /** Name of a picture that no animation shows. */
    public static final String NONE = "";

    /** Member of the animations of a sheet. */
    private static final String ANIMATIONS = "animations";
    /** Member of the frames of an animation. */
    private static final String FRAMES = "frames";

    /** Name of each picture. */
    private final String[] names;

    /**
     * Read the names from the animations of a sheet of the engine.
     * 
     * @param sheet The root of the sheet file.
     * @throws com.b3dgs.lionengine.DefinitionException If the sheet has no animations.
     */
    public PoseNames(JsonValue sheet)
    {
        super();

        final JsonObject animations = sheet.asObject().get(ANIMATIONS).asObject();
        int last = 0;
        for (int i = 0; i < animations.size(); i++)
        {
            final JsonArray frames = animations.getValue(i).asObject().get(FRAMES).asArray();
            for (int j = 0; j < frames.size(); j++)
            {
                last = Math.max(last, frames.get(j).asInt());
            }
        }
        names = new String[last + 1];
        Arrays.fill(names, NONE);
        for (int i = 0; i < animations.size(); i++)
        {
            final JsonArray frames = animations.getValue(i).asObject().get(FRAMES).asArray();
            for (int j = 0; j < frames.size(); j++)
            {
                final int picture = frames.get(j).asInt();
                names[picture] = NONE.equals(names[picture]) ? animations.getKey(i) : names[picture];
            }
        }
    }

    /**
     * Read the names of the sheet of the game, or of its override.
     * 
     * @param resources The resources of the game.
     * @return The names.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the sheet cannot be read.
     */
    public static PoseNames load(Resources resources)
    {
        return new PoseNames(DataFiles.read(resources, SHEET));
    }

    /**
     * Get the name of the pose of a picture.
     * 
     * @param picture The picture, the cell of the sheet.
     * @return The name of the first animation that shows it, {@link #NONE} for none.
     */
    public String getPose(int picture)
    {
        if (picture < 0 || picture >= names.length)
        {
            return NONE;
        }
        return names[picture];
    }
}
