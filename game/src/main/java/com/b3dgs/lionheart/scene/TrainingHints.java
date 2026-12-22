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

import java.util.List;

import com.b3dgs.lionheart.stage.StageHint;

/**
 * Which hint of the stage shows to each player ({@link StageHint}): the first of the stage file whose part of the level
 * holds the middle of his hero, updated at each step of the play. {@link TrainingTexts} gives its text, the drawing of
 * the play draws it.
 */
final class TrainingHints
{
    /** The play. */
    private final StagePlay play;
    /** The hints of the stage, in the order of its file. */
    private final List<StageHint> hints;
    /** The hint of each player, {@code null} for none. */
    private final StageHint[] active;

    /**
     * Create the hints of a play.
     * 
     * @param play The play, its heroes created.
     */
    private TrainingHints(StagePlay play)
    {
        super();

        this.play = play;
        hints = play.getStage().getFile().hints();
        active = new StageHint[play.getPlayerCount()];
    }

    /**
     * Create the hints of a play, those of the places of its heroes shown.
     * 
     * @param play The play, its heroes created.
     * @return The hints.
     */
    static TrainingHints of(StagePlay play)
    {
        final TrainingHints created = new TrainingHints(play);
        created.step();
        return created;
    }

    /**
     * Update the hint of each player from the middle of his hero.
     */
    void step()
    {
        for (int player = 0; player < active.length; player++)
        {
            active[player] = find(play.getPlace(player).getX());
        }
    }

    /**
     * Get the hint of a place.
     * 
     * @param x The place, cells from the left of the level.
     * @return The first hint whose part holds it, {@code null} for none.
     */
    private StageHint find(double x)
    {
        for (final StageHint hint : hints)
        {
            if (hint.isAt(x))
            {
                return hint;
            }
        }
        return null;
    }

    /**
     * Get the hint of a player.
     * 
     * @param player The index of the player.
     * @return The hint, {@code null} for none.
     */
    StageHint get(int player)
    {
        return active[player];
    }
}
