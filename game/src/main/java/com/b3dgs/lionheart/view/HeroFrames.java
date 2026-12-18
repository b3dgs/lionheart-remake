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
package com.b3dgs.lionheart.view;

import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * The table of the pictures of the hero, {@code hero/frames.json} ({@code lionheart.hero-frames}), written by the
 * converter from the original: the view keeps the shift of each mirrored picture, the rest is checked.
 * 
 * <pre>
 * {"format": "lionheart.hero-frames", "version": 1,
 *  "cell": {"width": 74, "height": 138, "pivotX": 37, "pivotY": 73, "heroToPivot": 18},
 *  "frames": [{"picture": 56, "file": "attack_vorne", "columns": 3, "height": 57, "x": {"left": -3, "right": -13},
 *              "y": 0, "mirror": 0, "trails": [{"x": {"left": 26, "right": 6}, "y": -4, "height": 14}]}]}
 * </pre>
 * 
 * @param mirrors The shift to the right of each mirrored picture, pixels, by number of the picture.
 */
public record HeroFrames(int[] mirrors)
{
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "hero-frames";
    /** Newest version of the format. */
    public static final int VERSION = 1;
    /** Key of the file. */
    public static final ResourceKey FILE = new ResourceKey("hero/frames.json");
    /** Description of a member in pixels. */
    private static final String PIXELS = "Pixels.";
    /** Member of a horizontal place. */
    private static final String X = "x";
    /** Member of a vertical place. */
    private static final String Y = "y";
    /** Member of a height. */
    private static final String HEIGHT = "height";

    /** Schema of the sides of a place. */
    private static final Schema SIDES = new Schema();
    /** The two sides. */
    private static final List<Parameter<Integer>> SIDE = List.of(SIDES.integer("left")
                                                                      .description("Offset looking left, pixels.")
                                                                      .required(),
                                                                 SIDES.integer("right")
                                                                      .description("Offset looking right, pixels.")
                                                                      .required());
    /** Schema of a trail. */
    private static final Schema TRAIL = new Schema();
    /** Horizontal place of a trail. */
    private static final Parameter<Configuration> TRAIL_X = TRAIL.object(X, SIDES)
                                                                 .description("Left of the trail.")
                                                                 .required();
    /** Members of a trail in pixels. */
    private static final List<Parameter<Integer>> TRAIL_NUMBERS = List.of(TRAIL.integer(Y)
                                                                               .description(PIXELS)
                                                                               .required(),
                                                                          TRAIL.integer(HEIGHT)
                                                                               .description(PIXELS)
                                                                               .min(Integer.valueOf(0))
                                                                               .required());
    /** Schema of a picture. */
    private static final Schema FRAME = new Schema();
    /** Number of the picture. */
    private static final Parameter<Integer> PICTURE = FRAME.integer("picture")
                                                           .description("Number of the picture, a cell of the sheet.")
                                                           .min(Integer.valueOf(0))
                                                           .required();
    /** File of the original. */
    private static final Parameter<String> SOURCE = FRAME.text("file")
                                                         .description("File of the original.")
                                                         .required();
    /** Members of a picture in pixels or columns. */
    private static final List<Parameter<Integer>> FRAME_NUMBERS = List.of(FRAME.integer("columns")
                                                                               .description("Columns of 16 pixels.")
                                                                               .min(Integer.valueOf(0))
                                                                               .required(),
                                                                          FRAME.integer(HEIGHT)
                                                                               .description(PIXELS)
                                                                               .min(Integer.valueOf(0))
                                                                               .required(),
                                                                          FRAME.integer(Y)
                                                                               .description(PIXELS)
                                                                               .required());
    /** Horizontal place of a picture. */
    private static final Parameter<Configuration> FRAME_X = FRAME.object(X, SIDES)
                                                                 .description("Left of the picture.")
                                                                 .required();
    /** Shift of the mirrored picture. */
    private static final Parameter<Integer> MIRROR = FRAME.integer("mirror")
                                                          .description("Shift to the right of the mirrored picture.")
                                                          .required();
    /** Trails of the picture. */
    private static final Parameter<List<Configuration>> TRAILS = FRAME.object("trails", TRAIL)
                                                                      .description("Sword trails of the picture.")
                                                                      .list()
                                                                      .required();
    /** Schema of the cell. */
    private static final Schema CELL = new Schema();
    /** Members of the cell. */
    private static final List<Parameter<Integer>> CELL_NUMBERS = List.of(CELL.integer("width")
                                                                             .description(PIXELS)
                                                                             .min(Integer.valueOf(1))
                                                                             .required(),
                                                                         CELL.integer(HEIGHT)
                                                                             .description(PIXELS)
                                                                             .min(Integer.valueOf(1))
                                                                             .required(),
                                                                         CELL.integer("pivotX")
                                                                             .description(PIXELS)
                                                                             .required(),
                                                                         CELL.integer("pivotY")
                                                                             .description(PIXELS)
                                                                             .required(),
                                                                         CELL.integer("heroToPivot")
                                                                             .description(PIXELS)
                                                                             .required());
    /** Schema of the file. */
    private static final Schema SCHEMA = new Schema();
    /** The cell. */
    private static final Parameter<Configuration> CELL_MEMBER = SCHEMA.object("cell", CELL)
                                                                      .description("Cell of the sheets.")
                                                                      .required();
    /** A comment. */
    private static final Parameter<String> COMMENT = SCHEMA.text("comment").description("Comment.").optional();
    /** The pictures. */
    private static final Parameter<List<Configuration>> FRAMES = SCHEMA.object("frames", FRAME)
                                                                       .description("The pictures.")
                                                                       .list()
                                                                       .required();

    static
    {
        SIDES.close();
        TRAIL.close();
        FRAME.close();
        CELL.close();
        SCHEMA.close();
    }

    /**
     * Create the table.
     * 
     * @param mirrors The shift to the right of each mirrored picture, pixels, by number of the picture.
     */
    public HeroFrames
    {
        mirrors = mirrors.clone();
    }

    /**
     * Get the schema of the file, for the editor.
     * 
     * @return The schema.
     */
    public static Schema getSchema()
    {
        return SCHEMA;
    }

    /**
     * Read the table of the game, or its override.
     * 
     * @param resources The resources of the game.
     * @return The table.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file breaks its schema.
     */
    public static HeroFrames load(Resources resources)
    {
        return read(DataFiles.read(resources, FILE));
    }

    /**
     * Read a table.
     * 
     * @param root The root of the file.
     * @return The table.
     * @throws com.b3dgs.lionengine.DefinitionException If the file breaks its schema.
     */
    public static HeroFrames read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        if (COMMENT.isPresent(configuration))
        {
            COMMENT.read(configuration);
        }
        readNumbers(CELL_MEMBER.read(configuration), CELL_NUMBERS);
        final List<Configuration> frames = FRAMES.read(configuration);
        int last = 0;
        for (final Configuration frame : frames)
        {
            last = Math.max(last, PICTURE.readInt(frame));
        }
        final int[] mirrors = new int[last + 1];
        for (final Configuration frame : frames)
        {
            SOURCE.read(frame);
            readNumbers(frame, FRAME_NUMBERS);
            readNumbers(FRAME_X.read(frame), SIDE);
            for (final Configuration trail : TRAILS.read(frame))
            {
                readNumbers(trail, TRAIL_NUMBERS);
                readNumbers(TRAIL_X.read(trail), SIDE);
            }
            mirrors[PICTURE.readInt(frame)] = MIRROR.readInt(frame);
        }
        configuration.checkAllRead();
        return new HeroFrames(mirrors);
    }

    /**
     * Read the numbers of an object that are checked and not kept.
     * 
     * @param object The object.
     * @param numbers The members.
     */
    private static void readNumbers(Configuration object, List<Parameter<Integer>> numbers)
    {
        for (final Parameter<Integer> number : numbers)
        {
            number.readInt(object);
        }
    }

    /**
     * Get the shift of a mirrored picture.
     * 
     * @param picture The number of the picture.
     * @return The shift to the right, pixels, 0 for a picture not in the table.
     */
    public int getMirror(int picture)
    {
        return picture >= 0 && picture < mirrors.length ? mirrors[picture] : 0;
    }

    @Override
    public boolean equals(Object object)
    {
        return object instanceof final HeroFrames other && Arrays.equals(mirrors, other.mirrors);
    }

    @Override
    public int hashCode()
    {
        return Arrays.hashCode(mirrors);
    }

    @Override
    public String toString()
    {
        return "HeroFrames[mirrors=" + Arrays.toString(mirrors) + "]";
    }
}
