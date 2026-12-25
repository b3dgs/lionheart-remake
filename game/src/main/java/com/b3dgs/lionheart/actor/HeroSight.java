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
package com.b3dgs.lionheart.actor;

/**
 * The look of the heroes of a play ({@link HeroLook}), read by the behaviours that need more of a hero than his place:
 * the actors do not reach the hero package. Set by who builds the play, and again when the actors start another stage.
 */
public final class HeroSight
{
    /** The look of the heroes. */
    private HeroLook look = HeroLook.NONE;

    /**
     * Get the sight of a play.
     * 
     * @param actors The actors of the play.
     * @return The sight, created at the first call.
     */
    public static HeroSight get(Actors actors)
    {
        return actors.getShared(HeroSight.class, HeroSight::new);
    }

    /**
     * Create the sight: {@link HeroLook#NONE}.
     */
    private HeroSight()
    {
        super();
    }

    /**
     * Set the look of the heroes.
     * 
     * @param look The look.
     */
    public void setLook(HeroLook look)
    {
        this.look = look;
    }

    /**
     * Get the look of the heroes.
     * 
     * @return The look, {@link HeroLook#NONE} if the play gives none.
     */
    public HeroLook getLook()
    {
        return look;
    }
}
