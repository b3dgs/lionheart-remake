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

import java.util.List;

import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.graphics.ColorMapping;
import com.b3dgs.lionengine.graphics.ColorTransform;
import com.b3dgs.lionengine.graphics.FontLoader;
import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.SheetLoader;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionengine.graphics.TextStyle;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * Draws the pieces of a {@link Panel} from the sheets and the font of {@code panel/}, at the top of a view. It changes
 * nothing of the panel. Call {@link #close()} at the end of the scene.
 */
public final class PanelView implements AutoCloseable
{
    /** Layer of the panel, over the world, a choice of the remake. */
    public static final int LAYER = 50;
    /** Colour of the text of the prompt, white (hud-text.md, "Pause and quit prompts"). */
    public static final int WHITE = 0xFFFFFFFF;
    /** Colour of the text of the prompt, black (hud-text.md, "Pause and quit prompts"). */
    public static final int BLACK = 0xFF000000;
    /** Key of the sheet of the digits. */
    private static final ResourceKey DIGITS_KEY = new ResourceKey("panel/digits.json");
    /** Key of the sheet of the hearts. */
    private static final ResourceKey HEARTS_KEY = new ResourceKey("panel/hearts.json");
    /** Key of the sheet of the sword, a cell for each of its levels. */
    private static final ResourceKey SWORD_KEY = new ResourceKey("panel/sword.json");
    /** Key of the icon of the crystals. */
    private static final ResourceKey CRYSTAL_KEY = new ResourceKey("panel/crystal-icon.png");
    /** Key of the icon of the amulet. */
    private static final ResourceKey AMULET_KEY = new ResourceKey("panel/amulet.png");
    /** Key of the face. */
    private static final ResourceKey FACE_KEY = new ResourceKey("panel/face.png");
    /** Key of the font. */
    private static final ResourceKey FONT_KEY = new ResourceKey("panel/fonts/font-panel.fnt");

    /** The sheets. */
    private final SheetGroup group;
    /** The digits. */
    private final SpriteSheet digitSheet;
    /** The hearts. */
    private final SpriteSheet heartSheet;
    /** The sword. */
    private final SpriteSheet swordSheet;
    /** The icon of the crystals. */
    private final Image crystalIcon;
    /** The icon of the amulet. */
    private final Image amuletIcon;
    /** The face of each player, in his colours. */
    private final Image[] faceImages;
    /** The font. */
    private final BitmapFont bitmapFont;
    /** The style of the texts. */
    private final TextStyle textStyle = new TextStyle().layer(LAYER);

    /**
     * Load the sheets, the pictures and the font, the face in the colours of the original.
     * 
     * @param cache The cache of the pictures.
     * @param resources The resources of the game.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is refused.
     */
    public PanelView(ImageCache cache, Resources resources)
    {
        this(cache, resources, List.of(ColorMapping.NONE));
    }

    /**
     * Load the sheets, the pictures and the font.
     * 
     * @param cache The cache of the pictures.
     * @param resources The resources of the game.
     * @param faces The change of the colours of the face of each player.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is refused.
     */
    public PanelView(ImageCache cache, Resources resources, List<ColorMapping> faces)
    {
        super();

        group = new SheetGroup(cache);
        final SheetLoader sheets = new SheetLoader(resources);
        digitSheet = sheets.load(group, DIGITS_KEY);
        heartSheet = sheets.load(group, HEARTS_KEY);
        swordSheet = sheets.load(group, SWORD_KEY);
        crystalIcon = cache.load(CRYSTAL_KEY);
        amuletIcon = cache.load(AMULET_KEY);
        faceImages = new Image[faces.size()];
        final Image face = cache.load(FACE_KEY);
        for (int i = 0; i < faceImages.length; i++)
        {
            faceImages[i] = cache.bake(face, ColorTransform.NONE.withMapping(faces.get(i)));
        }
        face.release();
        bitmapFont = new FontLoader(resources).load(group, FONT_KEY);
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
            final int left = x + layout.getLeft() + piece.x();
            final int top = y + layout.getTop() + piece.y();
            switch (piece.kind())
            {
                case HEART -> cell(frame, heartSheet, piece.value(), left, top);
                case CRYSTAL_DIGIT, LIVES_DIGIT -> cell(frame, digitSheet, piece.value(), left, top);
                case CRYSTAL_ICON -> picture(frame, crystalIcon, left, top);
                case SWORD -> cell(frame, swordSheet, piece.value() - 1, left, top);
                case AMULET -> picture(frame, amuletIcon, left, top);
                case FACE -> picture(frame, faceImages[piece.value()], left, top);
                case TEXT -> text(frame, piece.text(), panel.isFlashWhite() ? WHITE : BLACK, left, top);
                default -> throw new IllegalStateException("Piece of " + piece.kind());
            }
        }
    }

    /**
     * Draw a text.
     * 
     * @param frame The frame.
     * @param text The text.
     * @param color The colour.
     * @param x The left, in pixels.
     * @param y The top, in pixels.
     */
    private void text(CommandBuffer frame, String text, int color, int x, int y)
    {
        bitmapFont.draw(frame, text, x, y, textStyle.tint(color));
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
        sheet.draw(frame, index).position((float) x, (float) y).layer(LAYER);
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
        image.draw(frame).position((float) x, (float) y).layer(LAYER);
    }

    @Override
    public void close()
    {
        crystalIcon.release();
        amuletIcon.release();
        for (final Image face : faceImages)
        {
            face.release();
        }
        group.release();
    }
}
