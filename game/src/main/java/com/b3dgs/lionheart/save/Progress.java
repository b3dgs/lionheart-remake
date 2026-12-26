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

import java.util.List;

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
 * @param returned {@code true} if the stage was entered by the way back of a secret stage
 *            ({@link com.b3dgs.lionheart.stage.LinkKind#RETURN}): it starts at that place.
 * @param others What each player after the first one keeps, by index; empty for a game of one player.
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
                       boolean amulet,
                       boolean returned,
                       List<Other> others)
{
    /** The checkpoint of a stage started from its beginning. */
    public static final int NO_CHECKPOINT = -1;

    /**
     * Copy the list.
     */
    public Progress
    {
        others = List.copyOf(others);
    }

    // CHECKSTYLE OFF: ParameterNumber
    /**
     * Create the progress of a game of one player.
     * 
     * @param stage The id of the stage reached, in its story.
     * @param checkpoint The farthest checkpoint reached in the stage, {@link #NO_CHECKPOINT} for its start.
     * @param hearts The hearts of the hero.
     * @param maxHearts The most hearts of the hero.
     * @param tries The tries left.
     * @param continues The continues left.
     * @param crystals The crystals.
     * @param sword The sword level, from 1.
     * @param points The points.
     * @param amulet {@code true} if the hero has the amulet.
     * @param returned {@code true} if the stage was entered by the way back of a secret stage.
     */
    public Progress(String stage, int checkpoint, int hearts, int maxHearts, int tries, int continues, int crystals,
                    int sword, long points, boolean amulet, boolean returned)
    // CHECKSTYLE ON: ParameterNumber
    {
        this(stage,
             checkpoint,
             hearts,
             maxHearts,
             tries,
             continues,
             crystals,
             sword,
             points,
             amulet,
             returned,
             List.of());
    }

    // CHECKSTYLE OFF: ParameterNumber
    /**
     * Create the progress of a stage entered by its start.
     * 
     * @param stage The id of the stage reached, in its story.
     * @param checkpoint The farthest checkpoint reached in the stage, {@link #NO_CHECKPOINT} for its start.
     * @param hearts The hearts of the hero.
     * @param maxHearts The most hearts of the hero.
     * @param tries The tries left.
     * @param continues The continues left.
     * @param crystals The crystals.
     * @param sword The sword level, from 1.
     * @param points The points.
     * @param amulet {@code true} if the hero has the amulet.
     */
    public Progress(String stage, int checkpoint, int hearts, int maxHearts, int tries, int continues, int crystals,
                    int sword, long points, boolean amulet)
    // CHECKSTYLE ON: ParameterNumber
    {
        this(stage, checkpoint, hearts, maxHearts, tries, continues, crystals, sword, points, amulet, false);
    }

    /**
     * What a player after the first one keeps.
     * 
     * @param maxHearts The most hearts of his hero.
     * @param tries His tries left.
     * @param crystals His crystals.
     * @param sword His sword level, from 1.
     */
    public record Other(int maxHearts, int tries, int crystals, int sword)
    {
        // Values only
    }
}
