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
import java.util.stream.IntStream;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.Provenance;

/**
 * The small graphics of the original ({@code original/sprites}) to the folder {@code panel/}: the pictures of the
 * panel (hearts of the energy, digits of the lives and of the crystals, the crystal, the amulet, the face of the
 * hero), the sword of the option of the remake ({@link SwordPicture}), and the other small ones (moon, disks of the
 * loading, waves of the water). Each picture keeps its indexes;
 * one of several cells of the same size comes with a sheet file ({@code lionengine.sheet}) with the same name. A
 * sprite of the panel takes the colour registers of the panel (docs/reference/specs/hud-text.md, "The panel sprites"):
 * its index 0 is transparent, as for a hardware sprite, and index v has the colour of the register of its sprite plus
 * v. The other pictures keep their own palette.
 */
public final class PanelPictures
{
    /** Folder of the files. */
    public static final String FOLDER = "panel";
    /** The waves of the water, one under the other: the view reads the picture itself, as that of a theme. */
    private static final String WAVES = "waves";
    /**
     * Pictures: file of the original, name written, width of a cell, height of a cell, or 0 for a single picture,
     * colour register of the index 0 of a sprite of the panel, or -1 to keep the palette of the file, number of
     * colours.
     */
    private static final String[] PICTURES =
    {
        "hearts;hearts;8;8;16;4", "digits;digits;8;16;28;4", "thalion;crystal-icon;0;0;20;4", "amulet;amulet;0;0;20;4",
        "face;face;0;0;16;16", "moon;moon;0;0;-1;0", "loading_disk;loading-disk;16;16;-1;0",
        "insert_disk;insert-disk;16;16;-1;0", "waves;waves;32;16;-1;0",
    };
    /** First colour register of the panel palette. */
    private static final int FIRST_REGISTER = 16;
    /**
     * Panel palette, colour registers 16 to 31 (docs/reference/specs/hud-text.md, "The panel sprites"): {@code $444
     * $600 $211 $f00 $667 $447 $000 $bbb $ec0 $520 $844 $ccc $a60 $000 $888 $ccc}.
     */
    private static final int[] PANEL_PALETTE =
    {
        0x444444, 0x660000, 0x221111, 0xFF0000, 0x666677, 0x444477, 0x000000, 0xBBBBBB, 0xEECC00, 0x552200, 0x884444,
        0xCCCCCC, 0xAA6600, 0x000000, 0x888888, 0xCCCCCC,
    };
    /** Separator of a path. */
    private static final String SLASH = "/";
    /** Extension of the pictures. */
    private static final String PNG = ".png";
    /** Extension of the sheets. */
    private static final String JSON = ".json";
    /** Folder of the small graphics in the original material. */
    private static final String SPRITES = "sprites";
    /** Index of the field of the name. */
    private static final int NAME = 1;
    /** Index of the field of the width of a cell. */
    private static final int WIDTH = 2;
    /** Index of the field of the height of a cell. */
    private static final int HEIGHT = 3;
    /** Index of the field of the colour register of the index 0. */
    private static final int REGISTER = 4;
    /** Index of the field of the number of colours. */
    private static final int COLORS = 5;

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
            final IndexedPicture read = IndexedPicture.read(original.resolve(SPRITES + SLASH + fields[0] + PNG));
            final IndexedPicture source = sprite(read,
                                                 Integer.parseInt(fields[REGISTER]),
                                                 Integer.parseInt(fields[COLORS]));
            final String file = fields[NAME] + PNG;
            final int width = Integer.parseInt(fields[WIDTH]);
            final int height = Integer.parseInt(fields[HEIGHT]);
            final IndexedPicture written = width == 0 || WAVES.equals(fields[NAME])
                ? source : arrange(source, width, height);
            output.write(FOLDER + SLASH + file, written.toPng());
            names.add(file);
            if (width > 0)
            {
                final String sheet = fields[NAME] + JSON;
                output.write(FOLDER + SLASH + sheet, sheet(file, written, width, height, SPRITES));
                names.add(sheet);
            }
        }
        final IndexedPicture sword = arrange(SwordPicture.create(original), SwordPicture.WIDTH, SwordPicture.HEIGHT);
        output.write(FOLDER + SLASH + SwordPicture.NAME + PNG, sword.toPng());
        names.add(SwordPicture.NAME + PNG);
        output.write(FOLDER + SLASH + SwordPicture.NAME + JSON,
                     sheet(SwordPicture.NAME + PNG,
                           sword,
                           SwordPicture.WIDTH,
                           SwordPicture.HEIGHT,
                           SwordPicture.SOURCE));
        names.add(SwordPicture.NAME + JSON);
        output.write(FOLDER + SLASH + "provenance.json", Provenance.bytes(names, Provenance.Origin.ORIGINAL));
    }

    /**
     * Arrange the cells of a picture by {@link SheetGrid}.
     * 
     * @param source The picture, every cell with a picture.
     * @param width The width of a cell.
     * @param height The height of a cell.
     * @return The picture of the sheet.
     */
    private static IndexedPicture arrange(IndexedPicture source, int width, int height)
    {
        final int count = source.getWidth() / width * (source.getHeight() / height);
        return SheetGrid.of(count, width, height)
                        .arrange(source, width, height, IntStream.range(0, count).toArray());
    }

    /**
     * Give a sprite of the panel the colours of its registers, its index 0 transparent.
     * 
     * @param source The picture as read.
     * @param register The colour register of the index 0, or -1 to keep the picture as read.
     * @param colors The number of colours of the sprite.
     * @return The picture, same indexes.
     * @throws IOException If an index is beyond the colours of the sprite.
     */
    static IndexedPicture sprite(IndexedPicture source, int register, int colors) throws IOException
    {
        if (register < 0)
        {
            return source;
        }
        final int[] palette = new int[colors];
        System.arraycopy(PANEL_PALETTE, register - FIRST_REGISTER, palette, 0, colors);
        final IndexedPicture sprite = new IndexedPicture(source.getWidth(), source.getHeight(), palette, 0);
        for (int y = 0; y < source.getHeight(); y++)
        {
            for (int x = 0; x < source.getWidth(); x++)
            {
                final int index = source.get(x, y);
                if (index >= colors)
                {
                    throw new IOException("Index " + index + " beyond the " + colors + " colours of a sprite");
                }
                sprite.set(x, y, index);
            }
        }
        return sprite;
    }

    /**
     * Write the sheet of a picture cut in cells.
     * 
     * @param image The name of the image.
     * @param source The picture.
     * @param width The width of a cell.
     * @param height The height of a cell.
     * @param from The file or the folder of the original material it comes from.
     * @return The bytes.
     */
    private static byte[] sheet(String image, IndexedPicture source, int width, int height, String from)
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
        writer.name("comment").value("Converted from original/" + from + ", never edited");
        writer.endObject();
        return writer.toBytes();
    }
}
