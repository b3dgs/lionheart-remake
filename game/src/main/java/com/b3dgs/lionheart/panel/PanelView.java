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
import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.SheetLoader;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionengine.graphics.TextAlign;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * Draws the pieces of a {@link Panel} from the sheets and the font of {@code panel/}, at the top of a view. It changes
 * nothing of the panel. Call {@link #close()} at the end of the scene.
 */
public final class PanelView implements AutoCloseable
{
    /** Layer of the panel, over the world. */
    public static final int LAYER = 50;
    /** Colour of the text of the prompt, white. */
    public static final int WHITE = 0xFFFFFFFF;
    /** Colour of the text of the prompt, black. */
    public static final int BLACK = 0xFF000000;
    /** Key of the sheet of the digits. */
    private static final ResourceKey DIGITS = new ResourceKey("panel/digits.json");
    /** Key of the sheet of the hearts. */
    private static final ResourceKey HEARTS = new ResourceKey("panel/hearts.json");
    /** Key of the icon of the crystals. */
    private static final ResourceKey CRYSTAL = new ResourceKey("panel/crystal-icon.png");
    /** Key of the icon of the amulet. */
    private static final ResourceKey AMULET = new ResourceKey("panel/amulet.png");
    /** Key of the face. */
    private static final ResourceKey FACE = new ResourceKey("panel/face.png");
    /** Key of the font. */
    private static final ResourceKey FONT = new ResourceKey("panel/fonts/font-panel.fnt");

    /** The sheets. */
    private final SheetGroup group;
    /** The digits. */
    private final SpriteSheet digits;
    /** The hearts. */
    private final SpriteSheet hearts;
    /** The icon of the crystals. */
    private final Image crystal;
    /** The icon of the amulet. */
    private final Image amulet;
    /** The face. */
    private final Image face;
    /** The font. */
    private final BitmapFont font;

    /**
     * Load the sheets, the pictures and the font.
     * 
     * @param cache The cache of the pictures.
     * @param resources The resources of the game.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is refused.
     */
    public PanelView(ImageCache cache, Resources resources)
    {
        super();

        group = new SheetGroup(cache);
        final SheetLoader sheets = new SheetLoader(resources);
        digits = sheets.load(group, DIGITS);
        hearts = sheets.load(group, HEARTS);
        crystal = cache.load(CRYSTAL);
        amulet = cache.load(AMULET);
        face = cache.load(FACE);
        font = new FontLoader(resources).load(group, FONT);
        font.setLayer(LAYER);
    }

    /**
     * Draw the panel.
     * 
     * @param frame The frame.
     * @param panel The panel.
     * @param layout The layout of the view.
     * @param x The left of the view in the frame, in pixels.
     * @param y The top of the view in the frame, in pixels.
     */
    public void render(CommandBuffer frame, Panel panel, PanelLayout layout, int x, int y)
    {
        for (final Piece piece : panel.getPieces(layout))
        {
            final int left = x + piece.x();
            final int top = y + piece.y();
            switch (piece.kind())
            {
                case HEART -> cell(frame, hearts, piece.value(), left, top);
                case CRYSTAL_DIGIT, LIVES_DIGIT -> cell(frame, digits, piece.value(), left, top);
                case CRYSTAL_ICON -> picture(frame, crystal, left, top);
                case AMULET -> picture(frame, amulet, left, top);
                case FACE -> picture(frame, face, left, top);
                case TEXT -> font.draw(frame,
                                       piece.text(),
                                       left,
                                       top,
                                       TextAlign.LEFT,
                                       1,
                                       panel.isFlashWhite() ? WHITE : BLACK);
                default -> throw new IllegalStateException("Piece of " + piece.kind());
            }
        }
    }

    /**
     * Draw a cell of a sheet.
     * 
     * @param frame The frame.
     * @param sheet The sheet.
     * @param index The cell.
     * @param x The left, in pixels.
     * @param y The top, in pixels.
     */
    private static void cell(CommandBuffer frame, SpriteSheet sheet, int index, int x, int y)
    {
        final Image image = sheet.getImage();
        frame.add(image.getTexture(),
                  image.getTextureX() + sheet.getCellX(index),
                  image.getTextureY() + sheet.getCellY(index),
                  sheet.getCellWidth(),
                  sheet.getCellHeight()).pivot(0, 0).position(x, y).layer(LAYER);
    }

    /**
     * Draw a picture.
     * 
     * @param frame The frame.
     * @param image The picture.
     * @param x The left, in pixels.
     * @param y The top, in pixels.
     */
    private static void picture(CommandBuffer frame, Image image, int x, int y)
    {
        frame.add(image.getTexture(), image.getTextureX(), image.getTextureY(), image.getWidth(), image.getHeight())
             .pivot(0, 0)
             .position(x, y)
             .layer(LAYER);
    }

    @Override
    public void close()
    {
        group.release();
    }
}
