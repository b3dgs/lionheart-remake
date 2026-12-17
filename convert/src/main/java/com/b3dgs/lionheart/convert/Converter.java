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
package com.b3dgs.lionheart.convert;

import java.io.IOException;
import java.nio.file.Path;

/**
 * A converter of the original material: it reads {@code original/} and writes the whole of its output through an
 * {@link Output}, every file each time, the same bytes for the same input (no date, no order of a hash, no
 * randomness). It writes the {@code provenance.json} of each folder it fills, and never an override file: those are
 * written by hand next to the converted files (docs/decisions/0008-converted-files.md).
 */
public interface Converter
{
    /**
     * Get the name of the converter on the command line, one of
     * {@link com.b3dgs.lionheart.gallery.Contents#CONVERTERS}.
     * 
     * @return The name.
     */
    String getName();

    /**
     * Convert the original material.
     * 
     * @param original The folder of the original material, read only.
     * @param output The output, under the resources of the game.
     * @throws IOException If the original cannot be read or a file cannot be written.
     */
    void convert(Path original, Output output) throws IOException;
}
