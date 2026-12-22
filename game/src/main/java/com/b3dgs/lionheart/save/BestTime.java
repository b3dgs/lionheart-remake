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
package com.b3dgs.lionheart.save;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * The best time of a stage of a story set in a difficulty, an item of the file of the best times
 * ({@link BestTimesFile}).
 * 
 * @param story The name of the story set, its folder in {@code stories/}.
 * @param stage The id of the stage in the story set.
 * @param difficulty The name of the difficulty, its file in {@code difficulties/} without extension.
 * @param steps The time, steps of the play, 1 at least.
 */
public record BestTime(String story, String stage, String difficulty, long steps)
{
    /** Members of a time. */
    private static final Schema SCHEMA = new Schema();
    /** Story set. */
    private static final Parameter<String> STORY_MEMBER = SCHEMA.text("story")
                                                                .description("Name of the story set.")
                                                                .minLength(1)
                                                                .required();
    /** Stage. */
    private static final Parameter<String> STAGE_MEMBER = SCHEMA.text("stage")
                                                                .description("Id of the stage in the story set.")
                                                                .minLength(1)
                                                                .required();
    /** Difficulty. */
    private static final Parameter<String> DIFFICULTY_MEMBER = SCHEMA.text("difficulty")
                                                                     .description("Name of the difficulty.")
                                                                     .minLength(1)
                                                                     .required();
    /** Time. */
    private static final Parameter<Long> STEPS_MEMBER = SCHEMA.longInteger("steps")
                                                              .description("Time, steps of 1/50 second.")
                                                              .min(Long.valueOf(1L))
                                                              .required();

    static
    {
        SCHEMA.close();
    }

    /**
     * Get the schema of a time, for the schema of the file.
     * 
     * @return The closed schema.
     */
    static Schema getSchema()
    {
        return SCHEMA;
    }

    /**
     * Read a time.
     * 
     * @param configuration The object of the time.
     * @return The time.
     * @throws com.b3dgs.lionengine.DefinitionException If the time is refused.
     */
    static BestTime read(Configuration configuration)
    {
        return new BestTime(STORY_MEMBER.read(configuration),
                            STAGE_MEMBER.read(configuration),
                            DIFFICULTY_MEMBER.read(configuration),
                            STEPS_MEMBER.readLong(configuration));
    }

    /**
     * Tell if this is the time of the same stage of the same story set in the same difficulty as another one.
     * 
     * @param other The other time.
     * @return {@code true} if one of the two is to be kept.
     */
    boolean isSameRun(BestTime other)
    {
        return story.equals(other.story) && stage.equals(other.stage) && difficulty.equals(other.difficulty);
    }

    /**
     * Write the time as an object.
     * 
     * @param writer The writer of the file.
     */
    void write(JsonWriter writer)
    {
        writer.beginObject();
        writer.name(STORY_MEMBER.getName()).value(story);
        writer.name(STAGE_MEMBER.getName()).value(stage);
        writer.name(DIFFICULTY_MEMBER.getName()).value(difficulty);
        writer.name(STEPS_MEMBER.getName()).value(steps);
        writer.endObject();
    }
}
