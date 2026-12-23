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
import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelReferences;
import com.b3dgs.lionengine.level.LevelWriter;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.tilemap.TileBlock;
import com.b3dgs.lionengine.tilemap.TileClasses;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.core.Marks;

/**
 * A level made of blocks, one after the other, each moved up or down so that its ground on the left is the ground of
 * the block before on the right. The cells over and under a block are sky. A piece of ground comes before the first
 * block, with the start on its last column, and another after the last, with the exit. The two sides of the level are
 * walls.
 */
public final class JoinedLevel
{
    /** Rows of sky under the lowest cell of the blocks. */
    static final int UNDER = 4;
    /** Rows of the level over the ground of each seam, at least. */
    static final int OVER = 14;

    /** Name of the tile layer of the collision. */
    private static final String GROUND = "ground";
    /** Size of a cell, meters. */
    private static final double CELL = 1.0;

    /** The blocks. */
    private final BlockSet blocks;
    /** The names of the pieces: the start, the blocks, the end. */
    private final List<String> pieces = new ArrayList<>();
    /** The first column of each piece. */
    private final int[] columns;
    /** The row of the bottom of each piece. */
    private final int[] rows;
    /** The seams, one after each piece but the last. */
    private final List<Seam> seams = new ArrayList<>();
    /** The columns of the level. */
    private int width;
    /** The rows of the level. */
    private int height;

    /**
     * Join blocks.
     * 
     * @param blocks The blocks.
     * @param names The names of the blocks, from the left to the right.
     */
    public JoinedLevel(BlockSet blocks, List<String> names)
    {
        super();

        this.blocks = blocks;
        pieces.add(BlockSet.START);
        pieces.addAll(names);
        pieces.add(BlockSet.END);
        columns = new int[pieces.size()];
        rows = new int[pieces.size()];
        place();
    }

    /**
     * Place the pieces, then the seams: the lowest cell of the pieces is {@link #UNDER} rows over the bottom.
     */
    private void place()
    {
        int ground = 0;
        int bottom = 0;
        for (int i = 0; i < pieces.size(); i++)
        {
            final BlockPlace piece = blocks.getPlace(pieces.get(i));
            columns[i] = width;
            rows[i] = ground - piece.entry();
            bottom = Math.min(bottom, rows[i]);
            ground += piece.getRise();
            width += blocks.getBlock(pieces.get(i)).getWidth();
        }
        for (int i = 0; i < pieces.size(); i++)
        {
            rows[i] += UNDER - bottom;
            height = Math.max(height, rows[i] + blocks.getBlock(pieces.get(i)).getHeight());
            if (i > 0)
            {
                final Seam seam = new Seam(columns[i] - 1, rows[i] + blocks.getPlace(pieces.get(i)).entry());
                seams.add(seam);
                height = Math.max(height, seam.row() + 1 + OVER);
            }
        }
    }

    /**
     * Get the seams: the start of the hero, the exit of each block, which is the entry of the next.
     * 
     * @return The seams, one more than the blocks.
     */
    public List<Seam> getSeams()
    {
        return List.copyOf(seams);
    }

    /**
     * Get the width of the level.
     * 
     * @return The columns.
     */
    public int getWidth()
    {
        return width;
    }

    /**
     * Get the height of the level.
     * 
     * @return The rows.
     */
    public int getHeight()
    {
        return height;
    }

    /**
     * Write the level file.
     * 
     * @param key The key of the level file, where its exit leads: the mode ends there.
     * @return The bytes of the file.
     */
    public byte[] writeLevel(ResourceKey key)
    {
        return new LevelWriter().write(new Level(width,
                                                 height,
                                                 CELL,
                                                 List.of(createGround(), LevelPoints.create(seams, key)),
                                                 new JsonReader().read("{}", key.path()).asObject(),
                                                 LevelReferences.NONE));
    }

    /**
     * Create the layer of the tiles.
     * 
     * @return The layer.
     */
    private TileLayer createGround()
    {
        final int[] tiles = new int[width * height];
        final int[] orientations = new int[tiles.length];
        final int[] marks = new int[tiles.length];
        Arrays.fill(tiles, blocks.getSky());
        for (int i = 0; i < pieces.size(); i++)
        {
            final TileBlock block = blocks.getBlock(pieces.get(i));
            for (int cell = 0; cell < block.getWidth() * block.getHeight(); cell++)
            {
                final int bx = cell % block.getWidth();
                final int by = cell / block.getWidth();
                final int index = (rows[i] + by) * width + columns[i] + bx;
                final int value = block.getValue(bx, by);
                tiles[index] = TileClasses.tileOf(value);
                orientations[index] = TileClasses.orientationOf(value);
                marks[index] = block.getMarks(bx, by);
            }
        }
        for (int y = seams.get(0).row() + 1; y < height; y++)
        {
            marks[y * width] |= Marks.WALL_RIGHT;
        }
        for (int y = seams.get(seams.size() - 1).row() + 1; y < height; y++)
        {
            marks[y * width + width - 1] |= Marks.WALL_LEFT;
        }
        return new TileLayer(GROUND, blocks.getTileset(), width, height, tiles, orientations, marks);
    }

    /**
     * Write the placement file: the camera on the whole level, the pickups of the blocks.
     * 
     * @return The bytes of the file.
     */
    public byte[] writePlacement()
    {
        final JsonWriter json = new JsonWriter();
        json.beginObject().name(Configuration.FORMAT).value(PlacementFile.FORMAT);
        json.name(Configuration.VERSION).value(PlacementFile.VERSION).name("camera").beginObject();
        json.name("x").value(0.0).name("y").value(0.0);
        json.name("width").value((double) width).name("height").value((double) height).endObject();
        json.name("objects").beginArray();
        int number = 1;
        for (int i = 0; i < pieces.size(); i++)
        {
            for (final BlockPickup pickup : blocks.getPlace(pieces.get(i)).pickups())
            {
                json.beginObject().name("record").value(number);
                pickup.write(json, columns[i], rows[i]);
                json.name("params").beginArray().value(0).endArray().endObject();
                number++;
            }
        }
        json.endArray().endObject();
        return json.toBytes();
    }
}
