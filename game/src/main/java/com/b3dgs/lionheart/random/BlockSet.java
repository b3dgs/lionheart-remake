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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.physics.TileSides;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.tilemap.TileBlock;
import com.b3dgs.lionengine.tilemap.TileBlocks;
import com.b3dgs.lionengine.tilemap.TileBlocksLoader;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * The blocks a random level is made of: the blocks file of the engine ({@value #BLOCKS_FILE}) and the places of its
 * blocks ({@value #PLACES_FILE}), both beside the level file that the stage names. Two pieces are not chosen: the one
 * under the start and the one under the exit.
 */
public final class BlockSet
{
    /** Name of the blocks file, beside the level file. */
    public static final String BLOCKS_FILE = "blocks.json";
    /** Name of the places file, beside the level file. */
    public static final String PLACES_FILE = "places.json";
    /** Name of the piece before the first block. */
    public static final String START = "start";
    /** Name of the piece after the last block. */
    public static final String END = "end";

    /**
     * Get the key of a file beside the level of a stage.
     * 
     * @param level The key of the level file.
     * @param name The name of the file.
     * @return The key.
     */
    public static ResourceKey beside(ResourceKey level, String name)
    {
        final String path = level.path();
        return new ResourceKey(path.substring(0, path.lastIndexOf('/') + 1) + name);
    }

    /**
     * Load the blocks of a stage.
     * 
     * @param resources The resources of the game.
     * @param stage The stage file.
     * @return The blocks.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is refused.
     * @throws IllegalArgumentException If the places are not those of the blocks.
     */
    public static BlockSet load(Resources resources, StageFile stage)
    {
        return new BlockSet(new TileBlocksLoader(resources).load(beside(stage.level(), BLOCKS_FILE)),
                            PlacesFile.load(resources, beside(stage.level(), PLACES_FILE)));
    }

    /** The tiles. */
    private final TileBlocks blocks;
    /** The places. */
    private final PlacesFile places;

    /**
     * Create the set.
     * 
     * @param blocks The tiles.
     * @param places The places, one for each block, in the same order.
     * @throws IllegalArgumentException If the places are not those of the blocks.
     */
    public BlockSet(TileBlocks blocks, PlacesFile places)
    {
        super();

        this.blocks = blocks;
        this.places = places;
        if (blocks.size() != places.places().size())
        {
            throw new IllegalArgumentException("Blocks: " + blocks.size() + ", places: " + places.places().size());
        }
        for (int i = 0; i < blocks.size(); i++)
        {
            if (!blocks.get(i).getName().equals(places.places().get(i).name()))
            {
                throw new IllegalArgumentException("No place for the block " + blocks.get(i).getName());
            }
        }
    }

    /**
     * Get the tileset of the blocks.
     * 
     * @return The key of the tileset.
     */
    public ResourceKey getTileset()
    {
        return blocks.getTileset();
    }

    /**
     * Get the tile that fills a level around the blocks.
     * 
     * @return The tile.
     */
    public int getSky()
    {
        return places.sky();
    }

    /**
     * Get the names of the blocks that a level can choose.
     * 
     * @return The names, in the order of the file, without the pieces of the start and of the end.
     */
    public List<String> getNames()
    {
        final List<String> names = new ArrayList<>();
        for (final BlockPlace place : places.places())
        {
            if (!START.equals(place.name()) && !END.equals(place.name()))
            {
                names.add(place.name());
            }
        }
        return names;
    }

    /**
     * Get the tiles of a block.
     * 
     * @param name The name of the block.
     * @return The tiles.
     */
    public TileBlock getBlock(String name)
    {
        return blocks.get(name);
    }

    /**
     * Get the place of a block.
     * 
     * @param name The name of the block.
     * @return The place.
     * @throws IllegalArgumentException If there is no such block.
     */
    public BlockPlace getPlace(String name)
    {
        for (final BlockPlace place : places.places())
        {
            if (place.name().equals(name))
            {
                return place;
            }
        }
        throw new IllegalArgumentException("No block " + name);
    }

    /**
     * Tell if a block can follow another: the sides that face each other have the same name.
     * 
     * @param left The name of the block on the left.
     * @param right The name of the block on the right.
     * @return {@code true} if it can.
     */
    public boolean fits(String left, String right)
    {
        return getBlock(left).meets(TileSides.RIGHT, getBlock(right));
    }
}
