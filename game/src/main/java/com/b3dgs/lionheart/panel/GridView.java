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

import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.graphics.FontLoader;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.TextStyle;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.input.TouchView;

/**
 * Draws the buttons of a {@link GridLayout} over the play, above the panel and the touch controls: a dark button with
 * its text in the font of the loading pictures, in the colours of the launcher menu. Call {@link #close()} at the end
 * of the scene.
 */
public final class GridView implements AutoCloseable
{
    /** Layer of the buttons, above the touch controls. */
    public static final int LAYER = TouchView.LAYER + 1;
    /** Colour behind the buttons that fill the view: black, two thirds opaque. */
    static final int VEIL = 0xA0000000;
    /** Colour of a button. */
    static final int BUTTON = 0xC0101828;
    /** Colour of the border of a button. */
    static final int BORDER = 0xFF666666;
    /** Colour of the chosen button, its border and its text. */
    static final int CHOSEN = 0xFFFFEE99;
    /** Colour of the text of a button. */
    static final int TEXT = PanelView.WHITE;
    /** Colour of the text of a button that does nothing. */
    static final int DISABLED = 0xFF775533;
    /** Key of the font. */
    private static final ResourceKey FONT = new ResourceKey("panel/fonts/font-loading.fnt");

    /** The sheets of the font. */
    private final SheetGroup group;
    /** The font. */
    private final BitmapFont bitmapFont;
    /** The style of the texts. */
    private final TextStyle textStyle = new TextStyle().layer(LAYER + 1);
    /** The shapes. */
    private final Shapes shapes;

    /**
     * Load the font and create the shapes.
     * 
     * @param cache The cache of the pictures.
     * @param resources The resources of the game.
     * @param textures The textures of the renderer.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     */
    public GridView(ImageCache cache, Resources resources, TextureStore textures)
    {
        super();

        group = new SheetGroup(cache);
        bitmapFont = new FontLoader(resources).load(group, FONT);
        shapes = new Shapes(textures);
        shapes.layer(LAYER).width(1.0F);
    }

    /**
     * Get the width of a text.
     * 
     * @param text The text.
     * @return The width, pixels.
     */
    public int getWidth(String text)
    {
        return bitmapFont.getWidth(text, 1);
    }

    /**
     * Darken a view behind its buttons.
     * 
     * @param frame The frame.
     * @param view The view.
     */
    public void renderVeil(CommandBuffer frame, Viewport view)
    {
        shapes.color(VEIL).fillRectangle(frame,
                                         (float) view.x(),
                                         (float) view.y(),
                                         (float) view.width(),
                                         (float) view.height());
    }

    /**
     * Draw a button.
     * 
     * @param frame The frame.
     * @param layout The places of the buttons.
     * @param cell The index of the button.
     * @param text The text.
     * @param enabled {@code true} if the button does something.
     * @param chosen {@code true} for the button the keys are on.
     */
    public void render(CommandBuffer frame, GridLayout layout, int cell, String text, boolean enabled, boolean chosen)
    {
        final float x = (float) layout.getX(cell);
        final float y = (float) layout.getY(cell);
        final float width = (float) layout.width();
        final float height = (float) layout.height();
        shapes.color(BUTTON).fillRectangle(frame, x, y, width, height);
        shapes.color(chosen ? CHOSEN : BORDER).rectangle(frame, x, y, width, height);
        textStyle.tint(getTint(enabled, chosen));
        bitmapFont.draw(frame,
                        text,
                        layout.getX(cell) + Math.floor((layout.width() - getWidth(text)) / 2.0),
                        layout.getY(cell) + Math.floor((layout.height() - bitmapFont.getLineHeight()) / 2.0),
                        textStyle);
    }

    /**
     * Get the colour of the text of a button.
     * 
     * @param enabled {@code true} if the button does something.
     * @param chosen {@code true} for the button the keys are on.
     * @return The colour.
     */
    private static int getTint(boolean enabled, boolean chosen)
    {
        if (!enabled)
        {
            return DISABLED;
        }
        return chosen ? CHOSEN : TEXT;
    }

    @Override
    public void close()
    {
        shapes.close();
        group.release();
    }
}
