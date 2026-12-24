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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link LauncherLayout} and {@link LauncherPlan}: the slim frame of the launcher menu in the frame of the menu
 * in high resolution, the rows in the large font when the box holds them, the texts clear of the ornaments and of the
 * lines, the fallback, and what the pointer is on.
 */
final class LauncherLayoutTest
{
    /** A measure of 12 pixels per character in the large font and 7 in the small one. */
    private static final LauncherLayout.Measure MEASURE = (text, large) -> text.length() * (large ? 12 : 7);
    /** The frames of the play of the three views. */
    private static final List<ViewSize> VIEWS = List.of(new ViewSize(280, 208),
                                                        new ViewSize(320, 240),
                                                        new ViewSize(426, 240));

    /**
     * Create a panel of rows with a value.
     * 
     * @param label The text of each row.
     * @param count The number of rows.
     * @param logo {@code true} for the panel of the logo.
     * @return The panel.
     */
    private static LauncherPanel panel(String label, int count, boolean logo)
    {
        final List<LauncherRow> rows = new ArrayList<>();
        for (int i = 0; i < count; i++)
        {
            rows.add(new LauncherRow(() -> label).value(() -> "Value").onChange(direction ->
            {
                // Nothing
            }));
        }
        rows.add(new LauncherRow(() -> "Done").onActivate(() ->
        {
            // Nothing
        }));
        return new LauncherPanel(() -> "Heading", rows, logo);
    }

    /**
     * Count the pixels that an ornament or a line of the frame draws in a box.
     * 
     * @param layout The layout.
     * @param picture The frame picture.
     * @param left The left of the box, pixels of the frame.
     * @param top The top of the box, pixels of the frame.
     * @param width The width of the box.
     * @param height The height of the box.
     * @return The number of pixels of the box that the frame draws.
     */
    private static int covered(LauncherLayout layout, PixelBuffer picture, int left, int top, int width, int height)
    {
        int count = 0;
        for (int y = top; y < top + height; y++)
        {
            for (int x = left; x < left + width; x++)
            {
                if (isDrawn(layout, picture, x, y))
                {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Tell if an ornament or a line of the frame draws a pixel.
     * 
     * @param layout The layout.
     * @param picture The frame picture.
     * @param x The column, pixels of the frame.
     * @param y The line, pixels of the frame.
     * @return {@code true} if the pixel is drawn.
     */
    private static boolean isDrawn(LauncherLayout layout, PixelBuffer picture, int x, int y)
    {
        for (final LauncherOrnament ornament : LauncherOrnament.values())
        {
            final int dx = x - layout.getX(ornament);
            final int dy = y - layout.getY(ornament);
            if (dx >= 0 && dx < ornament.getWidth() && dy >= 0 && dy < ornament.getHeight()
                && picture.getPixel(ornament.getPictureX() + dx, ornament.getPictureY() + dy) >>> 24 != 0)
            {
                return true;
            }
        }
        for (final LauncherLayout.Rule rule : layout.getRules())
        {
            final int along = rule.horizontal() ? x - rule.x() : y - rule.y();
            final int across = rule.horizontal() ? y - rule.y() : x - rule.x();
            if (along >= 0 && along < rule.length() && across >= 0 && across < 2)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Test the slim frame in the frame of the base view: the box centred, a corner at each end of the top and of the
     * bottom, a crown in their middle, an ornament in the middle of each side.
     */
    @Test
    void testBox()
    {
        final LauncherLayout layout = LauncherLayout.of(new ViewSize(640, 480), new ViewSize(320, 240));

        assertTrue(layout.isFull());
        assertEquals(640, layout.getWidth());
        assertEquals(480, layout.getHeight());
        assertEquals(LauncherLayout.BOX_WIDTH, layout.getBoxWidth());
        assertEquals(LauncherLayout.BOX_HEIGHT, layout.getBoxHeight());
        assertEquals(10, layout.getBoxX());
        assertEquals(16, layout.getBoxY());
        assertEquals(320, layout.getCenterX());

        assertEquals(10, layout.getX(LauncherOrnament.TOP_LEFT));
        assertEquals(16 + 21, layout.getY(LauncherOrnament.TOP_LEFT));
        assertEquals(630 - 95, layout.getX(LauncherOrnament.TOP_RIGHT));
        assertEquals(464 - 21 - 48, layout.getY(LauncherOrnament.BOTTOM_LEFT));
        assertEquals(320 - 38, layout.getX(LauncherOrnament.TOP));
        assertEquals(16, layout.getY(LauncherOrnament.TOP));
        assertEquals(464 - 41, layout.getY(LauncherOrnament.BOTTOM));
        assertEquals(10, layout.getX(LauncherOrnament.LEFT));
        assertEquals(630 - 24, layout.getX(LauncherOrnament.RIGHT));
        assertEquals(layout.getY(LauncherOrnament.LEFT), layout.getY(LauncherOrnament.RIGHT));

    }

    /**
     * Test the lines of the box in the frame of the base view: two at the top and two at the bottom, from each corner
     * to the crown, two at each side, from each corner to the ornament of the side.
     */
    @Test
    void testRules()
    {
        final LauncherLayout layout = LauncherLayout.of(new ViewSize(640, 480), new ViewSize(320, 240));
        final List<LauncherLayout.Rule> rules = layout.getRules();

        assertEquals(8, rules.size());
        assertEquals(new LauncherLayout.Rule(105, 40, 282 - 105, true), rules.get(0));
        assertEquals(282 + 75, rules.get(1).x());
        assertEquals(535, rules.get(1).x() + rules.get(1).length(), "to the right corner");
        assertEquals(464 - 26, rules.get(2).y(), "the bottom line mirrors the top one");
        assertFalse(rules.get(4).horizontal());
        assertEquals(21, rules.get(4).x());
        assertEquals(16 + 69, rules.get(4).y(), "from under the corner");
        assertEquals(layout.getY(LauncherOrnament.LEFT), rules.get(4).y() + rules.get(4).length(), "to the side ornament");
        assertEquals(464 - 69, rules.get(5).y() + rules.get(5).length(), "to the bottom corner");
        assertEquals(630 - 13, rules.get(6).x());
    }

    /**
     * Test the frames of the other views: the box follows the frame, smaller in the original view.
     */
    @Test
    void testBoxOfEachView()
    {
        final LauncherLayout wide = LauncherLayout.of(new ViewSize(852, 480), new ViewSize(426, 240));
        assertEquals(LauncherLayout.BOX_WIDTH, wide.getBoxWidth());
        assertEquals(426, wide.getCenterX());

        final LauncherLayout original = LauncherLayout.of(new ViewSize(560, 416), new ViewSize(280, 208));
        assertTrue(original.isFull());
        assertEquals(548, original.getBoxWidth());
        assertEquals(404, original.getBoxHeight());
        assertEquals(6, original.getBoxX());
        assertEquals(280, original.getCenterX());
    }

    /**
     * Test the font of the rows: the large one when the box holds every row of the panel, each clear of the corners,
     * and their texts beside the room of a value, else the small one, which holds about twice as many rows; then the
     * rows that the box does not hold are hidden.
     */
    @Test
    void testFontOfThePlan()
    {
        final LauncherLayout layout = new LauncherLayout(640, 480, true);

        final LauncherPlan few = layout.plan(panel("Option", 6, false), MEASURE);
        assertTrue(few.isLarge());
        assertEquals(LauncherLayout.LARGE_PITCH, few.getPitch());
        assertEquals(LauncherLayout.LARGE_LINES, few.getTextLines());
        assertEquals(LauncherLayout.LARGE_VALUE_WIDTH, few.getValueWidth());
        assertEquals(7, few.getRows(), "the rows of the panel");

        assertTrue(layout.plan(panel("Option", 11, false), MEASURE).isLarge(), "12 rows, the last one centred");
        final LauncherPlan many = layout.plan(panel("Option", 12, false), MEASURE);
        assertFalse(many.isLarge(), "13 rows");
        assertEquals(LauncherLayout.PITCH, many.getPitch());
        assertEquals(LauncherLayout.LINES, many.getTextLines());
        assertEquals(LauncherLayout.VALUE_WIDTH, many.getValueWidth());
        assertEquals(13, many.getRows());

        assertTrue(layout.plan(panel("Option", 7, true), MEASURE).isLarge(), "8 rows under the logo");
        assertFalse(layout.plan(panel("Option", 10, true), MEASURE).isLarge(), "11 rows under the logo");

        final LauncherPlan wide = layout.plan(panel("A text of a row that is very long", 3, false), MEASURE);
        assertFalse(wide.isLarge(), "33 characters of 12 pixels beside a value");
        assertTrue(layout.plan(panel("A text of a row", 3, false), MEASURE).isLarge());

        final LauncherPlan hidden = layout.plan(panel("Option", 40, false), MEASURE);
        assertFalse(hidden.isLarge());
        assertEquals(23, hidden.getRows(), "the rows shown of 41");
        assertEquals(19, layout.plan(panel("Option", 40, true), MEASURE).getRows(), "fewer under the logo");
    }

    /**
     * Test the space under the heading and under the logo: the rows start a space lower when the box holds them all
     * that way, else right under it.
     */
    @Test
    void testSpaceUnderTheHeading()
    {
        final LauncherLayout layout = new LauncherLayout(640, 480, true);
        final int top = layout.getBoxY();

        final LauncherPlan spaced = layout.plan(panel("Option", 10, false), MEASURE);
        assertTrue(spaced.isLarge());
        assertEquals(top + 46, spaced.getHeadingY());
        assertEquals(top + 78 + 14, spaced.getRowY(0), "11 rows: a space of 14 lines");
        final LauncherPlan tight = layout.plan(panel("Option", 11, false), MEASURE);
        assertTrue(tight.isLarge());
        assertEquals(top + 78, tight.getRowY(0), "12 rows: right under the heading");

        assertEquals(layout.getLogoY() + LauncherLayout.LOGO_HEIGHT + 8 + 14,
                     layout.plan(panel("Option", 7, true), MEASURE).getRowY(0),
                     "8 rows under the logo: a space");
        final LauncherLayout original = new LauncherLayout(560, 416, true);
        final LauncherPlan home = original.plan(panel("Option", 7, true), MEASURE);
        assertTrue(home.isLarge(), "8 rows under the logo in the box of the original view");
        assertEquals(original.getLogoY() + LauncherLayout.LOGO_HEIGHT + 8 + 14, home.getRowY(0), "a space too");
        assertFalse(original.plan(panel("Option", 8, true), MEASURE).isLarge(), "9 rows under the logo there");

        final LauncherPlan small = layout.plan(panel("Option", 12, false), MEASURE);
        assertEquals(top + 50, small.getHeadingY());
        assertEquals(top + 74 + 8, small.getRowY(0), "13 rows in the small font: a space of 8 lines");
        assertEquals(top + 74, layout.plan(panel("Option", 40, false), MEASURE).getRowY(0), "hidden rows: no space");
    }

    /**
     * Test the columns of the rows: the texts at the left of the values, the two centred together as if the values
     * took half their room, inside the box, whatever the width of the texts.
     */
    @Test
    void testColumns()
    {
        final LauncherLayout layout = new LauncherLayout(640, 480, true);
        for (final String label : List.of("Up", "Option", "A text of a row", "A text of a row that is long"))
        {
            for (final int count : new int[]
            {
                3, 15
            })
            {
                final LauncherPlan plan = layout.plan(panel(label, count, false), MEASURE);
                final int width = MEASURE.getWidth(label, plan.isLarge());
                final int end = plan.getValueTextX() + plan.getValueWidth() + plan.getArrowGap() * 2;

                assertTrue(plan.getLabelX() + width < plan.getValueX(), label);
                assertTrue(plan.getValueX() < plan.getValueTextX());
                assertTrue(plan.getLabelX() >= layout.getBoxX() + 30, label);
                assertTrue(end <= layout.getBoxX() + layout.getBoxWidth() - 30, label + " " + end);
                assertEquals(end - plan.getLabelX(), plan.getBlock());
                final int balance = plan.getLabelX() + end - plan.getValueWidth() / 2 - 640;
                assertTrue(balance <= 1, "never right of the middle: " + balance);
            }
        }
        final LauncherPlan plan = layout.plan(panel("Option", 3, false), MEASURE);
        assertEquals(640, plan.getLabelX() + plan.getValueTextX() + plan.getValueWidth() / 2 + plan.getArrowGap() * 2, 1.0);
    }

    /**
     * Test the logo of the first panel: the logo of the main menu ({@code menu/title.png}, 192 x 66 pixels) at its own
     * pixels, as the main menu draws it in the frame in high resolution, centred in the frame of each view.
     */
    @Test
    void testTitle()
    {
        final ImageCache cache = new ImageCache(LauncherFixture.RESOURCES, new RecordingBackend());
        final PixelBuffer title = cache.load(new ResourceKey("menu/title.png")).copyToBuffer();
        final PixelBuffer logo = cache.load(new ResourceKey("menu/launcher-title.png")).copyToBuffer();
        assertEquals(title.getWidth(), logo.getWidth());
        assertEquals(title.getHeight(), logo.getHeight());
        assertEquals(LauncherLayout.LOGO_WIDTH, logo.getWidth());
        assertEquals(LauncherLayout.LOGO_HEIGHT, logo.getHeight());
        for (final ViewSize play : VIEWS)
        {
            final ViewSize frame = MenuFrame.doubled(play);
            final LauncherLayout layout = LauncherLayout.of(frame, play);
            assertEquals(LauncherLayout.LOGO_SCALE, MenuFrame.of(frame, play).getHighScale(), 0.0, "scale " + play);
            assertEquals(layout.getCenterX() - LauncherLayout.LOGO_WIDTH / 2, layout.getLogoX(), "centred " + play);
            assertTrue(layout.getLogoY() > layout.getBoxY(), "in the box " + play);
        }
    }

    /**
     * Test that the texts are clear of the frame, in the frame of each view and in each font: the heading, every row
     * shown, from its text to the right arrow of its widest value or its centred text, what the panel says of a row,
     * the marks of the hidden rows; and that the logo touches no ornament, the rows of its panel under it.
     */
    @Test
    void testTextsClearOfTheFrame()
    {
        final PixelBuffer picture = new ImageCache(LauncherFixture.RESOURCES,
                                                   new RecordingBackend()).load(new ResourceKey("menu/launcher-frame.png"))
                                                                          .copyToBuffer();
        for (final ViewSize play : VIEWS)
        {
            final LauncherLayout layout = LauncherLayout.of(MenuFrame.doubled(play), play);
            final int center = layout.getCenterX();
            assertEquals(0,
                         covered(layout,
                                 picture,
                                 center - LauncherLayout.HINT_WIDTH / 2,
                                 layout.getHintY(),
                                 LauncherLayout.HINT_WIDTH,
                                 LauncherLayout.LINES),
                         "hint " + play);
            assertEquals(0,
                         covered(layout,
                                 picture,
                                 layout.getLogoX(),
                                 layout.getLogoY(),
                                 LauncherLayout.LOGO_WIDTH,
                                 LauncherLayout.LOGO_HEIGHT),
                         "logo " + play);
            for (final LauncherPanel panel : List.of(panel("Option", 4, false),
                                                     panel("Option", 4, true),
                                                     panel("Option", 7, true),
                                                     panel("Option", 11, false),
                                                     panel("A text of a row!", 4, false),
                                                     panel("A text of a row!", 10, false),
                                                     panel("A text of a row that is", 14, false),
                                                     panel("A text of a row that is", 14, true),
                                                     panel("A text of a row that is", 40, false),
                                                     panel("Option", 40, true)))
            {
                final LauncherPlan plan = layout.plan(panel, MEASURE);
                final String name = play + " " + panel.rows().size() + " rows, large " + plan.isLarge();

                assertTrue(plan.getHeadingY() + plan.getTextLines() <= plan.getRowY(0), name);
                assertEquals(0,
                             covered(layout,
                                     picture,
                                     center - LauncherLayout.HEADING_WIDTH,
                                     plan.getHeadingY(),
                                     LauncherLayout.HEADING_WIDTH * 2,
                                     plan.getTextLines()),
                             "heading " + name);
                for (int slot = 0; slot < plan.getRows(); slot++)
                {
                    final LauncherRow row = panel.rows().get(Math.min(slot, panel.rows().size() - 1));
                    final boolean value = row.hasValue() || plan.getRows() < panel.rows().size();
                    final int width = value ? plan.getBlock() : MEASURE.getWidth(row.getLabel(), plan.isLarge());
                    final int left = value ? plan.getLabelX() : center - width / 2;
                    assertEquals(0,
                                 covered(layout, picture, left, plan.getRowY(slot), width, plan.getTextLines()),
                                 "row " + slot + " " + name);
                }
                assertTrue(plan.getRowY(plan.getRows() - 1) + plan.getTextLines() <= layout.getHintY(), name);
                assertEquals(0, covered(layout, picture, center - 5, plan.getAboveY(), 10, 6), "mark above " + name);
                assertEquals(0, covered(layout, picture, center - 5, plan.getBelowY(), 10, 6), "mark below " + name);
                if (panel.logo())
                {
                    assertTrue(layout.getLogoY() + LauncherLayout.LOGO_HEIGHT <= plan.getRowY(0), name);
                }
            }
        }
    }

    /**
     * Test the fallback, the frame of the play: no ornament, no line, the rows alone in the small font, all of them
     * inside the frame.
     */
    @Test
    void testFallback()
    {
        for (final ViewSize play : VIEWS)
        {
            final LauncherLayout layout = LauncherLayout.of(play, play);
            final LauncherPanel home = panel("Option", 4, true);
            final LauncherPlan plan = layout.plan(home, MEASURE);

            assertFalse(layout.isFull(), play.toString());
            assertTrue(layout.getRules().isEmpty());
            assertFalse(layout.hasLogo(home));
            assertFalse(plan.isLarge());
            assertEquals(LauncherLayout.FALLBACK_ROWS, plan.getRows());
            assertEquals(play.width() / 2, plan.getCenterX());
            assertTrue(plan.getHeadingY() >= 0);
            assertTrue(plan.getLabelX() >= 0);
            assertTrue(plan.getHeadingY() + LauncherLayout.LINES <= plan.getRowY(0));
            assertTrue(plan.getRowY(LauncherLayout.FALLBACK_ROWS - 1) + LauncherLayout.LINES <= layout.getHintY());
            assertTrue(layout.getHintY() + LauncherLayout.LINES <= play.height(), play.toString());
            assertTrue(plan.getPitch() < LauncherLayout.PITCH);
        }
        assertTrue(new LauncherLayout(640, 480, true).hasLogo(panel("Option", 1, true)));
        assertFalse(new LauncherLayout(640, 480, true).hasLogo(panel("Option", 1, false)));
    }

    /**
     * Test what the pointer is on: a row by its place, nothing outside the rows, the marks of the hidden rows, the
     * left arrow of a value.
     */
    @Test
    void testPointer()
    {
        final LauncherPlan plan = new LauncherLayout(640, 480, true).plan(panel("Option", 14, false), MEASURE);
        final int x = plan.getLabelX() + 10;
        final int rows = plan.getRows();

        assertEquals(0, plan.getSlotAt(x, plan.getRowY(0)));
        assertEquals(0, plan.getSlotAt(x, plan.getRowY(1) - 1.0));
        assertEquals(1, plan.getSlotAt(x, plan.getRowY(1)));
        assertEquals(rows - 1, plan.getSlotAt(x, plan.getRowY(rows) - 3.0));
        assertEquals(LauncherPlan.NO_SLOT, plan.getSlotAt(x, plan.getRowY(rows) + 20.0));
        assertEquals(LauncherPlan.NO_SLOT, plan.getSlotAt(x, plan.getRowY(0) - 1.0));
        assertEquals(LauncherPlan.NO_SLOT, plan.getSlotAt(plan.getCenterX() - plan.getBlock(), plan.getRowY(2)));
        assertEquals(LauncherPlan.NO_SLOT, plan.getSlotAt(plan.getLabelX() + plan.getBlock() + 60.0, plan.getRowY(2)));
        assertEquals(2, plan.getSlotAt(plan.getCenterX(), plan.getRowY(2)), "a centred row");

        assertEquals(LauncherPlan.SLOT_ABOVE, plan.getSlotAt(plan.getCenterX(), plan.getAboveY()));
        assertEquals(LauncherPlan.SLOT_BELOW, plan.getSlotAt(plan.getCenterX(), plan.getBelowY() + 1.0));
        assertEquals(LauncherPlan.NO_SLOT, plan.getSlotAt(plan.getCenterX() + 60.0, plan.getAboveY()));

        assertTrue(plan.isDecrease(plan.getValueX()));
        assertTrue(plan.isDecrease(plan.getValueX() + 5.0));
        assertFalse(plan.isDecrease(plan.getValueTextX()));
        assertFalse(plan.isDecrease(plan.getLabelX()));
    }
}
