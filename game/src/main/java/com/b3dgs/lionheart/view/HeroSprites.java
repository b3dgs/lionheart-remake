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
 * Draws the hero and his sword trail from {@code hero/hero.json} and {@code hero/hero-trail.json}: the picture the
 * moves chose ({@code Hero.getPicture()}), in the colours of the sword level (the templates {@code sword-1} to
 * {@code sword-4} of both sheets, hero-fight.md "Sword levels"), mirrored when he looks left, moved by the shift of
 * {@code hero/frames.json}. It changes nothing of the play; call {@link #close()} at the end of the scene.
 */
public final class HeroSprites implements AutoCloseable
{
    /** Key of the sheet of the hero. */
    public static final ResourceKey SHEET = new ResourceKey("hero/hero.json");
    /** Key of the sheet of the sword trail. */
    public static final ResourceKey TRAIL = new ResourceKey("hero/hero-trail.json");
    /** Prefix of the templates of the sword levels. */
    public static final String SWORD = "sword-";
    /** Number of sword levels, each a template. */
    public static final int SWORDS = 4;
    /** No trail. */
    public static final int NO_TRAIL = -1;

    /** The table of the pictures. */
    private final HeroFrames frames;
    /** The body, by sword level from 1. */
    private final Sprite[] bodies = new Sprite[SWORDS];
    /** The trail, by sword level from 1. */
    private final Sprite[] trails = new Sprite[SWORDS];
    /** The images baked, released at the end. */
    private final Image[] baked = new Image[SWORDS * 2];

    /**
     * Load the sheets and bake the colours of each sword level.
     * 
     * @param resources The resources of the game.
     * @param cache The images of the scene.
     * @param group The sheets of the scene.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     */
    public HeroSprites(Resources resources, ImageCache cache, SheetGroup group)
    {
        super();

        frames = HeroFrames.load(resources);
        final SheetLoader loader = new SheetLoader(resources);
        final SpriteSheet body = group.has(SHEET) ? group.get(SHEET) : loader.load(group, SHEET);
        final SpriteSheet trail = group.has(TRAIL) ? group.get(TRAIL) : loader.load(group, TRAIL);
        for (int i = 0; i < SWORDS; i++)
        {
            final String template = SWORD + (i + 1);
            baked[i] = cache.bake(body.getImage(), ColorTransform.NONE.withMapping(body.getTemplate(template)));
            baked[SWORDS + i] = cache.bake(trail.getImage(),
                                           ColorTransform.NONE.withMapping(trail.getTemplate(template)));
            bodies[i] = new Sprite(body, baked[i]);
            trails[i] = new Sprite(trail, baked[SWORDS + i]);
        }
    }

    /**
     * Draw the hero.
     * 
     * @param commands The buffer of the view.
     * @param pivotX The place of the pivot of the picture in the view: two pixels right of the middle of his body.
     * @param feetY The line of his feet in the view, plus the sinking.
     * @param picture The picture, a cell of the sheet.
     * @param right {@code true} looking right, {@code false} mirrored.
     * @param sword The sword level, 1 to {@value #SWORDS}.
     * @param trail The picture of the trail, {@link #NO_TRAIL} for none.
     * @param layer The layer of the commands.
     */
    public void render(CommandBuffer commands,
                       double pivotX,
                       double feetY,
                       int picture,
                       boolean right,
                       int sword,
                       int trail,
                       int layer)
    {
        final int level = Math.clamp(sword, 1, SWORDS) - 1;
        final double x = (double) Math.round(right ? pivotX : pivotX + frames.getMirror(picture));
        final double y = (double) Math.round(feetY);
        draw(commands, bodies[level], picture, right, x, y, layer);
        if (trail != NO_TRAIL)
        {
            draw(commands, trails[level], trail, right, x, y, layer);
        }
    }

    /**
     * Draw a cell of a sheet at the pivot.
     * 
     * @param commands The buffer.
     * @param sprite The sprite of the sheet.
     * @param cell The cell.
     * @param right {@code true} looking right.
     * @param x The pivot, horizontal.
     * @param y The pivot, vertical.
     * @param layer The layer.
     */
    private static void draw(CommandBuffer commands,
                             Sprite sprite,
                             int cell,
                             boolean right,
                             double x,
                             double y,
                             int layer)
    {
        if (cell < 0 || cell >= sprite.getFrameCount())
        {
            return;
        }
        sprite.setFrame(cell);
        sprite.setScale(right ? 1.0 : -1.0, 1.0);
        sprite.setLayer(layer);
        sprite.render(commands, x, y);
    }

    @Override
    public void close()
    {
        for (final Image image : baked)
        {
            if (image != null && !image.isReleased())
            {
                image.release();
            }
        }
    }
}
