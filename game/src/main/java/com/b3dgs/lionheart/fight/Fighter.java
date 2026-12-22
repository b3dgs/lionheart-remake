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
package com.b3dgs.lionheart.fight;

import com.b3dgs.lionheart.core.Stock;

/**
 * The fight of one player (docs/reference/specs/hero-fight.md, "State"): the stroke counter, the stroke running, its
 * flags, the hit zone waiting for its test and the sword trail. Changed by the fight only, read by the view and the
 * tests. Nothing of it is reset at a restart.
 */
public final class Fighter
{
    /** Bit 0 of {@code fightFlag}: he may move although fire is held. */
    static final int FLAG_MOVE = 1;
    /** Bit 1 of {@code fightFlag}: a direction was used, it must be released before the next stroke. */
    static final int FLAG_DIRECTION = 2;
    /** Prefix of the template of the colours of a sword in {@code hero/hero-trail.json} and {@code hero/hero.json}. */
    private static final String SWORD = "sword-";

    /** The stock of the player: the sword, the hit points and the lives. */
    final Stock stock;
    /** Stroke counter ({@code fight}). */
    int counter;
    /** Number of the stroke running ({@code fightType} / 4), 0 for none. */
    int type;
    /** The bits of {@code fightFlag}. */
    int flags;
    /** No stroke in the air until fire is released ({@code fightDisabled}). */
    boolean disabled;
    /** Fire is held in this step, for him. */
    boolean fire;
    /** The sword trail is shown ({@code show_schweif}). */
    boolean trail;
    /** The picture of the trail, the one of the stroke. */
    int trailPicture;
    /** A hit zone waits for its test ({@code fighting}). */
    boolean pending;
    /** The death that runs took a life: given back by a victory before the restart (requirement P11). */
    boolean lifeLost;
    /** Left of the zone, m. */
    double zoneLeft;
    /** Right of the zone, m. */
    double zoneRight;
    /** Bottom of the zone, m, y upwards. */
    double zoneBottom;
    /** Top of the zone, m. */
    double zoneTop;
    /** Hit points taken by the stroke ({@code currHitStrength}). */
    int strength;

    /**
     * Create the fight of a player.
     * 
     * @param stock The stock of the player.
     */
    Fighter(Stock stock)
    {
        super();

        this.stock = stock;
    }

    /**
     * Get the stroke counter.
     * 
     * @return The counter, negative after a stroke while fire is held.
     */
    public int getCounter()
    {
        return counter;
    }

    /**
     * Get the stroke running.
     * 
     * @return Its number ({@link Strokes}), 0 for none.
     */
    public int getType()
    {
        return type;
    }

    /**
     * Tell whether strokes in the air are refused until fire is released, after a bounce.
     * 
     * @return {@code true} if refused.
     */
    public boolean isDisabled()
    {
        return disabled;
    }

    /**
     * Get the hit points taken by the stroke.
     * 
     * @return The strength of the last hitting step.
     */
    public int getStrength()
    {
        return strength;
    }

    /**
     * Tell whether a hit zone waits for its test in the next step.
     * 
     * @return {@code true} if one waits.
     */
    public boolean isZonePending()
    {
        return pending;
    }

    /**
     * Get the left of the hit zone waiting.
     * 
     * @return The left, m.
     */
    public double getZoneLeft()
    {
        return zoneLeft;
    }

    /**
     * Get the right of the hit zone waiting.
     * 
     * @return The right, m.
     */
    public double getZoneRight()
    {
        return zoneRight;
    }

    /**
     * Get the bottom of the hit zone waiting.
     * 
     * @return The bottom, m, y upwards.
     */
    public double getZoneBottom()
    {
        return zoneBottom;
    }

    /**
     * Get the top of the hit zone waiting.
     * 
     * @return The top, m, y upwards.
     */
    public double getZoneTop()
    {
        return zoneTop;
    }

    /**
     * Tell whether the view draws the sword trail of this step (hero-fight.md, "Sword trail"): the cell
     * {@link #getTrailPicture()} of {@code hero/hero-trail.json}, with the colours {@link #getTrailTemplate()}.
     * 
     * @return {@code true} if drawn.
     */
    public boolean isTrailShown()
    {
        return trail;
    }

    /**
     * Get the picture of the trail: the cell of {@code hero/hero-trail.json}, the number of the picture of the hero.
     * 
     * @return The picture of the stroke.
     */
    public int getTrailPicture()
    {
        return trailPicture;
    }

    /**
     * Get the template of the colours of the sword level, in {@code hero/hero-trail.json} and {@code hero/hero.json}
     * (hero-fight.md, "Sword levels": the first four colours of the hero).
     * 
     * @return The template, {@code sword-1} to {@code sword-4}.
     */
    public String getTrailTemplate()
    {
        return SWORD + getSword();
    }

    /**
     * Get the level of the sword of the stock, within the levels of the tables.
     * 
     * @return The level, 1 to 4.
     */
    public int getSword()
    {
        return Math.clamp(stock.getSword(), Strokes.SWORD_MIN, Strokes.SWORD_MAX);
    }
}
