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
package com.b3dgs.lionheart.convert.cinematic;

import java.io.IOException;
import java.nio.file.Path;

import com.b3dgs.lionheart.convert.Converter;
import com.b3dgs.lionheart.convert.Output;

/**
 * The converter {@value #NAME}: the pictures of the intro ({@link CinematicPictures#INTRO}, folder
 * {@code cinematics/intro/}).
 */
public final class CinematicConverter implements Converter
{
    /** Name of the converter. */
    public static final String NAME = "cinematic";

    /**
     * Create the converter.
     */
    public CinematicConverter()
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
        CinematicPictures.convert(original, output, CinematicPictures.INTRO);
    }
}
