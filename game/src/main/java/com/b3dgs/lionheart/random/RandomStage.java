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
package com.b3dgs.lionheart.random;

import java.io.ByteArrayInputStream;
import java.util.List;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.StreamProvider;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * A stage whose level is made from a seed: its stage file names a level file that does not exist, with the blocks
 * beside it ({@link BlockSet}); the level and its placement are made and served to the game as these files, in memory.
 * The same seed gives the same bytes on every machine, so the stage can be read again at any time.
 */
public final class RandomStage
{
    /**
     * Make the files of the level of a seed.
     * 
     * @param resources The resources of the game.
     * @param key The key of the stage file.
     * @param seed The seed.
     * @return The files, to place before those of the game in the resources of the play.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is refused.
     */
    public static ResourceProvider makeFiles(Resources resources, ResourceKey key, int seed)
    {
        return new RandomStage(resources, key).makeFiles(seed);
    }

    /** The stage file. */
    private final StageFile stage;
    /** The blocks. */
    private final BlockSet blocks;

    /**
     * Load the blocks of a stage.
     * 
     * @param resources The resources of the game.
     * @param key The key of the stage file.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is refused.
     */
    public RandomStage(Resources resources, ResourceKey key)
    {
        super();

        stage = StageFile.load(resources, key);
        blocks = BlockSet.load(resources, stage);
    }

    /**
     * Get the blocks.
     * 
     * @return The blocks.
     */
    public BlockSet getBlocks()
    {
        return blocks;
    }

    /**
     * Get the blocks of the level of a seed.
     * 
     * @param seed The seed.
     * @return The names of the blocks, from the left to the right.
     */
    public List<String> choose(int seed)
    {
        return new BlockChooser(blocks).choose(seed);
    }

    /**
     * Make the files of the level of a seed.
     * 
     * @param seed The seed.
     * @return The files, to place before those of the game in the resources of the play.
     */
    public ResourceProvider makeFiles(int seed)
    {
        return makeFiles(new JoinedLevel(blocks, choose(seed)));
    }

    /**
     * Make the files of a level.
     * 
     * @param level The level.
     * @return The files, to place before those of the game in the resources of the play.
     */
    public ResourceProvider makeFiles(JoinedLevel level)
    {
        final StreamProvider memory = new StreamProvider();
        register(memory, stage.level(), level.writeLevel(stage.level()));
        register(memory, stage.getPlacement(null), level.writePlacement());
        return memory;
    }

    /**
     * Register a file.
     * 
     * @param memory The files.
     * @param key The key of the file.
     * @param data Its bytes.
     */
    private static void register(StreamProvider memory, ResourceKey key, byte[] data)
    {
        memory.register(key, () -> new ByteArrayInputStream(data));
    }
}
