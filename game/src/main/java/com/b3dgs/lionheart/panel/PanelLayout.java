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

import com.b3dgs.lionheart.view.ViewMode;

/**
 * Where the parts of the panel are, in pixels of the view (hud-text.md, "The panel sprites"): the original places for
 * the view of 280 pixels ({@link ViewMode#ORIGINAL}); in a wider view the hearts and the crystals stay at the left
 * and the amulet, the face and the lives follow the right edge.
 */
public final class PanelLayout
{
    /** Width of the original view, the panel is made for it. */
    public static final int BASE_WIDTH = 280;
    /** Top of the panel. */
    public static final int TOP = 1;
    /** Left of the hearts, the same in every view. */
    public static final int HEARTS_X = 1;
    /** Width and height of a heart (hud-text.md, "The hearts"). */
    public static final int HEART_SIZE = 8;
    /** Hearts of a row (hud-text.md, "The hearts"). */
    public static final int HEARTS_PER_ROW = 4;
    /** Slots of hearts (hud-text.md, "The hearts"). */
    public static final int SLOTS = 8;
    /** Left of the crystal icon. */
    public static final int CRYSTAL_ICON_X = 57;
    /** Left of the tens of the crystals. */
    public static final int CRYSTAL_TENS_X = 73;
    /** Width and height of the sword, a cell of the picture of the panel of the original (requirement S1). */
    public static final int SWORD_SIZE = 16;
    /** Top of the sword. */
    public static final int SWORD_Y = TOP;
    /**
     * Place of the sword between the number of the crystals and the amulet, in hundredths of the way from the right of
     * the number to the left of the amulet: the one of the picture of the owner (requirement S1).
     */
    public static final int SWORD_PART = 48;
    /** Left of the amulet, in the original view. */
    public static final int AMULET_X = 201;
    /** Left of the face, in the original view. */
    public static final int FACE_X = 245;
    /** Left of the tens of the lives, in the original view. */
    public static final int LIVES_TENS_X = 263;
    /** Width of a digit (hud-text.md, "Digits"). */
    public static final int DIGIT_WIDTH = 8;
    /** Left of the first character of a prompt (hud-text.md, "Pause and quit prompts"). */
    public static final int TEXT_X = 3;
    /** Top of the first line of a prompt (hud-text.md, "Pause and quit prompts"). */
    public static final int TEXT_Y = 3;
    /** Top of the second line of a prompt (hud-text.md, "Pause and quit prompts"). */
    public static final int TEXT_Y2 = 10;
    /** Characters of a line of a prompt (hud-text.md, "Pause and quit prompts"). */
    public static final int TEXT_CHARACTERS = 5;

    /** Left of the face in the panel of a player who shares a view, between the hearts and the crystals. */
    public static final int SHARED_FACE_X = 37;
    /** Left of the sword where no amulet is, one column after the number of the crystals. */
    private static final int SWORD_AFTER = CRYSTAL_TENS_X + 2 * DIGIT_WIDTH + 1;
    /** Width of the panel of a player who shares a view: up to the right of the sword. */
    public static final int SHARED_WIDTH = SWORD_AFTER + SWORD_SIZE + 1;
    /** Lines between two panels, one under the other, of players who share a view. */
    public static final int SHARED_HEIGHT = 18;
    /** Width of the panel of a player who shares a view through a story: up to the right of the amulet. */
    public static final int STORY_WIDTH = 137;
    /** Height of the face, the line under it included. */
    private static final int FACE_HEIGHT = 17;
    /** Columns between the left of the face and the one of the pennant under it. */
    private static final int PENNANT_X = 4;
    /** Panels side by side in a shared view. */
    private static final int SHARED_COLUMNS = 2;

    /** Distance of the right group from its place in the original view. */
    private final int shift;
    /** Left of the panel in the view. */
    private final int left;
    /** Lines between the top of the view and the place of the panel of a view of one player. */
    private final int firstLine;
    /** The columns of its pieces. */
    private final Places places;

    /**
     * Create the layout of a view.
     * 
     * @param width The width of the view, in pixels.
     */
    public PanelLayout(int width)
    {
        this(0, Math.max(0, width - BASE_WIDTH));
    }

    /**
     * Create a layout.
     * 
     * @param columns The columns added to the place of the right group.
     * @param shift The distance of the right group from its place in the original view before them.
     */
    private PanelLayout(int columns, int shift)
    {
        this(shift + columns, 0, 0, Places.ofOne(shift + columns));
    }

    /**
     * Create a layout.
     * 
     * @param shift The distance of the right group from its place in the original view.
     * @param left The left of the panel in the view.
     * @param top The lines between the top of the view and the place of the panel of a view of one player.
     * @param places The columns of the pieces.
     */
    private PanelLayout(int shift, int left, int top, Places places)
    {
        super();

        this.shift = shift;
        this.left = left;
        firstLine = top;
        this.places = places;
    }

    /**
     * Create the layout of a player who shares a view with others (docs/remake/versus.md, "Panels"): the first player
     * at the left, the second at the right border, the next ones under them; the face, which tells the player by his
     * colours, next to the hearts.
     * 
     * @param width The width of the view, in pixels.
     * @param player The index of the player.
     * @return The layout.
     */
    public static PanelLayout ofShared(int width, int player)
    {
        final int column = player % SHARED_COLUMNS;
        return new PanelLayout(0,
                               column * (width - SHARED_WIDTH),
                               player / SHARED_COLUMNS * SHARED_HEIGHT,
                               Places.ofArena());
    }

    /**
     * Create the layout of a player who shares a view with others through a story (docs/remake/coop.md, "Panels"): the
     * places of {@link #ofShared(int, int)}, with his lives next to his face and the amulet at the right.
     * 
     * @param width The width of the view, in pixels.
     * @param player The index of the player.
     * @return The layout.
     */
    public static PanelLayout ofStory(int width, int player)
    {
        final int column = player % SHARED_COLUMNS;
        return new PanelLayout(0,
                               column * (width - STORY_WIDTH),
                               player / SHARED_COLUMNS * SHARED_HEIGHT,
                               Places.ofStory());
    }

    /**
     * Create the layout of a mode, for the width the view has: the right group follows the right border of the view,
     * up to the largest width of the mode. A view narrower than the mode, such as the original view of 280 pixels
     * drawn in another mode, keeps the right group inside it.
     * 
     * @param mode The mode.
     * @param width The width of the view, in pixels.
     * @return The layout.
     */
    public static PanelLayout of(ViewMode mode, int width)
    {
        final int widest = Math.max(mode.getMinWidth(), mode.getMaxWidth());
        return new PanelLayout(Math.min(width, widest));
    }

    /**
     * Get the layout of the same view made wider or narrower by the zoom of the picture (docs/remake/views.md,
     * "Zoom"): the right group follows its right border.
     * 
     * @param columns The columns added to the view, negative for a narrower one.
     * @return The layout.
     */
    public PanelLayout widen(int columns)
    {
        return new PanelLayout(columns, shift);
    }

    /**
     * Get the left of the amulet.
     * 
     * @return The left, in pixels.
     */
    public int getAmuletX()
    {
        return places.amulet();
    }

    /**
     * Get the left of the face.
     * 
     * @return The left, in pixels.
     */
    public int getFaceX()
    {
        return places.face();
    }

    /**
     * Get the left of the pennant of a player who waits for others (docs/remake/coop.md, "Arrivals"): under his face.
     * 
     * @return The left in the view, in pixels.
     */
    public int getPennantX()
    {
        return left + places.face() + PENNANT_X;
    }

    /**
     * Get the top of the pennant of a player who waits for others.
     * 
     * @return The top in the view, in pixels.
     */
    public int getPennantY()
    {
        return firstLine + TOP + FACE_HEIGHT;
    }

    /**
     * Get the left of the panel in the view, which every other place is from.
     * 
     * @return The left, in pixels, 0 for the panel of a view of one player.
     */
    public int getLeft()
    {
        return left;
    }

    /**
     * Get the lines the panel is under the place of the one of a view of one player.
     * 
     * @return The lines.
     */
    public int getTop()
    {
        return firstLine;
    }

    /**
     * Get the left of the tens of the lives.
     * 
     * @return The left, in pixels.
     */
    public int getLivesX()
    {
        return places.lives();
    }

    /**
     * Get the left of the crystal.
     * 
     * @return The left, in pixels.
     */
    public int getCrystalX()
    {
        return places.crystals();
    }

    /**
     * Get the left of the tens of the crystals.
     * 
     * @return The left, in pixels.
     */
    public int getCrystalTensX()
    {
        return places.crystals() + CRYSTAL_TENS_X - CRYSTAL_ICON_X;
    }

    /**
     * Get the left of the sword.
     * 
     * @return The left, in pixels.
     */
    public int getSwordX()
    {
        return places.sword();
    }

    /**
     * The columns of the pieces after the hearts, pixels from the left of the panel.
     * 
     * @param crystals The left of the crystal; its number follows it.
     * @param sword The left of the sword.
     * @param amulet The left of the amulet.
     * @param face The left of the face.
     * @param lives The left of the tens of the lives.
     */
    private record Places(int crystals, int sword, int amulet, int face, int lives)
    {
        /** Left of the lives beside the face in a story. */
        private static final int STORY_LIVES = 53;
        /** Left of the crystal in a story. */
        private static final int STORY_CRYSTALS = 70;
        /** Left of the sword in a story, one column after the number of the crystals. */
        private static final int STORY_SWORD = STORY_CRYSTALS + SWORD_AFTER - CRYSTAL_ICON_X;
        /** Left of the amulet in a story, one column after the sword. */
        private static final int STORY_AMULET = STORY_SWORD + SWORD_SIZE + 1;
        /** Hundredths. */
        private static final int HUNDRED = 100;

        /**
         * Get the places of the panel of a view of one player.
         * 
         * @param shift The columns of the right group from its place in the original view.
         * @return The places.
         */
        private static Places ofOne(int shift)
        {
            final int number = CRYSTAL_TENS_X + 2 * DIGIT_WIDTH;
            final int amulet = AMULET_X + shift;
            final int sword = number + ((amulet - number) * SWORD_PART + HUNDRED / 2) / HUNDRED;
            return new Places(CRYSTAL_ICON_X, sword, amulet, FACE_X + shift, LIVES_TENS_X + shift);
        }

        /**
         * Get the places of a shared view in an arena, without lives nor amulet.
         * 
         * @return The places.
         */
        private static Places ofArena()
        {
            return new Places(CRYSTAL_ICON_X, SWORD_AFTER, AMULET_X, SHARED_FACE_X, LIVES_TENS_X);
        }

        /**
         * Get the places of a shared view through a story.
         * 
         * @return The places.
         */
        private static Places ofStory()
        {
            return new Places(STORY_CRYSTALS, STORY_SWORD, STORY_AMULET, SHARED_FACE_X - 1, STORY_LIVES);
        }
    }
}
