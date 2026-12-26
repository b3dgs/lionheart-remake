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
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.panel.Prompt;

/**
 * The pause and the prompt to quit of a play, which belong to the first player in every mode
 * (docs/remake/versus.md, "Keys"): {@link Actions#PAUSE} shows or ends the pause, {@link Actions#BACK} asks to quit;
 * while asked, {@link Actions#ATTACK} quits and {@link Actions#JUMP}, {@link Actions#BACK} or {@link Actions#PAUSE} go
 * back to the play. The buttons of the other players answer nothing.
 */
public final class PlayPrompts
{
    /** The prompt shown. */
    private Prompt prompt = Prompt.NONE;
    /** The first player confirmed to quit. */
    private boolean quit;

    /**
     * Create the prompts, none shown.
     */
    public PlayPrompts()
    {
        super();
    }

    /**
     * Read the actions of a step.
     * 
     * @param input The actions of the first player.
     * @return {@code true} if the prompt changed.
     */
    public boolean update(ActionFrame input)
    {
        final Prompt next = next(prompt, input);
        final boolean changed = next != prompt;
        prompt = next;
        return changed;
    }

    /**
     * Get the prompt after the actions of the first player.
     * 
     * @param shown The prompt shown.
     * @param input The actions of the player.
     * @return The next prompt.
     */
    private Prompt next(Prompt shown, ActionFrame input)
    {
        final Prompt next;
        if (shown == Prompt.QUIT)
        {
            if (input.wasPressed(Actions.ATTACK))
            {
                quit = true;
            }
            next = isBack(input) ? Prompt.NONE : shown;
        }
        else if (input.wasPressed(Actions.BACK))
        {
            next = Prompt.QUIT;
        }
        else if (input.wasPressed(Actions.PAUSE))
        {
            next = shown == Prompt.PAUSE ? Prompt.NONE : Prompt.PAUSE;
        }
        else
        {
            next = shown;
        }
        return next;
    }

    /**
     * Tell whether the actions leave the prompt to quit for the play.
     * 
     * @param input The actions of the player.
     * @return {@code true} to go back to the play.
     */
    private static boolean isBack(ActionFrame input)
    {
        return input.wasPressed(Actions.JUMP) || input.wasPressed(Actions.BACK) || input.wasPressed(Actions.PAUSE);
    }

    /**
     * End the pause: the cheat mode switched, or {@link com.b3dgs.lionheart.input.Actions#CONTROL} released in a pause
     * that started while a hero kneeled (game-loop.md, "Pause").
     * 
     * @return {@code true} if the pause was shown.
     */
    public boolean resume()
    {
        final boolean paused = prompt == Prompt.PAUSE;
        if (paused)
        {
            prompt = Prompt.NONE;
        }
        return paused;
    }

    /**
     * Get the prompt shown.
     * 
     * @return The prompt.
     */
    public Prompt getPrompt()
    {
        return prompt;
    }

    /**
     * Tell whether the first player confirmed to quit.
     * 
     * @return {@code true} once confirmed.
     */
    public boolean isQuitWanted()
    {
        return quit;
    }
}
