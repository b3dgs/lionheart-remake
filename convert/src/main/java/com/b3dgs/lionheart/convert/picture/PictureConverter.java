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
package com.b3dgs.lionheart.convert.picture;

import java.io.IOException;
import java.nio.file.Path;

import com.b3dgs.lionheart.convert.Converter;
import com.b3dgs.lionheart.convert.Output;

/**
 * The converter {@value #NAME}: the pictures of the original. It calls one class for each kind of picture, which
 * writes its own folder of the resources:
 * 
 * <ul>
 * <li>{@link HeroPictures}: {@code hero/}, the sheets of the hero, its strokes and trails;</li>
 * <li>{@link PanelPictures}: {@code panel/}, the pictures of the panel and the other small graphics;</li>
 * <li>{@link Fonts}: {@code panel/fonts/}, the fonts;</li>
 * <li>{@link ActorPictures}: {@code worlds/world-<n>/sprites/}, the sheets of the actors.</li>
 * </ul>
 * 
 * <p>
 * The pictures of the loading and the parallax layers come with their own class here.
 * </p>
 */
public final class PictureConverter implements Converter
{
    /** Name of the converter. */
    public static final String NAME = "picture";

    /**
     * Create the converter.
     */
    public PictureConverter()
    {
        super();
    }

    @Override
    public String getName()
    {
        return NAME;
    }

    @Override
    public void convert(Path original, Output output) throws IOException
    {
        new HeroPictures().convert(original, output);
        new PanelPictures().convert(original, output);
        new Fonts().convert(original, output);
        new ActorPictures().convert(original, output);
    }
}
