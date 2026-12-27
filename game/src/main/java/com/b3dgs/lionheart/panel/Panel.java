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
package com.b3dgs.lionheart.panel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionheart.core.Event;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Stock;

/**
 * The panel of a player. It shows what the stock held when each part was last refreshed, as the sprites of the original
 * keep what was written (hud-text.md, "Refresh of the panel"): the hearts after a hit and at the pick-ups, the numbers
 * and the amulet at the pick-ups, everything at the start of a stage ({@link #refresh()}) and at the end of a prompt.
 * A fatal hit shows 0 full hearts at once, and the stock that is set back to the maximum at the death stays unseen
 * until the restart. The panel only reads the stock; the scene gives it as a listener of the events, calls
 * {@link #step()} at each step and {@link #getPieces(PanelLayout)} to draw it.
 */
public final class Panel implements Consumer<Event>
{
    /** Steps of each colour of the flash of a prompt (hud-text.md, "Pause and quit prompts"). */
    public static final int FLASH_STEPS = 11;
    /** Largest number shown, the panel has two digits (hud-text.md, "Numbers"). */
    public static final int MAX_NUMBER = 99;
    /** Key of the text of the pause. */
    public static final String PAUSE = "hud.pause";
    /** Key of the first line of the quit prompt. */
    public static final String OK_TO = "hud.ok-to";
    /** Key of the second line of the quit prompt. */
    public static final String QUIT = "hud.quit";
    /** Levels of the sword (hero-fight.md, "Sword levels"). */
    public static final int SWORDS = 4;
    /** Radix of the digits. */
    private static final int TEN = 10;
    /** Type of a full heart. */
    private static final int FULL = 0;
    /** Type of a lost heart. */
    private static final int LOST = 1;
    /** Type of an empty slot. */
    private static final int EMPTY = 2;

    /** The stock, read only. */
    private final Stock stock;
    /** The texts. */
    private final StringTable strings;
    /** Hearts shown: the full ones. */
    private int shownHitPoints;
    /** Hearts shown: the maximum. */
    private int shownHearts;
    /** Crystals shown. */
    private int shownCrystals;
    /** Lives shown. */
    private int shownLives;
    /** Level of the sword shown. */
    private int shownSword;
    /** {@code true} when the sword is in the panel, the option of the remake (requirement S1). */
    private boolean swordVisible;
    /** {@code true} when the face and the lives are in the panel, {@code false} where the hero has none. */
    private boolean livesVisible = true;
    /** The player whose colours the face has. */
    private int player;
    /** {@code true} when the face alone tells the player, his lives in the panel or not. */
    private boolean playerVisible;
    /** Amulet shown. */
    private boolean shownAmulet;
    /** The prompt. */
    private Prompt prompt = Prompt.NONE;
    /** Steps since the start of the prompt. */
    private int flash;
    /** The layout of the pieces kept. */
    private PanelLayout listed;
    /** The pieces kept, {@code null} once something they show changed. */
    private List<Piece> kept;

    /**
     * Create the panel and show the stock.
     * 
     * @param stock The stock of the player, never changed.
     * @param strings The texts, with {@value #PAUSE}, {@value #OK_TO} and {@value #QUIT}.
     */
    public Panel(Stock stock, StringTable strings)
    {
        super();

        this.stock = stock;
        this.strings = strings;
        refresh();
    }

    /**
     * Show the whole stock: the start of a stage, after a death.
     */
    public void refresh()
    {
        refreshHearts();
        shownCrystals = stock.getCrystals();
        shownLives = stock.getLives();
        shownSword = stock.getSword();
        shownAmulet = stock.hasAmulet();
        kept = null;
    }

    /**
     * Put the sword of its level in the panel, or leave the panel as the original has it.
     * 
     * @param visible {@code true} to show the sword.
     */
    public void setSwordVisible(boolean visible)
    {
        if (swordVisible != visible)
        {
            swordVisible = visible;
            kept = null;
        }
    }

    /**
     * Tell if the sword is in the panel.
     * 
     * @return {@code true} if it is shown.
     */
    public boolean isSwordVisible()
    {
        return swordVisible;
    }

    /**
     * Put the face and the lives in the panel, as the original has them, or leave them out of it: a hero of an arena
     * has no life (docs/remake/battle.md).
     * 
     * @param visible {@code true} to show them.
     */
    public void setLivesVisible(boolean visible)
    {
        livesVisible = visible;
        kept = null;
    }

    /**
     * Put the face of a player in the panel, in his colours, whether the lives are in it or not: the players who share
     * a view know their panel by it (docs/remake/versus.md, "Panels").
     * 
     * @param index The index of the player.
     */
    public void showPlayer(int index)
    {
        player = index;
        playerVisible = true;
        kept = null;
    }

    /**
     * Show the hearts of the stock.
     */
    public void refreshHearts()
    {
        shownHitPoints = stock.getHitPoints();
        shownHearts = stock.getHearts();
        kept = null;
    }

    /**
     * Refresh the parts that an event changes: the hearts after a hit, all of them after a pick-up.
     * 
     * @param event The event, the others are ignored.
     */
    @Override
    public void accept(Event event)
    {
        if (event.getKind() == EventKind.HIT)
        {
            refreshHearts();
        }
        else if (event.getKind() == EventKind.PICKUP)
        {
            refresh();
        }
    }

    /**
     * Set the prompt. The end of a prompt draws the hearts.
     * 
     * @param prompt The prompt, {@link Prompt#NONE} to end it.
     */
    public void setPrompt(Prompt prompt)
    {
        if (this.prompt != prompt)
        {
            this.prompt = prompt;
            flash = 0;
            kept = null;
            if (prompt == Prompt.NONE)
            {
                refreshHearts();
            }
        }
    }

    /**
     * Copy what the panel shows, for the panel of another machine, which refreshes from it.
     * 
     * @param shown The stock written.
     */
    public void copyTo(Stock shown)
    {
        shown.setHearts(shownHearts);
        shown.setHitPoints(shownHitPoints);
        shown.setCrystals(shownCrystals);
        shown.setLives(shownLives);
        shown.setSword(shownSword);
        shown.setAmulet(shownAmulet);
    }

    /**
     * Get the prompt.
     * 
     * @return The prompt.
     */
    public Prompt getPrompt()
    {
        return prompt;
    }

    /**
     * Count one step of the flash of the prompt.
     */
    public void step()
    {
        if (prompt != Prompt.NONE)
        {
            flash++;
        }
    }

    /**
     * Check the colour of the text of the prompt: white for {@value #FLASH_STEPS} steps, then black, and so on.
     * 
     * @return {@code true} for white, {@code false} for black.
     */
    public boolean isFlashWhite()
    {
        return flash / FLASH_STEPS % 2 == 0;
    }

    /**
     * Get the type of the heart of each slot: the full ones, then the lost ones, then the empty slots.
     * 
     * @return The types of the 8 slots, {@code 0} full, {@code 1} lost, {@code 2} empty.
     */
    public int[] getHearts()
    {
        final int[] types = new int[PanelLayout.SLOTS];
        final int full = Math.clamp(shownHitPoints, 0, PanelLayout.SLOTS);
        final int max = Math.clamp(shownHearts, 0, PanelLayout.SLOTS);
        for (int i = 0; i < types.length; i++)
        {
            if (i < full)
            {
                types[i] = FULL;
            }
            else if (i < max)
            {
                types[i] = LOST;
            }
            else
            {
                types[i] = EMPTY;
            }
        }
        return types;
    }

    /**
     * List what to draw: the hearts or the prompt, the crystals, the sword with the option of the remake, the amulet,
     * the face and the lives.
     * 
     * @param layout The layout of the view.
     * @return The pieces, in the order of drawing, not to be changed: the same list until something it shows or the
     *         layout changes.
     */
    public List<Piece> getPieces(PanelLayout layout)
    {
        if (kept == null || listed != layout)
        {
            kept = Collections.unmodifiableList(createPieces(layout));
            listed = layout;
        }
        return kept;
    }

    /**
     * List what to draw.
     * 
     * @param layout The layout of the view.
     * @return The pieces, in the order of drawing.
     */
    private List<Piece> createPieces(PanelLayout layout)
    {
        final List<Piece> pieces = new ArrayList<>();
        if (prompt == Prompt.NONE)
        {
            final int[] hearts = getHearts();
            for (int slot = 0; slot < hearts.length; slot++)
            {
                pieces.add(new Piece(PieceKind.HEART,
                                     hearts[slot],
                                     "",
                                     heartX(slot),
                                     heartY(slot)));
            }
        }
        else
        {
            addPrompt(pieces);
        }
        pieces.add(new Piece(PieceKind.CRYSTAL_ICON, 0, "", layout.getCrystalX(), PanelLayout.TOP));
        addNumber(pieces, PieceKind.CRYSTAL_DIGIT, shownCrystals, layout.getCrystalTensX());
        if (swordVisible)
        {
            final int level = Math.clamp(shownSword, 1, SWORDS);
            pieces.add(new Piece(PieceKind.SWORD, level, "", layout.getSwordX(), PanelLayout.SWORD_Y));
        }
        if (shownAmulet)
        {
            pieces.add(new Piece(PieceKind.AMULET, 0, "", layout.getAmuletX(), PanelLayout.TOP));
        }
        if (livesVisible || playerVisible)
        {
            pieces.add(new Piece(PieceKind.FACE, player, "", layout.getFaceX(), PanelLayout.TOP));
        }
        if (livesVisible)
        {
            addNumber(pieces, PieceKind.LIVES_DIGIT, shownLives, layout.getLivesX());
        }
        return pieces;
    }

    /**
     * Get the left of a slot of hearts.
     * 
     * @param slot The slot, from 0.
     * @return The left, in pixels.
     */
    private static int heartX(int slot)
    {
        return PanelLayout.HEARTS_X + PanelLayout.HEART_SIZE * (slot % PanelLayout.HEARTS_PER_ROW);
    }

    /**
     * Get the top of a slot of hearts.
     * 
     * @param slot The slot, from 0.
     * @return The top, in pixels.
     */
    private static int heartY(int slot)
    {
        return PanelLayout.TOP + PanelLayout.HEART_SIZE * (slot / PanelLayout.HEARTS_PER_ROW);
    }

    /**
     * Add the lines of the prompt, at most 5 characters each.
     * 
     * @param pieces The pieces.
     */
    private void addPrompt(List<Piece> pieces)
    {
        if (prompt == Prompt.PAUSE)
        {
            addLine(pieces, strings.get(PAUSE), PanelLayout.TEXT_Y);
        }
        else
        {
            addLine(pieces, strings.get(OK_TO), PanelLayout.TEXT_Y);
            addLine(pieces, strings.get(QUIT), PanelLayout.TEXT_Y2);
        }
    }

    /**
     * Add a line of the prompt.
     * 
     * @param pieces The pieces.
     * @param text The text, cut to 5 characters.
     * @param y The top of the line.
     */
    private static void addLine(List<Piece> pieces, String text, int y)
    {
        final String line = text.substring(0, Math.min(text.length(), PanelLayout.TEXT_CHARACTERS));
        pieces.add(new Piece(PieceKind.TEXT, 0, line, PanelLayout.TEXT_X, y));
    }

    /**
     * Add the two digits of a number, always both ("00"), at most 99.
     * 
     * @param pieces The pieces.
     * @param kind The kind of digit.
     * @param number The number, a negative one shows 0.
     * @param x The left of the tens.
     */
    private static void addNumber(List<Piece> pieces, PieceKind kind, int number, int x)
    {
        final int value = Math.clamp(number, 0, MAX_NUMBER);
        pieces.add(new Piece(kind, value / TEN, "", x, PanelLayout.TOP));
        pieces.add(new Piece(kind, value % TEN, "", x + PanelLayout.DIGIT_WIDTH, PanelLayout.TOP));
    }
}
