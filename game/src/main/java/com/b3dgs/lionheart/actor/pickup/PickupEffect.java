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
package com.b3dgs.lionheart.actor.pickup;

import com.b3dgs.lionheart.core.Stock;

/**
 * The effect of a pickup on the stock of its player (docs/reference/specs/objects-common.md, "Pickups"), with the
 * bugs of the original that the remake fixes (requirements B6, B7).
 * 
 * <ul>
 * <li>5, crystal: one more; at 100, 100 less and one heart more, at most {@link #HEARTS_MAX}, the new heart empty. At
 * the most hearts the 100 crystals give an extra life (B6) instead of being lost.</li>
 * <li>38, small potion: one hit point back, up to the hearts.</li>
 * <li>39, big potion: every hit point back.</li>
 * <li>40, extra life: one life more, no limit.</li>
 * <li>54, sword: the level of its parameter 1; a lower one does not lower the sword (B7).</li>
 * <li>60, amulet: taken. The song, the celebration and the next stage are the rules of the stage.</li>
 * </ul>
 */
public final class PickupEffect
{
    /** Crystals for a heart (objects-common.md, "Type 5: crystal"). */
    public static final int CRYSTALS_PER_HEART = 100;
    /** Most hearts. */
    public static final int HEARTS_MAX = 8;

    /**
     * Apply the effect of a pickup.
     * 
     * @param stock The stock of the player who takes it.
     * @param type The type of the pickup.
     * @param parameter The parameter 1 of its record: the level of a sword.
     */
    public static void apply(Stock stock, int type, int parameter)
    {
        switch (type)
        {
            case PickupRegistry.CRYSTAL:
                crystal(stock);
                break;
            case PickupRegistry.SMALL_POTION:
                stock.setHitPoints(Math.min(stock.getHearts(), stock.getHitPoints() + 1));
                break;
            case PickupRegistry.BIG_POTION:
                stock.setHitPoints(stock.getHearts());
                break;
            case PickupRegistry.EXTRA_LIFE:
                stock.setLives(stock.getLives() + 1);
                break;
            case PickupRegistry.SWORD:
                stock.setSword(Math.max(stock.getSword(), parameter));
                break;
            case PickupRegistry.AMULET:
                stock.setAmulet(true);
                break;
            default:
                throw new IllegalArgumentException("Not a pickup: " + type);
        }
    }

    /**
     * Take a crystal.
     * 
     * @param stock The stock.
     */
    private static void crystal(Stock stock)
    {
        stock.setCrystals(stock.getCrystals() + 1);
        if (stock.getCrystals() >= CRYSTALS_PER_HEART)
        {
            stock.setCrystals(stock.getCrystals() - CRYSTALS_PER_HEART);
            if (stock.getHearts() < HEARTS_MAX)
            {
                stock.setHearts(stock.getHearts() + 1);
            }
            else
            {
                stock.setLives(stock.getLives() + 1);
            }
        }
    }

    /**
     * Private constructor.
     */
    private PickupEffect()
    {
        throw new UnsupportedOperationException();
    }
}
