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
package com.b3dgs.lionheart.view;

import com.b3dgs.lionengine.graphics.ColorTransform;
import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.SheetLoader;
import com.b3dgs.lionengine.graphics.Sprite;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * Draws the pennant of a hero ready for the exit of the stage or for its boss while others are awaited
 * (docs/remake/coop.md, "Arrivals"), in the colours of his player: it waves by the steps of the play. Call
 * {@link #close()} at the end of the scene.
 */
public final class PennantView implements AutoCloseable
{
    /** Lines between the feet of a hero and the bottom of his pennant: over his head when he stands. */
    public static final int OVER = 58;
    /** Width of a picture, pixels. */
    public static final int WIDTH = 9;
    /** Height of a picture, pixels. */
    public static final int HEIGHT = 10;
    /** Steps a picture is shown. */
    static final int STEPS = 8;
    /** Key of the sheet. */
    private static final ResourceKey SHEET = new ResourceKey("coop/pennant.json");

    /** The sheet. */
    private final SheetGroup group;
    /** The pictures in the colours of each player. */
    private final Image[] images;
    /** The pennant of each player. */
    private final Sprite[] sprites;

    /**
     * Load the pennants.
     * 
     * @param cache The cache of the pictures.
     * @param resources The resources of the game.
     * @param players The count of players.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is refused.
     */
    public PennantView(ImageCache cache, Resources resources, int players)
    {
        super();

        group = new SheetGroup(cache);
        final SpriteSheet sheet = new SheetLoader(resources).load(group, SHEET);
        final HeroColors colors = HeroColors.load(resources);
        images = new Image[players];
        sprites = new Sprite[players];
        for (int player = 0; player < players; player++)
        {
            images[player] = cache.bake(sheet.getImage(), ColorTransform.NONE.withMapping(colors.getFace(player)));
            sprites[player] = new Sprite(sheet, images[player]);
            sprites[player].setPivot(0.0, 0.0);
        }
    }

    /**
     * Draw the pennant of a player.
     * 
     * @param commands The buffer.
     * @param player The index of the player.
     * @param x Its left, pixels.
     * @param y Its top, pixels.
     * @param layer Its layer.
     * @param steps The steps of the play.
     */
    public void render(CommandBuffer commands, int player, double x, double y, int layer, long steps)
    {
        final Sprite sprite = sprites[player];
        sprite.setFrame((int) (steps / STEPS % sprite.getFrameCount()));
        sprite.setPosition(x, y);
        sprite.setLayer(layer);
        sprite.render(commands);
    }

    @Override
    public void close()
    {
        for (final Image image : images)
        {
            image.release();
        }
        group.release();
    }
}
