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
package com.b3dgs.lionheart.scene;

import java.nio.charset.StandardCharsets;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.MemoryFiles;

/**
 * The files of the game with a few texts changed, for the tests that need a stage or a story the game does not have.
 */
final class ChangedFiles
{
    /** The stage file of {@code meet-1}. */
    static final ResourceKey MEET_1 = new ResourceKey("worlds/custom/levels/meet-1/stage.json");
    /** The stage file of {@code meet-2}. */
    static final ResourceKey MEET_2 = new ResourceKey("worlds/custom/levels/meet-2/stage.json");
    /** The theme of 1-1. */
    static final String SWAMP = "worlds/world-1/theme/1-1.json";
    /** The theme of the evening. */
    static final String DUSK = "worlds/custom/theme/dusk.json";
    /** The theme of the cold: another light, and snow. */
    static final String COLD = "worlds/custom/theme/cold.json";

    /** The ambience in the text of a theme, after another member. */
    static final String AMBIENCE = ",\\s*\"ambience\": \\{[^}]*}";

    /** The files. */
    private final MemoryFiles files = new MemoryFiles(Game.createResources());

    /**
     * Create the files of the game.
     */
    ChangedFiles()
    {
        super();
    }

    /**
     * Change a text of a file.
     * 
     * @param key The file.
     * @param from The text, once in the file.
     * @param to The text in its place.
     * @return This.
     */
    ChangedFiles with(ResourceKey key, String from, String to)
    {
        final String text = new String(files.keep(key), StandardCharsets.UTF_8);
        if (text.indexOf(from) < 0 || text.indexOf(from) != text.lastIndexOf(from))
        {
            throw new IllegalArgumentException("Not once in " + key.path() + ": " + from);
        }
        files.keep(key, text.replace(from, to).getBytes(StandardCharsets.UTF_8));
        return this;
    }

    /**
     * Take the ambience out of the theme of 1-1.
     * 
     * @return This.
     */
    ChangedFiles withoutLeaves()
    {
        final ResourceKey key = new ResourceKey(SWAMP);
        final String text = new String(files.keep(key), StandardCharsets.UTF_8);
        files.keep(key, text.replaceFirst(AMBIENCE, "").getBytes(StandardCharsets.UTF_8));
        return this;
    }

    /**
     * Get the files as resources.
     * 
     * @return The resources.
     */
    Resources toResources()
    {
        return new Resources(files);
    }
}
