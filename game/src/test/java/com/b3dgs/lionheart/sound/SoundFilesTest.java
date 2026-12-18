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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test the schemas of {@link SoundBank} ({@code lionheart.sounds}) and {@link MusicTable} ({@code lionheart.music}):
 * the converted files are read, a file that breaks the schema is refused.
 */
final class SoundFilesTest
{
    /** A bank of one module. */
    private static final String BANK = """
        {"format": "lionheart.sounds", "version": 1, "clock": 3546895, "modules": [{"module": "a", "effects": [
          {"effect": 1, "note": 47, "period": 960, "rate": 3695, "lock": 20, "priority": 5, "file": "a/one.wav",
           "length": 10},
          {"effect": 2, "lock": 20, "priority": 3, "synthetic": true, "length": 0}%s]}]}
        """;
    /** An effect named twice. */
    private static final String TWICE = ", {\"effect\": 1, \"lock\": 1, \"priority\": 1, \"length\": 0}";
    /** An effect with a negative lock. */
    private static final String NEGATIVE = ", {\"effect\": 4, \"lock\": -1, \"priority\": 1, \"length\": 0}";
    /** A table of one module. */
    private static final String TABLE = """
        {"format": "lionheart.music", "version": 1, "player": "replay.bin", "modules": [
          {"module": "a", "file": "a.sa", "songs": [{"song": 0, "speed": 6, "rows": 16, "first": 0, "last": 3,
           "loop": 0, "tempo": 50, "track": 2%s}]},
          {"module": "b", "file": "b.sa", "songs": []}]}
        """;

    /**
     * Read a bank.
     * 
     * @param more The text added after the last effect.
     * @return The bank.
     */
    private static SoundBank bank(String more)
    {
        return SoundBank.read(new JsonReader().read(BANK.formatted(more), "bank"));
    }

    /**
     * Read a table.
     * 
     * @param more The text added in the song.
     * @return The table.
     */
    private static MusicTable table(String more)
    {
        return MusicTable.read(new JsonReader().read(TABLE.formatted(more), "table"));
    }

    /**
     * Test the converted files of the game.
     */
    @Test
    void testGameFiles()
    {
        final Resources resources = Game.createResources();
        final SoundBank bank = SoundBank.load(resources);
        final MusicTable table = MusicTable.load(resources);

        assertTrue(bank.has("1-x"));
        assertNotNull(table.get(Tracks.stage(1, "1-1", false)));
        assertNotNull(table.getPlayer());
        assertEquals(SoundBank.FORMAT, "lionheart.sounds");
        assertEquals(MusicTable.FORMAT, "lionheart.music");
        assertNotNull(SoundBank.getSchema());
        assertNotNull(MusicTable.getSchema());
    }

    /**
     * Test a bank: the sample of an effect, none for a synthetic one.
     */
    @Test
    void testBank()
    {
        final SoundBank bank = bank("");

        assertEquals("sounds/a/one.wav", bank.get("a", 1).file().path());
        assertEquals(5, bank.get("a", 1).priority());
        assertNull(bank.get("a", 2).file());
        assertNull(bank.get("a", 3));
        assertNull(bank.get("b", 1));
    }

    /**
     * Test that a bank breaking its schema is refused: an unknown member, an effect named twice, a negative lock.
     */
    @Test
    void testBankRefused()
    {
        assertThrows(DefinitionException.class, () -> bank(", \"unknown\": 1"));
        assertThrows(DefinitionException.class, () -> bank(TWICE));
        assertThrows(DefinitionException.class, () -> bank(NEGATIVE));
    }

    /**
     * Test a table: the track of a song, the songs of a module that lists none by number.
     */
    @Test
    void testTable()
    {
        final MusicTable table = table("");

        assertEquals(new MusicTable.Entry(new ResourceKey("music/a.sa"), 2),
                     table.get(new Track("a", 0)));
        assertNull(table.get(new Track("a", 1)));
        assertEquals(3, table.get(new Track("b", 2)).track());
        assertEquals("music/replay.bin", table.getPlayer().path());
    }

    /**
     * Test that a table breaking its schema is refused: an unknown member, a track below 1.
     */
    @Test
    void testTableRefused()
    {
        assertThrows(DefinitionException.class, () -> table(", \"unknown\": 1"));
        assertThrows(DefinitionException.class,
                     () -> MusicTable.read(new JsonReader().read(TABLE.formatted("").replace("\"track\": 2",
                                                                                              "\"track\": 0"),
                                                                 "table")));
    }
}
