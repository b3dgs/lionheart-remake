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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.Provenance;

/**
 * The sprites of the actors: the pictures of {@code original/objects} and the animations of
 * {@code original/animations.tsv} to {@code worlds/world-<n>/sprites/<class>.png} and {@code <class>.json}
 * ({@code lionengine.sheet}). One sheet for each picture set of an actor class of a world, named after the class of the
 * table of the actors of {@code docs/architecture.md} ({@code hole-jumper}), with {@code -2}, {@code -3} when a class
 * has several sets in the world. Several types of the same class, or several sets of the world, that draw the same
 * pictures with the same animations share one sheet. The comment of the sheet lists the cells and the actors it serves.
 * 
 * <ul>
 * <li>a cell is a picture of an object, in the order of the object then of the frame; only the pictures that an
 * animation of the actor shows are in. The cell is as large as the largest of them, the picture in its top left
 * corner, as it is in the original, and the pivot is that corner;</li>
 * <li>the pixels keep the indexes of the original. The palette is that of the stage whose colours the picture of the
 * original has ({@code object-colors.tsv}: 5_e for the enemies of the airship, 2_2 for most of the objects of 2_x),
 * so that the sheet looks as the file of the original, and the colours of the other stages that use the same set are
 * templates named after the stage, such as {@code 5-1};</li>
 * <li>the animations are those of {@link ActorAnimations}, in the order of the file.</li>
 * </ul>
 * 
 * <p>
 * The offsets of each picture, the hit boxes and the sizes are not in the sheets: the type file of each actor has them.
 * An actor whose animations show no picture has no sheet.
 * </p>
 */
public final class ActorPictures
{
    /** Separator of a path. */
    private static final String SLASH = "/";
    /** Extension of a picture. */
    private static final String PNG = ".png";
    /** Extension of a data file. */
    private static final String JSON = ".json";
    /** Index of the width of a frame in the box of a copy. */
    private static final int FROM_WIDTH = 2;
    /** Index of the height of a frame in the box of a copy. */
    private static final int FROM_HEIGHT = 3;
    /** Column of the type in {@code enemies.tsv}. */
    private static final int TYPE = 2;
    /** Column of the chunk in {@code animations.tsv}. */
    private static final int CHUNK = 2;
    /** Column of the frames in {@code animations.tsv}. */
    private static final int FRAMES = 5;
    /** Column of the horizontal offset of the chunk in {@code animations.tsv}. */
    private static final int OFFSET_X = 3;
    /** Column of the vertical offset of the chunk in {@code animations.tsv}. */
    private static final int OFFSET_Y = 4;
    /** Column of the offsets of the entries in {@code animations.tsv}. */
    private static final int OFFSETS = 6;
    /** Column of the width in {@code objects.tsv}. */
    private static final int OBJECT_WIDTH = 3;
    /** Column of the height in {@code objects.tsv}. */
    private static final int OBJECT_HEIGHT = 4;
    /** Width in pixels of the largest texture. */
    private static final int MAX_WIDTH = 2048;
    /** End of the name of the type file of a sheet, written with the actors of its class. */
    private static final String TYPE_FILE = "-type" + JSON;

    /**
     * Create the helper, never used.
     */
    private ActorPictures()
    {
        super();
    }

    /**
     * Convert the sprites of the actors.
     * 
     * @param original The folder {@code original}.
     * @param output The output.
     * @throws IOException If a file cannot be read or written.
     */
    public static void convert(Path original, Output output) throws IOException
    {
        final Map<String, List<String>> folders = new TreeMap<>();
        for (final ActorSheet sheet : sheets(original))
        {
            output.write(sheet.folder() + SLASH + sheet.name() + PNG, sheet.png());
            output.write(sheet.folder() + SLASH + sheet.name() + JSON, sheet.json());
            folders.computeIfAbsent(sheet.folder(), f -> new ArrayList<>()).add(sheet.name() + PNG);
            folders.get(sheet.folder()).add(sheet.name() + JSON);
            final byte[] offsets = sheet.offsets();
            if (offsets != null)
            {
                final String file = sheet.name() + "-offsets" + JSON;
                output.write(sheet.folder() + SLASH + file, offsets);
                folders.get(sheet.folder()).add(file);
            }
        }
        for (final Map.Entry<String, List<String>> folder : folders.entrySet())
        {
            output.write(folder.getKey() + SLASH + "provenance.json", Provenance.bytes(folder.getValue(),
                                                                   Provenance.Origin.ORIGINAL));
        }
    }

    /**
     * Get the type file of each actor that has a sheet: {@code <world folder>/sprites/<sheet>-type.json}, the file of
     * the actors the comment of the sheet lists. The file may not be written yet.
     * 
     * @param original The folder {@code original}.
     * @return The key of the type file, by actor as {@code set/enemy}, such as {@code 1_x/0}.
     * @throws IOException If a file cannot be read or is not as expected.
     */
    public static Map<String, String> typeFiles(Path original) throws IOException
    {
        final Map<String, String> files = new TreeMap<>();
        for (final ActorSheet sheet : sheets(original))
        {
            for (final String actor : sheet.served())
            {
                files.put(actor.substring(0, actor.indexOf(' ')), sheet.folder() + SLASH + sheet.name() + TYPE_FILE);
            }
        }
        return files;
    }

    /**
     * Build the sheets of every actor of every world.
     * 
     * @param original The folder {@code original}.
     * @return The sheets, in the order of the first actor that uses each.
     * @throws IOException If a file cannot be read or is not as expected.
     */
    static List<ActorSheet> sheets(Path original) throws IOException
    {
        final ActorTables tables = new ActorTables(original);
        final Map<String, ActorSheet> byKey = new LinkedHashMap<>();
        final Map<String, String> bySignature = new HashMap<>();
        final Map<String, Integer> counts = new HashMap<>();
        for (final String[] enemy : tables.getEnemies())
        {
            final ActorSheet draft = draft(tables, enemy);
            if (draft == null)
            {
                continue;
            }
            final String world = "world-" + enemy[0].charAt(0);
            final String clazz = ActorClasses.of(Integer.parseInt(enemy[TYPE]));
            final String signature = world + SLASH + clazz + SLASH + draft.signature();
            final String known = bySignature.get(signature);
            if (known == null)
            {
                final int count = counts.merge(world + SLASH + clazz, 1, Integer::sum);
                final String name = count == 1 ? clazz : clazz + "-" + count;
                bySignature.put(signature, world + SLASH + name);
                byKey.put(world + SLASH + name, draft.named("worlds/" + world + "/sprites", name));
            }
            else
            {
                byKey.put(known, byKey.get(known).serve(actor(enemy)));
            }
        }
        return new ArrayList<>(byKey.values());
    }

    /**
     * Get how the comment of a sheet names an actor.
     * 
     * @param enemy The row of {@code enemies.tsv}.
     * @return The set, the number and the type.
     */
    private static String actor(String[] enemy)
    {
        return String.format("%s/%s (type %s)", enemy[0], enemy[1], enemy[TYPE]);
    }

    /**
     * Build the sheet of an actor, before it is named.
     * 
     * @param tables The tables of the original.
     * @param enemy The row of {@code enemies.tsv}.
     * @return The sheet, or {@code null} if no animation of the actor shows a picture.
     * @throws IOException If a file cannot be read or is not as expected.
     */
    private static ActorSheet draft(ActorTables tables, String[] enemy) throws IOException
    {
        final List<String[]> chunks = new ArrayList<>();
        final Set<Integer> used = new TreeSet<>();
        for (final String[] row : tables.getAnimations())
        {
            if (row[0].equals(enemy[0]) && row[1].equals(enemy[1]))
            {
                chunks.add(row);
                pictures(row[FRAMES], used);
            }
        }
        if (used.isEmpty())
        {
            return null;
        }
        final Map<Integer, Integer> cells = new LinkedHashMap<>();
        int width = 1;
        int height = 1;
        for (final Integer key : used)
        {
            cells.put(key, Integer.valueOf(cells.size()));
            final String[] object = tables.object(enemy[0], ActorAnimations.object(key.intValue()));
            width = Math.max(width, Integer.parseInt(object[OBJECT_WIDTH]));
            height = Math.max(height, Integer.parseInt(object[OBJECT_HEIGHT]));
        }
        final ActorAnimations animations = new ActorAnimations();
        for (final String[] chunk : chunks)
        {
            animations.add(chunk[CHUNK], new int[]
            {
                Integer.parseInt(chunk[OFFSET_X]), Integer.parseInt(chunk[OFFSET_Y])
            }, chunk[FRAMES], chunk.length > OFFSETS ? chunk[OFFSETS] : "", cells);
        }
        final List<String> stages = ActorTables.stagesOf(enemy[0]);
        final String base = tables.coloursOf(enemy[0], ActorAnimations.object(used.iterator().next().intValue()));
        final int[] palette = tables.palette(base);
        final int columns = columns(cells.size(), width);
        final IndexedPicture picture = compose(tables, enemy[0], cells, new int[]
        {
            width, height, columns
        }, palette);
        final Map<String, Map<Integer, Integer>> templates = templates(tables, stages, base, picture);
        return new ActorSheet("",
                              "",
                              picture,
                              width,
                              height,
                              columns,
                              new ArrayList<>(cells.keySet()),
                              animations.getAnimations(),
                              templates,
                              List.of(actor(enemy)));
    }

    /**
     * Get the templates of a sheet: the colours of each stage that uses its set, but the stage of its palette.
     * 
     * @param tables The tables of the original.
     * @param stages The stages that use the set.
     * @param base The stage of the palette of the sheet.
     * @param picture The sheet.
     * @return The templates by name of stage, such as {@code 5-1}, without the empty ones.
     * @throws IOException If a stage is unknown.
     */
    private static Map<String, Map<Integer, Integer>> templates(ActorTables tables,
                                                                List<String> stages,
                                                                String base,
                                                                IndexedPicture picture)
            throws IOException
    {
        final Map<String, Map<Integer, Integer>> templates = new LinkedHashMap<>();
        final int[] palette = tables.palette(base);
        for (final String stage : stages)
        {
            final Map<Integer, Integer> mapping;
            mapping = stage.equals(base) ? Map.of() : template(palette, tables.palette(stage), picture);
            if (!mapping.isEmpty())
            {
                templates.put(stage.replace('_', '-'), mapping);
            }
        }
        return templates;
    }

    /**
     * Collect the pictures that some entries show.
     * 
     * @param frames The column {@code frames}.
     * @param used The keys of the pictures, filled.
     */
    private static void pictures(String frames, Set<Integer> used)
    {
        for (final String token : frames.trim().split(" "))
        {
            final String[] pair = token.split(",");
            if (!"0".equals(pair[0]))
            {
                used.add(Integer.valueOf(ActorAnimations.key(Integer.parseInt(pair[0]), Integer.parseInt(pair[1]))));
            }
        }
    }

    /**
     * Put the pictures in the cells of a sheet.
     * 
     * @param tables The tables of the original.
     * @param set The set of objects.
     * @param cells The cell of each picture.
     * @param size The width and the height of a cell, and the number of columns.
     * @param palette The palette of the stage.
     * @return The sheet.
     * @throws IOException If a picture cannot be read or has an index outside the palette.
     */
    private static IndexedPicture compose(ActorTables tables,
                                          String set,
                                          Map<Integer, Integer> cells,
                                          int[] size,
                                          int[] palette)
            throws IOException
    {
        final int colors = palette.length - 1;
        final int rows = (cells.size() + size[2] - 1) / size[2];
        final IndexedPicture sheet = new IndexedPicture(size[2] * size[0], rows * size[1], palette, colors);
        for (final Map.Entry<Integer, Integer> cell : cells.entrySet())
        {
            final int object = ActorAnimations.object(cell.getKey().intValue());
            final int frame = ActorAnimations.frame(cell.getKey().intValue());
            final IndexedPicture source = tables.picture(set, object);
            final String[] row = tables.object(set, object);
            final int w = Integer.parseInt(row[OBJECT_WIDTH]);
            final int h = Integer.parseInt(row[OBJECT_HEIGHT]);
            final int perRow = source.getWidth() / (w + 1);
            copy(source,
                 new int[]
                 {
                     frame % perRow * (w + 1), frame / perRow * (h + 1), w, h
                 },
                 sheet,
                 new int[]
                 {
                     cell.getValue().intValue() % size[2] * size[0], cell.getValue().intValue() / size[2] * size[1]
                 });
        }
        return sheet;
    }

    /**
     * Copy the pixels of a picture that are not transparent.
     * 
     * @param source The picture of the object.
     * @param from The column, the row, the width and the height of the frame in it.
     * @param sheet The sheet.
     * @param to The column and the row of the cell in the sheet.
     * @throws IOException If an index is outside the palette of the sheet.
     */
    private static void copy(IndexedPicture source, int[] from, IndexedPicture sheet, int[] to) throws IOException
    {
        final int colors = sheet.getTransparent();
        for (int y = 0; y < from[FROM_HEIGHT]; y++)
        {
            for (int x = 0; x < from[FROM_WIDTH]; x++)
            {
                copyPixel(source, from[0] + x, from[1] + y, sheet, to[0] + x, to[1] + y, colors);
            }
        }
    }

    /**
     * Copy a pixel of a picture if it is not transparent.
     * 
     * @param source The picture of the object.
     * @param sx The column of the pixel in the source.
     * @param sy The row of the pixel in the source.
     * @param sheet The sheet.
     * @param tx The column of the pixel in the sheet.
     * @param ty The row of the pixel in the sheet.
     * @param colors The number of colours of the sheet.
     * @throws IOException If the index is outside the palette of the sheet.
     */
    private static void copyPixel(IndexedPicture source, int sx, int sy, IndexedPicture sheet, int tx, int ty,
                                  int colors) throws IOException
    {
        if (!source.isTransparent(sx, sy))
        {
            final int index = source.get(sx, sy);
            if (index >= colors)
            {
                throw new IOException("Index outside the palette: " + index);
            }
            sheet.set(tx, ty, index);
        }
    }

    /**
     * Get the number of columns of a sheet: about a square, at most as wide as the limit of a texture.
     * 
     * @param count The number of cells.
     * @param width The width of a cell.
     * @return The number of columns.
     */
    static int columns(int count, int width)
    {
        final int square = (int) Math.ceil(Math.sqrt(count));
        return Math.clamp(square, 1, Math.max(1, MAX_WIDTH / width));
    }

    /**
     * Get the colours of a stage that differ from those of the palette of the sheet, for the indexes it draws.
     * 
     * @param palette The palette of the sheet.
     * @param other The palette of another stage.
     * @param picture The sheet.
     * @return The colour of the sheet to the colour of the stage, both as {@code 0xRRGGBB}.
     * @throws IOException If two colours of the sheet that are the same become different.
     */
    private static Map<Integer, Integer> template(int[] palette, int[] other, IndexedPicture picture)
            throws IOException
    {
        final Set<Integer> drawn = drawn(picture);
        final Map<Integer, Integer> mapping = new LinkedHashMap<>();
        for (final Integer index : drawn)
        {
            final Integer from = Integer.valueOf(palette[index.intValue()]);
            final Integer to = Integer.valueOf(other[index.intValue()]);
            final Integer known = mapping.putIfAbsent(from, to);
            if (known != null && !known.equals(to))
            {
                throw new IOException("Two indexes of the same colour have two colours in another stage");
            }
        }
        mapping.entrySet().removeIf(e -> e.getKey().equals(e.getValue()));
        return mapping;
    }

    /**
     * Get the indexes that a sheet draws.
     * 
     * @param picture The sheet.
     * @return The indexes, without the transparent one.
     */
    private static Set<Integer> drawn(IndexedPicture picture)
    {
        final Set<Integer> drawn = new TreeSet<>();
        for (int y = 0; y < picture.getHeight(); y++)
        {
            for (int x = 0; x < picture.getWidth(); x++)
            {
                if (!picture.isTransparent(x, y))
                {
                    drawn.add(Integer.valueOf(picture.get(x, y)));
                }
            }
        }
        return drawn;
    }
}
