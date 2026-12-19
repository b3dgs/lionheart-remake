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
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.b3dgs.lionengine.JsonWriter;

/**
 * A sheet of sprites of an actor, before and after it is named: the picture, its cells and the animations.
 * 
 * @param folder The folder of the files under the resources.
 * @param name The name of the files, or an empty text while the sheet is not named.
 * @param picture The picture, the cells in a grid.
 * @param cellWidth The width of a cell.
 * @param cellHeight The height of a cell.
 * @param columns The number of columns.
 * @param cells The picture of each cell, by {@link ActorAnimations#key(int, int)}, in cell order.
 * @param animations The animations, by name.
 * @param templates The colours of the other stages that use the set, by stage then by colour of the sheet.
 * @param served The actors that use the sheet, as {@code set/enemy (type n)}.
 */
record ActorSheet(String folder,
                  String name,
                  IndexedPicture picture,
                  int cellWidth,
                  int cellHeight,
                  int columns,
                  List<Integer> cells,
                  Map<String, ActorAnimations.Animation> animations,
                  Map<String, Map<Integer, Integer>> templates,
                  List<String> served)
{
    /** Member of the animations. */
    private static final String ANIMATIONS_NODE = "animations";
    /** Duration of a step of the original in seconds is 1 / this. */
    private static final double STEPS = 50.0;
    /** Scale of a hexadecimal digit. */
    private static final int HEX = 16;
    /** Digits of a colour. */
    private static final int COLOR_DIGITS = 6;

    /**
     * Get the same sheet with another actor that uses it.
     * 
     * @param actor The actor, as {@code set/enemy (type n)}.
     * @return The sheet.
     */
    ActorSheet serve(String actor)
    {
        final List<String> all = new ArrayList<>(served);
        all.add(actor);
        return new ActorSheet(folder, name, picture, cellWidth, cellHeight, columns, cells, animations, templates, all);
    }

    /**
     * Get the same sheet with a place.
     * 
     * @param place The folder.
     * @param file The name.
     * @return The sheet.
     */
    ActorSheet named(String place, String file)
    {
        return new ActorSheet(place,
                              file,
                              picture,
                              cellWidth,
                              cellHeight,
                              columns,
                              cells,
                              animations,
                              templates,
                              served);
    }

    /**
     * Get the bytes of the picture.
     * 
     * @return The PNG file.
     * @throws IOException If the compression fails.
     */
    byte[] png() throws IOException
    {
        return picture.toPng();
    }

    /**
     * Get what makes two sheets the same one: the picture, the cells, the animations and the templates.
     * 
     * @return The signature.
     * @throws IOException If the compression fails.
     */
    String signature() throws IOException
    {
        try
        {
            final MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(png());
            digest.update(json(false));
            final byte[] offsets = offsets();
            if (offsets != null)
            {
                digest.update(offsets);
            }
            return HexFormat.of().formatHex(digest.digest());
        }
        catch (final NoSuchAlgorithmException exception)
        {
            throw new IOException(exception);
        }
    }

    /**
     * Get the data file of the sheet.
     * 
     * @return The bytes of the file {@code lionengine.sheet}.
     */
    byte[] json()
    {
        return json(true);
    }

    /**
     * Start a data file.
     * 
     * @param format The format.
     * @return The writer, in the root object.
     */
    private static JsonWriter header(String format)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name("format").value(format);
        writer.name("version").value(1);
        return writer;
    }

    /**
     * Get the offsets file of the sheet: the animations with an offset of the original, which the engine does not
     * accept in its own sheet and the logic of the actors reads.
     * 
     * @return The bytes of the file, or {@code null} if no animation has an offset.
     */
    byte[] offsets()
    {
        final JsonWriter writer = header("lionheart.offsets");
        boolean any = false;
        writer.name(ANIMATIONS_NODE).beginObject();
        for (final Map.Entry<String, ActorAnimations.Animation> entry : animations.entrySet())
        {
            final ActorAnimations.Animation animation = entry.getValue();
            if (animation.chunk() != null)
            {
                any = true;
                writer.name(entry.getKey()).beginObject();
                writer.name("offsetX").value(animation.chunk()[0]);
                writer.name("offsetY").value(animation.chunk()[1]);
                writer.name("offsets").beginArray();
                for (final int[] offset : animation.offsets())
                {
                    writer.beginArray();
                    writer.value(offset[0]);
                    writer.value(offset[1]);
                    writer.endArray();
                }
                writer.endArray();
                writer.endObject();
            }
        }
        writer.endObject();
        writer.endObject();
        return any ? writer.toBytes() : null;
    }

    /**
     * Write the data file of the sheet.
     * 
     * @param full {@code false} to leave out the name of the image and the comment.
     * @return The bytes.
     */
    private byte[] json(boolean full)
    {
        final JsonWriter writer = header("lionengine.sheet");
        writer.name("image").value(full ? SheetImages.key(folder, name + ".png") : "");
        writer.name("cellWidth").value(cellWidth);
        writer.name("cellHeight").value(cellHeight);
        writer.name("columns").value(columns);
        writer.name("rows").value(picture.getHeight() / cellHeight);
        writer.name("pivotX").value(0);
        writer.name("pivotY").value(0);
        writer.name(ANIMATIONS_NODE).beginObject();
        for (final Map.Entry<String, ActorAnimations.Animation> animation : animations.entrySet())
        {
            animation(writer, animation.getKey(), animation.getValue());
        }
        writer.endObject();
        if (!templates.isEmpty())
        {
            writer.name("templates").beginObject();
            for (final Map.Entry<String, Map<Integer, Integer>> template : templates.entrySet())
            {
                writer.name(template.getKey()).beginObject();
                for (final Map.Entry<Integer, Integer> color : new TreeMap<>(template.getValue()).entrySet())
                {
                    writer.name(hex(color.getKey().intValue())).value(hex(color.getValue().intValue()));
                }
                writer.endObject();
            }
            writer.endObject();
        }
        if (full)
        {
            writer.name("comment").value(comment());
        }
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Write an animation.
     * 
     * @param writer The writer.
     * @param name The name.
     * @param animation The animation.
     */
    private static void animation(JsonWriter writer, String name, ActorAnimations.Animation animation)
    {
        writer.name(name).beginObject();
        writer.name("frames").beginArray();
        for (final Integer cell : animation.cells())
        {
            writer.value(cell.intValue());
        }
        writer.endArray();
        int min = Integer.MAX_VALUE;
        for (final Integer step : animation.steps())
        {
            min = Math.min(min, step.intValue());
        }
        writer.name("frameDuration").value(min / STEPS);
        writer.name("frameDurations").beginArray();
        for (final Integer step : animation.steps())
        {
            writer.value(step.intValue() / STEPS);
        }
        writer.endArray();
        writer.name("loop").value(animation.loop());
        writer.endObject();
    }

    /**
     * Get the comment of the sheet: where the cells come from and which actors use it.
     * 
     * @return The comment.
     */
    private String comment()
    {
        final StringBuilder text = new StringBuilder("Cells: the pictures of the original objects as object:frames,");
        text.append(" in cell order: ");
        int object = -1;
        int first = 0;
        int last = 0;
        boolean next = false;
        for (final Integer key : cells)
        {
            final int o = ActorAnimations.object(key.intValue());
            final int f = ActorAnimations.frame(key.intValue());
            if (o == object && f == last + 1)
            {
                last = f;
            }
            else
            {
                if (object >= 0)
                {
                    range(text, next, object, first, last);
                    next = true;
                }
                object = o;
                first = f;
                last = f;
            }
        }
        range(text, next, object, first, last);
        text.append(". Pivot: top left corner of the cell, as the picture is placed in the original. Actors: ");
        text.append(String.join(", ", served));
        text.append(". Converted from original/objects, never edited");
        return text.toString();
    }

    /**
     * Add a range of frames of an object to a text.
     * 
     * @param text The text.
     * @param separator {@code true} to add a separator first.
     * @param object The object.
     * @param first The first frame.
     * @param last The last frame.
     */
    private static void range(StringBuilder text, boolean separator, int object, int first, int last)
    {
        if (separator)
        {
            text.append(' ');
        }
        text.append(object).append(':').append(first);
        if (last > first)
        {
            text.append('-').append(last);
        }
    }

    /**
     * Get a colour as text.
     * 
     * @param rgb The colour as {@code 0xRRGGBB}.
     * @return {@code #RRGGBB}, in upper case.
     */
    private static String hex(int rgb)
    {
        final StringBuilder text = new StringBuilder(Integer.toString(rgb, HEX).toUpperCase(java.util.Locale.ROOT));
        while (text.length() < COLOR_DIGITS)
        {
            text.insert(0, '0');
        }
        return text.insert(0, '#').toString();
    }
}
