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
package com.b3dgs.lionheart.editor.object;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.IntStream;

import javax.imageio.ImageIO;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.graphics.Animation;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.ActorSheet;
import com.b3dgs.lionheart.actor.ActorTypeFile;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.editor.ActorFrame;

/**
 * The picture that stands for each object in the editor: a cell of its own sprite sheet, without the empty space
 * around. The cell is the fullest one of the animation the editor draws the object with ({@link ActorFrame}), so a
 * creature is shown out of the ground and with its wings open; the fullest one of the sheet when that animation shows
 * nothing. Each sheet is read once.
 */
public final class SheetPictures
{
    /** The most bytes of a picture. */
    private static final int LIMIT = 1 << 24;
    /** Message of a sheet without picture. */
    private static final String NONE = "No picture of ";
    /** The log. */
    private static final Logger LOG = Logger.getLogger(SheetPictures.class.getName());

    /**
     * Get the picture of a sheet.
     * 
     * @param resources The resources.
     * @param key The key of the sheet file.
     * @return The picture, {@code null} if the sheet is missing, not valid, or has no pixel.
     */
    private static Picture read(Resources resources, ResourceKey key)
    {
        Picture picture = null;
        try
        {
            if (resources.exists(key))
            {
                final ActorSheet sheet = ActorSheet.load(resources, key);
                final Configuration file = new Configuration(DataFiles.read(resources, key).asObject());
                final byte[] bytes = resources.readBytes(new ResourceKey(file.getString("image")), LIMIT);
                final BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
                final SheetCells cells = new SheetCells(image,
                                              file.getInt("cellWidth"),
                                              file.getInt("cellHeight"),
                                              file.getInt("columns"));
                picture = choose(cells, sheet, file.getInt("rows"));
            }
        }
        catch (final IOException | DefinitionException | ResourceException exception)
        {
            LOG.log(Level.FINE, exception, () -> NONE + key);
        }
        return picture;
    }

    /**
     * Choose the picture of a sheet.
     * 
     * @param cells The cells.
     * @param sheet The sheet.
     * @param rows The rows of the sheet.
     * @return The picture, {@code null} if the sheet has no pixel.
     */
    private static Picture choose(SheetCells cells, ActorSheet sheet, int rows)
    {
        final ActorFrame frame = ActorFrame.choose(sheet);
        int best = -1;
        if (frame != null)
        {
            final Animation animation = sheet.animations().get(frame.sprite().animation());
            best = cells.getFullest(IntStream.range(0, animation.getFrameCount())
                                             .map(animation::getFrame)
                                             .boxed()
                                             .toList());
        }
        if (best < 0)
        {
            best = cells.getFullest(IntStream.range(0, rows * cells.columns()).boxed().toList());
        }
        return best < 0 ? null : new Picture(best, cells.cut(best));
    }

    /** The resources. */
    private final Resources resources;
    /** The pictures, by sheet; empty for a sheet without picture. */
    private final Map<ResourceKey, Optional<Picture>> pictures = new HashMap<>();

    /**
     * Create the pictures of resources.
     * 
     * @param resources The resources.
     */
    public SheetPictures(Resources resources)
    {
        super();
        this.resources = resources;
    }

    /**
     * Get the picture of a sheet.
     * 
     * @param key The key of the sheet file.
     * @return The picture, {@code null} if the sheet is missing, not valid, or has no pixel.
     */
    public synchronized Picture get(ResourceKey key)
    {
        return pictures.computeIfAbsent(key, sheet -> Optional.ofNullable(read(resources, sheet))).orElse(null);
    }

    /**
     * Get the picture of a type file.
     * 
     * @param type The key of the actor type file.
     * @return The picture, {@code null} without one.
     */
    public Picture getOfType(ResourceKey type)
    {
        Picture picture = null;
        try
        {
            picture = resources.exists(type) ? get(ActorTypeFile.load(resources, type).sheet()) : null;
        }
        catch (final DefinitionException | ResourceException exception)
        {
            LOG.log(Level.FINE, exception, () -> NONE + type);
        }
        return picture;
    }

    /**
     * Get the sprite drawn for a type file.
     * 
     * @param type The key of the actor type file.
     * @return The frame, {@code null} without one.
     */
    public ActorFrame getFrame(ResourceKey type)
    {
        ActorFrame frame = null;
        try
        {
            frame = ActorFrame.load(resources, type);
        }
        catch (final DefinitionException | ResourceException exception)
        {
            LOG.log(Level.FINE, exception, () -> "No frame of " + type);
        }
        return frame;
    }

    /**
     * The picture of a sheet.
     * 
     * @param cell The cell of the sheet, from 0.
     * @param image The cell without the empty space around.
     */
    public record Picture(int cell, BufferedImage image)
    {
        // Data only.
    }
}
