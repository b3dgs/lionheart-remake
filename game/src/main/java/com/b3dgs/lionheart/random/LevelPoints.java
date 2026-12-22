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

import com.b3dgs.lionengine.level.LevelArea;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelEntry;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.level.Transition;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.stage.StageProgress;

/**
 * The start, the checkpoints and the exit of a random level: the hero starts at the entry of the first block, a
 * checkpoint is at the entry of each block that follows {@link #CHECKPOINT_BLOCKS} others, the exit is on the ground
 * after the last block.
 */
final class LevelPoints
{
    /** Blocks from a checkpoint to the next. */
    static final int CHECKPOINT_BLOCKS = 4;
    /** Columns from the last seam to the exit. */
    static final int EXIT_COLUMNS = 6;

    /** Name of the layer. */
    private static final String OBJECTS = "objects";
    /** Name of the exit. */
    private static final String EXIT = "exit";
    /** Prefix of the name of a checkpoint. */
    private static final String CHECKPOINT = "checkpoint-";
    /** Size of a cell, meters. */
    private static final double CELL = 1.0;

    /**
     * Create the layer of the points.
     * 
     * @param seams The seams of the level.
     * @param key The key of the level file, where the exit leads: the mode ends there.
     * @return The layer.
     */
    static ObjectLayer create(List<Seam> seams, ResourceKey key)
    {
        final double left = Scale.toMeters(ActorUnits.HERO_MIDDLE);
        final Seam start = seams.get(0);
        final Seam end = seams.get(seams.size() - 1);
        final List<LevelCheckpoint> checkpoints = new ArrayList<>();
        for (int block = CHECKPOINT_BLOCKS; block < seams.size() - 1; block += CHECKPOINT_BLOCKS)
        {
            final Seam seam = seams.get(block);
            checkpoints.add(new LevelCheckpoint(CHECKPOINT + (block + 1),
                                                new LevelArea(seam.column(), seam.feet(), CELL, CELL),
                                                seam.x() - left,
                                                seam.feet(),
                                                checkpoints.size()));
        }
        final LevelArea exit = new LevelArea((double) end.column() + EXIT_COLUMNS, end.feet(), CELL, CELL);
        return new ObjectLayer(OBJECTS,
                               List.of(),
                               List.of(),
                               List.of(new LevelEntry(StageProgress.START, start.x() - left, start.feet())),
                               checkpoints,
                               List.of(new LevelExit(EXIT, exit, key, StageProgress.START, Transition.FADE)));
    }

    /**
     * Create the points.
     */
    private LevelPoints()
    {
        throw new UnsupportedOperationException();
    }
}
