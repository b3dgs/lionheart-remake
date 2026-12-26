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
package com.b3dgs.lionheart.arena;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.core.Scale;

/**
 * The file of the waves of an arena, {@code worlds/<world>/levels/<stage>/waves.json} (docs/remake/battle.md, "Waves"),
 * named by its stage file: the objects that come during the fight, each one a record of the placement files
 * ({@link PlacementFile}), and the end of the fight.
 * 
 * <p>
 * Units: seconds from the start of the play, read in steps through {@link Scale}; the records in meters, y upwards.
 * 
 * <pre>
 * {"format": "lionheart.waves", "version": 1, "end": 60.0, "most": 8,
 *  "waves": [{"time": 1.0, "objects": [{"record": 1, "enemy": 3, "type": 7, "area": [-1.0, 27.0, 3.0, 3.0]}]}]}
 * </pre>
 * 
 * @param end The step of the play the fight is won at.
 * @param most The most live enemies of one type before those of the waves wait.
 * @param waves The waves, by step.
 */
public record WaveFile(int end, int most, List<Wave> waves)
{
    /** Name of the member of the waves, and end of the name of the format. */
    private static final String MEMBER = "waves";
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + MEMBER;
    /** Newest version of the format. */
    public static final int VERSION = 1;

    /** Members of a wave. */
    private static final Schema WAVE = new Schema();
    /** Time of a wave. */
    private static final Parameter<Double> TIME = WAVE.real("time")
                                                      .description("Time from the start, seconds, never before the "
                                                                   + "wave before.")
                                                      .min(Double.valueOf(0.0))
                                                      .required();
    /** Objects of a wave. */
    private static final Parameter<List<Configuration>> OBJECTS = WAVE.object("objects",
                                                                              PlacementFile.getRecordSchema())
                                                                      .description("Records of its objects.")
                                                                      .list()
                                                                      .minCount(1)
                                                                      .required();
    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** End of the fight. */
    private static final Parameter<Double> END_TIME = SCHEMA.real("end")
                                                       .description("Time of the victory, seconds.")
                                                       .min(Double.valueOf(1.0))
                                                       .required();
    /** Most live enemies of one type. */
    private static final Parameter<Integer> MOST_LIVE = SCHEMA.integer("most")
                                                         .description("Most live enemies of one type, the next wait.")
                                                         .min(Integer.valueOf(1))
                                                         .required();
    /** Waves. */
    private static final Parameter<List<Configuration>> WAVE_LIST = SCHEMA.object(MEMBER, WAVE)
                                                                      .description("Waves, by time.")
                                                                      .list()
                                                                      .required();

    static
    {
        WAVE.close();
        SCHEMA.close();
    }

    /**
     * Keep the values.
     * 
     * @param end The step of the play the fight is won at.
     * @param most The most live enemies of one type.
     * @param waves The waves, by step.
     */
    public WaveFile
    {
        waves = List.copyOf(waves);
    }

    /**
     * Get the schema of the root of the file, for the editor.
     * 
     * @return The closed schema.
     */
    public static Schema getSchema()
    {
        return SCHEMA;
    }

    /**
     * Load a file of waves, or its override.
     * 
     * @param resources The resources of the game.
     * @param key The key of the file.
     * @return The waves.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused, with its name and the field.
     */
    public static WaveFile load(Resources resources, ResourceKey key)
    {
        return read(DataFiles.read(resources, key));
    }

    /**
     * Read the root of a file of waves.
     * 
     * @param root The root of the document.
     * @return The waves.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is refused, with its source and the field, or
     *             if a wave comes before the one before it or after the end.
     */
    public static WaveFile read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final int end = (int) Scale.toSteps(END_TIME.readDouble(configuration));
        final List<Wave> waves = new ArrayList<>();
        int last = 0;
        for (final Configuration wave : WAVE_LIST.read(configuration))
        {
            final int step = (int) Scale.toSteps(TIME.readDouble(wave));
            if (step < last || step > end)
            {
                throw wave.createError(TIME.getName(), "Not between the wave before and the end");
            }
            last = step;
            final List<Placed> objects = OBJECTS.read(wave).stream().map(PlacementFile::readRecord).toList();
            wave.checkAllRead();
            waves.add(new Wave(step, objects));
        }
        final WaveFile file = new WaveFile(end, MOST_LIVE.readInt(configuration), waves);
        configuration.checkAllRead();
        return file;
    }
}
