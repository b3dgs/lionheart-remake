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
package com.b3dgs.lionheart.convert.underworld;

import java.util.stream.IntStream;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.picture.IndexedPicture;
import com.b3dgs.lionheart.convert.picture.SheetGrid;
import com.b3dgs.lionheart.core.Scale;

/**
 * The pictures of the old remake in the form of the game: the sheet of an actor, the sheet of the tiles and the picture
 * of the loading, in the colours of the registers ({@link OldColours}).
 */
final class OldSheets
{
    /** Member of the loop, and name of an animation that goes on. */
    private static final String LOOP = "loop";
    /** Columns of the sheet of the tiles, in tiles, as the tilesets of the other worlds. */
    static final int TILE_COLUMNS = 20;
    /** Width of the picture of a loading, pixels. */
    static final int LOADING_WIDTH = 320;
    /** Height of the picture of a loading, pixels. */
    static final int LOADING_HEIGHT = 169;

    /**
     * Get the picture of the sheet of an actor: its cells, then the cells turned to the other side.
     * 
     * @param actor The actor.
     * @param source The picture of the old remake.
     * @return The picture.
     */
    static IndexedPicture draw(OldActor actor, IndexedPicture source)
    {
        final int width = source.getWidth();
        final int height = source.getHeight();
        final IndexedPicture sheet = new IndexedPicture(width,
                                                        actor.turned() ? 2 * height : height,
                                                        OldColours.convert(source.getPalette()),
                                                        source.getTransparent());
        sheet.copy(source, 0, 0, width, height, 0, 0);
        if (actor.turned())
        {
            final int cell = width / actor.columns();
            for (int y = 0; y < height; y++)
            {
                for (int x = 0; x < width; x++)
                {
                    sheet.set(x / cell * cell + cell - 1 - x % cell, height + y, source.get(x, y));
                }
            }
        }
        final int cellWidth = width / actor.columns();
        final int cellHeight = height / actor.rows();
        final int count = getCount(actor);
        return SheetGrid.of(count, cellWidth, cellHeight)
                        .arrange(sheet, cellWidth, cellHeight, IntStream.range(0, count).toArray());
    }

    /**
     * Get the number of cells of the sheet of an actor.
     * 
     * @param actor The actor.
     * @return The number, with the cells turned to the other side.
     */
    private static int getCount(OldActor actor)
    {
        final int count = actor.columns() * actor.rows();
        return actor.turned() ? 2 * count : count;
    }

    // CHECKSTYLE OFF: ExecutableStatementCount
    /**
     * Write the sheet file of an actor.
     * 
     * @param actor The actor.
     * @param source The picture of the old remake.
     * @param image The key of the picture of the sheet.
     * @return The bytes, of the format {@code lionengine.sheet}.
     */
    static byte[] write(OldActor actor, IndexedPicture source, String image)
    {
        final int cellWidth = source.getWidth() / actor.columns();
        final int cellHeight = source.getHeight() / actor.rows();
        final SheetGrid grid = SheetGrid.of(getCount(actor), cellWidth, cellHeight);
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name("format").value("lionengine.sheet");
        writer.name("version").value(1);
        writer.name("image").value(image);
        writer.name("cellWidth").value(cellWidth);
        writer.name("cellHeight").value(cellHeight);
        writer.name("columns").value(grid.columns());
        writer.name("rows").value(grid.rows());
        writer.name("pivotX").value(0);
        writer.name("pivotY").value(0);
        writer.name("animations").beginObject();
        for (final OldActor.Animation animation : actor.animations())
        {
            writer.name(animation.name()).beginObject();
            writer.name("frames").beginArray();
            for (final Integer frame : animation.frames())
            {
                writer.value(frame.intValue());
            }
            writer.endArray();
            writer.name("frameDuration").value(Scale.toSeconds(animation.steps().get(0).intValue()));
            writer.name("frameDurations").beginArray();
            for (final Integer steps : animation.steps())
            {
                writer.value(Scale.toSeconds(steps.intValue()));
            }
            writer.endArray();
            writer.name(LOOP).value(animation.loop() ? LOOP : "once");
            writer.endObject();
        }
        writer.endObject();
        writer.name("comment")
              .value("Cells: the pictures of " + actor.picture()
                     + ".png of the old remake"
                     + (actor.turned() ? ", then the same turned to the other side" : "")
                     + ". Pivot: top left corner of the cell. Converted from original/underworld, never edited");
        writer.endObject();
        return writer.toBytes();
    }
    // CHECKSTYLE ON: ExecutableStatementCount

    /**
     * Get the sheet of the tiles: an empty cell, then the tiles in the order of the old remake.
     * 
     * @param source The sheet of the old remake.
     * @return The picture.
     */
    static IndexedPicture drawTiles(IndexedPicture source)
    {
        final int columns = source.getWidth() / OldMap.TILE;
        final int count = columns * (source.getHeight() / OldMap.TILE);
        final IndexedPicture sheet = new IndexedPicture(TILE_COLUMNS * OldMap.TILE,
                                                        (count / TILE_COLUMNS + 1) * OldMap.TILE,
                                                        OldColours.convert(source.getPalette()),
                                                        source.getTransparent());
        for (int i = 0; i < count; i++)
        {
            sheet.copy(source,
                       i % columns * OldMap.TILE,
                       i / columns * OldMap.TILE,
                       OldMap.TILE,
                       OldMap.TILE,
                       (i + 1) % TILE_COLUMNS * OldMap.TILE,
                       (i + 1) / TILE_COLUMNS * OldMap.TILE);
        }
        return sheet;
    }

    /**
     * Get the picture of the loading: the one of the old remake in the middle of the size of the game, on black. Its
     * colours are kept.
     * 
     * @param source The picture of the old remake.
     * @return The picture.
     */
    static IndexedPicture drawLoading(IndexedPicture source)
    {
        final IndexedPicture picture = new IndexedPicture(LOADING_WIDTH, LOADING_HEIGHT, source.getPalette(), -1);
        picture.copy(source,
                     0,
                     0,
                     source.getWidth(),
                     source.getHeight(),
                     (LOADING_WIDTH - source.getWidth()) / 2,
                     (LOADING_HEIGHT - source.getHeight()) / 2);
        return picture;
    }

    /**
     * Create the helper, never used.
     */
    private OldSheets()
    {
        throw new UnsupportedOperationException();
    }
}
