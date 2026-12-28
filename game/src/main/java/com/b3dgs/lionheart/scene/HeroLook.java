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

import com.b3dgs.lionheart.fight.Fighter;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.view.HeroSprites;

/**
 * What the drawing reads of a hero beside his place: from the hero of the play, or from the host of a network game,
 * whose guest has no rule of the hero (docs/remake/network.md, "Mirror").
 */
final class HeroLook
{
    /** Hangs to a rope or a ledge. */
    boolean hanging;
    /** Not drawn in this step: he blinks. */
    boolean hidden;
    /** Looks to the right. */
    boolean right;
    /** Behind the plant that swallows him. */
    boolean swallowed;
    /** On his mount or his dragon. */
    boolean carried;
    /** Stands on an object that carries him. */
    boolean standing;
    /** Picture of the sheet. */
    int picture;
    /** Picture of the trail of his sword, {@link HeroSprites#NO_TRAIL} for none. */
    int trail = HeroSprites.NO_TRAIL;
    /** Level of his sword. */
    int sword = 1;
    /** Depth in the ground, m. */
    double sink;
    /** Step of his mount. */
    int mount;
    /** Height of his mount under him, pixels. */
    int mountOffset;

    /**
     * Create the look.
     */
    HeroLook()
    {
        super();
    }

    /**
     * Read a hero of a play that is stepped.
     * 
     * @param play The play.
     * @param player The player.
     * @return This look.
     */
    HeroLook read(StagePlay play, int player)
    {
        final Hero hero = play.getHeroes().get(play.getHero(player));
        final Fighter fighter = play.getFights().get(player);
        hanging = hero.isHanging();
        hidden = PlayDrawing.isHidden(hero, play.getBossSwitch().getFile().rules().blink());
        right = hero.isFacingRight();
        swallowed = play.getFights().isSwallowed(player);
        carried = hero.isRiding() || hero.isFlying();
        standing = play.isCarried(player);
        picture = hero.getPicture();
        // A stroke cut by his death leaves its trail on: his death has none
        final boolean striking = fighter.isTrailShown() && !hero.isDying() && !hero.isEaten();
        trail = striking ? fighter.getTrailPicture() : HeroSprites.NO_TRAIL;
        sword = fighter.getSword();
        sink = hero.getSink();
        mount = hero.getSteed().getMount();
        mountOffset = hero.getSteed().getMountOffset();
        return this;
    }

    /**
     * Get the height of the picture of the mount.
     * 
     * @return The offset, pixels.
     */
    int getMountHeight()
    {
        return Heroes.getMountOffset(mount);
    }
}
