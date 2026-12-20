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
package com.b3dgs.lionheart.menu;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.strings.Strings;

/**
 * What the pages of the menu share: the options and the saves they change, the texts, the sound test, and what the
 * rest of the game does when the player starts, quits or asks for the introduction. A change of an option is written
 * at once to the options of the {@link Saves}, which writes {@code options.json} when it is changed
 * ({@link Saves#write()}).
 */
public final class MenuModel
{
    /** The tunes of the sound test (menu.md: from 0, the menu's own, to 8). */
    public static final int TUNES = 8;
    /** The stories of the game. */
    public static final List<String> STORIES = List.of(Options.DEFAULT_STORY);
    /** The folder of the stories. */
    private static final String STORY_FOLDER = "stories/";
    /** The file of a story. */
    private static final String STORY_FILE = "/story.json";
    /** The place of the first row of a page with up to seven rows, bitmap pixels. */
    private static final int FIRST_ROW = 134;
    /** The place of the first row of a page with more rows. */
    private static final int FIRST_ROW_MANY = 130;
    /** The distance of the rows of a page with up to seven rows. */
    private static final int STEP = 24;
    /** The distance of the rows of a page with more rows. */
    private static final int STEP_MANY = 22;
    /** The rows of a page that has a normal distance. */
    private static final int ROWS = 8;

    /** The resources of the game. */
    private final Resources resources;
    /** The options and the saves. */
    private final Saves saves;
    /** What the choices ask. */
    private final Actions actions;
    /** What the platform offers. */
    private final Features features;
    /** The sounds. */
    private final MenuSound sound;
    /** The texts. */
    private StringTable strings;
    /** The tune of the sound test chosen, from 0 to {@link #TUNES}. */
    private int tune;
    /** {@code true} to start the story again from the first stage, forgetting the save. */
    private boolean startOver;

    /**
     * Create the model.
     * 
     * @param resources The resources of the game.
     * @param saves The options and the saves.
     * @param strings The texts.
     * @param features What the platform offers.
     * @param actions What the choices ask of the rest of the game.
     * @param sound The sounds.
     */
    public MenuModel(Resources resources,
                     Saves saves,
                     StringTable strings,
                     Features features,
                     Actions actions,
                     MenuSound sound)
    {
        super();

        this.resources = resources;
        this.saves = saves;
        this.strings = strings;
        this.features = features;
        this.actions = actions;
        this.sound = sound;
    }

    /**
     * Get the vertical place of a row of a page.
     * 
     * @param index The index of the row.
     * @param count The number of rows of the page.
     * @return The place, bitmap pixels.
     */
    public static int rowY(int index, int count)
    {
        return count > ROWS ? FIRST_ROW_MANY + index * STEP_MANY : FIRST_ROW + index * STEP;
    }

    /**
     * Get the options.
     * 
     * @return The options now.
     */
    public Options getOptions()
    {
        return saves.getOptions();
    }

    /**
     * Change the options.
     * 
     * @param options The options to keep.
     */
    public void setOptions(Options options)
    {
        saves.setOptions(options);
    }

    /**
     * Change the bindings of the players: the options keep them and the players take them.
     * 
     * @param bindings The bindings of each player, by index.
     */
    public void setBindings(List<Bindings> bindings)
    {
        setOptions(getOptions().change().bindings(bindings).build());
        if (actions.bindings() != null)
        {
            actions.bindings().accept(bindings);
        }
    }

    /**
     * Write the options and the progress if they changed.
     */
    public void write()
    {
        saves.write();
    }

    /**
     * Get the saves.
     * 
     * @return The saves.
     */
    public Saves getSaves()
    {
        return saves;
    }

    /**
     * Get the resources.
     * 
     * @return The resources of the game.
     */
    public Resources getResources()
    {
        return resources;
    }

    /**
     * Get what the platform offers.
     * 
     * @return The features.
     */
    public Features getFeatures()
    {
        return features;
    }

    /**
     * Get what the choices ask.
     * 
     * @return The actions.
     */
    public Actions getActions()
    {
        return actions;
    }

    /**
     * Get the sounds.
     * 
     * @return The sounds.
     */
    public MenuSound getSound()
    {
        return sound;
    }

    /**
     * Get a text.
     * 
     * @param key The key of the text.
     * @return The text in the language of the options.
     */
    public String text(String key)
    {
        return strings.get(key);
    }

    /**
     * Get a text with a number.
     * 
     * @param key The key of the text, with {@code {0}}.
     * @param value The value of the placeholder.
     * @return The text.
     */
    public String text(String key, Object value)
    {
        return strings.append(new StringBuilder(), key, String.valueOf(value)).toString();
    }

    /**
     * Change the language: the options keep it, the texts are read again.
     * 
     * @param language The language, a code of {@link Strings#LANGUAGES} or {@link Options#SYSTEM_LANGUAGE}.
     * @param system The language of the system.
     */
    public void setLanguage(String language, String system)
    {
        setOptions(getOptions().change().language(language).build());
        strings = Strings.load(resources, getOptions().getLanguage(system));
        if (actions.language() != null)
        {
            actions.language().accept(strings);
        }
    }

    /**
     * Get the tune of the sound test chosen.
     * 
     * @return The tune, from 0 to {@link #TUNES}.
     */
    public int getTune()
    {
        return tune;
    }

    /**
     * Choose a tune of the sound test, without playing it.
     * 
     * @param tune The tune, from 0 to {@link #TUNES}.
     */
    public void setTune(int tune)
    {
        this.tune = Math.clamp(tune, 0, TUNES);
    }

    /**
     * Tell if the story starts again.
     * 
     * @return {@code true} if the next start forgets the save.
     */
    public boolean isStartOver()
    {
        return startOver;
    }

    /**
     * Set that the story starts again.
     * 
     * @param startOver {@code true} to forget the save at the next start.
     */
    public void setStartOver(boolean startOver)
    {
        this.startOver = startOver;
    }

    /**
     * Get the difficulties of the story chosen, in the order of the menu.
     * 
     * @return The names of the difficulties: the files of {@code difficulties/} without extension.
     */
    public List<String> getDifficulties()
    {
        final StoryFile story = StoryFile.load(resources, new ResourceKey(STORY_FOLDER + getOptions().story()
                                                                          + STORY_FILE));
        return story.difficulties().stream().map(MenuModel::nameOf).toList();
    }

    /**
     * Get the name of a difficulty as the player reads it.
     * 
     * @param name The name of the difficulty file without extension.
     * @return The text, in the language of the options.
     */
    public String getDifficultyText(String name)
    {
        return text(DifficultyFile.load(resources, new ResourceKey("difficulties/" + name + ".json")).title());
    }

    /**
     * Get the name of a file without its folder and extension.
     * 
     * @param key The key of the file.
     * @return The name.
     */
    private static String nameOf(ResourceKey key)
    {
        final String path = key.path();
        return path.substring(path.lastIndexOf('/') + 1, path.lastIndexOf('.')).toLowerCase(Locale.ROOT);
    }

    /**
     * Get the saved progress of the story and the difficulty chosen.
     * 
     * @return The progress, empty when there is none.
     */
    public Optional<Progress> getProgress()
    {
        return saves.loadProgress(getOptions().story(), getOptions().difficulty());
    }

    /**
     * What the player's choices ask of the rest of the game.
     * 
     * @param start Start or resume the story chosen.
     * @param intro Play the introduction, {@code null} when the game has none.
     * @param quit Leave the game, {@code null} when the platform cannot quit.
     * @param language Told the table of the texts after a change of the language.
     * @param bindings Told the bindings of the players after a change.
     */
    public record Actions(Runnable start,
                          Runnable intro,
                          Runnable quit,
                          Consumer<StringTable> language,
                          Consumer<List<Bindings>> bindings)
    {
        // Record
    }

    /**
     * What the platform offers.
     * 
     * @param supported Tells if the engine renderer supports an output filter.
     * @param flicker {@code true} if the display is at 50 Hz or a multiple of it, where the flicker of the original is
     *            offered (requirement V4).
     * @param touch {@code true} if the device has touch controls to set.
     * @param players The number of players, whose bindings are set.
     */
    public record Features(Predicate<OutputFilter> supported, boolean flicker, boolean touch, int players)
    {
        // Record
    }
}
