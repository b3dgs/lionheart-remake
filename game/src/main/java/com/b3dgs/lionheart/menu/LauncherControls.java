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
package com.b3dgs.lionheart.menu;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionheart.save.Options;

/**
 * The controls of the players that the launcher menu reads and changes: the joystick, the assisted jump, the size and
 * the hand of the touch controls and the keys of the first player. Each change is kept in the options of the model
 * with the tune effect of a change ({@link LauncherModel}).
 */
public final class LauncherControls
{
    /** Prefix of the key of the name of a size of the touch controls. */
    private static final String SIZE_KEY = "launcher.size.";

    /** The model of the launcher menu. */
    private final LauncherModel model;

    /**
     * Create the controls.
     * 
     * @param model The model of the launcher menu.
     */
    LauncherControls(LauncherModel model)
    {
        super();

        this.model = model;
    }

    /**
     * Switch the assisted jump (requirement P4).
     */
    public void toggleAssistedJump()
    {
        final boolean assisted = !model.getOptions().assistedJump();
        model.change(options -> options.assistedJump(assisted));
    }

    /**
     * Switch the joystick, one or two buttons (menu.md, "What the values change in the game"): the stick up jumps, or
     * only the jump button does.
     */
    public void toggleJoystick()
    {
        final boolean up = !model.getOptions().jumpWithUp();
        model.change(options -> options.jumpWithUp(up));
    }

    /**
     * Get the name of the size of the touch controls as the player reads it.
     * 
     * @return The text.
     */
    public String getTouchSizeText()
    {
        return model.text(SIZE_KEY + model.getOptions().touchSize());
    }

    /**
     * Change the size of the touch controls: the next one or the one before, as a ring.
     * 
     * @param direction -1 or +1.
     */
    public void changeTouchSize(int direction)
    {
        final int size = Math.floorMod(model.getOptions().touchSize() + direction, Options.TOUCH_SIZES);
        model.change(options -> options.touchSize(size));
    }

    /**
     * Switch the hand of the touch controls.
     */
    public void toggleTouchSide()
    {
        final boolean left = !model.getOptions().touchLeftHanded();
        model.change(options -> options.touchLeftHanded(left));
    }

    /**
     * Keep the bindings of the first player and give them to him at once ({@link LauncherKeys}).
     * 
     * @param first The bindings of the first player.
     */
    public void setKeys(Bindings first)
    {
        final List<Bindings> bindings = new ArrayList<>(model.getOptions().bindings());
        if (bindings.isEmpty())
        {
            bindings.add(first);
        }
        else
        {
            bindings.set(0, first);
        }
        model.change(options -> options.bindings(bindings));
        model.getRequests().bindings().accept(model.getOptions().bindings());
    }
}
