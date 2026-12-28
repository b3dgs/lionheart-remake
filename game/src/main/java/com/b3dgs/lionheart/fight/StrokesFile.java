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
package com.b3dgs.lionheart.fight;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * The strokes file of the hero, {@code hero/strokes.json}, written by the converter of the pictures: the strokes of
 * docs/reference/specs/hero-fight.md, "Strokes" and "Pictures of each index", in the units of the spec (steps).
 * 
 * <pre>
 * {"format": "lionheart.hero-strokes", "version": 1,
 *  "strokes": [{"number": 1, "name": "up", "animation": "stroke-up", "strength": 10, "length": 17, "hitFrom": 8,
 *               "hitTo": 13, "counter": 6, "runs": [{"picture": 60, "steps": 3, "trail": false}, ...]}, ...]}
 * </pre>
 * 
 * @param strokes The strokes, by number from 1, each once.
 */
public record StrokesFile(List<Stroke> strokes)
{
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "hero-strokes";
    /** Newest version of the format. */
    public static final int VERSION = 1;
    /** The file of the game. */
    public static final ResourceKey FILE = new ResourceKey("hero/strokes.json");
    /** Number of strokes (hero-fight.md, "Strokes": 1 to 11). */
    public static final int COUNT = 11;

    /** Description of a number of steps. */
    private static final String STEPS = "Steps.";

    /** Members of a run of pictures. */
    private static final Schema RUN = new Schema();
    /** Picture of a run. */
    private static final Parameter<Integer> PICTURE = RUN.integer("picture")
                                                         .description("Number of the picture in hero/frames.json.")
                                                         .min(Integer.valueOf(0))
                                                         .required();
    /** Steps of a run. */
    private static final Parameter<Integer> RUN_STEPS = RUN.integer("steps")
                                                           .description(STEPS)
                                                           .min(Integer.valueOf(1))
                                                           .required();
    /** Trail of a run. */
    private static final Parameter<Boolean> TRAIL = RUN.bool("trail")
                                                       .description("The sword trail of the picture is drawn.")
                                                       .required();

    /** Members of a stroke. */
    private static final Schema STROKE = new Schema();
    /** Number of a stroke. */
    private static final Parameter<Integer> NUMBER = STROKE.integer("number")
                                                           .description("Number of the stroke, fightType / 4.")
                                                           .min(Integer.valueOf(1))
                                                           .max(Integer.valueOf(COUNT))
                                                           .required();
    /** Name of a stroke. */
    private static final Parameter<String> NAME = STROKE.text("name").description("Name.").required();
    /** Animation of a stroke. */
    private static final Parameter<String> ANIMATION = STROKE.text("animation")
                                                             .description("Animation of the sheet of its pictures.")
                                                             .required();
    /** Strength of a stroke. */
    private static final Parameter<Integer> STRENGTH = STROKE.integer("strength")
                                                             .description("Hit points taken with sword 1.")
                                                             .min(Integer.valueOf(0))
                                                             .required();
    /** Length of a stroke. */
    private static final Parameter<Integer> LENGTH = STROKE.integer("length")
                                                           .description("Index at which the stroke is over.")
                                                           .min(Integer.valueOf(1))
                                                           .required();
    /** First hitting index. */
    private static final Parameter<Integer> HIT_FROM = STROKE.integer("hitFrom")
                                                             .description("First hitting index, from 1.")
                                                             .min(Integer.valueOf(1))
                                                             .required();
    /** Last hitting index. */
    private static final Parameter<Integer> HIT_TO = STROKE.integer("hitTo")
                                                           .description("Last hitting index.")
                                                           .min(Integer.valueOf(1))
                                                           .required();
    /** Counter minus index. */
    private static final Parameter<Integer> COUNTER = STROKE.integer("counter")
                                                            .description("Stroke counter minus the index.")
                                                            .min(Integer.valueOf(0))
                                                            .required();
    /** Runs of a stroke. */
    private static final Parameter<List<Configuration>> RUNS = STROKE.object("runs", RUN)
                                                                     .description("Pictures from the index 1.")
                                                                     .list()
                                                                     .minCount(1)
                                                                     .required();

    /** Members of the file. */
    private static final Schema SCHEMA = new Schema();
    /** The strokes. */
    private static final Parameter<List<Configuration>> STROKE_LIST = SCHEMA.object("strokes", STROKE)
                                                                        .description("The strokes.")
                                                                        .list()
                                                                        .minCount(COUNT)
                                                                        .maxCount(COUNT)
                                                                        .required();

    static
    {
        RUN.close();
        STROKE.close();
        SCHEMA.close();
    }

    /**
     * Create the file.
     * 
     * @param strokes The strokes, by number from 1, each once.
     */
    public StrokesFile
    {
        strokes = List.copyOf(strokes);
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
     * Load a strokes file, or its override.
     * 
     * @param resources The resources of the game.
     * @param key The key of the file.
     * @return The file.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused.
     */
    public static StrokesFile load(Resources resources, ResourceKey key)
    {
        return read(DataFiles.read(resources, key));
    }

    /**
     * Read the root of a strokes file.
     * 
     * @param root The root.
     * @return The file.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused: another format, a stroke named twice, a
     *             stroke whose pictures do not cover its indices 1 to its length - 1, a hitting index out of it.
     */
    public static StrokesFile read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final Stroke[] strokes = new Stroke[COUNT];
        for (final Configuration entry : STROKE_LIST.read(configuration))
        {
            final int number = NUMBER.readInt(entry);
            if (strokes[number - 1] != null)
            {
                throw entry.createError(NUMBER.getName(), "Stroke named twice: " + number);
            }
            strokes[number - 1] = readStroke(entry, number);
        }
        configuration.checkAllRead();
        return new StrokesFile(List.of(strokes));
    }

    /**
     * Read a stroke.
     * 
     * @param entry The stroke.
     * @param number Its number.
     * @return The stroke.
     */
    private static Stroke readStroke(Configuration entry, int number)
    {
        final List<Run> runs = new ArrayList<>();
        int steps = 0;
        for (final Configuration run : RUNS.read(entry))
        {
            final Run read = new Run(PICTURE.readInt(run), RUN_STEPS.readInt(run), TRAIL.readBoolean(run));
            steps += read.steps();
            runs.add(read);
        }
        final int length = LENGTH.readInt(entry);
        if (steps != length - 1)
        {
            throw entry.createError(RUNS.getName(), "Pictures of " + steps + " steps for a length of " + length);
        }
        final int hitFrom = HIT_FROM.readInt(entry);
        final int hitTo = HIT_TO.readInt(entry);
        if (hitFrom > hitTo || hitTo >= length)
        {
            throw entry.createError(HIT_TO.getName(), "Hitting indices out of the stroke: " + hitFrom + " " + hitTo);
        }
        return new Stroke(number,
                          NAME.read(entry),
                          ANIMATION.read(entry),
                          STRENGTH.readInt(entry),
                          length,
                          hitFrom,
                          hitTo,
                          COUNTER.readInt(entry),
                          runs);
    }

    /**
     * A stroke (hero-fight.md, "Strokes").
     * 
     * @param number The number, {@code fightType} / 4, 1 to 11.
     * @param name The name.
     * @param animation The animation of the sheet of the hero with the same pictures.
     * @param strength The hit points taken with sword 1.
     * @param length The index at which it is over: it is drawn for the indices 1 to length - 1.
     * @param hitFrom The first hitting index.
     * @param hitTo The last hitting index.
     * @param counter The stroke counter minus the index.
     * @param runs The pictures from the index 1, each for its steps.
     */
    public record Stroke(int number,
                         String name,
                         String animation,
                         int strength,
                         int length,
                         int hitFrom,
                         int hitTo,
                         int counter,
                         List<Run> runs)
    {
        /**
         * Create a stroke.
         * 
         * @param number The number, {@code fightType} / 4, 1 to 11.
         * @param name The name.
         * @param animation The animation of the sheet of the hero with the same pictures.
         * @param strength The hit points taken with sword 1.
         * @param length The index at which it is over.
         * @param hitFrom The first hitting index.
         * @param hitTo The last hitting index.
         * @param counter The stroke counter minus the index.
         * @param runs The pictures from the index 1, each for its steps.
         */
        public Stroke
        {
            runs = List.copyOf(runs);
        }
    }

    /**
     * A picture of a stroke shown for some steps.
     * 
     * @param picture The picture of the hero.
     * @param steps The steps.
     * @param trail {@code true} if its sword trail is drawn.
     */
    public record Run(int picture, int steps, boolean trail)
    {
        // Data only.
    }
}
