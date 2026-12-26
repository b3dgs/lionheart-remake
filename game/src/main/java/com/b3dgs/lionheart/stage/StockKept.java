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
package com.b3dgs.lionheart.stage;

import com.b3dgs.lionheart.core.Stock;

/**
 * What one player keeps from a stage of a story to the next: his hearts, tries, crystals and sword. Each player of a
 * game has his own; the amulet, the continues and the points are those of the game ({@link StoryRun}).
 */
final class StockKept
{
    /** The most hearts. */
    int hearts;
    /** The tries left. */
    int tries;
    /** The crystals. */
    int crystals;
    /** The sword level. */
    int sword;

    /**
     * Create the values of a new game.
     * 
     * @param difficulty The difficulty.
     * @param sword The sword of the start of the story.
     */
    StockKept(DifficultyFile difficulty, int sword)
    {
        super();

        hearts = difficulty.hearts();
        tries = difficulty.tries();
        this.sword = sword;
    }

    /**
     * Take the values of a stock but its lives.
     * 
     * @param stock The stock.
     * @param left The tries left, at least 1 kept: a player without any plays again in the next stage.
     */
    void take(Stock stock, int left)
    {
        hearts = stock.getHearts();
        tries = Math.max(1, left);
        crystals = stock.getCrystals();
        sword = stock.getSword();
    }

    /**
     * Give the values to a stock, the hit points full.
     * 
     * @param stock The stock.
     */
    void give(Stock stock)
    {
        stock.setHearts(hearts);
        stock.setHitPoints(hearts);
        stock.setLives(tries - 1);
        stock.setSword(sword);
        stock.setCrystals(crystals);
    }
}
