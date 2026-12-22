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
package com.b3dgs.lionheart.editor;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.physics.TileSides;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.file.FileProvider;
import com.b3dgs.lionengine.tilemap.TileBlock;
import com.b3dgs.lionengine.tilemap.TileBlocks;
import com.b3dgs.lionengine.tilemap.TileBlocksWriter;
import com.b3dgs.lionengine.tilemap.TileClasses;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.pickup.PickupRegistry;
import com.b3dgs.lionheart.random.BlockPickup;
import com.b3dgs.lionheart.random.BlockPlace;
import com.b3dgs.lionheart.random.BlockSet;
import com.b3dgs.lionheart.random.PlacesFile;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * Makes the blocks of the random levels (requirement E7) from {@link RandomBlocksTable}: each one cut from a map of the
 * swamp, its ground continued on both sides with the pattern of the flat ground of the swamp, 11 columns, until the
 * place where the pattern starts again. Every block starts with the first column of the pattern and ends with the last,
 * so any block follows any other. Run {@code java -cp editor/target/lionheart-remake-editor.jar
 * com.b3dgs.lionheart.editor.RandomBlocks game/src/main/resources} from the root to write the two files again.
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling
public final class RandomBlocks
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /** The blocks file. */
    static final ResourceKey BLOCKS_KEY = new ResourceKey("worlds/random/blocks.json");
    /** The places file. */
    static final ResourceKey PLACES_KEY = BlockSet.beside(BLOCKS_KEY, BlockSet.PLACES_FILE);
    /** Name of the side of a block that ends the pattern of the ground. */
    static final String SIDE = "ground";
    /** Types of the pickups kept: what the hero takes or leaves, but the sword and the amulet. */
    private static final List<Integer> PICKUPS = List.of(Integer.valueOf(PickupRegistry.CRYSTAL),
                                                         Integer.valueOf(PickupRegistry.SMALL_POTION),
                                                         Integer.valueOf(PickupRegistry.BIG_POTION),
                                                         Integer.valueOf(PickupRegistry.EXTRA_LIFE));

    /**
     * Write the blocks file and the places file.
     * 
     * @param args The data folder of the game.
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        if (args.length != 1)
        {
            throw new IllegalArgumentException("Usage: RandomBlocks <data folder>");
        }
        final File data = new File(args[0]);
        final RandomBlocks made = new RandomBlocks(new Resources(new FileProvider(data)));
        try
        {
            Files.write(new File(data, BLOCKS_KEY.path()).toPath(), made.writeBlocks());
            Files.write(new File(data, PLACES_KEY.path()).toPath(), made.writePlaces());
        }
        catch (final IOException exception)
        {
            Logger.getLogger(RandomBlocks.class.getName()).log(Level.SEVERE, "Write failed", exception);
            Runtime.getRuntime().exit(1);
        }
    }

    /** The resources of the game. */
    private final Resources resources;
    /** The maps read, by stage. */
    private final Map<String, TileLayer> maps = new HashMap<>();
    /** The pattern of the ground. */
    private final RandomBlocksPattern pattern;
    /** The blocks. */
    private final TileBlocks blocks = new TileBlocks(DuskStage.TILESET);
    /** The places. */
    private final List<BlockPlace> places = new ArrayList<>();

    /**
     * Make the blocks.
     * 
     * @param resources The resources of the game.
     */
    RandomBlocks(Resources resources)
    {
        super();

        this.resources = resources;
        pattern = new RandomBlocksPattern(getMap(RandomBlocksTable.PATTERN.stage()),
                                          RandomBlocksPattern.learn(resources));
        final RandomBlocksGrid piece = pattern.getGrid();
        final int floor = pattern.getFloor();
        add(BlockSet.START, piece, floor, floor, List.of());
        for (final RandomBlocksTable.Cut cut : RandomBlocksTable.CUTS)
        {
            make(cut);
        }
        add(BlockSet.END, piece, floor, floor, List.of());
    }

    /**
     * Get the ground of a stage.
     * 
     * @param stage The stage.
     * @return Its layer.
     */
    private TileLayer getMap(String stage)
    {
        return maps.computeIfAbsent(stage,
                                    name -> BrushMeasure.ground(LevelReader.load(resources,
                                                                                 getFile(name, "level.json"),
                                                                                 null,
                                                                                 null)));
    }

    /**
     * Get a file of a stage of the swamp.
     * 
     * @param stage The stage.
     * @param name The name of the file.
     * @return The key.
     */
    private static ResourceKey getFile(String stage, String name)
    {
        return new ResourceKey("worlds/world-1/levels/" + stage + "/" + name);
    }

    /**
     * Add a block.
     * 
     * @param name The name.
     * @param grid The cells.
     * @param entry The row of the ground on the left.
     * @param exit The row of the ground on the right.
     * @param pickups The pickups.
     */
    private void add(String name, RandomBlocksGrid grid, int entry, int exit, List<BlockPickup> pickups)
    {
        final TileBlock block = grid.toBlock(name);
        blocks.add(block.withSide(TileSides.LEFT, SIDE).withSide(TileSides.RIGHT, SIDE));
        places.add(new BlockPlace(name, entry, exit, pickups));
    }

    /**
     * Make a block: the cut, the ground under its floor, what the rectangle cut taken away, then the pattern on both
     * sides.
     * 
     * @param cut Where it is cut.
     * @throws IllegalArgumentException If the pattern cannot continue its ground on a side.
     */
    private void make(RandomBlocksTable.Cut cut)
    {
        final int entry = cut.entry() - cut.bottom();
        final int exit = cut.exit() - cut.bottom();
        final RandomBlocksGrid grid = RandomBlocksGrid.cut(getMap(cut.stage()), cut, pattern.getSky());
        pattern.clearTrunks(grid, Math.max(0, -cut.bottom()));
        pattern.clearCreepers(grid);
        grid.clearCut(entry, exit);
        final int before = pattern.getBefore(grid, entry);
        final int after = pattern.getAfter(grid, exit);
        if (before == RandomBlocksPattern.NONE || after == RandomBlocksPattern.NONE)
        {
            throw new IllegalArgumentException("The ground of a side cannot be continued: " + cut);
        }
        final int width = before + grid.getWidth() + after;
        final RandomBlocksGrid block = new RandomBlocksGrid(width, grid.getHeight(), pattern.getSky());
        block.put(grid, before, 0);
        pattern.put(block, before, entry, after, exit);
        add(cut.name(), block, entry, exit, getPickups(cut, before));
    }

    /**
     * Get the pickups of a cut: those of its rectangle that nothing else holds.
     * 
     * @param cut The cut.
     * @param before The columns before the cut.
     * @return The pickups, in the order of the placement of the stage.
     */
    private List<BlockPickup> getPickups(RandomBlocksTable.Cut cut, int before)
    {
        final List<BlockPickup> pickups = new ArrayList<>();
        final PlacementFile placement = PlacementFile.load(resources, getFile(cut.stage(), StageFile.PLACEMENT_FILE));
        for (final Placed placed : placement.records())
        {
            final double right = placed.getX() + placed.getWidth();
            final boolean across = placed.getX() >= cut.left() && right <= cut.right() + 1.0;
            final boolean up = placed.getY() >= cut.bottom() && placed.getTop() <= cut.top();
            final boolean alone = placed.getAttached() == Placed.NO_RECORD;
            if (across && up && alone && PICKUPS.contains(Integer.valueOf(placed.getType())))
            {
                final PlacedArea area = new PlacedArea(placed.getX() - cut.left() + before,
                                                       placed.getY() - cut.bottom(),
                                                       placed.getWidth(),
                                                       placed.getHeight());
                pickups.add(new BlockPickup(placed.getEnemy(), placed.getType(), area));
            }
        }
        return pickups;
    }

    /**
     * Get the blocks.
     * 
     * @return The blocks, their sides named.
     */
    TileBlocks getBlocks()
    {
        return blocks;
    }

    /**
     * Get the bytes of the blocks file.
     * 
     * @return The bytes.
     */
    byte[] writeBlocks()
    {
        return new TileBlocksWriter().write(blocks);
    }

    /**
     * Get the bytes of the places file.
     * 
     * @return The bytes.
     */
    byte[] writePlaces()
    {
        return new PlacesFile(TileClasses.tileOf(pattern.getSky()), places).write();
    }
}
