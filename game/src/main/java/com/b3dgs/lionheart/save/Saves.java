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

import java.util.Optional;
import java.util.function.Function;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.composition.SavedDocument;
import com.b3dgs.lionengine.platform.LifecycleListener;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionengine.resources.SaveCodec;
import com.b3dgs.lionengine.resources.SaveDecoder;
import com.b3dgs.lionengine.resources.SaveStore;

/**
 * The options, the progress and the best times of the player in the storage of the launcher, each one a
 * {@link SavedDocument} of the engine: its file written whole, its former content kept as a backup that is read when
 * the file is refused. A content refused when it was read does not replace the backup at the next write.
 * 
 * <p>
 * Reading never stops the game: a missing file gives the defaults (no options, no progress, no time); a broken file,
 * a file of another format or of a newer version gives its backup, or the defaults, with a logged warning. Writing
 * happens only at the end of a stage or a run, when the flow calls {@link #write()}, and when the application goes to
 * the background ({@link #onForegroundChanged(boolean)}), never during the steps; it writes only a file that changed
 * since it was read or written, and a failed write is logged once and tried again the next time. Runtime thread only.
 */
public final class Saves implements LifecycleListener
{
    /** Id of the game in the per-user data folder of the desktop. */
    public static final String GAME_ID = "lionheart-remake";
    /** Key of the options. */
    public static final ResourceKey OPTIONS_KEY = new ResourceKey("options.json");
    /** Key of the best times. */
    public static final ResourceKey TIMES_KEY = new ResourceKey("times.json");
    /** Folder of the progress files. */
    public static final String FOLDER = "saves";
    /** What the name of a save adds to the one of its story for players together. */
    public static final String SHARED = "-coop";

    /** The store of the files. */
    private final SaveStore store;
    /** The log of the warnings. */
    private final Log log;
    /** The options, {@code null} until read or changed. */
    private SavedDocument<Options> options;
    /** The key of the progress in play, {@code null} if none. */
    private ResourceKey progressKey;
    /** The progress in play, empty for a new game not saved yet, {@code null} until a progress is read or changed. */
    private SavedDocument<Optional<Progress>> progress;
    /** The best times, {@code null} until asked for. */
    private SavedDocument<BestTimes> times;

    /**
     * Create the saves over the storage of the launcher.
     * 
     * @param storage The writable storage: the per-user data folder of the game, or memory in the tests.
     * @param log The log of the warnings.
     */
    public Saves(ResourceProvider storage, Log log)
    {
        this(new SaveStore(storage), log);
    }

    /**
     * Create the saves over the store of the launcher.
     * 
     * @param store The store, off to keep nothing.
     * @param log The log of the warnings.
     */
    public Saves(SaveStore store, Log log)
    {
        super();

        this.store = store;
        this.log = log;
    }

    /**
     * Get the key of the progress of a story in a difficulty: {@code saves/<story>-<difficulty>.json}.
     * 
     * @param story The name of the story, its folder in {@code stories/}.
     * @param difficulty The name of the difficulty, its file in {@code difficulties/} without extension.
     * @return The key.
     * @throws IllegalArgumentException If a name is not lowercase and hyphenated.
     */
    public static ResourceKey getProgressKey(String story, String difficulty)
    {
        if (!isName(story) || !isName(difficulty))
        {
            throw new IllegalArgumentException("Names of a save: " + story + ", " + difficulty);
        }
        return new ResourceKey(FOLDER + "/" + story + "-" + difficulty + ".json");
    }

    /**
     * Tell if a name of a story or a difficulty is lowercase and hyphenated: words of ASCII lowercase letters and
     * digits joined by one hyphen. Checked without a regular expression: the Unicode classes of Sonar need the flag
     * {@code UNICODE_CHARACTER_CLASS}, which the regular expressions of Android refuse.
     * 
     * @param name The name.
     * @return {@code true} if it is lowercase and hyphenated, a file name of every platform.
     */
    private static boolean isName(String name)
    {
        boolean word = false;
        for (int i = 0; i < name.length(); i++)
        {
            final char c = name.charAt(i);
            if (c >= 'a' && c <= 'z' || c >= '0' && c <= '9')
            {
                word = true;
            }
            else if (c == '-' && word)
            {
                word = false;
            }
            else
            {
                return false;
            }
        }
        return word;
    }

    /**
     * Read the options once, at the start.
     * 
     * @return The options read, or their backup, or the defaults.
     */
    public Options loadOptions()
    {
        options = open(OPTIONS_KEY, OptionsFile::decode, OptionsFile::write, Options.DEFAULT);
        return options.get();
    }

    /**
     * Get the options.
     * 
     * @return The options, the defaults until they are read.
     */
    public Options getOptions()
    {
        return options == null ? Options.DEFAULT : options.get();
    }

    /**
     * Change the options, written at the next {@link #write()} or background.
     * 
     * @param changed The options.
     */
    public void setOptions(Options changed)
    {
        if (options == null)
        {
            loadOptions();
        }
        options.set(changed);
    }

    /**
     * Read the progress of a story in a difficulty, which becomes the progress in play. The one in play stays if it is
     * that of the story: it is the one of its file, or a newer one that a failed write left out of it.
     * 
     * @param story The name of the story.
     * @param difficulty The name of the difficulty.
     * @return The progress read, or its backup; empty if there is none: a new game.
     * @throws IllegalArgumentException If a name is not lowercase and hyphenated.
     */
    public Optional<Progress> loadProgress(String story, String difficulty)
    {
        play(getProgressKey(story, difficulty));
        return progress.get();
    }

    /**
     * Take the progress in play from its file, unless it is already in play.
     * 
     * @param key The key of the file.
     */
    private void play(ResourceKey key)
    {
        if (!key.equals(progressKey))
        {
            progress = openProgress(key);
            progressKey = key;
        }
    }

    /**
     * Find the progress of a story and leave the progress in play as it is: the one in play if it is that of the story,
     * else the one of its file.
     * 
     * @param story The name of the story.
     * @param difficulty The name of the difficulty.
     * @return The progress, empty without a save that can be read.
     * @throws IllegalArgumentException If a name is not lowercase and hyphenated.
     */
    public Optional<Progress> findProgress(String story, String difficulty)
    {
        final ResourceKey key = getProgressKey(story, difficulty);
        return (key.equals(progressKey) ? progress : openProgress(key)).get();
    }

    /**
     * Change the progress in play, written at the next {@link #write()} or background.
     * 
     * @param story The name of the story.
     * @param difficulty The name of the difficulty.
     * @param reached The progress.
     * @throws IllegalArgumentException If a name is not lowercase and hyphenated.
     */
    public void setProgress(String story, String difficulty, Progress reached)
    {
        play(getProgressKey(story, difficulty));
        progress.set(Optional.of(reached));
    }

    /**
     * Get the progress in play.
     * 
     * @return The progress, empty if none.
     */
    public Optional<Progress> getProgress()
    {
        return progress == null ? Optional.empty() : progress.get();
    }

    /**
     * Get the best times, read the first time they are asked for.
     * 
     * @return The times read, or their backup, or none.
     */
    public BestTimes getBestTimes()
    {
        if (times == null)
        {
            times = open(TIMES_KEY, BestTimesFile::decode, BestTimesFile::write, BestTimes.NONE);
        }
        return times.get();
    }

    /**
     * Change the best times, written at the next {@link #write()} or background.
     * 
     * @param changed The times.
     */
    public void setBestTimes(BestTimes changed)
    {
        getBestTimes();
        times.set(changed);
    }

    /**
     * Write the options, the progress in play and the best times, each only if it changed since it was
     * last read or written: at the end of each stage (requirement P2), at the end of a speedrun, when the application
     * goes to the background and when the game is closed.
     */
    public void write()
    {
        save(options);
        save(progress);
        save(times);
    }

    /**
     * Write a document if it changed; a failed write is logged and tried again the next time.
     * 
     * @param document The document, {@code null} for one neither read nor changed.
     */
    private static void save(SavedDocument<?> document)
    {
        if (document != null)
        {
            document.save();
        }
    }

    /**
     * Read the progress of a file.
     * 
     * @param key The key of the file.
     * @return The document, empty without a progress that can be read: nothing is written until one is set.
     */
    private SavedDocument<Optional<Progress>> openProgress(ResourceKey key)
    {
        return open(key,
                    (file, data) -> Optional.of(ProgressFile.decode(file, data)),
                    saved -> saved.map(ProgressFile::write).orElseGet(() -> new byte[0]),
                    Optional.empty());
    }

    /**
     * Read a file, its backup if it is refused, else give the defaults.
     * 
     * @param <T> The type of the content.
     * @param key The key of the file.
     * @param decoder The reader of the file.
     * @param encoder The writer of the file.
     * @param defaults The content when there is no file to read.
     * @return The document.
     */
    private <T> SavedDocument<T> open(ResourceKey key, SaveDecoder<T> decoder, Function<T, byte[]> encoder, T defaults)
    {
        return new SavedDocument<>(store, key, new Codec<>(decoder, encoder), defaults, log);
    }

    @Override
    public void onForegroundChanged(boolean foreground)
    {
        if (!foreground)
        {
            write();
        }
    }

    /**
     * The reader and the writer of a file.
     * 
     * @param <T> The type of the content.
     * @param decoder The reader.
     * @param encoder The writer.
     */
    private record Codec<T>(SaveDecoder<T> decoder, Function<T, byte[]> encoder) implements SaveCodec<T>
    {
        @Override
        public T decode(ResourceKey key, byte[] data)
        {
            return decoder.decode(key, data);
        }

        @Override
        public byte[] encode(T value)
        {
            return encoder.apply(value);
        }
    }
}
