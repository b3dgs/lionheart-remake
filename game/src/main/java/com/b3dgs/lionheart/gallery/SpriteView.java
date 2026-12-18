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
package com.b3dgs.lionheart.gallery;

import java.util.List;

import com.b3dgs.lionengine.graphics.AnimatedSprite;
import com.b3dgs.lionengine.graphics.Animation;
import com.b3dgs.lionengine.graphics.AnimationLoop;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.SheetLoader;
import com.b3dgs.lionengine.graphics.Sprite;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * A sprite sheet with its animations: each one is played for a while, then the next, the name of the one played in
 * the label. A sheet without animation plays all its cells.
 */
final class SpriteView implements View
{
    /** Time each animation is played, in seconds. */
    static final double SHOWN = 2.0;
    /** Time of a cell of a sheet without animation, in seconds. */
    private static final double CELL = 0.2;
    /** The largest scale of the sprite. */
    private static final int MAX_SCALE = 4;

    /** Separator of the parts of the label. */
    private static final String SEPARATOR = " ";
    /** The sheets. */
    private final SheetGroup group;
    /** The sheet. */
    private final SpriteSheet sheet;
    /** The name of the file. */
    private final String name;
    /** The names of the animations, empty for a sheet without any. */
    private final List<String> animations;
    /** The sprite. */
    private final AnimatedSprite animated;
    /** The animation of a sheet without animation. */
    private final Animation cells;
    /** The place of the animation played. */
    private int played = -1;
    /** The time spent in the animation played, in seconds. */
    private double time;

    /**
     * Load the sheet.
     * 
     * @param canvas The canvas of the gallery.
     * @param key The key of the sheet file.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the sheet or its picture cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the sheet is refused.
     */
    SpriteView(Canvas canvas, ResourceKey key)
    {
        super();

        group = new SheetGroup(canvas.cache());
        final SpriteSheet loaded;
        boolean done = false;
        try
        {
            loaded = new SheetLoader(canvas.resources()).load(group, key);
            done = true;
        }
        finally
        {
            if (!done)
            {
                group.release();
            }
        }
        sheet = loaded;
        name = key.path();
        animations = sheet.getAnimationNames();
        animated = new AnimatedSprite(new Sprite(sheet));
        animated.getSprite().setLayer(Canvas.LAYER_SPRITES);
        final int[] all = new int[sheet.getCellCount()];
        for (int i = 0; i < all.length; i++)
        {
            all[i] = i;
        }
        cells = new Animation(all, CELL, AnimationLoop.LOOP);
        next();
    }

    /**
     * Get the width of a cell of the sheet.
     * 
     * @return The width, in pixels.
     */
    int getCellWidth()
    {
        return sheet.getCellWidth();
    }

    /**
     * Get the names of the animations.
     * 
     * @return The names, in the order of the file.
     */
    List<String> getAnimations()
    {
        return animations;
    }

    /**
     * Get the name of the animation played.
     * 
     * @return The name, empty for a sheet without animation.
     */
    String getPlayed()
    {
        return animations.isEmpty() ? "" : animations.get(played);
    }

    /**
     * Get the cell shown.
     * 
     * @return The index of the cell.
     */
    int getFrame()
    {
        return animated.getSprite().getFrame();
    }

    /**
     * Play the next animation.
     */
    private void next()
    {
        time = 0.0;
        if (animations.isEmpty())
        {
            played = 0;
            animated.play(cells);
        }
        else
        {
            played = (played + 1) % animations.size();
            animated.play(sheet.getAnimation(animations.get(played)));
        }
    }

    /**
     * Draw the sprite with its cell centered on a place.
     * 
     * @param canvas The canvas.
     * @param x The horizontal center, in pixels.
     * @param y The vertical center, in pixels, y down.
     * @param scale The scale, whole.
     */
    void renderAt(Canvas canvas, double x, double y, int scale)
    {
        final Sprite sprite = animated.getSprite();
        sprite.setScale(scale, scale);
        sprite.setPosition(x + (sheet.getPivotX() - sheet.getCellWidth() / 2.0) * scale,
                           y + (sheet.getPivotY() - sheet.getCellHeight() / 2.0) * scale);
        animated.render(canvas.frame());
    }

    @Override
    public String label()
    {
        final String label;
        if (animations.isEmpty())
        {
            label = name;
        }
        else
        {
            label = name + SEPARATOR + getPlayed() + SEPARATOR + (played + 1) + "/" + animations.size();
        }
        return label;
    }

    @Override
    public void update(double stepSeconds)
    {
        animated.update(stepSeconds);
        time += stepSeconds;
        if (time >= SHOWN && animations.size() > 1)
        {
            next();
        }
    }

    @Override
    public void render(Canvas canvas)
    {
        final int fit = Math.max(1, canvas.size().height() / 2 / Math.max(1, sheet.getCellHeight()));
        renderAt(canvas, canvas.size().width() / 2.0, canvas.size().height() / 2.0, Math.min(MAX_SCALE, fit));
    }

    @Override
    public void close()
    {
        group.release();
    }
}
