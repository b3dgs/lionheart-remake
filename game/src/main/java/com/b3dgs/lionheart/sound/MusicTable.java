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
package com.b3dgs.lionheart.sound;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * The modules of music and their songs, read from {@code music/music.json} ({@code lionheart.music}). A module of the
 * original holds the instruments of its effects, so its module of sounds has its name; a module written for the remake
 * holds none, and names with {@code effects} the module of sounds heard while it plays (docs/remake/sound.md, "Effects
 * of a stage").
 * 
 * <pre>
 * {"format": "lionheart.music", "version": 1, "player": "replay.bin", "modules": [{"module": "1-x", "file": "1-x.sa",
 *  "songs": [{"song": 0, "speed": 9, "rows": 16, "first": 0, "last": 50, "loop": 0, "tempo": 50, "track": 1}]},
 *  {"module": "desert", "file": "desert.sa", "effects": "2-x", "songs": [...]},
 *  {"module": "intro", "file": "intro.sa", "songs": []}]}
 * </pre>
 */
public final class MusicTable
{
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "music";
    /** Newest version of the format. */
    public static final int VERSION = 1;
    /** Key of the file. */
    public static final ResourceKey FILE = new ResourceKey("music/music.json");
    /** Folder of the modules. */
    private static final String FOLDER = "music/";
    /** Songs named of a module with no song listed. */
    private static final int PLAIN_SONGS = 16;
    /** Description of a position of the score. */
    private static final String POSITION = "Position of the score of the original.";

    /** Schema of a song. */
    private static final Schema SONG = new Schema();
    /** Number of the song. */
    private static final Parameter<Integer> NUMBER = SONG.integer("song")
                                                         .description("Number of the song in the game, from 0.")
                                                         .min(Integer.valueOf(0))
                                                         .required();
    /** Members of the original, checked and not kept. */
    private static final List<Parameter<Integer>> ORIGINAL = List.of(SONG.integer("speed")
                                                                         .description("Speed of the original.")
                                                                         .min(Integer.valueOf(1))
                                                                         .required(),
                                                                     SONG.integer("rows")
                                                                         .description("Rows of a pattern.")
                                                                         .min(Integer.valueOf(1))
                                                                         .required(),
                                                                     SONG.integer("first")
                                                                         .description(POSITION)
                                                                         .min(Integer.valueOf(0))
                                                                         .required(),
                                                                     SONG.integer("last")
                                                                         .description(POSITION)
                                                                         .min(Integer.valueOf(0))
                                                                         .required(),
                                                                     SONG.integer("loop")
                                                                         .description(POSITION)
                                                                         .min(Integer.valueOf(0))
                                                                         .required(),
                                                                     SONG.integer("tempo")
                                                                         .description("Ticks per second.")
                                                                         .min(Integer.valueOf(1))
                                                                         .required());
    /** Index in {@link #ORIGINAL} of the speed, ticks per row. */
    private static final int SPEED = 0;
    /** Index in {@link #ORIGINAL} of the rows of a pattern. */
    private static final int ROWS = 1;
    /** Index in {@link #ORIGINAL} of the first position. */
    private static final int FIRST = 2;
    /** Index in {@link #ORIGINAL} of the last position. */
    private static final int LAST = 3;
    /** Track of the decoder. */
    private static final Parameter<Integer> TRACK = SONG.integer("track")
                                                        .description("Track of the decoder, from 1.")
                                                        .min(Integer.valueOf(1))
                                                        .required();
    /** Schema of a module. */
    private static final Schema MODULE = new Schema();
    /** Name of the module. */
    private static final Parameter<String> NAME = MODULE.text("module")
                                                        .description("Module of music, such as 1-x.")
                                                        .minLength(1)
                                                        .required();
    /** File of the module. */
    private static final Parameter<String> MODULE_FILE = MODULE.text("file")
                                                               .description("Module, from the folder music/.")
                                                               .minLength(1)
                                                               .required();
    /** Module of sounds of the effects heard while the module plays. */
    private static final Parameter<String> EFFECTS = MODULE.text("effects")
                                                           .description("Module of sounds of its effects, if another.")
                                                           .minLength(1)
                                                           .optional();
    /** Songs of the module. */
    private static final Parameter<List<Configuration>> SONGS = MODULE.object("songs", SONG)
                                                                      .description("Songs, none to play by number.")
                                                                      .list()
                                                                      .required();
    /** Schema of the file. */
    private static final Schema SCHEMA = new Schema();
    /** Player of the modules. */
    private static final Parameter<String> PLAYER = SCHEMA.text("player")
                                                          .description("Player of the modules, from music/.")
                                                          .minLength(1)
                                                          .required();
    /** Modules of the file. */
    private static final Parameter<List<Configuration>> MODULES = SCHEMA.object("modules", MODULE)
                                                                        .description("The modules of music.")
                                                                        .list()
                                                                        .required();

    static
    {
        SONG.close();
        MODULE.close();
        SCHEMA.close();
    }

    /** The song of the engine of a song, by module and song. */
    private final Map<Track, Entry> entries = new HashMap<>();
    /** The ticks of one play of a song, by module and song. */
    private final Map<Track, Integer> ticks = new HashMap<>();
    /** The file of the modules that list no song, such as the intro: they play their songs by number. */
    private final Map<String, ResourceKey> plain = new HashMap<>();
    /** The module of sounds of the modules that name one. */
    private final Map<String, String> effectModules = new HashMap<>();
    /** Key of the player. */
    private final ResourceKey playerKey;

    /**
     * Read the table from the root of the file.
     * 
     * @param root The root of the file.
     * @throws com.b3dgs.lionengine.DefinitionException If the file breaks its schema.
     */
    public MusicTable(JsonValue root)
    {
        super();

        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        playerKey = new ResourceKey(FOLDER + PLAYER.read(configuration));
        for (final Configuration module : MODULES.read(configuration))
        {
            final String name = NAME.read(module);
            final ResourceKey file = new ResourceKey(FOLDER + MODULE_FILE.read(module));
            if (EFFECTS.isPresent(module))
            {
                effectModules.put(name, EFFECTS.read(module));
            }
            final List<Configuration> songs = SONGS.read(module);
            if (songs.isEmpty())
            {
                plain.put(name, file);
            }
            for (final Configuration song : songs)
            {
                readSong(name, file, song);
            }
        }
        configuration.checkAllRead();
    }

    /**
     * Read a song: the members of the original are checked, only the length of a play is kept.
     * 
     * @param name The name of the module.
     * @param file The file of the module.
     * @param song The song.
     * @throws com.b3dgs.lionengine.DefinitionException If the song breaks its schema or is named twice.
     */
    private void readSong(String name, ResourceKey file, Configuration song)
    {
        final int[] values = new int[ORIGINAL.size()];
        for (int i = 0; i < values.length; i++)
        {
            values[i] = ORIGINAL.get(i).readInt(song);
        }
        final Track track = new Track(name, NUMBER.readInt(song));
        ticks.put(track,
                  Integer.valueOf((values[LAST] - values[FIRST] + 1) * values[ROWS] * values[SPEED]));
        if (entries.put(track, new Entry(file, TRACK.readInt(song))) != null)
        {
            throw song.createError(NUMBER.getName(), "Song named twice: " + track);
        }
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
     * Read a table, checked by its schema: the reader of the editor.
     * 
     * @param root The root of the file.
     * @return The table.
     * @throws com.b3dgs.lionengine.DefinitionException If the file breaks its schema.
     */
    public static MusicTable read(JsonValue root)
    {
        return new MusicTable(root);
    }

    /**
     * Read the table of the game, or of its override.
     * 
     * @param resources The resources of the game.
     * @return The table.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file breaks its schema.
     */
    public static MusicTable load(Resources resources)
    {
        return new MusicTable(DataFiles.read(resources, FILE));
    }

    /**
     * Get the songs of the file, in an order that depends on the file only: those listed, then the first ones of the
     * modules with no song listed.
     * 
     * @return The songs.
     */
    public List<Track> getTracks()
    {
        final List<Track> tracks = new ArrayList<>(entries.keySet());
        for (final String module : plain.keySet())
        {
            for (int song = 0; song < PLAIN_SONGS; song++)
            {
                tracks.add(new Track(module, song));
            }
        }
        tracks.sort(Comparator.comparing(Track::module).thenComparingInt(Track::song));
        return tracks;
    }

    /**
     * Get the entry of a song.
     * 
     * @param track The song.
     * @return The entry, {@code null} if the file does not have it. A module with no song listed gives the track
     *         after the number of the song, the first track for the song 0.
     */
    public Entry get(Track track)
    {
        final Entry entry = entries.get(track);
        if (entry == null && plain.containsKey(track.module()))
        {
            return new Entry(plain.get(track.module()), track.song() + 1);
        }
        return entry;
    }

    /**
     * Get the length of one play of a song, from its first position to its last, before it loops: the positions times
     * the rows of a pattern times the ticks of a row (specs/audio.md, "Songs of each module"; a speed set by an effect
     * of the score is not counted).
     * 
     * @param track The song.
     * @return The ticks of the player, 0 for a song the file does not list.
     */
    public int getTicks(Track track)
    {
        final Integer count = ticks.get(track);
        return count == null ? 0 : count.intValue();
    }

    /**
     * Get the module of sounds of the effects heard while a module of music plays.
     * 
     * @param module The module of music, such as {@code 1-x}.
     * @return The module of sounds it names, else its own name.
     */
    public String getEffects(String module)
    {
        return effectModules.getOrDefault(module, module);
    }

    /**
     * Get the key of the player of the modules, for the decoder.
     * 
     * @return The key of the player.
     */
    public ResourceKey getPlayer()
    {
        return playerKey;
    }

    /**
     * A song in the engine.
     * 
     * @param file The file of the module.
     * @param track The track of the decoder, from 1.
     */
    public record Entry(ResourceKey file, int track)
    {
        // Record
    }
}
