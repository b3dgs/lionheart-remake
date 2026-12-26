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
    /** The frames of the scenes: the original and base views, and the wide view on a screen of 16:9. */
    private static final List<ViewSize> VIEWS = List.of(new ViewSize(320, 240),
                                                        new ViewSize(426, 240));

    /**
     * Create a panel of rows with a value, and an action.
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
        final LauncherRow action = new LauncherRow(() -> "Done").onActivate(() ->
        {
            // Nothing
        });
        return new LauncherPanel(() -> "Heading", rows, List.of(action), logo, LauncherPanel.SHOWN);
    }

    /**
     * Count the pixels that the frame picture draws in a rectangle.
     * 
     * @param layout The layout.
     * @param picture The frame picture.
     * @param left The left of the rectangle, pixels of the frame.
     * @param top The top of the rectangle, pixels of the frame.
     * @param width The width of the rectangle.
     * @param height The height of the rectangle.
     * @return The number of pixels of the rectangle that the frame draws.
     */
    private static int covered(LauncherLayout layout, PixelBuffer picture, int left, int top, int width, int height)
    {
        int count = 0;
        for (int y = top - layout.getBoxY(); y < top - layout.getBoxY() + height; y++)
        {
            for (int x = left - layout.getBoxX(); x < left - layout.getBoxX() + width; x++)
            {
                if (picture.getPixel(x, y) >>> 24 != 0)
                {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Test the box: the size of the frame picture, centred in the frame of each view.
     */
    @Test
    void testBox()
    {
        final PixelBuffer picture = new ImageCache(LauncherFixture.RESOURCES,
                                                   new RecordingBackend()).load(new ResourceKey("menu/launcher-frame.png"))
                                                                          .copyToBuffer();
        assertEquals(LauncherLayout.BOX_WIDTH, picture.getWidth());
        assertEquals(LauncherLayout.BOX_HEIGHT, picture.getHeight());

        final LauncherLayout layout = LauncherLayout.of(new ViewSize(640, 480), new ViewSize(320, 240));
        assertTrue(layout.isFull());
        assertEquals(640, layout.getWidth());
        assertEquals(480, layout.getHeight());
        assertEquals(LauncherLayout.BOX_WIDTH, layout.getBoxWidth());
        assertEquals(LauncherLayout.BOX_HEIGHT, layout.getBoxHeight());
        assertEquals(10, layout.getBoxX());
        assertEquals(30, layout.getBoxY());
        assertEquals(320, layout.getCenterX());

        final LauncherLayout wide = LauncherLayout.of(new ViewSize(852, 480), new ViewSize(426, 240));
        assertEquals(LauncherLayout.BOX_WIDTH, wide.getBoxWidth());
        assertEquals(116, wide.getBoxX());
        assertEquals(30, wide.getBoxY());
        assertEquals(426, wide.getCenterX());

        assertFalse(new LauncherLayout(560, 416, true).isFull(), "smaller than the frame picture");
    }

    /**
     * Test how the box is shared: the title at the top, the last action as far from the bottom, the rows as far from
     * the title as from the actions, over the line of what the panel says of a row, in each view, with and without the
     * logo.
     */
    @Test
    void testShare()
    {
        for (final ViewSize play : VIEWS)
        {
            final LauncherLayout layout = LauncherLayout.of(MenuFrame.doubled(play), play);
            final int bottom = layout.getBoxY() + layout.getBoxHeight();
            for (int count = 1; count <= 8; count++)
            {
                for (final boolean logo : new boolean[]
                {
                    false, true
                })
                {
                    final String name = play + " " + count + " " + logo;
                    final LauncherPlan plan = layout.plan(panel("Option", count, logo), MEASURE);
                    if (!logo || count <= 6)
                    {
                        final int title = logo ? layout.getLogoY() + LauncherLayout.LOGO_HEIGHT
                                               : plan.getHeadingY() + LauncherLayout.LARGE_LINES;
                        final int start = logo ? layout.getLogoY() : plan.getHeadingY();
                        final int last = plan.getRowY(count) + LauncherLayout.LARGE_LINES;
                        final int over = plan.getRowY(0) - title;
                        final int under = plan.getRowY(count) - plan.getRowY(count - 1) - LauncherLayout.LARGE_LINES;

                        assertTrue(plan.isLarge(), name);
                        assertEquals(start - layout.getBoxY(), bottom - last, 2.0, "margins " + name);
                        assertTrue(Math.abs(under - over) <= 1 || under > over && plan.getRowY(count - 1)
                                                                                  + LauncherLayout.LARGE_LINES
                                                                                  + 10 == plan.getHintY(),
                                   name + ": " + over + " over the rows, " + under + " under them");
                        assertTrue(plan.getHintY() + LauncherLayout.LINES < plan.getRowY(count), name);
                    }
                }
            }
        }
    }

    /**
     * Test the places of the rows of the first panel: a mode that shows a row more or a row less leaves the others and
     * the actions where they are.
     */
    @Test
    void testPlacesKept()
    {
        final LauncherLayout layout = new LauncherLayout(852, 480, true);
        final LauncherModel model = new LauncherFixture().model();
        final LauncherPanel home = new LauncherPage(LauncherPanels.first(model)).getPanel();
        final LauncherPlan story = layout.plan(home, MEASURE);
        assertEquals(3, home.countRows());

        model.changeMode(1);
        assertEquals(2, home.countRows());
        assertEquals(story.getRowY(0), layout.plan(home, MEASURE).getRowY(0));
        assertEquals(story.getRowY(3), layout.plan(home, MEASURE).getRowY(2), "the first action");
        model.changeMode(2);
        assertEquals(4, home.countRows());
        assertEquals(story.getRowY(0), layout.plan(home, MEASURE).getRowY(0));
        assertEquals(story.getRowY(3), layout.plan(home, MEASURE).getRowY(4));
    }

    /**
     * Test the first panel with a saved story: the row Continue comes over the other actions, and moves nothing.
     */
    @Test
    void testPlacesKeptWithContinue()
    {
        final LauncherLayout layout = new LauncherLayout(852, 480, true);
        final LauncherFixture fixture = new LauncherFixture();
        final LauncherModel model = fixture.model();
        final LauncherPanel home = new LauncherPage(LauncherPanels.first(model)).getPanel();
        final LauncherPlan without = layout.plan(home, MEASURE);

        LauncherContinueTest.save(fixture.saves, "lionheart", "normal", "2-1", 1);
        model.getContinue().refresh();
        final LauncherPlan with = layout.plan(home, MEASURE);

        assertTrue(with.isLarge());
        assertEquals(without.getRowY(0), with.getRowY(0));
        assertEquals(without.getRowY(3), with.getRowY(4), "Start game");
        assertEquals(without.getRowY(3) - LauncherLayout.LARGE_PITCH, with.getRowY(3), "Continue");
        assertTrue(with.getRowY(2) + LauncherLayout.LARGE_LINES < with.getHintY());
    }

    /**
     * Test the font of the rows: the large one when the box holds every row and action of the panel and their texts
     * beside the room of a value, else the small one, which holds about twice as many rows; then the rows and the
     * actions are one list from under the title, and those that the box does not hold are hidden.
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
        assertEquals(7, few.getRows(), "the rows of the panel and its action");

        assertTrue(layout.plan(panel("Option", 9, false), MEASURE).isLarge(), "9 rows and an action");
        final LauncherPlan many = layout.plan(panel("Option", 11, false), MEASURE);
        assertFalse(many.isLarge(), "11 rows and an action");
        assertEquals(LauncherLayout.PITCH, many.getPitch());
        assertEquals(LauncherLayout.LINES, many.getTextLines());
        assertEquals(LauncherLayout.VALUE_WIDTH, many.getValueWidth());
        assertEquals(12, many.getRows());
        assertTrue(many.getRowY(11) - many.getRowY(10) > LauncherLayout.PITCH, "the action apart");

        assertTrue(layout.plan(panel("Option", 7, true), MEASURE).isLarge(), "7 rows under the logo");
        assertFalse(layout.plan(panel("Option", 9, true), MEASURE).isLarge(), "9 rows under the logo");

        final LauncherPlan wide = layout.plan(panel("A text of a row that is very long", 3, false), MEASURE);
        assertFalse(wide.isLarge(), "33 characters of 12 pixels beside a value");
        assertTrue(layout.plan(panel("A text of a row", 3, false), MEASURE).isLarge());

        final LauncherPlan hidden = layout.plan(panel("Option", 40, false), MEASURE);
        assertFalse(hidden.isLarge());
        assertEquals(21, hidden.getRows(), "the rows shown of 41");
        assertEquals(layout.getBoxY() + 44 + LauncherLayout.LINES + 10, hidden.getRowY(0), "right under the heading");
        assertEquals(17, layout.plan(panel("Option", 40, true), MEASURE).getRows(), "fewer under the logo");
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
                assertTrue(plan.getLabelX() >= layout.getBoxX() + 40, label);
                assertTrue(end <= layout.getBoxX() + layout.getBoxWidth() - 40, label + " " + end);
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
     * the marks of the hidden rows, and the logo.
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
                final List<LauncherRow> rows = panel.getAll();
                for (int slot = 0; slot < plan.getRows(); slot++)
                {
                    final LauncherRow row = rows.get(slot);
                    final boolean value = row.hasValue() || plan.getRows() < rows.size();
                    final int width = value ? plan.getBlock() : MEASURE.getWidth(row.getLabel(), plan.isLarge());
                    final int left = value ? plan.getLabelX() : center - width / 2;
                    assertEquals(0,
                                 covered(layout, picture, left, plan.getRowY(slot), width, plan.getTextLines()),
                                 "row " + slot + " " + name);
                }
                assertEquals(0,
                             covered(layout,
                                     picture,
                                     center - LauncherLayout.HINT_WIDTH / 2,
                                     plan.getHintY(),
                                     LauncherLayout.HINT_WIDTH,
                                     LauncherLayout.LINES),
                             "hint " + name);
                if (plan.getRows() < rows.size())
                {
                    assertTrue(plan.getRowY(plan.getRows() - 1) + plan.getTextLines() <= plan.getHintY(), name);
                    assertEquals(0, covered(layout, picture, center - 5, plan.getAboveY(), 10, 6), "above " + name);
                    assertEquals(0, covered(layout, picture, center - 5, plan.getBelowY(), 10, 6), "below " + name);
                }
                if (panel.logo())
                {
                    assertTrue(layout.getLogoY() + LauncherLayout.LOGO_HEIGHT <= plan.getRowY(0), name);
                }
            }
        }
    }

    /**
     * Test the fallback, the frame of the scenes: no frame picture, the rows alone in the small font, the action after
     * an empty row, then one list of the rows that the frame holds, all of them inside the frame.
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
            assertFalse(layout.hasLogo(home));
            assertFalse(plan.isLarge());
            assertEquals(5, plan.getRows());
            assertEquals(play.width() / 2, plan.getCenterX());
            assertTrue(plan.getHeadingY() >= 0);
            assertTrue(plan.getLabelX() >= 0);
            assertTrue(plan.getHeadingY() + LauncherLayout.LINES <= plan.getRowY(0));
            assertTrue(plan.getPitch() < LauncherLayout.PITCH);
            assertEquals(plan.getRowY(3) + plan.getPitch() * 2, plan.getRowY(4), "the action after an empty row");

            final LauncherPlan list = layout.plan(panel("Option", LauncherLayout.FALLBACK_ROWS, true), MEASURE);
            assertEquals(LauncherLayout.FALLBACK_ROWS, list.getRows(), "one more row than the frame holds");
            assertEquals(list.getRowY(11) + list.getPitch(), list.getRowY(12));
            assertTrue(list.getRowY(LauncherLayout.FALLBACK_ROWS - 1) + LauncherLayout.LINES <= list.getHintY());
            assertTrue(list.getHintY() + LauncherLayout.LINES <= play.height(), play.toString());
        }
        assertTrue(new LauncherLayout(640, 480, true).hasLogo(panel("Option", 1, true)));
        assertFalse(new LauncherLayout(640, 480, true).hasLogo(panel("Option", 1, false)));
    }

    /**
     * Test what the pointer is on: a row by its place, nothing outside the rows, the marks of the hidden rows, the
     * left arrow of a value; an action by its place, nothing between the rows and the actions.
     */
    @Test
    void testPointer()
    {
        final LauncherPlan plan = new LauncherLayout(640, 480, true).plan(panel("Option", 40, false), MEASURE);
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

        final LauncherPlan shared = new LauncherLayout(640, 480, true).plan(panel("Option", 3, false), MEASURE);
        final int center = shared.getCenterX();
        assertEquals(2, shared.getSlotAt(center, shared.getRowY(2) + 5.0));
        assertEquals(LauncherPlan.NO_SLOT, shared.getSlotAt(center, shared.getRowY(2) + LauncherLayout.LARGE_PITCH));
        assertEquals(LauncherPlan.NO_SLOT, shared.getSlotAt(center, shared.getRowY(3) - 1.0));
        assertEquals(3, shared.getSlotAt(center, shared.getRowY(3)));
        assertEquals(LauncherPlan.NO_SLOT, shared.getSlotAt(center, shared.getRowY(3) + LauncherLayout.LARGE_PITCH));
        assertEquals(LauncherPlan.NO_SLOT, shared.getSlotAt(center, shared.getAboveY()), "no row is hidden");
    }
}
