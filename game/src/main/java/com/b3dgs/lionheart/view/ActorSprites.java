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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.composition.ViewFrame;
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
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.core.Scale;

/**
 * Draws the actors of a play in the order of objects.md ("Draw order"), each the cell of its sheet that its animation
 * shows, its top left corner at its place moved by the offset of its frame, as a white silhouette while it flashes
 * (requirement V6). An actor with a clip line ({@link Actor#getClip()}) shows only the lines of its picture above
 * it. It changes nothing of the play; call {@link #close()} at the end of the scene.
 */
public final class ActorSprites implements AutoCloseable
{
    /** Colour of the silhouette of a flash. */
    public static final int FLASH = 0xFFFFFF;

    /** The actors. */
    private final Actors actors;
    /** The images of the scene. */
    private final ImageCache cache;
    /** The sheets of the scene. */
    private final SheetGroup group;
    /** Reads the sheets. */
    private final SheetLoader loader;
    /** The sprite of each sheet. */
    private final Map<ResourceKey, Sprite> sprites = new HashMap<>();
    /** The silhouette of each sheet. */
    private final Map<ResourceKey, Sprite> flashes = new HashMap<>();
    /** The images baked, released at the end. */
    private final List<Image> baked = new ArrayList<>();
    /** The actors to draw, grown when needed. */
    private long[] drawn = new long[0];

    /**
     * Load the sheets of the kinds of the stage.
     * 
     * @param resources The resources of the game.
     * @param cache The images of the scene.
     * @param group The sheets of the scene.
     * @param actors The actors of the play.
     * @param roles The roles of the stage whose sheets are loaded at once.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a sheet cannot be read.
     */
    public ActorSprites(Resources resources, ImageCache cache, SheetGroup group, Actors actors, List<String> roles)
    {
        super();

        this.actors = actors;
        this.cache = cache;
        this.group = group;
        loader = new SheetLoader(resources);
        final ActorSet set = actors.getSet();
        for (final ActorKind kind : set.getEnemies().values())
        {
            getSprite(kind.getSheet().key());
        }
        for (final String role : roles)
        {
            final ActorKind kind = set.getRole(role);
            if (kind != null)
            {
                getSprite(kind.getSheet().key());
            }
        }
    }

    /**
     * Get the sprite of a sheet, loaded the first time with its silhouette.
     * 
     * @param key The key of the sheet.
     * @return The sprite.
     */
    private Sprite getSprite(ResourceKey key)
    {
        Sprite sprite = sprites.get(key);
        if (sprite == null)
        {
            final SpriteSheet sheet = group.has(key) ? group.get(key) : loader.load(group, key);
            sprite = new Sprite(sheet);
            final Image flash = cache.bake(sheet.getImage(), ColorTransform.NONE.withMask(FLASH, 1.0));
            baked.add(flash);
            sprites.put(key, sprite);
            flashes.put(key, new Sprite(sheet, flash));
        }
        return sprite;
    }

    /**
     * Draw the actors seen in a view.
     * 
     * @param commands The buffer of the view.
     * @param frame The frame of the view.
     * @param view The view of the player.
     * @param layer The layer of the commands.
     */
    public void render(CommandBuffer commands, ViewFrame frame, PlayerView view, int layer)
    {
        if (drawn.length < actors.getCount())
        {
            drawn = new long[actors.getCount() * 2];
        }
        final int count = actors.copyDrawn(drawn);
        final double alpha = frame.getAlpha();
        for (int i = 0; i < count; i++)
        {
            final long id = drawn[i];
            final Actor actor = actors.get(id);
            final int cell = actor.getAnimation().getFrame();
            final ActorKind kind = actor.getKind();
            if (cell < 0 || kind == null)
            {
                continue;
            }
            final ResourceKey key = kind.getSheet().key();
            final Sprite sprite = actor.isFlashShown() ? flashes.get(key) : getSprite(key);
            final Sprite shown = sprite == null ? getSprite(key) : sprite;
            if (cell < shown.getFrameCount())
            {
                final Transformable place = actors.getTransformable(id);
                final double x = view.getScreenX(place, alpha) + Scale.toPixels(actor.getOffsetX());
                final double y = view.getScreenY(place, alpha) - Scale.toPixels(actor.getOffsetY());
                final long left = Math.round(x);
                final long top = Math.round(y);
                final double clip = actor.getClip();
                if (Double.isInfinite(clip))
                {
                    shown.setFrame(cell);
                    shown.setLayer(layer);
                    shown.render(commands, (double) left, (double) top);
                }
                else
                {
                    final long line = Math.round(view.getScreenY(clip, alpha));
                    final SpriteSheet sheet = group.get(key);
                    final int rows = getShownRows(top, line, sheet.getCellHeight(cell));
                    renderClipped(commands, shown, sheet, cell, layer, left, top, rows);
                }
            }
        }
    }

    /**
     * Get the number of lines of a picture shown above a clip line.
     * 
     * @param top The top of the picture, pixels from the top of the view.
     * @param line The clip line, pixels from the top of the view: the first line not shown.
     * @param height The height of the picture, pixels.
     * @return The lines shown from its top, 0 to its height.
     */
    static int getShownRows(long top, long line, int height)
    {
        return (int) Math.max(0L, Math.min(height, line - top));
    }

    /**
     * Draw the top lines of a cell of a sheet, its top left corner at a place: the sheets of the actors have their
     * pivot at the top left corner of a cell, the place of the original.
     * 
     * @param commands The buffer of the view.
     * @param shown The sprite of the sheet, its picture or its silhouette.
     * @param sheet The sheet.
     * @param cell The cell.
     * @param layer The layer of the commands.
     * @param left The left, pixels.
     * @param top The top, pixels.
     * @param rows The lines shown from the top of the cell.
     */
    private static void renderClipped(CommandBuffer commands,
                                      Sprite shown,
                                      SpriteSheet sheet,
                                      int cell,
                                      int layer,
                                      long left,
                                      long top,
                                      int rows)
    {
        if (rows == sheet.getCellHeight(cell))
        {
            shown.setFrame(cell);
            shown.setLayer(layer);
            shown.render(commands, (double) left, (double) top);
        }
        else if (rows > 0)
        {
            final Image image = shown.getImage();
            commands.add(image.getTexture(),
                         image.getTextureX() + sheet.getCellX(cell),
                         image.getTextureY() + sheet.getCellY(cell),
                         sheet.getCellWidth(cell),
                         rows)
                    .pivot(0.0F, 0.0F)
                    .position((float) left, (float) top)
                    .layer(layer);
        }
    }

    @Override
    public void close()
    {
        for (final Image image : baked)
        {
            if (!image.isReleased())
            {
                image.release();
            }
        }
        baked.clear();
    }
}
