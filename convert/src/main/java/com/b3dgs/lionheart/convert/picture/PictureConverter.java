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

import java.nio.file.Path;

import com.b3dgs.lionheart.convert.Converter;
import com.b3dgs.lionheart.convert.Output;

/**
 * The converter {@value #NAME}: the pictures of the original to sprite sheets of the actors and the hero, the panel,
 * the fonts and the pictures of the loading. A skeleton that converts nothing yet, registered in the command line for
 * batch G03 to fill.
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
    public void convert(Path original, Output output)
    {
        // Nothing converted yet: batch G03.
    }
}
