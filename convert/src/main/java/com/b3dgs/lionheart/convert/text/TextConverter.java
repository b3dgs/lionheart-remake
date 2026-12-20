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
package com.b3dgs.lionheart.convert.text;

import java.io.IOException;
import java.nio.file.Path;

import com.b3dgs.lionheart.convert.Converter;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.menu.MenuPictures;

/**
 * The converter {@value #NAME}: it writes no text. The strings files of the game (six languages) are made by hand,
 * with the wording of the texts of the original for English, the translations of the old remake and the owner's list
 * of translations to review; {@code TextConverterTest} checks the English strings against {@code texts.tsv}. It
 * writes the pictures of the menu screens ({@link MenuPictures}, folder {@code menu/}), whose texts it carries: the
 * names of the converters are those of the gallery ({@code Contents.CONVERTERS}), which has no name of its own for
 * them yet.
 */
public final class TextConverter implements Converter
{
    /** Name of the converter. */
    public static final String NAME = "text";

    /**
     * Create the converter.
     */
    public TextConverter()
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
        MenuPictures.convert(original, output);
    }
}
