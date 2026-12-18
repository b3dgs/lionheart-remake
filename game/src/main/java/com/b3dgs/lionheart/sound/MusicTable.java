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

import java.util.HashMap;
import java.util.Map;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * The modules of music and their songs, read from {@code music/music.json} ({@code lionheart.music}).
 */
public final class MusicTable
{
    /** Key of the file. */
    public static final ResourceKey FILE = new ResourceKey("music/music.json");
    /** Folder of the modules. */
    private static final String FOLDER = "music/";
    /** Format of the file. */
    private static final String FORMAT = "lionheart.music";

    /** The song of the engine of a song, by module and song. */
    private final Map<Track, Entry> entries = new HashMap<>();
    /** The file of the modules that list no song, such as the intro: they play their songs by number. */
    private final Map<String, ResourceKey> plain = new HashMap<>();
    /** Key of the player. */
    private final ResourceKey player;

    /**
     * Read the table from the root of the file.
     * 
     * @param root The root of the file.
     * @throws DefinitionException If the format is not the one of the file.
     */
    public MusicTable(JsonValue root)
    {
        super();

        final JsonObject object = root.asObject();
        if (!FORMAT.equals(object.get("format").asString()))
        {
            throw new DefinitionException("Not a music file", FILE.path(), root.getLine(), root.getColumn(), "$");
        }
        player = new ResourceKey(FOLDER + object.get("player").asString());
        final JsonArray modules = object.get("modules").asArray();
        for (int i = 0; i < modules.size(); i++)
        {
            final JsonObject module = modules.get(i).asObject();
            final String name = module.get("module").asString();
            final ResourceKey file = new ResourceKey(FOLDER + module.get("file").asString());
            final JsonArray songs = module.get("songs").asArray();
            if (songs.size() == 0)
            {
                plain.put(name, file);
            }
            for (int j = 0; j < songs.size(); j++)
            {
                final JsonObject song = songs.get(j).asObject();
                final int number = song.get("song").asInt();
                entries.put(new Track(name, number), new Entry(file, song.get("track").asInt()));
            }
        }
    }

    /**
     * Read the table of the game, or of its override.
     * 
     * @param resources The resources of the game.
     * @return The table.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     */
    public static MusicTable load(Resources resources)
    {
        return new MusicTable(DataFiles.read(resources, FILE));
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
     * Get the key of the player of the modules, for the decoder.
     * 
     * @return The key of the player.
     */
    public ResourceKey getPlayer()
    {
        return player;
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
