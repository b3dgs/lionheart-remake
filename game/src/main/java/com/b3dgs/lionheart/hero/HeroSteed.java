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
package com.b3dgs.lionheart.hero;

/**
 * The steed of a hero and his flights: the mount of the ride (hero.md, "Ride, world 5"), the orders to his dragon
 * (hero.md, "Flight, world 6") and the flight of the cheat mode, which moves him by the mouse instead of his rules
 * (game-loop.md, "Cheat mode", flying). It reads and changes the state of its hero.
 */
public final class HeroSteed
{
    /** The hero. */
    private final Hero hero;

    /**
     * Create the steed of a hero.
     * 
     * @param hero The hero.
     */
    HeroSteed(Hero hero)
    {
        super();

        this.hero = hero;
    }

    /**
     * Create the steed of a hero.
     * 
     * @param hero The hero.
     * @return The steed.
     */
    static HeroSteed create(Hero hero)
    {
        return new HeroSteed(hero);
    }

    /**
     * Give the hero to the flight of the cheat mode, or give him his rules back (game-loop.md, "Cheat mode",
     * flying: the step of the hero only moves the objects then). The play moves him by the mouse.
     * 
     * @param flight {@code true} to fly by the mouse.
     */
    public void setCheatFlight(boolean flight)
    {
        hero.cheatFlight = flight;
        hero.speedX = 0.0;
        hero.speedY = 0.0;
    }

    /**
     * Tell whether he flies by the mouse of the cheat mode.
     * 
     * @return {@code true} while his rules do not run.
     */
    public boolean isCheatFlight()
    {
        return hero.cheatFlight;
    }

    /**
     * Set whether he flies: the saddle of the dragon decides it in a boss part (hero.md, "Flight, world 6": "In the
     * boss part, {@code flying} is decided by the dragon when it changes its picture").
     * 
     * @param flying {@code true} if the saddle carries him.
     */
    public void setFlying(boolean flying)
    {
        hero.counters.flying = flying;
    }

    /**
     * Set whether his dragon stops him at the metal dragon (objects-castle-flight.md, "82 Flugdrache", 2: past the
     * column 400 and above the line 170, {@code speedX} of the hero is 0 unless the joystick is to the left). The speed
     * is put to 0 at his next step, before his stick changes it: held to the right he only creeps, on his saddle or in
     * the air.
     * 
     * @param halted {@code true} if his dragon stops him.
     */
    public void setHalted(boolean halted)
    {
        hero.counters.halted = halted;
    }

    /**
     * Tell whether he orders his dragon up ({@code flying_up}, hero.md, "8. Flight").
     * 
     * @return {@code true} for up.
     */
    public boolean isFlyingUp()
    {
        return hero.counters.flyingUp;
    }

    /**
     * Tell whether he orders his dragon down ({@code flying_down}, hero.md, "8. Flight"); down wins over up.
     * 
     * @return {@code true} for down.
     */
    public boolean isFlyingDown()
    {
        return hero.counters.flyingDown;
    }

    /**
     * Get the picture of the mount of the ride (copper.md, "Parallax of the ride": {@code fakeX / 8} mod 14).
     * 
     * @return The picture, 0 to 13, 0 outside a ride.
     */
    public int getMount()
    {
        return hero.counters.mount;
    }

    /**
     * Get the vertical offset of the drawing of a hero of the ride ({@link HeroRide#sit}): the one of the mount while
     * he sits on it (hero.md, "Ride, world 5"), in the air the one it had when he left it. Only the drawing changes.
     * None in a stage of the flight (hero.md, "Position": world 5 only), where the deck of the metal dragon is its
     * invented ground.
     * 
     * @return The offset, pixels, y downwards: 0 on a platform or a ground of the map.
     */
    public int getMountOffset()
    {
        return hero.counters.mountOffset;
    }

    /**
     * Tell whether his last hit came while he flew on his dragon: he then blinks while he is invincible, thrown off
     * his saddle and back on it, whatever the rule of the stage (owner).
     * 
     * @return {@code true} if hit on his dragon.
     */
    public boolean isHurtFlying()
    {
        return hero.hurt.flying;
    }
}
