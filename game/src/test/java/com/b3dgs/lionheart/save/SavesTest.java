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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionengine.resources.SaveStore;
import com.b3dgs.lionheart.view.ViewMode;

/**
 * Test {@link Saves} over the memory provider of the engine: each refused file gives the defaults or the backup with
 * a warning, never an error; the files are written only when they changed, at a stage end or in the background.
 */
final class SavesTest
{
    /** Name of the story. */
    private static final String STORY = "original";
    /** Name of the difficulty. */
    private static final String DIFFICULTY = "normal";
    /** A progress. */
    private static final Progress PROGRESS = new Progress("two", 1, 3, 4, 3, 6, 12, 2, 2500L, false);
    /** Options other than the defaults. */
    private static final Options CHANGED = new Options(ViewMode.BASE,
                                                       true,
                                                       "lionengine:none",
                                                       false,
                                                       true,
                                                       "fr",
                                                       1.0,
                                                       0.5,
                                                       Options.DEFAULT.bindings());

    /** The storage. */
    private final MemoryProvider storage = new MemoryProvider();
    /** The warnings logged. */
    private final List<String> warnings = new ArrayList<>();
    /** Records the warnings. */
    private final Log log = new Log((level, message, error) ->
    {
        if (level == LogLevel.WARNING)
        {
            warnings.add(message + " " + error);
        }
    });
    /** The saves under test. */
    private final Saves saves = create();

    /**
     * Create saves over the storage, their warnings recorded.
     * 
     * @return The saves.
     */
    private Saves create()
    {
        return new Saves(storage, log);
    }

    /**
     * Write a file in the storage.
     * 
     * @param path The path of the file.
     * @param text The content.
     * @throws IOException If it cannot be written.
     */
    private void put(String path, String text) throws IOException
    {
        try (OutputStream output = storage.openWrite(new ResourceKey(path)))
        {
            output.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    /**
     * Test that missing files give the defaults without warning, and that nothing is written unchanged.
     */
    @Test
    void testMissing()
    {
        assertEquals(OptionsFile.write(Options.DEFAULT).length, OptionsFile.write(saves.loadOptions()).length);
        assertEquals(Optional.empty(), saves.loadProgress(STORY, DIFFICULTY));
        saves.write();

        assertTrue(storage.list("").isEmpty(), storage.list("").toString());
        assertTrue(warnings.isEmpty(), warnings.toString());
    }

    /**
     * Test that a broken file, a file of another format and a file of a newer version give the defaults with a
     * warning naming the file.
     * 
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testRefused() throws IOException
    {
        for (final String text : new String[]
        {
            "{\"format\": \"lionheart.options\", \"version\": 1, \"view\": ", "[]",
            "{\"format\": \"lionheart.other\", \"version\": 1}", "{\"format\": \"lionheart.options\", \"version\": 5}"
        })
        {
            warnings.clear();
            put(Saves.OPTIONS_KEY.path(), text);

            assertEquals(Options.DEFAULT.view(), saves.loadOptions().view(), text);
            assertEquals(1, warnings.size(), text);
            assertTrue(warnings.get(0).contains(Saves.OPTIONS_KEY.path()), warnings.get(0));
        }
        put("saves/original-normal.json", "{\"format\": \"lionheart.save\", \"version\": 1}");
        assertEquals(Optional.empty(), saves.loadProgress(STORY, DIFFICULTY));
        assertTrue(warnings.get(warnings.size() - 1).contains("saves/original-normal.json"), warnings.toString());
    }

    /**
     * Test that a refused file gives its backup, with a warning.
     * 
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testBackup() throws IOException
    {
        put(Saves.OPTIONS_KEY.path(), "broken");
        put(Saves.OPTIONS_KEY.path() + SaveStore.BACKUP_SUFFIX,
            new String(OptionsFile.write(CHANGED), StandardCharsets.UTF_8));

        assertEquals(ViewMode.BASE, saves.loadOptions().view());
        assertEquals(1, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("backup"), warnings.get(0));
    }

    /**
     * Test that changed options are written and read again, and written once only.
     */
    @Test
    void testWriteOptions()
    {
        saves.loadOptions();
        saves.setOptions(CHANGED);
        saves.write();

        assertEquals(CHANGED.view(), saves.getOptions().view());
        assertEquals(ViewMode.BASE, create().loadOptions().view());
        assertTrue(storage.delete(Saves.OPTIONS_KEY));
        saves.write();
        assertFalse(storage.has(Saves.OPTIONS_KEY), "Written again unchanged");
    }

    /**
     * Test the progress: none at first, then written at a stage end, read again by the next start.
     */
    @Test
    void testWriteProgress()
    {
        assertEquals(Optional.empty(), saves.loadProgress(STORY, DIFFICULTY));
        saves.setProgress(STORY, DIFFICULTY, PROGRESS);
        assertEquals(Optional.of(PROGRESS), saves.getProgress());
        saves.write();

        assertTrue(storage.has(new ResourceKey("saves/original-normal.json")));
        assertEquals(Optional.of(PROGRESS), create().loadProgress(STORY, DIFFICULTY));
        assertEquals(Optional.empty(), create().loadProgress(STORY, "hard"));
        assertTrue(warnings.isEmpty(), warnings.toString());
    }

    /**
     * Test that the background writes what changed, and the return to the foreground nothing.
     */
    @Test
    void testBackground()
    {
        saves.loadOptions();
        saves.setOptions(CHANGED);
        saves.setProgress(STORY, DIFFICULTY, PROGRESS);
        saves.onForegroundChanged(true);

        assertTrue(storage.list("").isEmpty(), storage.list("").toString());

        saves.onForegroundChanged(false);

        assertTrue(storage.has(Saves.OPTIONS_KEY));
        assertTrue(storage.has(Saves.getProgressKey(STORY, DIFFICULTY)));
    }

    /**
     * Test the search of a progress: the one of the file, or the one in play not written yet; the progress in play stays.
     */
    @Test
    void testFindProgress()
    {
        assertEquals(Optional.empty(), saves.findProgress(STORY, DIFFICULTY));
        saves.setProgress(STORY, DIFFICULTY, PROGRESS);
        assertEquals(Optional.of(PROGRESS), saves.findProgress(STORY, DIFFICULTY), "not written yet");
        assertEquals(Optional.empty(), saves.findProgress(STORY, "hard"));
        assertEquals(Optional.of(PROGRESS), saves.getProgress(), "still in play");

        saves.write();

        assertEquals(Optional.of(PROGRESS), create().findProgress(STORY, DIFFICULTY));
    }

    /**
     * Test the progress of a new game over a refused file: the refused content does not replace the backup, which is
     * read when the new file is refused too.
     * 
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testRefusedKeepsBackup() throws IOException
    {
        final Progress older = new Progress("one", Progress.NO_CHECKPOINT, 3, 4, 3, 6, 12, 2, 500L, false);
        final String path = Saves.getProgressKey(STORY, DIFFICULTY).path();
        put(path + SaveStore.BACKUP_SUFFIX, new String(ProgressFile.write(older), StandardCharsets.UTF_8));
        put(path, "broken");

        saves.setProgress(STORY, DIFFICULTY, PROGRESS);
        saves.write();
        assertEquals(Optional.of(PROGRESS), create().loadProgress(STORY, DIFFICULTY));

        put(path, "broken again");
        assertEquals(Optional.of(older), create().loadProgress(STORY, DIFFICULTY));
    }

    /**
     * Test that a failed write is logged once, never thrown, and tried again the next time.
     */
    @Test
    void testWriteFailure()
    {
        final FailingProvider failing = new FailingProvider();
        final Saves failingSaves = new Saves(failing, log);
        failingSaves.setOptions(CHANGED);

        failingSaves.write();
        failingSaves.write();

        assertEquals(1, warnings.size(), warnings.toString());
        assertFalse(failing.memory.has(Saves.OPTIONS_KEY));

        failing.failing = false;
        failingSaves.write();

        assertTrue(failing.memory.has(Saves.OPTIONS_KEY));
    }

    /**
     * Test the progress of a failed write: it is played again from the memory, not from the older file, and written the
     * next time.
     */
    @Test
    void testProgressOfFailedWrite()
    {
        final FailingProvider failing = new FailingProvider();
        final Progress older = new Progress("one", Progress.NO_CHECKPOINT, 3, 4, 3, 6, 12, 2, 500L, false);
        final Saves failingSaves = new Saves(failing, log);
        failing.failing = false;
        failingSaves.setProgress(STORY, DIFFICULTY, older);
        failingSaves.write();
        failing.failing = true;
        failingSaves.setProgress(STORY, DIFFICULTY, PROGRESS);
        failingSaves.write();

        assertEquals(Optional.of(PROGRESS), failingSaves.findProgress(STORY, DIFFICULTY), "offered by the menu");
        assertEquals(Optional.of(PROGRESS), failingSaves.loadProgress(STORY, DIFFICULTY), "and played");
        assertEquals(Optional.of(older), new Saves(failing, log).loadProgress(STORY, DIFFICULTY));

        failing.failing = false;
        failingSaves.write();
        assertEquals(Optional.of(PROGRESS), new Saves(failing, log).loadProgress(STORY, DIFFICULTY));
        assertEquals(Optional.empty(), failingSaves.loadProgress(STORY, "hard"));
    }

    /**
     * Test the names of the progress files.
     */
    @Test
    void testProgressKey()
    {
        assertEquals(new ResourceKey("saves/third-cave-lionhard.json"), Saves.getProgressKey("third-cave", "lionhard"));
        assertThrows(IllegalArgumentException.class, () -> Saves.getProgressKey("Original", DIFFICULTY));
        assertThrows(IllegalArgumentException.class, () -> Saves.getProgressKey(STORY, "../normal"));
        assertThrows(IllegalArgumentException.class, () -> Saves.getProgressKey(STORY, ""));
        assertEquals(new ResourceKey("saves/w2-3-normal.json"), Saves.getProgressKey("w2-3", DIFFICULTY));
        assertThrows(IllegalArgumentException.class, () -> Saves.getProgressKey("cave-", DIFFICULTY));
        assertThrows(IllegalArgumentException.class, () -> Saves.getProgressKey("-cave", DIFFICULTY));
        assertThrows(IllegalArgumentException.class, () -> Saves.getProgressKey("third--cave", DIFFICULTY));
        assertThrows(IllegalArgumentException.class, () -> Saves.getProgressKey(STORY, "caf\u00e9"));
        assertThrows(IllegalArgumentException.class, () -> Saves.getProgressKey(STORY, "normal_2"));
    }

    /**
     * A storage whose writes fail until told otherwise.
     */
    private static final class FailingProvider implements ResourceProvider
    {
        /** The content. */
        private final MemoryProvider memory = new MemoryProvider();
        /** {@code true} while the writes fail. */
        private boolean failing = true;

        @Override
        public boolean has(ResourceKey key)
        {
            return memory.has(key);
        }

        @Override
        public InputStream open(ResourceKey key)
        {
            return memory.open(key);
        }

        @Override
        public boolean isWritable()
        {
            return true;
        }

        @Override
        public OutputStream openWrite(ResourceKey key)
        {
            if (failing)
            {
                throw new ResourceException(key, ResourceException.Reason.INACCESSIBLE, new IOException("Full"));
            }
            return memory.openWrite(key);
        }

        @Override
        public List<ResourceKey> list(String folder)
        {
            return memory.list(folder);
        }

        @Override
        public boolean delete(ResourceKey key)
        {
            return memory.delete(key);
        }
    }
}
