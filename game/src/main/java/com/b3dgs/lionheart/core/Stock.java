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
package com.b3dgs.lionheart.core;

/**
 * The stock of a player (docs/reference/specs/hud-text.md, "State"; docs/reference/specs/hero-fight.md, "State":
 * {@code numCrystals}, {@code maxHitPoints}, {@code hitPoints}, {@code numLives}, {@code sword}, {@code amulett}). One
 * per player, given by {@link Simulation#getStock(int)}: the pickups change it in their step, the fight takes the hit
 * points and the lives, the panel draws it. It is kept between the stages of a game and between deaths.
 */
public final class Stock
{
    /** Hearts and hit points at a new game in the normal difficulty (hud-text.md, "State", 1204-1205). */
    public static final int HEARTS_NEW_GAME = 4;
    /** Hearts and hit points at a new game in the other difficulties (hud-text.md, "State", 1214-1215). */
    public static final int HEARTS_NEW_GAME_HARD = 3;
    /** Lives at a new game or a continue (hud-text.md, "State", 1221). */
    public static final int LIVES_NEW_GAME = 2;
    /** Level of the sword at a new game (hero-fight.md, "State", 1207). */
    public static final int SWORD_NEW_GAME = 1;

    /** Crystals, 0 to 99. */
    private int crystals;
    /** Hearts, the most hit points. */
    private int hearts;
    /** Hit points. */
    private int hitPoints;
    /** Lives. */
    private int lives;
    /** Level of the sword. */
    private int sword;
    /** {@code true} once the amulet is taken. */
    private boolean amulet;

    /**
     * Create the stock of a new game in the normal difficulty.
     * 
     * @return The stock: {@link #HEARTS_NEW_GAME} hearts, all full, {@link #LIVES_NEW_GAME} lives, the sword
     *         {@link #SWORD_NEW_GAME}, no crystal, no amulet.
     */
    public static Stock createNewGame()
    {
        return new Stock(HEARTS_NEW_GAME, HEARTS_NEW_GAME, LIVES_NEW_GAME, SWORD_NEW_GAME);
    }

    /**
     * Create a stock.
     * 
     * @param hearts The hearts.
     * @param hitPoints The hit points.
     * @param lives The lives.
     * @param sword The level of the sword.
     */
    public Stock(int hearts, int hitPoints, int lives, int sword)
    {
        super();

        this.hearts = hearts;
        this.hitPoints = hitPoints;
        this.lives = lives;
        this.sword = sword;
    }

    /**
     * Get the crystals.
     * 
     * @return The crystals, 0 to 99.
     */
    public int getCrystals()
    {
        return crystals;
    }

    /**
     * Set the crystals.
     * 
     * @param crystals The crystals.
     */
    public void setCrystals(int crystals)
    {
        this.crystals = crystals;
    }

    /**
     * Get the hearts.
     * 
     * @return The hearts, the most hit points.
     */
    public int getHearts()
    {
        return hearts;
    }

    /**
     * Set the hearts.
     * 
     * @param hearts The hearts.
     */
    public void setHearts(int hearts)
    {
        this.hearts = hearts;
    }

    /**
     * Get the hit points.
     * 
     * @return The hit points.
     */
    public int getHitPoints()
    {
        return hitPoints;
    }

    /**
     * Set the hit points.
     * 
     * @param hitPoints The hit points.
     */
    public void setHitPoints(int hitPoints)
    {
        this.hitPoints = hitPoints;
    }

    /**
     * Get the lives.
     * 
     * @return The lives.
     */
    public int getLives()
    {
        return lives;
    }

    /**
     * Set the lives.
     * 
     * @param lives The lives.
     */
    public void setLives(int lives)
    {
        this.lives = lives;
    }

    /**
     * Get the level of the sword.
     * 
     * @return The level.
     */
    public int getSword()
    {
        return sword;
    }

    /**
     * Set the level of the sword.
     * 
     * @param sword The level.
     */
    public void setSword(int sword)
    {
        this.sword = sword;
    }

    /**
     * Tell if the amulet is taken.
     * 
     * @return {@code true} once taken.
     */
    public boolean hasAmulet()
    {
        return amulet;
    }

    /**
     * Set if the amulet is taken.
     * 
     * @param amulet {@code true} once taken.
     */
    public void setAmulet(boolean amulet)
    {
        this.amulet = amulet;
    }
}
