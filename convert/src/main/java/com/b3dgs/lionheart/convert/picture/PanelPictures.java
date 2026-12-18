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
import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.Output;

/**
 * The small graphics of the original ({@code original/sprites}) to the folder {@code panel/}: the pictures of the
 * panel (hearts of the energy, digits of the lives and of the crystals, the crystal, the amulet, the face of the
 * hero), and the other small ones (moon, disks of the loading, waves of the water). Each picture keeps its indexes and
 * its own palette; one of several cells of the same size comes with a sheet file ({@code lionengine.sheet}) with the
 * same name.
 */
public final class PanelPictures
{
    /** Folder of the files. */
    public static final String FOLDER = "panel";
    /** Pictures: file of the original, name written, width of a cell, height of a cell, or 0 for a single picture. */
    private static final String[] PICTURES =
    {
        "hearts;hearts;8;8", "digits;digits;8;16", "thalion;crystal-icon;0;0", "amulet;amulet;0;0", "face;face;0;0",
        "moon;moon;0;0", "loading_disk;loading-disk;16;16", "insert_disk;insert-disk;16;16", "waves;waves;32;16",
    };
    /** Separator of a path. */
    private static final String SLASH = "/";
    /** Extension of the pictures. */
    private static final String PNG = ".png";
    /** Index of the field of the name. */
    private static final int NAME = 1;
    /** Index of the field of the width of a cell. */
    private static final int WIDTH = 2;
    /** Index of the field of the height of a cell. */
    private static final int HEIGHT = 3;

    /**
     * Create the helper, never used.
     */
    private PanelPictures()
    {
        super();
    }

    /**
     * Convert the small graphics.
     * 
     * @param original The folder {@code original}.
     * @param output The output.
     * @throws IOException If a file cannot be read or written.
     */
    public static void convert(Path original, Output output) throws IOException
    {
        final List<String> names = new ArrayList<>();
        for (final String picture : PICTURES)
        {
            final String[] fields = picture.split(";");
            final IndexedPicture source = IndexedPicture.read(original.resolve("sprites" + SLASH + fields[0] + PNG));
            final String file = fields[NAME] + PNG;
            output.write(FOLDER + SLASH + file, source.toPng());
            names.add(file);
            final int width = Integer.parseInt(fields[WIDTH]);
            final int height = Integer.parseInt(fields[HEIGHT]);
            if (width > 0)
            {
                final String sheet = fields[NAME] + ".json";
                output.write(FOLDER + SLASH + sheet, sheet(file, source, width, height));
                names.add(sheet);
            }
        }
        output.write(FOLDER + SLASH + "provenance.json", Provenance.bytes(names));
    }

    /**
     * Write the sheet of a picture cut in cells.
     * 
     * @param image The name of the image.
     * @param source The picture.
     * @param width The width of a cell.
     * @param height The height of a cell.
     * @return The bytes.
     */
    private static byte[] sheet(String image, IndexedPicture source, int width, int height)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name("format").value("lionengine.sheet");
        writer.name("version").value(1);
        writer.name("image").value(SheetImages.key(FOLDER, image));
        writer.name("cellWidth").value(width);
        writer.name("cellHeight").value(height);
        writer.name("columns").value(source.getWidth() / width);
        writer.name("rows").value(source.getHeight() / height);
        writer.name("comment").value("Converted from original/sprites, never edited");
        writer.endObject();
        return writer.toBytes();
    }
}
