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

import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.graphics.FontLoader;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.TextStyle;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * The drawing of the launcher menu: a slim frame made of the ornaments of the larger frame picture, at their own
 * pixels, joined by thin lines ({@link LauncherLayout}), the logo of the main menu on the first panel, at its own
 * pixels as the main menu draws it in the frame in high resolution, and the texts of the panel: its rows in the large
 * font of the other menu screens when the box holds them, else in the small font of the loading pictures
 * ({@link LauncherPlan}), what it says of the row of the cursor in the small font. Everything is in the colours of the
 * palette of the frame picture, through the {@link MenuFade}: the lines in its gold with their shade in its dark brown,
 * the heading in its light gold, the row of the cursor in white, the other rows in grey, the values in light blue, what
 * the panel says of a row in its brown, a row that cannot be chosen in its dark brown. A value that left and right
 * change shows an arrow at each side on the row of the cursor; a volume is a bar. A small mark above or below the rows
 * tells that some are hidden. In the fallback, the frame of the play, the texts are drawn alone, in the small font.
 * 
 * <p>
 * The colours are those of docs/remake/launcher.md, "Colours".
 * </p>
 */
public final class LauncherScreen implements AutoCloseable
{
    /** Colour 1 of the palette, white: the row of the cursor. */
    public static final int WHITE = 0xFFFFFF;
    /** Colour 15 of the palette, grey: the other rows. */
    public static final int GREY = 0x999999;
    /** Colour 8 of the palette, light blue: the values. */
    public static final int BLUE = 0x88BBEE;
    /** Colour 2 of the palette, light gold: the heading. */
    public static final int GOLD = 0xFFEE99;
    /** Colour 4 of the palette, brown: what the panel says of a row. */
    public static final int BROWN = 0xBB7744;
    /** Colour 5 of the palette, dark brown: a row that cannot be chosen, the empty part of a bar. */
    public static final int DARK = 0x775533;
    /** Colour 3 of the palette, gold: the lines of the frame. */
    public static final int LINE = 0xFFBB66;
    /** Key of the small font, the one of the loading pictures. */
    private static final ResourceKey FONT = new ResourceKey("panel/fonts/font-loading.fnt");
    /** Key of the large font, the one of the other menu screens. */
    private static final ResourceKey FONT_LARGE = new ResourceKey("panel/fonts/font-large.fnt");
    /** Key of the frame picture. */
    private static final ResourceKey FRAME_KEY = new ResourceKey("menu/launcher-frame.png");
    /** Key of the logo: the one of the main menu, alone ({@code menu/title.png} without the frame around it). */
    private static final ResourceKey LOGO_KEY = new ResourceKey("menu/launcher-title.png");
    /** The arrow at the left of a value. */
    private static final String PREVIOUS = "<";
    /** The arrow at the right of a value. */
    private static final String NEXT = ">";
    /** Levels of a bar in the room of a value, with the room between two of them. */
    private static final int BAR_SHARE = 12;
    /** Share of a level of a bar that is drawn, the rest the room to the next: 3 of 4. */
    private static final int BAR_DRAWN = 4;
    /** Lines of a mark of the hidden rows. */
    private static final int MARK_LINES = 3;
    /** The alpha of an opaque colour. */
    private static final int OPAQUE = 0xFF000000;

    /** The sheets of the font. */
    private final SheetGroup group;
    /** The small font. */
    private final BitmapFont glyphs;
    /** The large font, {@code null} in the fallback. */
    private final BitmapFont large;
    /** The style of the texts. */
    private final TextStyle textStyle = MenuScreen.createTextStyle();
    /** The shapes of the bars and of the marks. */
    private final Shapes shapes;
    /** The places. */
    private final LauncherLayout layout;
    /** The frame picture, {@code null} in the fallback. */
    private final MenuImage frame;
    /** The logo, {@code null} in the fallback. */
    private final MenuImage logo;

    /**
     * Load the font and, in the frame of the menu in high resolution, the pictures.
     * 
     * @param resources The resources of the game.
     * @param textures The texture store.
     * @param layout The places.
     */
    public LauncherScreen(Resources resources, TextureStore textures, LauncherLayout layout)
    {
        super();

        this.layout = layout;
        final ImageCache cache = new ImageCache(resources, textures);
        group = new SheetGroup(cache);
        glyphs = new FontLoader(resources).load(group, FONT);
        shapes = new Shapes(textures);
        shapes.layer(MenuScreen.LAYER_TEXT);
        if (layout.isFull())
        {
            large = new FontLoader(resources).load(group, FONT_LARGE);
            frame = new MenuImage(FRAME_KEY, cache, textures, layout.getHeight());
            logo = new MenuImage(LOGO_KEY, cache, textures, layout.getHeight());
        }
        else
        {
            large = null;
            frame = null;
            logo = null;
        }
    }

    /**
     * Get the places.
     * 
     * @return The layout.
     */
    public LauncherLayout getLayout()
    {
        return layout;
    }

    /**
     * Get the width of a text as drawn.
     * 
     * @param text The text.
     * @param big {@code true} in the large font, {@code false} in the small one.
     * @return The width, pixels of the frame.
     */
    public int getWidth(String text, boolean big)
    {
        return font(big).getWidth(text, 1);
    }

    /**
     * Get a font.
     * 
     * @param big {@code true} for the large font, {@code false} for the small one.
     * @return The font: the small one in the fallback, which has no other.
     */
    private BitmapFont font(boolean big)
    {
        return big && large != null ? large : glyphs;
    }

    /**
     * Place the rows of a panel, in the font the box holds them in.
     * 
     * @param panel The panel.
     * @return The places of its rows.
     */
    public LauncherPlan plan(LauncherPanel panel)
    {
        return layout.plan(panel, this::getWidth);
    }

    /**
     * Draw the launcher menu.
     * 
     * @param commands The frame to draw in.
     * @param page The panel shown and its cursor.
     * @param fade The fade of the screen.
     */
    public void render(CommandBuffer commands, LauncherPage page, MenuFade fade)
    {
        if (fade.getState() != MenuFade.State.BLACK)
        {
            final LauncherPanel panel = page.getPanel();
            final LauncherPlan plan = plan(panel);
            if (frame != null)
            {
                renderPictures(commands, panel, fade);
            }
            if (!layout.hasLogo(panel))
            {
                final String heading = panel.heading().get();
                text(commands,
                     heading,
                     plan.getCenterX() - getWidth(heading, plan.isLarge()) / 2,
                     plan.getHeadingY(),
                     plan.isLarge(),
                     OPAQUE | fade.getColor(GOLD));
            }
            renderRows(commands, page, plan, fade);
            final LauncherRow cursor = page.getCursorRow();
            final String hint = cursor == null ? null : cursor.getHint();
            if (hint != null)
            {
                text(commands,
                     hint,
                     layout.getCenterX() - getWidth(hint, false) / 2,
                     layout.getHintY(),
                     false,
                     OPAQUE | fade.getColor(BROWN));
            }
        }
    }

    /**
     * Draw the frame: the lines of its edges, its ornaments over them, and the logo of the first panel.
     * 
     * @param commands The frame to draw in.
     * @param panel The panel shown.
     * @param fade The fade of the screen.
     */
    private void renderPictures(CommandBuffer commands, LauncherPanel panel, MenuFade fade)
    {
        shapes.layer(MenuScreen.LAYER_BACKGROUND);
        for (final LauncherLayout.Rule rule : layout.getRules())
        {
            final int along = rule.horizontal() ? rule.length() : 1;
            final int across = rule.horizontal() ? 1 : rule.length();
            fill(commands, rule.x(), rule.y(), along, across, fade.getColor(LINE));
            fill(commands,
                 rule.x() + (rule.horizontal() ? 0 : 1),
                 rule.y() + (rule.horizontal() ? 1 : 0),
                 along,
                 across,
                 fade.getColor(DARK));
        }
        shapes.layer(MenuScreen.LAYER_TEXT);
        frame.update(fade);
        for (final LauncherOrnament ornament : LauncherOrnament.values())
        {
            frame.draw(commands,
                       new MenuImage.Part(ornament.getPictureX(),
                                          ornament.getPictureY(),
                                          ornament.getWidth(),
                                          ornament.getHeight()),
                       (float) layout.getX(ornament),
                       (float) layout.getY(ornament),
                       1.0F,
                       MenuScreen.LAYER_PICTURE);
        }
        if (layout.hasLogo(panel))
        {
            logo.render(commands,
                        fade,
                        (float) layout.getLogoX(),
                        (float) layout.getLogoY(),
                        LauncherLayout.LOGO_SCALE,
                        MenuScreen.LAYER_PICTURE);
        }
    }

    /**
     * Fill a rectangle with a colour.
     * 
     * @param commands The frame to draw in.
     * @param x The left, pixels of the frame.
     * @param y The top, pixels of the frame.
     * @param width The width, pixels.
     * @param height The height, pixels.
     * @param color The colour as shown, {@code 0xRRGGBB}.
     */
    private void fill(CommandBuffer commands, int x, int y, int width, int height, int color)
    {
        shapes.color(OPAQUE | color);
        shapes.fillRectangle(commands, (float) x, (float) y, (float) width, (float) height);
    }

    /**
     * Draw the rows shown of the panel, and the marks of those hidden above and below.
     * 
     * @param commands The frame to draw in.
     * @param page The panel shown and its cursor.
     * @param plan The places of the rows.
     * @param fade The fade of the screen.
     */
    private void renderRows(CommandBuffer commands, LauncherPage page, LauncherPlan plan, MenuFade fade)
    {
        final List<LauncherRow> rows = page.getPanel().getShown();
        final int first = page.getScroll();
        for (int slot = 0; slot < plan.getRows() && first + slot < rows.size(); slot++)
        {
            final LauncherRow row = rows.get(first + slot);
            renderRow(commands, row, plan, slot, row == page.getCursorRow() ? fade : null, fade);
        }
        if (first > 0)
        {
            mark(commands, plan.getCenterX(), plan.getAboveY(), true, fade);
        }
        if (first + plan.getRows() < rows.size())
        {
            mark(commands, plan.getCenterX(), plan.getBelowY(), false, fade);
        }
    }

    /**
     * Draw a row: its text, then its value or its bar, with the arrows on the row of the cursor.
     * 
     * @param commands The frame to draw in.
     * @param row The row.
     * @param plan The places of the rows.
     * @param slot The place of the row among those shown.
     * @param cursor The fade of the screen for the row of the cursor, {@code null} for another row.
     * @param fade The fade of the screen.
     */
    private void renderRow(CommandBuffer commands,
                           LauncherRow row,
                           LauncherPlan plan,
                           int slot,
                           MenuFade cursor,
                           MenuFade fade)
    {
        final boolean big = plan.isLarge();
        final int y = plan.getRowY(slot);
        final int color = OPAQUE | fade.getColor(getColor(row, cursor != null));
        final String label = row.getLabel();
        if (row.hasValue())
        {
            text(commands, label, plan.getLabelX(), y, big, color);
            final int right = renderValue(commands, row, plan, y, fade);
            if (cursor != null && row.hasChange() && row.isEnabled())
            {
                final int white = OPAQUE | cursor.getColor(WHITE);
                text(commands, PREVIOUS, plan.getValueX(), y, big, white);
                text(commands, NEXT, right + plan.getArrowGap(), y, big, white);
            }
        }
        else
        {
            text(commands, label, plan.getCenterX() - getWidth(label, big) / 2, y, big, color);
        }
    }

    /**
     * Get the colour of the text of a row.
     * 
     * @param row The row.
     * @param cursor {@code true} for the row of the cursor.
     * @return The colour, {@code 0xRRGGBB}.
     */
    private static int getColor(LauncherRow row, boolean cursor)
    {
        final int color;
        if (!row.isEnabled())
        {
            color = cursor ? BROWN : DARK;
        }
        else if (cursor)
        {
            color = WHITE;
        }
        else
        {
            color = GREY;
        }
        return color;
    }

    /**
     * Draw the value of a row: its bar, else its text.
     * 
     * @param commands The frame to draw in.
     * @param row The row.
     * @param plan The places of the rows.
     * @param y The top of the row, pixels of the frame.
     * @param fade The fade of the screen.
     * @return The right end of the value, pixels of the frame.
     */
    private int renderValue(CommandBuffer commands, LauncherRow row, LauncherPlan plan, int y, MenuFade fade)
    {
        final int x = plan.getValueTextX();
        final int level = row.getBar();
        final int right;
        if (level == LauncherRow.NO_BAR)
        {
            final String value = row.getValue();
            final int color = OPAQUE | fade.getColor(row.isEnabled() ? BLUE : DARK);
            text(commands, value, x, y, plan.isLarge(), color);
            right = x + getWidth(value, plan.isLarge());
        }
        else
        {
            final int pitch = plan.getValueWidth() / BAR_SHARE;
            final int width = pitch - pitch / BAR_DRAWN;
            final int height = plan.getTextLines() * 2 / (BAR_DRAWN - 1);
            final int top = y + (plan.getTextLines() - height) / 2 + 1;
            for (int i = 0; i < row.getLevels(); i++)
            {
                fill(commands, x + i * pitch, top, width, height, fade.getColor(i < level ? BLUE : DARK));
            }
            right = x + row.getLevels() * pitch - (pitch - width);
        }
        return right;
    }

    /**
     * Draw a mark of the hidden rows: a small triangle that points to them, in the middle.
     * 
     * @param commands The frame to draw in.
     * @param x The middle of the mark, pixels of the frame.
     * @param y The top of the mark, pixels of the frame.
     * @param up {@code true} for the rows hidden above, {@code false} below.
     * @param fade The fade of the screen.
     */
    private void mark(CommandBuffer commands, int x, int y, boolean up, MenuFade fade)
    {
        for (int line = 0; line < MARK_LINES; line++)
        {
            final int half = (up ? line : MARK_LINES - 1 - line) * 2 + 1;
            fill(commands, x - half, y + line * 2, half * 2, 2, fade.getColor(GOLD));
        }
    }

    /**
     * Draw a text.
     * 
     * @param commands The frame to draw in.
     * @param text The text.
     * @param x The left, pixels of the frame.
     * @param y The top, pixels of the frame.
     * @param big {@code true} in the large font, {@code false} in the small one.
     * @param color The colour as shown, {@code 0xAARRGGBB}.
     */
    private void text(CommandBuffer commands, String text, int x, int y, boolean big, int color)
    {
        font(big).draw(commands, text, x, y, textStyle.tint(color));
    }

    @Override
    public void close()
    {
        if (frame != null)
        {
            frame.close();
            logo.close();
        }
        shapes.close();
        group.release();
    }
}
