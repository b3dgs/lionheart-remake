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

import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.Sprite;
import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * A picture, in the middle of the frame, at its size or reduced to fit.
 */
final class PictureView implements View
{
    /** The picture. */
    private final Image image;
    /** The sprite of the picture. */
    private final Sprite sprite;
    /** The label. */
    private final String label;

    /**
     * Load the picture.
     * 
     * @param canvas The canvas of the gallery.
     * @param key The key of the picture.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the picture cannot be read.
     * @throws com.b3dgs.lionengine.graphics.ImageDecodingException If the picture cannot be decoded.
     */
    PictureView(Canvas canvas, ResourceKey key)
    {
        super();

        image = canvas.cache().load(key);
        sprite = new Sprite(image);
        final double fit = Math.min(1.0,
                                    Math.min((double) canvas.size().width() / image.getWidth(),
                                             (double) canvas.size().height() / image.getHeight()));
        sprite.setScale(fit, fit);
        sprite.setPosition(canvas.size().width() / 2.0, canvas.size().height() / 2.0);
        label = key.path() + " " + image.getWidth() + "x" + image.getHeight();
    }

    /**
     * Get the picture.
     * 
     * @return The picture.
     */
    Image getImage()
    {
        return image;
    }

    @Override
    public String label()
    {
        return label;
    }

    @Override
    public void update(double stepSeconds)
    {
        // A picture does not move.
    }

    @Override
    public void render(Canvas canvas)
    {
        sprite.render(canvas.frame());
    }

    @Override
    public void close()
    {
        image.release();
    }
}
