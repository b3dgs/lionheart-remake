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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.OptionsBuilder;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.Filters;
import com.b3dgs.lionheart.view.ViewMode;

/**
 * What the panels of the launcher menu read and change: the options of the player, each by its own change, the texts
 * in the language chosen, the story sets of the game and what the platform offers. A change is kept at once in the
 * options of the {@link Saves}, written when a panel is left and when the game starts ({@link #write()}), and told to
 * the rest of the game when it has to follow at once: the language of the texts, the keys of the players, the filter
 * and the scaling of the display, the volumes.
 */
public final class LauncherModel
{
    /** Levels of a volume, from 0 to this number. */
    public static final int VOLUME_LEVELS = 10;
    /** Steps of the last stage played alone when none was. */
    public static final long NO_RESULT = -1L;
    /** Prefix of the keys of the texts of the launcher menu. */
    private static final String KEY = "launcher.";
    /** Prefix of the key of the name of a language. */
    private static final String LANGUAGE_KEY = KEY + "language.";
    /** Prefix of the key of the name of a view. */
    private static final String VIEW_KEY = KEY + "view.";
    /** Prefix of the key of the name of a filter. */
    private static final String FILTER_KEY = KEY + "filter.";
    /** Prefix of the key of the name of a size of the touch controls. */
    private static final String SIZE_KEY = KEY + "size.";
    /** Key of the time of the last stage played alone. */
    private static final String TIME_KEY = KEY + "hint.time";
    /** Seconds in a minute. */
    private static final long MINUTE = 60L;
    /** Hundredths of a second in a second. */
    private static final long HUNDREDTHS = 100L;

    /** The resources of the game. */
    private final Resources resources;
    /** The options and the saves. */
    private final Saves saves;
    /** What the platform offers. */
    private final Features features;
    /** What the choices ask. */
    private final Requests requests;
    /** The sounds. */
    private final MenuSound sound;
    /** The story sets of the game. */
    private final LauncherStories stories;
    /** The texts, in the language of the options. */
    private StringTable strings;
    /** The steps of the last stage played alone, {@link #NO_RESULT} for none. */
    private long result = NO_RESULT;

    /**
     * Create the model.
     * 
     * @param resources The resources of the game.
     * @param saves The options and the saves.
     * @param strings The texts, in the language of the options.
     * @param features What the platform offers.
     * @param requests What the choices ask of the rest of the game.
     * @param sound The sounds.
     */
    public LauncherModel(Resources resources,
                         Saves saves,
                         StringTable strings,
                         Features features,
                         Requests requests,
                         MenuSound sound)
    {
        super();

        this.resources = resources;
        this.saves = saves;
        this.strings = strings;
        this.features = features;
        this.requests = requests;
        this.sound = sound;
        stories = new LauncherStories(resources);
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
     * Change the options and play the tune effect of a change.
     * 
     * @param change Sets what changes.
     */
    private void change(UnaryOperator<OptionsBuilder> change)
    {
        saves.setOptions(change.apply(getOptions().change()).build());
        sound.ping();
    }

    /**
     * Write the options if they changed.
     */
    public void write()
    {
        saves.write();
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
     * @return The requests.
     */
    public Requests getRequests()
    {
        return requests;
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
     * Get a text with a value.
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
     * Get the value after or before a value in a list, as a ring: the first follows the last.
     * 
     * @param <T> The type of the values.
     * @param values The values.
     * @param current The value now; a value that is not in the list counts as the first.
     * @param direction -1 or +1.
     * @return The value.
     */
    private static <T> T next(List<T> values, T current, int direction)
    {
        final int index = Math.max(0, values.indexOf(current));
        return values.get(Math.floorMod(index + direction, values.size()));
    }

    /**
     * Get the mode chosen.
     * 
     * @return The mode.
     */
    public GameMode getMode()
    {
        return GameMode.of(getOptions().mode());
    }

    /**
     * Change the mode: the next one or the one before, as a ring; the modes the game cannot play yet are listed too.
     * 
     * @param direction -1 or +1.
     */
    public void changeMode(int direction)
    {
        final GameMode mode = next(List.of(GameMode.values()), getMode(), direction);
        change(options -> options.mode(mode.getId()));
    }

    /**
     * Start the mode chosen, if the game can play it: the options are written first.
     */
    public void start()
    {
        if (getMode().isAvailable())
        {
            write();
            requests.start().run();
        }
    }

    /**
     * Get the story sets of the game.
     * 
     * @return The names of the story sets, their folders in {@code stories/}, in the order of the menu.
     */
    public List<String> getStories()
    {
        return stories.getNames();
    }

    /**
     * Get the story set chosen.
     * 
     * @return The name of the story of the options, of the first story set when the options name none of them.
     */
    public String getStory()
    {
        return stories.getName(getOptions().story());
    }

    /**
     * Get the story file of the story set chosen.
     * 
     * @return The key of the story file.
     */
    public ResourceKey getStoryFile()
    {
        return stories.getFile(getStory());
    }

    /**
     * Get the name of the story set chosen as the player reads it.
     * 
     * @return The text.
     */
    public String getStoryText()
    {
        return text(stories.getTitle(getStory()));
    }

    /**
     * Change the story set: the next one or the one before, as a ring. The difficulty is kept when the story has it,
     * else its first one is taken; the stage of the stage modes goes back to the first of the story.
     * 
     * @param direction -1 or +1.
     */
    public void changeStory(int direction)
    {
        final String story = next(stories.getNames(), getStory(), direction);
        final List<String> difficulties = stories.getDifficulties(story);
        final String kept = getOptions().difficulty();
        final String difficulty = difficulties.contains(kept) ? kept : difficulties.get(0);
        change(options -> options.story(story).difficulty(difficulty).stage(""));
    }

    /**
     * Get the difficulties of the story set chosen, in the order of the menu.
     * 
     * @return The names of the difficulties.
     */
    public List<String> getDifficulties()
    {
        return stories.getDifficulties(getStory());
    }

    /**
     * Get the name of the difficulty chosen as the player reads it.
     * 
     * @return The text.
     */
    public String getDifficultyText()
    {
        return text(stories.getDifficultyTitle(getOptions().difficulty()));
    }

    /**
     * Get the file of the difficulty chosen.
     * 
     * @return The key of the difficulty file.
     */
    public ResourceKey getDifficultyFile()
    {
        return LauncherStories.getDifficultyFile(getOptions().difficulty());
    }

    /**
     * Change the difficulty: the next one or the one before, as a ring.
     * 
     * @param direction -1 or +1.
     */
    public void changeDifficulty(int direction)
    {
        final String difficulty = next(getDifficulties(), getOptions().difficulty(), direction);
        change(options -> options.difficulty(difficulty));
    }

    /**
     * Get the stages of the story set chosen, which a stage mode plays alone.
     * 
     * @return The ids of the stages, in the order of the story file.
     */
    public List<String> getStages()
    {
        return stories.getStages(getStory());
    }

    /**
     * Get the stage chosen for the stage modes.
     * 
     * @return The id of the stage of the options, of the first stage of the story when the options name none of its
     *         stages.
     */
    public String getStage()
    {
        return stories.getStage(getStory(), getOptions().stage());
    }

    /**
     * Get the stage file of the stage chosen for the stage modes.
     * 
     * @return The key of the stage file.
     */
    public ResourceKey getStageFile()
    {
        return stories.getStageFile(getStory(), getOptions().stage());
    }

    /**
     * Change the stage of the stage modes: the next one of the story or the one before, as a ring.
     * 
     * @param direction -1 or +1.
     */
    public void changeStage(int direction)
    {
        final String stage = next(getStages(), getStage(), direction);
        change(options -> options.stage(stage));
    }

    /**
     * Get the languages offered.
     * 
     * @return The language of the system, then the languages of the game.
     */
    public static List<String> getLanguages()
    {
        final List<String> languages = new ArrayList<>();
        languages.add(Options.SYSTEM_LANGUAGE);
        languages.addAll(Strings.LANGUAGES);
        return languages;
    }

    /**
     * Get the name of the language chosen as the player reads it.
     * 
     * @return The text: the name of the language in that language, or the name of the choice of the system.
     */
    public String getLanguageText()
    {
        return text(LANGUAGE_KEY + getOptions().language());
    }

    /**
     * Change the language: the next one or the one before, as a ring. The texts of the launcher menu and of the rest
     * of the game follow at once.
     * 
     * @param direction -1 or +1.
     */
    public void changeLanguage(int direction)
    {
        final String language = next(getLanguages(), getOptions().language(), direction);
        change(options -> options.language(language));
        strings = Strings.load(resources, getOptions().getLanguage(features.language()));
        requests.language().accept(strings);
    }

    /**
     * Get the name of the view chosen as the player reads it.
     * 
     * @return The text.
     */
    public String getViewText()
    {
        return text(VIEW_KEY + getOptions().view().name().toLowerCase(Locale.ROOT));
    }

    /**
     * Change the view: the next one or the one before, as a ring. The frame takes its size when the game starts.
     * Nothing changes when the display fixes the view.
     * 
     * @param direction -1 or +1.
     */
    public void changeView(int direction)
    {
        if (features.view())
        {
            final ViewMode view = next(List.of(ViewMode.values()), getOptions().view(), direction);
            change(options -> options.view(view));
        }
    }

    /**
     * Get the filters offered: none, then those the renderer supports.
     * 
     * @return The ids of the filters.
     */
    public List<String> getFilters()
    {
        return Filters.offered(features.supported()).stream().map(OutputFilter::id).toList();
    }

    /**
     * Get the name of the filter chosen as the player reads it.
     * 
     * @return The text of its key when the strings have it, else the name of its id in capitals.
     */
    public String getFilterText()
    {
        final String id = getOptions().filter();
        final String name = id.substring(id.lastIndexOf(':') + 1);
        final String key = FILTER_KEY + name;
        return strings.has(key) ? text(key) : name.toUpperCase(Locale.ROOT);
    }

    /**
     * Change the filter: the next one offered or the one before, as a ring. The display follows at once.
     * 
     * @param direction -1 or +1.
     */
    public void changeFilter(int direction)
    {
        final String filter = next(getFilters(), getOptions().filter(), direction);
        change(options -> options.filter(filter));
        requests.display().accept(getOptions());
    }

    /**
     * Switch the scaling by whole multiples. The display follows at once.
     */
    public void toggleScaling()
    {
        final boolean whole = !getOptions().wholeScaling();
        change(options -> options.wholeScaling(whole));
        requests.display().accept(getOptions());
    }

    /**
     * Switch the flicker of the original, where the display offers it (requirement V4).
     */
    public void toggleFlicker()
    {
        if (features.flicker())
        {
            final boolean flicker = !getOptions().originalFlicker();
            change(options -> options.originalFlicker(flicker));
        }
    }

    /**
     * Switch the 25 pictures per second of the flight (requirement V5).
     */
    public void toggleHalfRate()
    {
        final boolean half = !getOptions().originalHalfRate();
        change(options -> options.originalHalfRate(half));
    }

    /**
     * Switch the dynamic effects of the cinematics (requirement S8), which the original display never shows: nothing
     * changes there.
     */
    public void toggleCinematicEffects()
    {
        if (features.view())
        {
            final boolean effects = !getOptions().cinematicEffects();
            change(options -> options.cinematicEffects(effects));
        }
    }

    /**
     * Switch the assisted jump (requirement P4).
     */
    public void toggleAssistedJump()
    {
        final boolean assisted = !getOptions().assistedJump();
        change(options -> options.assistedJump(assisted));
    }

    /**
     * Switch the joystick, one or two buttons (menu.md, "What the values change in the game"): the stick up jumps, or
     * only the jump button does.
     */
    public void toggleJoystick()
    {
        final boolean up = !getOptions().jumpWithUp();
        change(options -> options.jumpWithUp(up));
    }

    /**
     * Get the level of a volume.
     * 
     * @param volume The volume, from 0 to 1.
     * @return The level, from 0 to {@link #VOLUME_LEVELS}.
     */
    public static int getLevel(double volume)
    {
        return (int) Math.round(volume * VOLUME_LEVELS);
    }

    /**
     * Get a volume one level up or down.
     * 
     * @param volume The volume, from 0 to 1.
     * @param direction -1 or +1.
     * @return The volume of the level after or before, kept from 0 to 1.
     */
    private static double step(double volume, int direction)
    {
        return (double) Math.clamp(getLevel(volume) + direction, 0, VOLUME_LEVELS) / VOLUME_LEVELS;
    }

    /**
     * Change the volume of the music by one level, heard at once.
     * 
     * @param direction -1 or +1.
     */
    public void changeMusic(int direction)
    {
        final double volume = step(getOptions().musicVolume(), direction);
        change(options -> options.musicVolume(volume));
        requests.volumes().accept(getOptions());
    }

    /**
     * Change the volume of the effects by one level, heard at once.
     * 
     * @param direction -1 or +1.
     */
    public void changeEffects(int direction)
    {
        final double volume = step(getOptions().effectsVolume(), direction);
        change(options -> options.effectsVolume(volume));
        requests.volumes().accept(getOptions());
    }

    /**
     * Get the name of the size of the touch controls as the player reads it.
     * 
     * @return The text.
     */
    public String getTouchSizeText()
    {
        return text(SIZE_KEY + getOptions().touchSize());
    }

    /**
     * Change the size of the touch controls: the next one or the one before, as a ring.
     * 
     * @param direction -1 or +1.
     */
    public void changeTouchSize(int direction)
    {
        final int size = Math.floorMod(getOptions().touchSize() + direction, Options.TOUCH_SIZES);
        change(options -> options.touchSize(size));
    }

    /**
     * Switch the hand of the touch controls.
     */
    public void toggleTouchSide()
    {
        final boolean left = !getOptions().touchLeftHanded();
        change(options -> options.touchLeftHanded(left));
    }

    /**
     * Get the keys of an action of the first player as the panel shows them.
     * 
     * @param action The action.
     * @return The names of its keys.
     */
    public String getKeyText(Action action)
    {
        return LauncherKeys.getText(getOptions().getBindings(0), action);
    }

    /**
     * Give a key to an action of the first player ({@link LauncherKeys#bind(Bindings, Action, int)}); a button that is
     * not a key of the keyboard changes nothing. The player has his keys at once.
     * 
     * @param action The action.
     * @param code The code of the button pressed.
     */
    public void bind(Action action, int code)
    {
        if (LauncherKeys.isKey(code))
        {
            setBindings(LauncherKeys.bind(getOptions().getBindings(0), action, code));
        }
    }

    /**
     * Give the first player the keys of a first start.
     */
    public void resetKeys()
    {
        setBindings(Actions.createDefaultBindings());
    }

    /**
     * Keep the bindings of the first player and give them to him.
     * 
     * @param first The bindings of the first player.
     */
    private void setBindings(Bindings first)
    {
        final List<Bindings> bindings = new ArrayList<>(getOptions().bindings());
        if (bindings.isEmpty())
        {
            bindings.add(first);
        }
        else
        {
            bindings.set(0, first);
        }
        change(options -> options.bindings(bindings));
        requests.bindings().accept(getOptions().bindings());
    }

    /**
     * Keep the time of the stage a stage mode played.
     * 
     * @param steps The steps of the play until the stage ended, {@link #NO_RESULT} when it was left before its end.
     */
    public void setResult(long steps)
    {
        result = steps;
    }

    /**
     * Get the time of the last stage a stage mode played, as the player reads it.
     * 
     * @return The text with the minutes, the seconds and the hundredths, {@code null} when no stage was ended.
     */
    public String getResultText()
    {
        return result < 0 ? null : text(TIME_KEY, formatTime(result));
    }

    /**
     * Get a time as the player reads it.
     * 
     * @param steps The time, steps of the logic.
     * @return The minutes, the seconds on two digits and the hundredths of a second on two digits.
     */
    public static String formatTime(long steps)
    {
        final long hundredths = steps * HUNDREDTHS / Scale.RATE;
        final long seconds = hundredths / HUNDREDTHS;
        return String.format(Locale.ROOT,
                             "%d:%02d.%02d",
                             Long.valueOf(seconds / MINUTE),
                             Long.valueOf(seconds % MINUTE),
                             Long.valueOf(hundredths % HUNDREDTHS));
    }

    /**
     * What the player's choices ask of the rest of the game.
     * 
     * @param start Start the mode chosen.
     * @param quit Leave the game, {@code null} when the platform cannot quit.
     * @param language Told the table of the texts after a change of the language.
     * @param bindings Told the bindings of the players after a change.
     * @param display Told the options after a change of the filter or of the scaling of the display.
     * @param volumes Told the options after a change of a volume.
     */
    public record Requests(Runnable start,
                           Runnable quit,
                           Consumer<StringTable> language,
                           Consumer<List<Bindings>> bindings,
                           Consumer<Options> display,
                           Consumer<Options> volumes)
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
     * @param view {@code true} if the player chooses the view, {@code false} when the display fixes it (the original
     *            display of the desktop launcher, which shows no dynamic effect either).
     * @param language The language of the system.
     */
    public record Features(Predicate<OutputFilter> supported, boolean flicker, boolean touch, boolean view,
                           String language)
    {
        // Record
    }
}
