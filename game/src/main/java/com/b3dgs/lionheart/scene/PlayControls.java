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

import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.input.TouchControls;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * What the first player has over the play besides his devices: the touch controls and the cheat menu, one at a time,
 * and the move of a hero who flies in the cheat mode, by the pad of a touch screen or by the mouse. {@link #open()}
 * when the scene is entered, {@link #close()} when it is left.
 */
final class PlayControls implements AutoCloseable
{
    /** The services of the launcher. */
    private final PlayServices services;
    /** The size of the frame. */
    private final ViewSize size;
    /** The cheat menu. */
    private final CheatMenu menu;
    /** The touch controls, {@code null} for none. */
    private PlayTouch touch;
    /** The drawing of the cheat menu, {@code null} outside the scene. */
    private CheatMenuDrawing drawing;

    /**
     * Create the controls. The button of the cheat menu is shown in the pause where the keys of the mode cannot be
     * pressed: on a touch screen and in a browser.
     * 
     * @param services The services of the launcher.
     * @param size The size of the frame.
     */
    PlayControls(PlayServices services, ViewSize size)
    {
        super();

        this.services = services;
        this.size = size;
        final boolean touched = services.touch() != null;
        final MenuScenes menus = services.menus();
        menu = new CheatMenu(touched || menus != null && menus.isBrowser(), touched);
    }

    /**
     * Create what is drawn.
     */
    void open()
    {
        if (services.touch() != null)
        {
            touch = new PlayTouch(services.touch(), size, services.textures(), services.safeArea());
        }
        drawing = new CheatMenuDrawing(menu, services);
    }

    /**
     * Keep the touch controls to the edges of the frame.
     * 
     * @param frame The size of the frame.
     */
    void resize(ViewSize frame)
    {
        if (touch != null)
        {
            touch.getControls().resize(frame.width(), frame.height());
        }
    }

    /**
     * Read a step of a player: the touches and the cheat menu of the first one, then the move of a flying hero.
     * 
     * @param play The play, {@code null} while it is not shown: the mouse is free and the menu closed.
     * @param player The index of the player.
     * @param state His input, advanced.
     * @param input His actions in this step, those of the touches added, cleared when the menu takes them.
     */
    void read(StagePlay play, int player, InputState state, ActionFrame input)
    {
        final boolean touched = player == 0 && touch != null;
        if (touched && !menu.isOpen())
        {
            touch.apply(state, input);
        }
        if (play == null)
        {
            menu.close();
            if (services.pointer() != null)
            {
                services.pointer().hold(false);
            }
            return;
        }
        if (player == 0)
        {
            menu.step(play, state, input);
        }
        if (touched)
        {
            play.getCheats().getFlight().readPad(input);
        }
        else
        {
            play.getCheats().getFlight().readPointer(play, player, state, services.pointer());
        }
    }

    /**
     * Draw the cheat menu, else the touch controls and the button that opens the menu.
     * 
     * @param frame The frame.
     * @param play The play.
     */
    void render(CommandBuffer frame, StagePlay play)
    {
        if (touch != null && !menu.isOpen())
        {
            touch.render(frame);
        }
        drawing.render(frame, play);
    }

    /**
     * Get the touch controls.
     * 
     * @return The controls, {@code null} if the launcher has no touch.
     */
    TouchControls getTouch()
    {
        return touch == null ? null : touch.getControls();
    }

    /**
     * Get the cheat menu.
     * 
     * @return The menu.
     */
    CheatMenu getMenu()
    {
        return menu;
    }

    @Override
    public void close()
    {
        if (touch != null)
        {
            touch.close();
            touch = null;
        }
        if (drawing != null)
        {
            drawing.close();
            drawing = null;
        }
    }
}
