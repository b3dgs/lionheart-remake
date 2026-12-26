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
 * The stick of a hero in this step (hero.md, "7. Joystick"): right wins over left, down over up, the jump button is
 * up. A push without control clears it.
 */
public final class HeroStick
{
    /** Left pressed in this step. */
    boolean left;
    /** Right pressed in this step. */
    boolean right;
    /** Down pressed in this step. */
    boolean down;
    /** Up or jump pressed in this step. */
    boolean up;
    /** The stick and fire are read as released in this step: pushed without control or dying. */
    boolean released;
    /** Fire is read as released until it is: another use of its button took the press. */
    private boolean fireTaken;
    /**
     * The stick pushed up jumps, as the original with one button ({@code sega} = 0, menu.md "What the values change in
     * the game"); else only the jump button jumps. An option of the player, kept by a reset.
     */
    private boolean jumpWithUp = true;

    /**
     * Create a stick at rest.
     */
    HeroStick()
    {
        super();
    }

    /**
     * Set how the hero jumps, the option "Joystick" of the player (menu.md, "What the values change in the game").
     * 
     * @param withUp {@code true} for the stick pushed up or the jump button (1 button), {@code false} for the jump
     *            button only (2 buttons: {@code sega} != 0), the stick up still climbing a rope.
     */
    public void setJumpWithUp(boolean withUp)
    {
        jumpWithUp = withUp;
    }

    /**
     * Tell whether the stick pushed up jumps (the option "Joystick" of the player).
     * 
     * @return {@code true} for 1 button, {@code false} for 2 buttons.
     */
    public boolean isJumpWithUp()
    {
        return jumpWithUp;
    }

    /**
     * Tell whether the stick and fire are read as released in this step: pushed without control or dying.
     * 
     * @return {@code true} if released.
     */
    public boolean isReleased()
    {
        return released;
    }

    /**
     * Tell whether left is held in this step, as the moves of the hero read it.
     * 
     * @return {@code true} if held.
     */
    public boolean isLeft()
    {
        return left;
    }

    /**
     * Tell whether right is held in this step, as the moves of the hero read it.
     * 
     * @return {@code true} if held.
     */
    public boolean isRight()
    {
        return right;
    }

    /**
     * Tell whether up is held in this step, as the moves of the hero read it: up without down, or jump.
     * 
     * @return {@code true} if held.
     */
    public boolean isUp()
    {
        return up;
    }

    /**
     * Tell whether down is held in this step, as the moves of the hero read it.
     * 
     * @return {@code true} if held.
     */
    public boolean isDown()
    {
        return down;
    }

    /**
     * Take the press of fire for another use of its button (the key of the flight of the cheat mode, by default a key
     * of the stroke): fire is read as released until the button is.
     */
    public void takeFire()
    {
        fireTaken = true;
    }

    /**
     * Read the button of fire in this step, before his moves and his strokes.
     * 
     * @param down {@code true} if held.
     */
    void readFire(boolean down)
    {
        fireTaken &= down;
    }

    /**
     * Tell whether the press of fire held was taken by another use of its button ({@link #takeFire()}).
     * 
     * @return {@code true} until the button is released.
     */
    public boolean isFireTaken()
    {
        return fireTaken;
    }

    /**
     * Release every direction.
     */
    void reset()
    {
        left = false;
        right = false;
        down = false;
        up = false;
        released = false;
    }
}
