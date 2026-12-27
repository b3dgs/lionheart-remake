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

import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.Optional;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.platform.LifecycleListener;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionengine.resources.SaveDecoder;
import com.b3dgs.lionengine.resources.SaveStore;

/**
 * The options, the progress and the best times of the player in the storage of the launcher, through the save
 * store of the engine: each file written whole, its former content kept as a backup that is read when the file is
 * refused. A content refused when it was read does not replace the backup at the next write.
 * 
 * <p>
 * Reading never stops the game: a missing file gives the defaults (no options, no progress, no time); a broken file,
 * a file of another format or of a newer version gives its backup, or the defaults, with a logged warning. Writing
 * happens only at the end of a stage or a run, when the flow calls {@link #write()}, and when the application goes to
 * the background ({@link #onForegroundChanged(boolean)}), never during the steps; it writes only a file that changed
 * since it was read or written, and a failed write is logged and tried again the next time. Runtime thread only.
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
    /** The options. */
    private Options options = Options.DEFAULT;
    /** The bytes of the options as last read or written, {@code null} if never. */
    private byte[] optionsSaved;
    /** The key of the progress in play, {@code null} if none. */
    private ResourceKey progressKey;
    /** The progress in play, {@code null} if none. */
    private Progress progress;
    /** The bytes of the progress in play as last read or written, {@code null} if never. */
    private byte[] progressSaved;
    /** The best times, {@code null} until asked for. */
    private BestTimes times;
    /** The bytes of the best times as last read or written, {@code null} if never. */
    private byte[] timesSaved;

    /**
     * Create the saves over the storage of the launcher.
     * 
     * @param storage The writable storage: the per-user data folder of the game, or memory in the tests.
     * @param log The log of the warnings.
     */
    public Saves(ResourceProvider storage, Log log)
    {
        super();

        store = new SaveStore(storage);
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
        options = read(OPTIONS_KEY, OptionsFile::decode, Options.DEFAULT);
        optionsSaved = OptionsFile.write(options);
        return options;
    }

    /**
     * Get the options.
     * 
     * @return The options.
     */
    public Options getOptions()
    {
        return options;
    }

    /**
     * Change the options, written at the next {@link #write()} or background.
     * 
     * @param options The options.
     */
    public void setOptions(Options options)
    {
        this.options = options;
    }

    /**
     * Read the progress of a story in a difficulty, which becomes the progress in play. The one in play stays if it is
     * that of the story and a failed write left its file behind.
     * 
     * @param story The name of the story.
     * @param difficulty The name of the difficulty.
     * @return The progress read, or its backup; empty if there is none: a new game.
     * @throws IllegalArgumentException If a name is not lowercase and hyphenated.
     */
    public Optional<Progress> loadProgress(String story, String difficulty)
    {
        final ResourceKey key = getProgressKey(story, difficulty);
        if (key.equals(progressKey) && progress != null && !Arrays.equals(ProgressFile.write(progress), progressSaved))
        {
            return Optional.of(progress);
        }
        progressKey = key;
        progress = read(progressKey, ProgressFile::decode, null);
        progressSaved = progress == null ? null : ProgressFile.write(progress);
        return Optional.ofNullable(progress);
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
        return Optional.ofNullable(key.equals(progressKey) ? progress : read(key, ProgressFile::decode, null));
    }

    /**
     * Change the progress in play, written at the next {@link #write()} or background.
     * 
     * @param story The name of the story.
     * @param difficulty The name of the difficulty.
     * @param progress The progress.
     * @throws IllegalArgumentException If a name is not lowercase and hyphenated.
     */
    public void setProgress(String story, String difficulty, Progress progress)
    {
        final ResourceKey key = getProgressKey(story, difficulty);
        if (!key.equals(progressKey))
        {
            progressKey = key;
            progressSaved = null;
        }
        this.progress = progress;
    }

    /**
     * Get the progress in play.
     * 
     * @return The progress, empty if none.
     */
    public Optional<Progress> getProgress()
    {
        return Optional.ofNullable(progress);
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
            times = read(TIMES_KEY, BestTimesFile::decode, BestTimes.NONE);
            timesSaved = BestTimesFile.write(times);
        }
        return times;
    }

    /**
     * Change the best times, written at the next {@link #write()} or background.
     * 
     * @param times The times.
     */
    public void setBestTimes(BestTimes times)
    {
        this.times = times;
    }

    /**
     * Write the options, the progress in play and the best times, each only if it changed since it was
     * last read or written: at the end of each stage (requirement P2), at the end of a speedrun, when the application
     * goes to the background and when the game is closed.
     */
    public void write()
    {
        final byte[] optionsBytes = OptionsFile.write(options);
        if (!Arrays.equals(optionsBytes, optionsSaved) && write(OPTIONS_KEY, optionsBytes))
        {
            optionsSaved = optionsBytes;
        }
        if (progress != null)
        {
            final byte[] progressBytes = ProgressFile.write(progress);
            if (!Arrays.equals(progressBytes, progressSaved) && write(progressKey, progressBytes))
            {
                progressSaved = progressBytes;
            }
        }
        if (times != null)
        {
            final byte[] timesBytes = BestTimesFile.write(times);
            if (!Arrays.equals(timesBytes, timesSaved) && write(TIMES_KEY, timesBytes))
            {
                timesSaved = timesBytes;
            }
        }
    }

    /**
     * Read a file, its backup if it is refused, else give the defaults.
     * 
     * @param <T> The type of the content.
     * @param key The key of the file.
     * @param decoder The reader of the file.
     * @param defaults The content when there is no file to read.
     * @return The content.
     */
    private <T> T read(ResourceKey key, SaveDecoder<T> decoder, T defaults)
    {
        try
        {
            final T value = store.read(key, decoder);
            if (store.isLastReadFromBackup())
            {
                log.log(LogLevel.WARNING, "Save file refused, its backup read: " + key.path());
            }
            return value;
        }
        catch (final ResourceException exception)
        {
            if (exception.getReason() == ResourceException.Reason.MISSING)
            {
                log.log(LogLevel.INFO, "No save file, defaults used: " + key.path());
            }
            else
            {
                log.log(LogLevel.WARNING, "Save file unreadable, defaults used", exception);
            }
        }
        catch (final DefinitionException exception)
        {
            log.log(LogLevel.WARNING, "Save file refused, defaults used", exception);
        }
        return defaults;
    }

    /**
     * Write a file, its former content kept as its backup.
     * 
     * @param key The key of the file.
     * @param bytes The content.
     * @return {@code true} if written, {@code false} if the write failed and was logged.
     */
    private boolean write(ResourceKey key, byte[] bytes)
    {
        try
        {
            store.write(key, bytes);
            return true;
        }
        catch (final ResourceException | IllegalStateException | IllegalArgumentException
                     | UncheckedIOException exception)
        {
            log.log(LogLevel.WARNING, "Save file not written, tried again later", exception);
            return false;
        }
    }

    @Override
    public void onForegroundChanged(boolean foreground)
    {
        if (!foreground)
        {
            write();
        }
    }
}
