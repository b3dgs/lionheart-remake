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
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.save.BestTimes;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.OptionsBuilder;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryIndex;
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
    /** Prefix of the keys of the texts of the launcher menu. */
    private static final String KEY = "launcher.";
    /** Prefix of the key of the name of a language. */
    private static final String LANGUAGE_KEY = KEY + "language.";
    /** Prefix of the key of the name of a view. */
    private static final String VIEW_KEY = KEY + "view.";
    /** Prefix of the key of the name of a filter. */
    private static final String FILTER_KEY = KEY + "filter.";
    /** Key of what the menu says of the best time of a stage. */
    private static final String BEST_KEY = "speedrun.best";
    /** Key of what the menu says of a stage without a best time. */
    private static final String NO_TIME_KEY = "speedrun.none";
    /** Key of what to do in a mode held in an arena, without a time yet. */
    private static final String HOLD_KEY = "launcher.hint.battle";
    /** Key of what to do in a mode won by the last player alive. */
    private static final String DUEL_KEY = "launcher.hint.versus";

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
    /** The seed of the mode whose level is made from one. */
    private final LauncherSeed seed;
    /** The controls of the players. */
    private final LauncherControls controls;
    /** The id of the own stage of the modes that have one, read when first asked. */
    private final Map<GameMode, String> ownStages = new EnumMap<>(GameMode.class);
    /** The texts, in the language of the options. */
    private StringTable strings;
    /** The network game. */
    private final LauncherNetwork network;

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
        seed = new LauncherSeed(saves, sound);
        controls = new LauncherControls(this);
        network = new LauncherNetwork(this, saves);
        settle();
    }

    /**
     * Keep the story set and the difficulty of the options among those of the game: options written by another
     * version, or by hand, may name a story set or a difficulty that the game does not have, which the story could not
     * load. The first story set takes the place of the story; the difficulty of a first start, else the first one of
     * the story, takes the place of the difficulty. The stage of the stage modes is checked when it is read.
     */
    private void settle()
    {
        final Options options = getOptions();
        final String story = stories.getName(options.story());
        final String difficulty = stories.pickDifficulty(story, options.difficulty());
        if (!story.equals(options.story()) || !difficulty.equals(options.difficulty()))
        {
            saves.setOptions(options.change().story(story).difficulty(difficulty).build());
        }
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
    void change(UnaryOperator<OptionsBuilder> change)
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
        final GameMode mode = LauncherValues.next(List.of(GameMode.values()), getMode(), direction);
        change(options -> options.mode(mode.getId()));
    }

    /**
     * Switch the views of the co-op: one for each player, side by side, or one that they share.
     */
    public void toggleSplitScreen()
    {
        final boolean split = !getOptions().splitScreen();
        change(options -> options.splitScreen(split));
    }

    /**
     * Start the mode chosen, if the game can play it: the options are written first.
     */
    public void start()
    {
        if (isAvailable())
        {
            write();
            requests.start().run();
        }
    }

    /**
     * Quit the game, on a platform that can: the options are written first, so that a choice of the first panel is
     * kept.
     */
    public void quit()
    {
        write();
        requests.quit().run();
    }

    /**
     * Get the story sets of the game.
     * 
     * @return The names of the story sets, their folders in {@code stories/}, in the order of the menu.
     */
    List<String> getStories()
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
     * Get the story file of the mode chosen: the one of the mode itself when it has its own stage
     * ({@link GameMode#hasOwnStage()}), else the one of the story set chosen.
     * 
     * @return The key of the story file.
     */
    public ResourceKey getStoryFile()
    {
        return getMode().hasOwnStage() ? StoryIndex.getKey(getMode().getId()) : stories.getFile(getStory());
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
     * else the one of a first start or its first one is taken; the stage of the stage modes goes back to the first of
     * the story.
     * 
     * @param direction -1 or +1.
     */
    public void changeStory(int direction)
    {
        final String story = LauncherValues.next(stories.getNames(), getStory(), direction);
        final String difficulty = stories.pickDifficulty(story, getOptions().difficulty());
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
        final String difficulty = LauncherValues.next(getDifficulties(), getOptions().difficulty(), direction);
        change(options -> options.difficulty(difficulty));
    }

    /**
     * Get the stages of the story set chosen, which a stage mode plays alone.
     * 
     * @return The ids of the stages, in the order of the story file.
     */
    public List<String> getStages()
    {
        return stories.getStages(getStory(), getOptions().difficulty());
    }

    /**
     * Get the stage chosen for the stage modes.
     * 
     * @return The id of the stage of the options, of the first stage of the story when the options name none of its
     *         stages.
     */
    public String getStage()
    {
        return stories.getStage(getStory(), getOptions().difficulty(), getOptions().stage());
    }

    /**
     * Get the stage file a stage mode plays: the start of the story of the mode when it has its own stage, else the
     * stage chosen.
     * 
     * @return The key of the stage file.
     */
    public ResourceKey getStageFile()
    {
        if (getMode().hasOwnStage())
        {
            final StoryFile story = StoryFile.load(resources, getStoryFile());
            return story.getStage(story.start()).stage();
        }
        return stories.getStageFile(getStory(), getOptions().difficulty(), getOptions().stage());
    }

    /**
     * Change the stage of the stage modes: the next one of the story or the one before, as a ring.
     * 
     * @param direction -1 or +1.
     */
    public void changeStage(int direction)
    {
        final String stage = LauncherValues.next(getStages(), getStage(), direction);
        change(options -> options.stage(stage));
    }

    /**
     * Get the network game.
     * 
     * @return The network game.
     */
    public LauncherNetwork getNetwork()
    {
        return network;
    }

    /**
     * Tell if this machine can play the mode chosen.
     * 
     * @return {@code true} if so, <code>false</code> for the network mode without a network.
     */
    public boolean isAvailable()
    {
        return !getMode().isNetwork() || network.getLobby() != null;
    }

    /**
     * Get the seed of the mode whose level is made from one.
     * 
     * @return The seed, to read and to change.
     */
    public LauncherSeed getSeed()
    {
        return seed;
    }

    /**
     * Get the controls of the players: the joystick, the assisted jump, the touch controls and the keys.
     * 
     * @return The controls, to read and to change.
     */
    public LauncherControls getControls()
    {
        return controls;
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
        final String language = LauncherValues.next(getLanguages(), getOptions().language(), direction);
        change(options -> options.language(language));
        strings = Strings.load(resources, getOptions().getLanguage(features.language()));
        requests.language().accept(strings);
    }

    /**
     * Get the name of the view played as the player reads it: the view of the original in the original game
     * ({@link #isOriginalGame()}), else the view chosen.
     * 
     * @return The text.
     */
    public String getViewText()
    {
        final ViewMode view = isOriginalGame() ? ViewMode.ORIGINAL : getOptions().view();
        return text(VIEW_KEY + view.name().toLowerCase(Locale.ROOT));
    }

    /**
     * Tell if the player chooses the view, the dynamic effects of the cinematics and the ambience: not on the original
     * display, which fixes them, nor with the option "Original game", which sets them.
     * 
     * @return {@code true} if the rows of the view and of the effects change something.
     */
    public boolean isViewChosen()
    {
        return features.view() && !getOptions().originalGame();
    }

    /**
     * Change the view: the next one of {@link Options#VIEWS} or the one before, as a ring. The frame takes its size
     * when the game starts. Nothing changes when the display fixes the view or the option "Original game" sets it.
     * 
     * @param direction -1 or +1.
     */
    public void changeView(int direction)
    {
        if (isViewChosen())
        {
            final ViewMode view = LauncherValues.next(Options.VIEWS, getOptions().view(), direction);
            change(options -> options.view(view));
        }
    }

    /**
     * Tell if the option "Original game" is on: chosen, or forced by the original display.
     * 
     * @return {@code true} for the original game.
     */
    public boolean isOriginalGame()
    {
        return !features.view() || getOptions().originalGame();
    }

    /**
     * Switch the option "Original game" (docs/remake/views.md, "Decisions"): the view of the original, its rules, its
     * flicker and its flight, or the remake in the view chosen. The frame takes its size when the game starts. Nothing
     * changes on the original display, which forces it.
     */
    public void toggleOriginalGame()
    {
        if (features.view())
        {
            final boolean original = !getOptions().originalGame();
            change(options -> options.originalGame(original));
        }
    }

    /**
     * Tell if the dynamic effects of the cinematics are shown: chosen, never in the original game.
     * 
     * @return {@code true} if they are shown.
     */
    public boolean isCinematicEffectsShown()
    {
        return !isOriginalGame() && getOptions().cinematicEffects();
    }

    /**
     * Tell if the ambience of the worlds is shown (requirement S10): chosen, never in the original game.
     * 
     * @return {@code true} if it is shown.
     */
    public boolean isAmbienceShown()
    {
        return !isOriginalGame() && getOptions().ambience();
    }

    /**
     * Switch the ambience of the worlds (requirement S10), which the original game never shows: nothing changes on the
     * original display nor with the option "Original game".
     */
    public void toggleAmbience()
    {
        if (isViewChosen())
        {
            final boolean shown = !getOptions().ambience();
            change(options -> options.ambience(shown));
        }
    }

    /**
     * Tell if the panel of the play shows the level of the sword (requirement S1): chosen, never in the original game.
     * 
     * @return {@code true} if it is shown.
     */
    public boolean isSwordLevelShown()
    {
        return !isOriginalGame() && getOptions().swordLevel();
    }

    /**
     * Switch the level of the sword in the panel of the play (requirement S1), which the original game never shows:
     * nothing changes on the original display nor with the option "Original game".
     */
    public void toggleSwordLevel()
    {
        if (isViewChosen())
        {
            final boolean shown = !getOptions().swordLevel();
            change(options -> options.swordLevel(shown));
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
        final String filter = LauncherValues.next(getFilters(), getOptions().filter(), direction);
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
     * Switch the dynamic effects of the cinematics (requirement S8), which the original game never shows: nothing
     * changes on the original display nor with the option "Original game".
     */
    public void toggleCinematicEffects()
    {
        if (isViewChosen())
        {
            final boolean effects = !getOptions().cinematicEffects();
            change(options -> options.cinematicEffects(effects));
        }
    }

    /**
     * Change the volume of the music by one level, heard at once.
     * 
     * @param direction -1 or +1.
     */
    public void changeMusic(int direction)
    {
        final double volume = LauncherValues.step(getOptions().musicVolume(), direction);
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
        final double volume = LauncherValues.step(getOptions().effectsVolume(), direction);
        change(options -> options.effectsVolume(volume));
        requests.volumes().accept(getOptions());
    }

    /**
     * Get the story set the times of the mode are kept with: the id of a mode with its own stage, else the story set
     * chosen.
     * 
     * @return The name.
     */
    public String getTimeStory()
    {
        return getMode().hasOwnStage() ? getMode().getId() : getStory();
    }

    /**
     * Get the stage the times of the mode are kept with: the start of the story of a mode with its own stage, else the
     * stage chosen.
     * 
     * @return The id of the stage.
     */
    public String getTimeStage()
    {
        if (getMode().hasOwnStage())
        {
            return ownStages.computeIfAbsent(getMode(), mode -> StoryFile.load(resources, getStoryFile()).start());
        }
        return getStage();
    }

    /**
     * Get the best time of what the mode plays in the difficulty chosen (docs/remake/speedrun.md,
     * docs/remake/battle.md).
     * 
     * @return The text with the minutes, the seconds and the hundredths; without a time yet, that there is none, or
     *         what to do in a mode held in an arena.
     */
    public String getBestText()
    {
        final long best = saves.getBestTimes().get(getTimeStory(), getTimeStage(), getOptions().difficulty());
        if (best == BestTimes.NO_TIME)
        {
            return text(getMode().isHeld() ? HOLD_KEY : NO_TIME_KEY);
        }
        return text(BEST_KEY, LauncherValues.formatTime(best));
    }

    /**
     * Get what to do in a mode won by the last player alive, of which nothing is kept (docs/remake/versus.md).
     * 
     * @return The text.
     */
    public String getDuelText()
    {
        return text(DUEL_KEY);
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
     * @param touch {@code true} if the device has touch controls to set.
     * @param view {@code true} if the player chooses the view, {@code false} when the display fixes it (the original
     *            display of the desktop launcher, which forces the option "Original game").
     * @param language The language of the system.
     */
    public record Features(Predicate<OutputFilter> supported, boolean touch, boolean view, String language)
    {
        // Record
    }
}
