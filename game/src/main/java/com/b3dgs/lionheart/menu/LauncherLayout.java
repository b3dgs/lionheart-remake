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

import java.util.List;

import com.b3dgs.lionheart.view.ViewSize;

/**
 * The places of the launcher menu in its frame. In the frame of the menu in high resolution, twice the frame of the
 * play, the menu is a slim frame: a box of at most {@value #BOX_WIDTH} x {@value #BOX_HEIGHT} pixels, centred, whose
 * edges are thin lines between the ornaments of the larger frame picture, drawn at their own pixels: a corner at each
 * end of the top and of the bottom, a crown in their middle, an ornament in the middle of each side. The texts go
 * inside: a heading, the rows, and a line in the small font for what the panel says of the row of the cursor. The
 * first panel shows the logo, doubled, in place of its heading, and fewer rows under it.
 * 
 * <p>
 * The rows of a panel are drawn in the large font of the other menu screens, 22 lines high, when the box holds them:
 * all the rows of the panel, shown or not, each clear of the corners, and the widest of their texts beside the room of
 * a value, with a space between the heading or the logo and the first row when there is room for it too; else in the
 * small
 * font of the loading pictures, 11 lines high, in which the box holds about twice as many rows
 * ({@link #plan(LauncherPanel, Measure)}). The texts and the values of the rows are two columns, centred together.
 * When the platform refuses the larger frame (the fallback), the frame of the play has no room for the ornaments: the
 * heading, {@value #FALLBACK_ROWS} rows in the small font and the line under them are drawn alone, centred.
 * </p>
 */
public final class LauncherLayout
{
    /** Width of the box at most, pixels. */
    public static final int BOX_WIDTH = 620;
    /** Height of the box at most, pixels. */
    public static final int BOX_HEIGHT = 448;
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
    /** Room of a value in the small font, pixels, between its two arrows. */
    public static final int VALUE_WIDTH = 140;
    /** Room of a value in the large font, pixels, between its two arrows. */
    public static final int LARGE_VALUE_WIDTH = 210;
    /** Widest heading, pixels. */
    public static final int HEADING_WIDTH = 150;
    /** Widest text under the rows, pixels. */
    public static final int HINT_WIDTH = 300;
    /** Width of the logo as drawn, doubled, pixels. */
    public static final int LOGO_WIDTH = 262;
    /** Height of the logo as drawn, doubled, pixels. */
    public static final int LOGO_HEIGHT = 90;
    /** Room kept between the box and the frame, pixels. */
    private static final int MARGIN = 6;
    /** Line of the top edge under the top of the box, where the crown and the corners meet it. */
    private static final int EDGE_Y = 24;
    /** Column of the side edges from the side of the box, under the corners. */
    private static final int EDGE_X = 11;
    /** Top of the corners under the top of the box. */
    private static final int CORNER_Y = 21;
    /** Top of the heading under the top of the box. */
    private static final int HEADING_Y = 50;
    /** Top of the heading in the large font under the top of the box. */
    private static final int LARGE_HEADING_Y = 46;
    /** Top of the logo under the top of the box, under the crown. */
    private static final int LOGO_Y = 46;
    /** Top of the first row under the top of the box. */
    private static final int ROWS_Y = 74;
    /** Top of the first row in the large font under the top of the box. */
    private static final int LARGE_ROWS_Y = 78;
    /** Top of the first row of the panel of the logo under the top of the box. */
    private static final int LOGO_ROWS_Y = LOGO_Y + LOGO_HEIGHT + 8;
    /** Bottom of the last row over the bottom of the box: over the text under the rows. */
    private static final int ROWS_BOTTOM = 55;
    /** Bottom of the last row that reaches over a corner, over the bottom of the box: over the corners. */
    private static final int CORNER_BOTTOM = 72;
    /** Room of a corner from the side of the box, pixels: a row further in is clear of the corners. */
    private static final int CORNER_SIDE = 97;
    /** Top of the text under the rows over the bottom of the box. */
    private static final int HINT_BOTTOM = 53;
    /** Room kept at each side of the box for its line and its ornament, pixels. */
    private static final int SIDE = 30;
    /** Room from the texts of the rows to the left arrow of the values, pixels: small font, large font. */
    private static final int[] GAP =
    {
        16, 20
    };
    /** Room added between the heading or the logo and the first row when the box has room for it: small, large. */
    private static final int[] TITLE_GAP =
    {
        8, 14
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
    /** {@code true} when the ornaments are drawn, {@code false} in the fallback. */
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
        this.full = full;
        if (full)
        {
            boxWidth = even(Math.min(BOX_WIDTH, width - MARGIN * 2));
            boxHeight = even(Math.min(BOX_HEIGHT, height - MARGIN * 2));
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
     * @return The layout, with the ornaments when the size applied is at least twice the frame of the play.
     */
    public static LauncherLayout of(ViewSize applied, ViewSize play)
    {
        return new LauncherLayout(applied.width(), applied.height(), MenuFrame.of(applied, play).full());
    }

    /**
     * Get a length as an even number of pixels, so that the two halves of the box are the same.
     * 
     * @param length The length.
     * @return The length, one pixel less when it is odd.
     */
    private static int even(int length)
    {
        return length - length % 2;
    }

    /**
     * Tell if the ornaments are drawn.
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
    public int getWidth()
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
    public int getBoxWidth()
    {
        return boxWidth;
    }

    /**
     * Get the height of the box.
     * 
     * @return The height, pixels.
     */
    public int getBoxHeight()
    {
        return boxHeight;
    }

    /**
     * Get the left of an ornament.
     * 
     * @param ornament The ornament.
     * @return The place, pixels of the frame.
     */
    public int getX(Ornament ornament)
    {
        final int x;
        if (ornament.side < 0)
        {
            x = left;
        }
        else if (ornament.side > 0)
        {
            x = left + boxWidth - ornament.width;
        }
        else
        {
            x = left + (boxWidth - ornament.width) / 2;
        }
        return x;
    }

    /**
     * Get the top of an ornament.
     * 
     * @param ornament The ornament.
     * @return The place, pixels of the frame.
     */
    public int getY(Ornament ornament)
    {
        final int y;
        if (ornament.level < 0)
        {
            y = top + ornament.offset;
        }
        else if (ornament.level > 0)
        {
            y = top + boxHeight - ornament.offset - ornament.height;
        }
        else
        {
            y = top + (boxHeight - ornament.height) / 2;
        }
        return y;
    }

    /**
     * Get the lines of the edges of the box, between its ornaments: two at the top and two at the bottom, from each
     * corner to the crown, and two at each side, from each corner to the ornament of the side.
     * 
     * @return The lines, none in the fallback.
     */
    public List<Rule> getRules()
    {
        final List<Rule> rules;
        if (full)
        {
            final int right = left + boxWidth;
            final int bottom = top + boxHeight;
            final int corner = left + Ornament.TOP_LEFT.width;
            final int crown = getX(Ornament.TOP);
            final int after = crown + Ornament.TOP.width;
            final int span = right - Ornament.TOP_LEFT.width - after;
            final int side = getY(Ornament.LEFT);
            final int under = side + Ornament.LEFT.height;
            final int first = top + CORNER_Y + Ornament.TOP_LEFT.height;
            final int last = bottom - CORNER_Y - Ornament.TOP_LEFT.height;
            rules = List.of(new Rule(corner, top + EDGE_Y, crown - corner, true),
                            new Rule(after, top + EDGE_Y, span, true),
                            new Rule(corner, bottom - EDGE_Y - 2, crown - corner, true),
                            new Rule(after, bottom - EDGE_Y - 2, span, true),
                            new Rule(left + EDGE_X, first, side - first, false),
                            new Rule(left + EDGE_X, under, last - under, false),
                            new Rule(right - EDGE_X - 2, first, side - first, false),
                            new Rule(right - EDGE_X - 2, under, last - under, false));
        }
        else
        {
            rules = List.of();
        }
        return rules;
    }

    /**
     * Tell if a panel shows the logo in place of its heading.
     * 
     * @param panel The panel.
     * @return {@code true} if the panel has the logo and the ornaments are drawn.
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
     * Get the top of the text under the rows, in the small font.
     * 
     * @return The place, pixels of the frame.
     */
    public int getHintY()
    {
        return full ? top + boxHeight - HINT_BOTTOM : top + FALLBACK_ROWS_Y + FALLBACK_ROWS * FALLBACK_PITCH + 2;
    }

    /**
     * Place the rows of a panel: in the large font when the box holds them all, else in the small font.
     * 
     * @param panel The panel.
     * @param measure Gives the width of a text in each font.
     * @return The places of the rows.
     */
    public LauncherPlan plan(LauncherPanel panel, Measure measure)
    {
        LauncherPlan plan = full ? plan(panel, measure, true) : null;
        if (plan == null || plan.getBlock() > boxWidth - SIDE * 2 || panel.rows().size() > plan.getRows())
        {
            plan = plan(panel, measure, false);
        }
        return plan;
    }

    /**
     * Place the rows of a panel in a font: the texts of the rows that have a value in a column as wide as the widest
     * of them, the values in a column of the room of a value. The two are centred together as if the values took half
     * their room, as most do, so that the rows look centred; a wide text is put further left, to keep the whole room
     * of the values inside the box.
     * 
     * @param panel The panel.
     * @param measure Gives the width of a text in each font.
     * @param large {@code true} for the large font.
     * @return The places of the rows; fewer rows than the panel has when the box does not hold them all in this font.
     */
    private LauncherPlan plan(LauncherPanel panel, Measure measure, boolean large)
    {
        final int font = large ? 1 : 0;
        int label = 0;
        int centred = 0;
        for (final LauncherRow row : panel.rows())
        {
            final int rowWidth = measure.getWidth(row.getLabel(), large);
            if (row.hasValue())
            {
                label = Math.max(label, rowWidth);
            }
            else
            {
                centred = Math.max(centred, rowWidth);
            }
        }
        final int room = large ? LARGE_VALUE_WIDTH : VALUE_WIDTH;
        final int block = label + GAP[font] + ARROW[font] * 2 + room;
        final int usable = full ? boxWidth - SIDE * 2 : boxWidth;
        final int balanced = getCenterX() - (block - room / 2) / 2;
        final int labelX = Math.max(getCenterX() - usable / 2, Math.min(balanced, getCenterX() + usable / 2 - block));
        final LauncherPlan.Columns columns = new LauncherPlan.Columns(getCenterX(),
                                                                      labelX,
                                                                      labelX + label + GAP[font],
                                                                      ARROW[font],
                                                                      Math.max(block, centred));
        return new LauncherPlan(large, columns, getLines(panel, measure, columns, block));
    }

    /**
     * Place the lines of the rows of a panel. When the box holds every row of the panel, they start a space under the
     * heading or the logo if there is room for it, else right under it; when it does not, they start right under the
     * heading and as many as the box holds are shown, the rest hidden.
     * 
     * @param panel The panel.
     * @param measure Gives the width of a text in each font.
     * @param columns The columns of the rows; the room of its arrow tells the font.
     * @param block The width of the two columns together, pixels.
     * @return The lines.
     */
    private LauncherPlan.Lines getLines(LauncherPanel panel, Measure measure, LauncherPlan.Columns columns, int block)
    {
        final boolean large = columns.arrow() == ARROW[1];
        final int tight = getFirstRowY(panel, large);
        final int spaced = tight + TITLE_GAP[large ? 1 : 0];
        final boolean wide = block > boxWidth - SIDE * 2;
        final int first;
        final int rows;
        if (!full)
        {
            first = tight;
            rows = FALLBACK_ROWS;
        }
        else if (!wide && holds(panel, measure, columns, spaced))
        {
            first = spaced;
            rows = panel.rows().size();
        }
        else if (!wide && holds(panel, measure, columns, tight))
        {
            first = tight;
            rows = panel.rows().size();
        }
        else
        {
            final int half = (columns.span() + 1) / 2;
            final boolean clear = isClear(columns.label(), columns.label() + block)
                                  && isClear(columns.center() - half, columns.center() + half);
            final int limit = top + boxHeight - (clear ? ROWS_BOTTOM : CORNER_BOTTOM);
            first = tight;
            rows = (limit - tight - (large ? LARGE_LINES : LINES)) / getPitch(large) + 1;
        }
        return new LauncherPlan.Lines(getHeadingY(large), first, getPitch(large), rows);
    }

    /**
     * Tell if the box holds every row of a panel, shown or not, one under the other from the first: each over the
     * text under the rows, and clear of the corners of the bottom when it is as low as them.
     * 
     * @param panel The panel.
     * @param measure Gives the width of a text in each font.
     * @param columns The columns of the rows; the room of its arrow tells the font.
     * @param first The top of the first row, pixels of the frame.
     * @return {@code true} if every row has its place.
     */
    private boolean holds(LauncherPanel panel, Measure measure, LauncherPlan.Columns columns, int first)
    {
        final boolean large = columns.arrow() == ARROW[1];
        final int lines = large ? LARGE_LINES : LINES;
        final int room = large ? LARGE_VALUE_WIDTH : VALUE_WIDTH;
        final int end = columns.value() + columns.arrow() * 2 + room;
        boolean held = true;
        for (int i = 0; i < panel.rows().size(); i++)
        {
            final LauncherRow row = panel.rows().get(i);
            final int bottom = first + i * getPitch(large) + lines;
            final int half = measure.getWidth(row.getLabel(), large) / 2;
            final boolean clear = row.hasValue() ? isClear(columns.label(), end)
                                                 : isClear(columns.center() - half, columns.center() + half);
            final boolean high = bottom <= top + boxHeight - CORNER_BOTTOM;
            held = held && bottom <= top + boxHeight - ROWS_BOTTOM && (high || clear);
        }
        return held;
    }

    /**
     * Tell if a span of a row is clear of the corners of the box.
     * 
     * @param from The left of the span, pixels of the frame.
     * @param to The right of the span, pixels of the frame.
     * @return {@code true} if the span is between the corners.
     */
    private boolean isClear(int from, int to)
    {
        return from >= left + CORNER_SIDE && to <= left + boxWidth - CORNER_SIDE;
    }

    /**
     * Get the top of the heading.
     * 
     * @param large {@code true} for the large font.
     * @return The place, pixels of the frame.
     */
    private int getHeadingY(boolean large)
    {
        final int y;
        if (full)
        {
            y = top + (large ? LARGE_HEADING_Y : HEADING_Y);
        }
        else
        {
            y = top;
        }
        return y;
    }

    /**
     * Get the top of the first row of a panel.
     * 
     * @param panel The panel.
     * @param large {@code true} for the large font.
     * @return The place, pixels of the frame.
     */
    private int getFirstRowY(LauncherPanel panel, boolean large)
    {
        final int y;
        if (!full)
        {
            y = top + FALLBACK_ROWS_Y;
        }
        else if (panel.logo())
        {
            y = top + LOGO_ROWS_Y;
        }
        else
        {
            y = top + (large ? LARGE_ROWS_Y : ROWS_Y);
        }
        return y;
    }

    /**
     * Get the lines from a row to the next.
     * 
     * @param large {@code true} for the large font.
     * @return The lines, pixels of the frame.
     */
    private int getPitch(boolean large)
    {
        final int pitch;
        if (!full)
        {
            pitch = FALLBACK_PITCH;
        }
        else
        {
            pitch = large ? LARGE_PITCH : PITCH;
        }
        return pitch;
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

    /**
     * An ornament of the box: its pixels in the larger frame picture, which holds each of them as it is drawn, and
     * its place on the box.
     */
    public enum Ornament
    {
        /** The corner at the left of the top edge. */
        TOP_LEFT(16, 21, 95, 48, -1, -1, CORNER_Y),
        /** The corner at the right of the top edge. */
        TOP_RIGHT(188, 21, 95, 48, 1, -1, CORNER_Y),
        /** The corner at the left of the bottom edge. */
        BOTTOM_LEFT(16, 136, 95, 48, -1, 1, CORNER_Y),
        /** The corner at the right of the bottom edge. */
        BOTTOM_RIGHT(188, 136, 95, 48, 1, 1, CORNER_Y),
        /** The crown in the middle of the top edge. */
        TOP(112, 0, 75, 41, 0, -1, 0),
        /** The crown in the middle of the bottom edge. */
        BOTTOM(112, 159, 75, 41, 0, 1, 0),
        /** The ornament in the middle of the left edge. */
        LEFT(0, 77, 24, 51, -1, 0, 0),
        /** The ornament in the middle of the right edge. */
        RIGHT(273, 77, 24, 51, 1, 0, 0);

        /** Left of its pixels in the picture. */
        private final int x;
        /** Top of its pixels in the picture. */
        private final int y;
        /** Width of its pixels. */
        private final int width;
        /** Height of its pixels. */
        private final int height;
        /** Its side of the box: -1 left, 0 middle, 1 right. */
        private final int side;
        /** Its level of the box: -1 top, 0 middle, 1 bottom. */
        private final int level;
        /** Its distance from the top or the bottom of the box, pixels. */
        private final int offset;

        /**
         * Create an ornament.
         * 
         * @param x The left of its pixels in the picture.
         * @param y The top of its pixels in the picture.
         * @param width The width of its pixels.
         * @param height The height of its pixels.
         * @param side Its side of the box: -1 left, 0 middle, 1 right.
         * @param level Its level of the box: -1 top, 0 middle, 1 bottom.
         * @param offset Its distance from the top or the bottom of the box, pixels.
         */
        Ornament(int x, int y, int width, int height, int side, int level, int offset)
        {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.side = side;
            this.level = level;
            this.offset = offset;
        }

        /**
         * Get the left of its pixels in the picture.
         * 
         * @return The column.
         */
        public int getPictureX()
        {
            return x;
        }

        /**
         * Get the top of its pixels in the picture.
         * 
         * @return The row.
         */
        public int getPictureY()
        {
            return y;
        }

        /**
         * Get the width of its pixels.
         * 
         * @return The width.
         */
        public int getWidth()
        {
            return width;
        }

        /**
         * Get the height of its pixels.
         * 
         * @return The height.
         */
        public int getHeight()
        {
            return height;
        }
    }

    /**
     * A line of an edge of the box, two pixels thick: a light one, and its shade under it or at its right.
     * 
     * @param x The left of the line, pixels of the frame.
     * @param y The top of the line, pixels of the frame.
     * @param length The length of the line, pixels.
     * @param horizontal {@code true} for a line of the top or of the bottom, {@code false} for a line of a side.
     */
    public record Rule(int x, int y, int length, boolean horizontal)
    {
        // Record
    }
}
