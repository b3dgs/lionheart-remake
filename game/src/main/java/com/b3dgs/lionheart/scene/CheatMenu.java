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

import java.util.List;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.panel.GridLayout;
import com.b3dgs.lionheart.panel.Prompt;
import com.b3dgs.lionheart.view.PlayerView;

/**
 * The cheat menu of the first player (docs/remake/cheat-menu.md): the keys of the cheat mode as buttons, for a phone,
 * which has no key, and a browser, which keeps Control with Page Down for its tabs. Opened from the pause, where the
 * mode can be used ({@link CheatRule}), by the button shown there or by {@link Actions#HELP} without
 * {@link Actions#CONTROL}; played by a tap, a click, or the directions and a button.
 * 
 * <p>
 * While it is open the play gets no action and stays in its pause. What closed it is not read by the play: no action
 * is given until the buttons and the fingers are released.
 * </p>
 */
final class CheatMenu
{
    /** Width of the button that opens the menu, pixels. */
    static final int BUTTON_WIDTH = 92;
    /** Height of the button that opens the menu, pixels. */
    static final int BUTTON_HEIGHT = 28;
    /** Columns of the cheats. */
    static final int COLUMNS = 2;
    /** Columns of the stages. */
    static final int STAGE_COLUMNS = 3;
    /** The cheats. */
    private static final List<CheatItem> ITEMS = List.of(CheatItem.values());
    /** What chooses a button: the stroke, the jump, and the key Return of the earthquake. */
    private static final List<Action> CONFIRM = List.of(Actions.ATTACK, Actions.JUMP, Actions.QUAKE);
    /** What is released before the play reads the actions again. */
    private static final List<Action> RELEASED = List.of(Actions.ATTACK,
                                                         Actions.JUMP,
                                                         Actions.QUAKE,
                                                         Actions.STEP,
                                                         Actions.HELP,
                                                         Actions.BACK,
                                                         Actions.PAUSE);

    /** What is shown of the menu. */
    enum Page
    {
        /** Nothing. */
        CLOSED,
        /** The cheats. */
        CHEATS,
        /** The stages to jump to. */
        STAGES
    }

    /** The button that opens the menu is shown in the pause. */
    private final boolean button;
    /** The first player has a touch screen. */
    private final boolean touch;
    /** The fingers inside at the previous step. */
    private final boolean[] inside = new boolean[InputState.POINTERS];
    /** What is shown. */
    private Page page = Page.CLOSED;
    /** The button the keys are on. */
    private int choice;
    /** The actions are kept from the play until they are released. */
    private boolean muted;
    /** The changes of what the texts tell. */
    private int changes;
    /** The places of the buttons, {@code null} before the first. */
    private GridLayout layout;
    /** The view of the places, {@code null} before the first. */
    private Viewport view;

    /**
     * Create the menu, closed.
     * 
     * @param button {@code true} to show the button that opens it in the pause.
     * @param touch {@code true} if the first player has a touch screen.
     */
    CheatMenu(boolean button, boolean touch)
    {
        super();

        this.button = button;
        this.touch = touch;
    }

    /**
     * Read the actions of a step, before the play.
     * 
     * @param play The play.
     * @param state The input of the first player, advanced.
     * @param input His actions in this step, cleared when the menu keeps them from the play.
     */
    void step(StagePlay play, InputState state, ActionFrame input)
    {
        muted = muted && isHeld(state, input);
        boolean taken = muted;
        if (!muted)
        {
            final boolean paused = play.getPrompt() == Prompt.PAUSE && play.getCheats().isAllowed();
            if (!paused)
            {
                page = Page.CLOSED;
            }
            else if (page == Page.CLOSED)
            {
                taken = readOpen(play, state, input);
            }
            else
            {
                taken = true;
                readPage(play, state, input);
            }
        }
        keepFingers(state);
        if (taken)
        {
            input.clear();
        }
    }

    /**
     * Forget the menu: the play is not shown.
     */
    void close()
    {
        page = Page.CLOSED;
    }

    /**
     * Keep the fingers of this step, to see the new ones of the next step.
     * 
     * @param state The input.
     */
    private void keepFingers(InputState state)
    {
        for (int pointer = 0; pointer < inside.length; pointer++)
        {
            inside[pointer] = state.isPointerInside(pointer);
        }
    }

    /**
     * Tell whether a button or a finger is held.
     * 
     * @param state The input.
     * @param input The actions.
     * @return {@code true} if one is.
     */
    private boolean isHeld(InputState state, ActionFrame input)
    {
        boolean held = false;
        for (int i = 0; i < RELEASED.size(); i++)
        {
            held |= input.isDown(RELEASED.get(i));
        }
        for (int pointer = 0; touch && pointer < inside.length; pointer++)
        {
            held |= state.isPointerInside(pointer);
        }
        return held;
    }

    /**
     * Find the button tapped or clicked in this step: the left button of the mouse or the first finger, or another
     * finger that was not there.
     * 
     * @param shown The view of the player.
     * @param state The input.
     * @return The index of the button, {@link GridLayout#NONE} for none.
     */
    private int findTapped(PlayerView shown, InputState state)
    {
        int found = GridLayout.NONE;
        for (int pointer = 0; pointer < inside.length && found == GridLayout.NONE; pointer++)
        {
            if (isTapped(pointer, state))
            {
                found = layout.find(shown.toFrontX(state.getPointerX(pointer)),
                                    shown.toFrontY(state.getPointerY(pointer)));
            }
        }
        return found;
    }

    /**
     * Tell whether a pointer taps or clicks in this step.
     * 
     * @param pointer The index of the pointer.
     * @param state The input.
     * @return {@code true} if it does.
     */
    private boolean isTapped(int pointer, InputState state)
    {
        if (pointer == 0)
        {
            return state.getPressedCode() == PointerButton.LEFT;
        }
        return touch && state.isPointerInside(pointer) && !inside[pointer];
    }

    /**
     * Read what opens the menu during a pause.
     * 
     * @param play The play.
     * @param state The input.
     * @param input The actions.
     * @return {@code true} if it opened.
     */
    private boolean readOpen(StagePlay play, InputState state, ActionFrame input)
    {
        final PlayerView shown = play.getView(0);
        place(play, shown.getFront());
        final boolean help = input.wasPressed(Actions.HELP) && !input.isDown(Actions.CONTROL);
        final boolean opened = help || button && findTapped(shown, state) != GridLayout.NONE;
        if (opened)
        {
            show(Page.CHEATS, 0);
        }
        return opened;
    }

    /**
     * Read the page shown: what leaves it, the button tapped, else the directions and the button chosen.
     * 
     * @param play The play.
     * @param state The input.
     * @param input The actions.
     */
    private void readPage(StagePlay play, InputState state, ActionFrame input)
    {
        final PlayerView shown = play.getView(0);
        place(play, shown.getFront());
        final int tapped = findTapped(shown, state);
        if (input.wasPressed(Actions.PAUSE))
        {
            leave(play);
        }
        else if (input.wasPressed(Actions.BACK))
        {
            goBack();
        }
        else if (tapped != GridLayout.NONE)
        {
            if (tapped < getCount(play))
            {
                choice = tapped;
                choose(play);
            }
        }
        else if (isConfirmed(input))
        {
            choose(play);
        }
        else
        {
            move(play, input);
        }
    }

    /**
     * Tell whether a button was pressed to choose.
     * 
     * @param input The actions.
     * @return {@code true} if one was.
     */
    private static boolean isConfirmed(ActionFrame input)
    {
        boolean confirmed = false;
        for (int i = 0; i < CONFIRM.size(); i++)
        {
            confirmed |= input.wasPressed(CONFIRM.get(i));
        }
        return confirmed;
    }

    /**
     * Move to the button beside, one that exists.
     * 
     * @param play The play.
     * @param input The actions.
     */
    private void move(StagePlay play, ActionFrame input)
    {
        final int columns = layout.columns();
        final int column = choice % columns;
        int next = choice;
        if (input.wasPressed(Actions.LEFT) && column > 0)
        {
            next--;
        }
        else if (input.wasPressed(Actions.RIGHT) && column < columns - 1)
        {
            next++;
        }
        else if (input.wasPressed(Actions.UP))
        {
            next -= columns;
        }
        else if (input.wasPressed(Actions.DOWN))
        {
            next += columns;
        }
        if (next >= 0 && next < getCount(play))
        {
            choice = next;
        }
    }

    /**
     * Do what the chosen button does.
     * 
     * @param play The play.
     */
    private void choose(StagePlay play)
    {
        final PlayCheats cheats = play.getCheats();
        if (choice == getCount(play) - 1)
        {
            goBack();
        }
        else if (page == Page.STAGES)
        {
            cheats.jump(play, choice);
            leave(play);
        }
        else if (ITEMS.get(choice).isEnabled(cheats.isOn()))
        {
            choose(play, ITEMS.get(choice));
        }
    }

    /**
     * Do a cheat, or show the page of the stages.
     * 
     * @param play The play.
     * @param item The cheat.
     */
    private void choose(StagePlay play, CheatItem item)
    {
        if (item == CheatItem.STAGE)
        {
            show(Page.STAGES, 0);
        }
        else
        {
            play.getCheats().choose(play, item);
            changes++;
            if (item.isPlayed())
            {
                leave(play);
            }
        }
    }

    /**
     * Go back: from the stages to the cheats, from the cheats to the pause.
     */
    private void goBack()
    {
        if (page == Page.STAGES)
        {
            show(Page.CHEATS, CheatItem.STAGE.ordinal());
        }
        else
        {
            show(Page.CLOSED, 0);
            muted = true;
        }
    }

    /**
     * Close the menu and end the pause.
     * 
     * @param play The play.
     */
    private void leave(StagePlay play)
    {
        show(Page.CLOSED, 0);
        muted = true;
        play.getCheats().endPause();
    }

    /**
     * Show a page.
     * 
     * @param next The page.
     * @param cell The button the keys are on.
     */
    private void show(Page next, int cell)
    {
        page = next;
        choice = cell;
        changes++;
        view = null;
    }

    /**
     * Place the buttons of the page in the view, or the button that opens the menu, when one of them changed.
     * 
     * @param play The play.
     * @param front The view.
     */
    private void place(StagePlay play, Viewport front)
    {
        if (front.equals(view))
        {
            return;
        }
        view = front;
        if (page == Page.CLOSED)
        {
            layout = GridLayout.middle(front, BUTTON_WIDTH, BUTTON_HEIGHT);
        }
        else
        {
            final int columns = page == Page.STAGES ? STAGE_COLUMNS : COLUMNS;
            layout = GridLayout.fill(front, columns, Math.ceilDiv(getCount(play), columns));
        }
    }

    /**
     * Get the number of buttons of the page.
     * 
     * @param play The play.
     * @return The number, the way back included.
     */
    int getCount(StagePlay play)
    {
        return page == Page.STAGES ? play.getCheats().getStages().size() + 1 : ITEMS.size();
    }

    /**
     * Get the places of the buttons of the page, or of the button that opens the menu.
     * 
     * @param play The play.
     * @return The places.
     */
    GridLayout getLayout(StagePlay play)
    {
        place(play, play.getView(0).getFront());
        return layout;
    }

    /**
     * Tell whether the button that opens the menu is shown.
     * 
     * @param play The play.
     * @return {@code true} in a pause where the cheat mode can be used, on a phone and in a browser.
     */
    boolean isOffered(StagePlay play)
    {
        return button && page == Page.CLOSED
               && play.getPrompt() == Prompt.PAUSE && play.getCheats().isAllowed();
    }

    /**
     * Get what is shown.
     * 
     * @return The page.
     */
    Page getPage()
    {
        return page;
    }

    /**
     * Tell whether the menu is open.
     * 
     * @return {@code true} while a page is shown.
     */
    boolean isOpen()
    {
        return page != Page.CLOSED;
    }

    /**
     * Get the button the keys are on.
     * 
     * @return The index of the button.
     */
    int getChoice()
    {
        return choice;
    }

    /**
     * Get the changes of what the texts tell, for a drawing that keeps them.
     * 
     * @return The count.
     */
    int getChanges()
    {
        return changes;
    }
}
