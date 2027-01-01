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
package com.b3dgs.lionheart.editor.scenery;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import java.util.TreeSet;

import javax.imageio.ImageIO;
import javax.swing.Icon;
import javax.swing.ImageIcon;

import com.b3dgs.lionengine.editor.ProjectPaths;
import com.b3dgs.lionengine.editor.inspector.InspectorModel;
import com.b3dgs.lionengine.resources.FileProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * The pictures a theme can use: those of its folder, with their thumbnails.
 */
final class ThemePictures
{
    /** End of the name of a picture. */
    private static final String PNG = ".png";
    /** Shift of the alpha. */
    private static final int ALPHA = 24;

    /** The document. */
    private final InspectorModel model;
    /** The key of the document. */
    private final ResourceKey key;
    /** The pictures read, {@code null} for one that cannot be. */
    private final Map<String, BufferedImage> read = new HashMap<>();

    /**
     * Create the pictures of a theme.
     * 
     * @param model The document.
     */
    ThemePictures(InspectorModel model)
    {
        super();
        this.model = model;
        final String path = '/' + model.getFile().getPath().replace(File.separatorChar, '/');
        key = getKeys().stream()
                       .filter(one -> path.endsWith('/' + one))
                       .max(Comparator.comparingInt(String::length))
                       .map(ResourceKey::new)
                       .orElseGet(() -> new ResourceKey(model.getFile().getName()));
    }

    /**
     * Get the keys of the files of the project.
     * 
     * @return The keys, none if its folder cannot be read.
     */
    List<String> getKeys()
    {
        try
        {
            return model.getResourceKeys();
        }
        catch (final IOException exception)
        {
            System.getLogger(ThemePictures.class.getName())
                  .log(System.Logger.Level.WARNING, "Files not listed", exception);
            return List.of();
        }
    }

    /**
     * Get the stages the theme can be shown in.
     * 
     * @return The stages.
     */
    ThemeStages getStages()
    {
        final String path = model.getFile().getAbsolutePath();
        final File data = new File(path.substring(0, Math.max(1, path.length() - key.path().length() - 1)));
        return new ThemeStages(new Resources(new FileProvider(data)), getKeys(), key);
    }

    /**
     * Get the key of the theme file.
     * 
     * @return The key.
     */
    ResourceKey getKey()
    {
        return key;
    }

    /**
     * Get the file of the theme.
     * 
     * @return The file.
     */
    File getFile()
    {
        return model.getFile();
    }

    /**
     * Get the pictures in the folder of the theme.
     * 
     * @return Their names, in order.
     */
    List<String> getNames()
    {
        final File folder = model.getFile().getAbsoluteFile().getParentFile();
        final String[] names = folder == null ? null : folder.list((parent, name) -> name.endsWith(PNG));
        final List<String> sorted = new ArrayList<>(names == null ? List.of() : Arrays.asList(names));
        sorted.sort(null);
        return sorted;
    }

    /**
     * Get the keys of the pictures in the folder of the theme and of the light of the game.
     * 
     * @return The keys.
     */
    List<String> getLights()
    {
        final String folder = key.path().substring(0, key.path().lastIndexOf('/') + 1);
        final List<String> lights = new ArrayList<>();
        lights.add("panel/moon.png");
        getNames().forEach(name -> lights.add(folder + name));
        return lights;
    }

    /**
     * Get a picture.
     * 
     * @param name Its name in the folder of the theme, or its key.
     * @return The picture, {@code null} if it cannot be read.
     */
    BufferedImage get(String name)
    {
        return read.computeIfAbsent(name, this::load);
    }

    /**
     * Read a picture.
     * 
     * @param name Its name in the folder of the theme, or its key.
     * @return The picture, {@code null} if it cannot be read.
     */
    private BufferedImage load(String name)
    {
        final File beside = new File(model.getFile().getParentFile(), name);
        BufferedImage picture = null;
        try
        {
            final File file = beside.isFile() ? beside
                                              : new File(ProjectPaths.getResourceFolder(model.getFile(), key), name);
            picture = ImageIO.read(file);
        }
        catch (final IOException exception)
        {
            System.getLogger(ThemePictures.class.getName()).log(System.Logger.Level.DEBUG, name, exception);
        }
        return picture;
    }

    /**
     * Get the thumbnail of a picture.
     * 
     * @param name Its name in the folder of the theme, or its key.
     * @param width The largest width.
     * @param height The largest height.
     * @return The thumbnail, empty for a picture that cannot be read.
     */
    Icon getSample(String name, int width, int height)
    {
        final BufferedImage reduced = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        final BufferedImage picture = name.isEmpty() ? null : get(name);
        if (picture != null)
        {
            final double scale = Math.min(1.0,
                                          Math.min(width / (double) picture.getWidth(),
                                                   height / (double) picture.getHeight()));
            final int wide = Math.max(1, (int) Math.round(picture.getWidth() * scale));
            final int high = Math.max(1, (int) Math.round(picture.getHeight() * scale));
            final Graphics2D g = reduced.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(picture, (width - wide) / 2, (height - high) / 2, wide, high, null);
            g.dispose();
        }
        return new ImageIcon(reduced);
    }

    /**
     * Get the colours of a picture, the transparent pixels left out.
     * 
     * @param name Its name in the folder of the theme.
     * @param most The most colours.
     * @return The colours from the lightest, {@code 0xRRGGBB}, none for a picture of more colours.
     */
    List<Integer> getColors(String name, int most)
    {
        final NavigableSet<Integer> colors = new TreeSet<>(Comparator.reverseOrder());
        final BufferedImage picture = get(name);
        for (int y = 0; picture != null && y < picture.getHeight() && colors.size() <= most; y++)
        {
            for (int x = 0; x < picture.getWidth(); x++)
            {
                final int pixel = picture.getRGB(x, y);
                if (pixel >>> ALPHA != 0)
                {
                    colors.add(Integer.valueOf(pixel & CopperSteps.RGB));
                }
            }
        }
        return colors.size() > most ? List.of() : List.copyOf(colors);
    }
}
