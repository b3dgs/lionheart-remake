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

import com.b3dgs.lionheart.view.ViewSize;

/**
 * The places of the launcher menu in its frame. In the frame of the menu in high resolution, twice the frame of the
 * scenes, the menu is a box of {@value #BOX_WIDTH} x {@value #BOX_HEIGHT} pixels, centred: the frame picture, drawn at
 * its own pixels, whose gold leaves go all around the texts. The texts share the room inside in three parts: the title
 * at the top (the logo of the main menu on the first panel, at its own pixels as the main menu draws it in this frame,
 * else the heading), the actions of the panel at the bottom, and its rows in the middle, as far from the title as from
 * the actions. What the panel says of the row of the cursor is a line in the small font, over the actions.
 * 
 * <p>
 * The rows and the actions are drawn in the large font of the other menu screens, 22 lines high, when the box holds
 * them: all those of the panel, shown or not, and the widest of their texts beside the room of a value; else in the
 * small font of the loading pictures, 11 lines high ({@link #plan(LauncherPanel, Measure)}); else they are one list
 * from under the title, which scrolls. The texts and the values of the rows are two columns, centred together. When
 * the platform refuses the larger frame (the fallback), the frame of the scenes has no room for the frame picture: the
 * heading, {@value #FALLBACK_ROWS} rows in the small font and the line under them are drawn alone, centred.
 * </p>
 * 
 * <p>
 * The places and sizes are choices of the remake, no spec of the original gives them (docs/remake/launcher.md,
 * "Constants and tables").
 * </p>
 */
public final class LauncherLayout
{
    /** Width of the box, the one of the frame picture, pixels. */
    public static final int BOX_WIDTH = 620;
    /** Height of the box, the one of the frame picture, pixels. */
    public static final int BOX_HEIGHT = 420;
    /** Rows a panel shows in the fallback. */
    public static final int FALLBACK_ROWS = 13;
    /** Lines from a row to the next in the small font. */
    public static final int PITCH = 14;
    /** Lines from a row to the next in the large font. */
    public static final int LARGE_PITCH = 26;
    /** Lines of a text of the small font. */
    public static final int LINES = 11;
    /** Lines of a text of the large font. */
    public static final int LARGE_LINES = 22;
    /** Widest text of a row in the small font, pixels: a wider one would reach the values. */
    public static final int LABEL_WIDTH = 160;
    /** Least room of a value in the small font, pixels, between its two arrows. */
    public static final int VALUE_WIDTH = 140;
    /** Least room of a value in the large font, pixels, between its two arrows. */
    public static final int LARGE_VALUE_WIDTH = 210;
    /** Widest heading, pixels. */
    public static final int HEADING_WIDTH = 150;
    /** Widest text of what a panel says of a row, pixels. */
    public static final int HINT_WIDTH = 300;
    /** Scale of the logo: its own pixels, as the main menu draws its logo in the frame in high resolution. */
    public static final float LOGO_SCALE = 1.0F;
    /** Width of the logo as drawn, pixels. */
    public static final int LOGO_WIDTH = 192;
    /** Height of the logo as drawn, pixels. */
    public static final int LOGO_HEIGHT = 66;
    /** Lines of the frame picture at the top and at the bottom of the box. */
    static final int BAND = 30;
    /** Columns of the frame picture at each side of the box. */
    static final int EDGE = 32;
    /** Top of the logo under the top of the box. */
    private static final int LOGO_Y = 42;
    /** Top of the heading under the top of the box. */
    private static final int HEADING_Y = 44;
    /** Bottom of the last action over the bottom of the box. */
    private static final int ACTIONS_BOTTOM = 42;
    /** Lines kept between the title and the first row, and between the last row and the line under the rows. */
    private static final int ROWS_GAP = 10;
    /** Lines from the text of what the panel says of a row to the first action. */
    private static final int HINT_GAP = 12;
    /** Room kept at each side of the box by the rows, pixels: the frame picture and a space. */
    private static final int SIDE = EDGE + 8;
    /** Room from the texts of the rows to the left arrow of the values, pixels: small font, large font. */
    private static final int[] GAP =
    {
        16, 20
    };
    /** Room from the left arrow of a value to its text, pixels: small font, large font. */
    private static final int[] ARROW =
    {
        12, 16
    };
    /** Lines from a row to the next, in the fallback. */
    private static final int FALLBACK_PITCH = 12;
    /** Width of the rows in the fallback, pixels. */
    private static final int FALLBACK_WIDTH = 320;
    /** Top of the first row in the fallback, from the heading. */
    private static final int FALLBACK_ROWS_Y = 18;
    /** Height of the texts in the fallback: the heading, the rows and the text under them. */
    private static final int FALLBACK_HEIGHT = FALLBACK_ROWS_Y + FALLBACK_ROWS * FALLBACK_PITCH + 16;

    /** Width of the frame, pixels. */
    private final int width;
    /** Height of the frame, pixels. */
    private final int height;
    /** {@code true} when the frame picture is drawn, {@code false} in the fallback. */
    private final boolean full;
    /** Left of the box, or of the rows in the fallback, pixels of the frame. */
    private final int left;
    /** Top of the box, or of the heading in the fallback, pixels of the frame. */
    private final int top;
    /** Width of the box, or of the rows in the fallback, pixels. */
    private final int boxWidth;
    /** Height of the box, or of the texts in the fallback, pixels. */
    private final int boxHeight;

    /**
     * Create the layout of a frame.
     * 
     * @param width The width of the frame, pixels.
     * @param height The height of the frame, pixels.
     * @param full {@code true} when the frame is the one of the menu in high resolution.
     */
    public LauncherLayout(int width, int height, boolean full)
    {
        super();

        this.width = width;
        this.height = height;
        this.full = full && width >= BOX_WIDTH && height >= BOX_HEIGHT;
        if (this.full)
        {
            boxWidth = BOX_WIDTH;
            boxHeight = BOX_HEIGHT;
        }
        else
        {
            boxWidth = Math.min(width, FALLBACK_WIDTH);
            boxHeight = Math.min(height, FALLBACK_HEIGHT);
        }
        left = (width - boxWidth) / 2;
        top = (height - boxHeight) / 2;
    }

    /**
     * Get the layout from the size the platform applied.
     * 
     * @param applied The size applied.
     * @param play The frame of the play.
     * @return The layout, with the frame picture when the size applied is at least twice the frame of the play.
     */
    public static LauncherLayout of(ViewSize applied, ViewSize play)
    {
        return new LauncherLayout(applied.width(), applied.height(), MenuFrame.of(applied, play).full());
    }

    /**
     * Tell if the frame picture is drawn.
     * 
     * @return {@code true} in the frame of the menu in high resolution, {@code false} in the fallback.
     */
    public boolean isFull()
    {
        return full;
    }

    /**
     * Get the width of the frame.
     * 
     * @return The width, pixels.
     */
    int getWidth()
    {
        return width;
    }

    /**
     * Get the height of the frame.
     * 
     * @return The height, pixels.
     */
    public int getHeight()
    {
        return height;
    }

    /**
     * Get the left of the box.
     * 
     * @return The place, pixels of the frame.
     */
    public int getBoxX()
    {
        return left;
    }

    /**
     * Get the top of the box.
     * 
     * @return The place, pixels of the frame.
     */
    public int getBoxY()
    {
        return top;
    }

    /**
     * Get the width of the box.
     * 
     * @return The width, pixels.
     */
    int getBoxWidth()
    {
        return boxWidth;
    }

    /**
     * Get the height of the box.
     * 
     * @return The height, pixels.
     */
    int getBoxHeight()
    {
        return boxHeight;
    }

    /**
     * Tell if a panel shows the logo in place of its heading.
     * 
     * @param panel The panel.
     * @return {@code true} if the panel has the logo and the frame picture is drawn.
     */
    public boolean hasLogo(LauncherPanel panel)
    {
        return full && panel.logo();
    }

    /**
     * Get the left of the logo.
     * 
     * @return The place, pixels of the frame.
     */
    public int getLogoX()
    {
        return getCenterX() - LOGO_WIDTH / 2;
    }

    /**
     * Get the top of the logo.
     * 
     * @return The place, pixels of the frame.
     */
    public int getLogoY()
    {
        return top + LOGO_Y;
    }

    /**
     * Get the middle of the texts.
     * 
     * @return The place, pixels of the frame.
     */
    public int getCenterX()
    {
        return left + boxWidth / 2;
    }

    /**
     * Place the rows and the actions of a panel: in the large font when the box holds them all, else in the small
     * font.
     * 
     * @param panel The panel.
     * @param measure Gives the width of a text in each font.
     * @return The places of the rows.
     */
    public LauncherPlan plan(LauncherPanel panel, Measure measure)
    {
        final LauncherPlan.Columns columns = full ? getColumns(panel, measure, true) : null;
        final LauncherPlan plan;
        if (columns != null && columns.block() <= boxWidth - SIDE * 2 && holds(panel, true))
        {
            plan = new LauncherPlan(true, columns, share(panel, true));
        }
        else
        {
            plan = new LauncherPlan(false, getColumns(panel, measure, false), getSmallLines(panel));
        }
        return plan;
    }

    /**
     * Place the columns of the rows of a panel in a font: the texts of the rows that have a value in a column as wide
     * as the widest of them, the values in a column of the room of a value, or of the widest one shown if it needs
     * more. The two are centred together as if the values took half their room, as most do, so that the rows look
     * centred; a wide text is put further left, to keep the whole room of the values inside the box.
     * 
     * @param panel The panel.
     * @param measure Gives the width of a text in each font.
     * @param large {@code true} for the large font.
     * @return The columns.
     */
    private LauncherPlan.Columns getColumns(LauncherPanel panel, Measure measure, boolean large)
    {
        final int font = large ? 1 : 0;
        int label = 0;
        int centred = 0;
        int room = large ? LARGE_VALUE_WIDTH : VALUE_WIDTH;
        for (final LauncherRow row : panel.getAll())
        {
            final int rowWidth = measure.getWidth(row.getLabel(), large);
            if (row.hasValue())
            {
                label = Math.max(label, rowWidth);
                final String value = row.isShown() ? row.getReserved() : null;
                room = Math.max(room, value == null ? 0 : measure.getWidth(value, large));
            }
            else
            {
                centred = Math.max(centred, rowWidth);
            }
        }
        final int block = label + GAP[font] + ARROW[font] * 2 + room;
        final int usable = full ? boxWidth - SIDE * 2 : boxWidth;
        final int lowest = getCenterX() - usable / 2;
        final int highest = Math.max(lowest, getCenterX() + usable / 2 - block);
        final int labelX = Math.clamp((long) getCenterX() - (block - room / 2) / 2, lowest, highest);
        return new LauncherPlan.Columns(getCenterX(),
                                        labelX,
                                        labelX + label + GAP[font],
                                        ARROW[font],
                                        room,
                                        block,
                                        Math.max(block, centred));
    }

    /**
     * Get the height of rows one under the other.
     * 
     * @param rows The number of rows.
     * @param large {@code true} for the large font.
     * @return The lines from the top of the first text to the bottom of the last one, 0 without rows.
     */
    private static int getRowsHeight(int rows, boolean large)
    {
        final int lines = large ? LARGE_LINES : LINES;
        final int pitch = large ? LARGE_PITCH : PITCH;
        return rows == 0 ? 0 : (rows - 1) * pitch + lines;
    }

    /**
     * Get the bottom of the title of a panel.
     * 
     * @param panel The panel.
     * @param large {@code true} for the large font.
     * @return The line after the logo or after the heading, pixels of the frame.
     */
    private int getTitleBottom(LauncherPanel panel, boolean large)
    {
        final int heading = large ? LARGE_LINES : LINES;
        return panel.logo() ? getLogoY() + LOGO_HEIGHT : top + HEADING_Y + heading;
    }

    /**
     * Get the top of the actions of a panel, the last one at the bottom of the box.
     * 
     * @param actions The number of actions.
     * @param large {@code true} for the large font.
     * @return The place, pixels of the frame.
     */
    private int getActionsY(int actions, boolean large)
    {
        return top + boxHeight - ACTIONS_BOTTOM - getRowsHeight(actions, large);
    }

    /**
     * Tell if the box holds every row and every action of a panel, shown or not, one under the other, the line of what
     * the panel says of a row between them.
     * 
     * @param panel The panel.
     * @param large {@code true} for the large font.
     * @return {@code true} if every row has its place.
     */
    private boolean holds(LauncherPanel panel, boolean large)
    {
        final int hint = getActionsY(panel.actions().size(), large) - HINT_GAP - LINES;
        return getTitleBottom(panel, large) + ROWS_GAP * 2 + getRowsHeight(panel.rows().size(), large) <= hint;
    }

    /**
     * Share the box between the title, the rows and the actions of a panel: the actions at the bottom, the rows in
     * the middle of what is left, over the line of what the panel says of a row.
     * 
     * @param panel The panel, which the box holds.
     * @param large {@code true} for the large font.
     * @return The lines.
     */
    private LauncherPlan.Lines share(LauncherPanel panel, boolean large)
    {
        final int shown = panel.countRows();
        final boolean kept = panel.places() != LauncherPanel.SHOWN;
        final int places = kept ? panel.places() : shown;
        final int title = getTitleBottom(panel, large);
        final int actions = getActionsY(panel.getShown().size() - shown, large);
        final int middle = kept ? getActionsY(panel.actions().size(), large) : actions;
        final int hint = actions - HINT_GAP - LINES;
        final int highest = title + ROWS_GAP;
        final int lowest = Math.max(highest, hint - ROWS_GAP - getRowsHeight(shown, large));
        final int first = Math.clamp((title + middle - getRowsHeight(places, large)) / 2L, highest, lowest);
        return new LauncherPlan.Lines(top + HEADING_Y,
                                      hint,
                                      large ? LARGE_PITCH : PITCH,
                                      panel.getAll().size(),
                                      new LauncherPlan.Groups(first, shown, actions, false));
    }

    /**
     * Place the lines of a panel in the small font: shared between the title, the rows and the actions when the box
     * holds them, else one list from under the title, of as many rows as the box holds.
     * 
     * @param panel The panel.
     * @return The lines.
     */
    private LauncherPlan.Lines getSmallLines(LauncherPanel panel)
    {
        final LauncherPlan.Lines lines;
        if (!full)
        {
            lines = getFallbackLines(panel);
        }
        else if (holds(panel, false))
        {
            lines = share(panel, false);
        }
        else
        {
            final int first = getTitleBottom(panel, false) + ROWS_GAP;
            final int hint = top + boxHeight - ACTIONS_BOTTOM - LINES;
            final int rows = (hint - ROWS_GAP - first - LINES) / PITCH + 1;
            lines = new LauncherPlan.Lines(top + HEADING_Y,
                                           hint,
                                           PITCH,
                                           rows,
                                           new LauncherPlan.Groups(first, rows, 0, true));
        }
        return lines;
    }

    /**
     * Place the lines of a panel in the fallback: the rows under the heading, then the actions after a row left empty,
     * or one list which scrolls when they are more than {@value #FALLBACK_ROWS}.
     * 
     * @param panel The panel.
     * @return The lines.
     */
    private LauncherPlan.Lines getFallbackLines(LauncherPanel panel)
    {
        final int first = top + FALLBACK_ROWS_Y;
        final int shown = panel.countRows();
        final boolean held = panel.getAll().size() < FALLBACK_ROWS;
        final LauncherPlan.Groups groups;
        if (held)
        {
            groups = new LauncherPlan.Groups(first, shown, first + (shown + 1) * FALLBACK_PITCH, false);
        }
        else
        {
            groups = new LauncherPlan.Groups(first, FALLBACK_ROWS, 0, true);
        }
        return new LauncherPlan.Lines(top,
                                      first + FALLBACK_ROWS * FALLBACK_PITCH + 2,
                                      FALLBACK_PITCH,
                                      held ? panel.getAll().size() : FALLBACK_ROWS,
                                      groups);
    }

    /**
     * Gives the width of a text as drawn.
     */
    @FunctionalInterface
    public interface Measure
    {
        /**
         * Get the width of a text.
         * 
         * @param text The text.
         * @param large {@code true} in the large font, {@code false} in the small one.
         * @return The width, pixels.
         */
        int getWidth(String text, boolean large);
    }
}
