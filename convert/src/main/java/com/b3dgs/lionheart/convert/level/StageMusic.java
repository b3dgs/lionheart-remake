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
package com.b3dgs.lionheart.convert.level;

import java.util.Map;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.sound.Track;

/**
 * The music of the stages of the original as the rules of their stage files (docs/reference/specs/audio.md, "Which
 * music plays when"): the song of the stage, the one of a boss that fights in its map, the jingle of the defeat of its
 * boss and the one of the amulet. A stage without an entry gets no member: the music goes on.
 */
final class StageMusic
{
    // CHECKSTYLE OFF: MultipleStringLiterals
    /** Suffix of the module of the stages of a world. */
    private static final String STAGE_SUFFIX = "-x";
    /** The songs that are not the first of the module of the world, by stage: the boss sets of 1 and 6, and 7-2. */
    private static final Map<String, Track> STAGES = Map.of("1-e", new Track("1-e", 0),
                                                            "6-e", new Track("6-e", 0),
                                                            "7-2", new Track("7-x", 1));
    /** The song of the boss that fights in the map of its stage, by stage. */
    private static final Map<String, Track> BOSSES = Map.of("4-1", new Track("1-e", 0));
    /** The jingle of the defeat of the boss, by stage; world 5 has none. */
    private static final Map<String, Track> VICTORIES = Map.of("1-e", new Track("1-e", 2),
                                                               "4-1", new Track("1-e", 2),
                                                               "6-e", new Track("6-e", 2),
                                                               "7-2", new Track("7-x", 3));
    /** The jingle of the amulet, by stage. */
    private static final Map<String, Track> AMULETS = Map.of("8-1", new Track("8-x", 1));
    // CHECKSTYLE ON: MultipleStringLiterals

    /**
     * Write the members {@code music} and {@code song} of the rules.
     * 
     * @param writer The writer, in the rules.
     * @param stage The stage.
     */
    static void writeStage(JsonWriter writer, Stage stage)
    {
        final Track track = STAGES.getOrDefault(stage.getName(), new Track(stage.world() + STAGE_SUFFIX, 0));
        writer.name("music").value(track.module());
        writer.name("song").value(track.song());
    }

    /**
     * Write the songs of the boss, of its defeat and of the amulet, for a stage that has them.
     * 
     * @param writer The writer, in the rules.
     * @param stage The stage.
     */
    static void writeEvents(JsonWriter writer, Stage stage)
    {
        write(writer, "boss", BOSSES.get(stage.getName()));
        write(writer, "victory", VICTORIES.get(stage.getName()));
        write(writer, "amulet", AMULETS.get(stage.getName()));
    }

    /**
     * Write a song.
     * 
     * @param writer The writer, in the rules.
     * @param event The start of the names of its members.
     * @param track The song, {@code null} for none: nothing is written.
     */
    private static void write(JsonWriter writer, String event, Track track)
    {
        if (track != null)
        {
            writer.name(event + "Music").value(track.module());
            writer.name(event + "Song").value(track.song());
        }
    }

    /**
     * Private constructor.
     */
    private StageMusic()
    {
        throw new UnsupportedOperationException();
    }
}
