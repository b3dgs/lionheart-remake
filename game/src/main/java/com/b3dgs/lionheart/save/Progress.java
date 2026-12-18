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
package com.b3dgs.lionheart.save;

/**
 * The progress of a story in a difficulty, written at each stage in {@code saves/<story>-<difficulty>.json}
 * (requirement P2, {@link ProgressFile}): what the stage flow needs to go on from the stage reached
 * (docs/reference/specs/game-loop.md, "New game and difficulty", "Start position and checkpoints", "Game over and
 * continue").
 * 
 * @param stage The id of the stage reached, in its story.
 * @param checkpoint The farthest checkpoint reached in the stage (requirement P3), {@link #NO_CHECKPOINT} for its
 *            start.
 * @param hearts The hearts of the hero ({@code hitPoints}).
 * @param maxHearts The most hearts of the hero ({@code maxHitPoints}), grown by the crystals.
 * @param tries The tries left ({@code numLives} + 1).
 * @param continues The continues left ({@code credits}).
 * @param crystals The crystals ({@code numCrystals}).
 * @param sword The sword level ({@code sword}), from 1.
 * @param points The points.
 * @param amulet {@code true} if the hero has the amulet ({@code amulett}).
 */
public record Progress(String stage,
                       int checkpoint,
                       int hearts,
                       int maxHearts,
                       int tries,
                       int continues,
                       int crystals,
                       int sword,
                       long points,
                       boolean amulet)
{
    /** The checkpoint of a stage started from its beginning. */
    public static final int NO_CHECKPOINT = -1;
}
