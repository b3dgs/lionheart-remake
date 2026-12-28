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
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionheart.input.PlayerBindings;

/**
 * The panels of the launcher menu and their rows. The first panel chooses what is played (the mode, the story set,
 * the difficulty, the stage of a stage mode or the seed of its level) and starts it; the options are behind it, a
 * panel per subject: the display, the sound, the controls and the keys. In each panel the options, a text and its
 * value, come first, then a space, then the actions, centred. To offer a new option, add its row to the panel of its
 * subject; to open a new subject, add a panel and its row in {@link #options(LauncherModel, LauncherNavigator)}. A
 * panel holds as many rows as it needs: the screen draws them in its small font when the large one has no room for
 * them, and scrolls them.
 */
public final class LauncherPanels
{
    /** Key of the row that comes back to the panel before. */
    private static final String DONE = "menu.done";
    /** Key of the heading of the options and of the row that opens them. */
    private static final String OPTIONS = "menu.options";
    /** Key of the heading of the display and of the row that opens it. */
    private static final String DISPLAY = "launcher.display";
    /** Key of the heading of the sound and of the row that opens it. */
    private static final String SOUND = "launcher.sound";
    /** Key of the heading of the controls and of the row that opens them. */
    private static final String CONTROLS = "launcher.controls";
    /** Key of the heading of the keys and of the row that opens them. */
    private static final String KEYS = "launcher.keys";
    /** Key of what the network mode is, without an end to tell. */
    private static final String NETWORK = "launcher.hint.network";
    /** Key of what the first panel says of the story of two players on one view. */
    private static final String COOP = "launcher.hint.coop";
    /** Key of what the first panel says of the story of two players, each with his view. */
    private static final String COOP_SPLIT = "launcher.hint.coop-split";
    /** Key of what the panel says of a mode the original display cannot play. */
    private static final String UNAVAILABLE = "launcher.hint.unavailable";
    /** Key of what the panel says of the network on a platform without one. */
    private static final String NO_NETWORK = "launcher.hint.end-unavailable";
    /** Key of what the panel says of an option that the original display fixes. */
    private static final String VIEW_FIXED = "launcher.hint.view-fixed";
    /** Key of what the panel says of an option that the option "Original game" sets. */
    private static final String SET_BY_ORIGINAL = "launcher.hint.set-by-original";
    /** Key of the title of the panel of the keys of a later player, with his number. */
    private static final String KEYS_OF_PLAYER = "launcher.keys-player";
    /** The value of the action whose key is waited for. */
    private static final String WAITED = "...";
    /** Prefix of the keys of the texts of the launcher menu. */
    private static final String PREFIX = "launcher.";
    /** Prefix of the keys of what a panel says of a row. */
    private static final String HINT_PREFIX = "launcher.hint.";
    /** Prefix of the key of the name of an action in the panel of the keys. */
    private static final String KEY_PREFIX = "launcher.key.";

    /** Rows of the first panel in most modes, which keep their places when a mode shows one more or one less. */
    private static final int HOME_PLACES = 3;

    /**
     * Create the helper, never used.
     */
    private LauncherPanels()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Create the first panel: the mode, the story set, the difficulty, the stage of a stage mode or the seed of
     * its level, or the views of the co-op, the start, the options and the quit (when the platform can). A mode with
     * its own stage shows neither the story set nor the stage. Under the rows it says when this machine cannot play it,
     * or the best time of the speedrun and of the battle.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The panel.
     */
    public static LauncherPanel home(LauncherModel model, LauncherNavigator navigator)
    {
        final Supplier<String> state = () -> getState(model);
        final BooleanSupplier local = () -> !model.getMode().isNetwork();
        final List<LauncherRow> rows = new ArrayList<>();
        rows.add(row(model, "launcher.mode").value(() -> model.text(model.getMode().getKey()))
                                            .onChange(model::changeMode)
                                            .hint(state));
        rows.add(row(model, "launcher.story").value(model::getStoryText)
                                             .onChange(model::changeStory)
                                             .shownWhen(() -> !model.getMode().hasOwnStage() && local.getAsBoolean())
                                             .hint(state));
        rows.add(row(model, "menu.difficulty").value(model::getDifficultyText)
                                              .onChange(model::changeDifficulty)
                                              .shownWhen(() -> model.getMode().hasDifficulty() && local.getAsBoolean())
                                              .hint(state));
        rows.add(level(model, state));
        final BooleanSupplier split = () -> model.getOptions().splitScreen();
        rows.add(row(model, "launcher.screens").value(pick(model,
                                                           split,
                                                           "launcher.screens.split",
                                                           "launcher.screens.shared"))
                                               .onChange(direction -> model.toggleSplitScreen())
                                               .shownWhen(() -> model.getMode().isCoop())
                                               .hint(state));
        final Runnable start = () ->
        {
            if (model.getMode().isNetwork())
            {
                navigator.open(() -> LauncherNetworkPanels.choice(model, navigator));
            }
            else
            {
                model.start();
            }
        };
        final LauncherContinue saved = model.getContinue();
        final List<LauncherRow> actions = new ArrayList<>();
        actions.add(row(model, "menu.continue").onActivate(model::resume)
                                               .shownWhen(saved::isOffered)
                                               .hint(saved::getText));
        actions.add(row(model, "menu.start").onActivate(start)
                                            .enabledWhen(model::isAvailable)
                                            .hint(state));
        actions.add(link(model, navigator, OPTIONS, LauncherPanels::options));
        if (model.getRequests().quit() != null)
        {
            actions.add(row(model, "menu.quit").onActivate(model::quit));
        }
        return new LauncherPanel(() -> model.text("game.title"), rows, actions, true, HOME_PLACES);
    }

    /**
     * Create the row of the level a stage mode plays: the stage chosen, or the seed of a mode whose level is made from
     * one. It is one row: no mode has both, and the first panel keeps its large font.
     * 
     * @param model The model.
     * @param state What the panel says of the mode chosen.
     * @return The row.
     */
    private static LauncherRow level(LauncherModel model, Supplier<String> state)
    {
        final BooleanSupplier seed = () -> model.getMode().hasSeed();
        final LauncherRow row = new LauncherRow(pick(model, seed, "launcher.seed", "launcher.stage"));
        row.value(() -> seed.getAsBoolean() ? String.valueOf(model.getSeed().get()) : model.getStage());
        row.onRepeatedChange(direction ->
        {
            if (seed.getAsBoolean())
            {
                model.getSeed().change(direction);
            }
            else
            {
                model.changeStage(direction);
            }
        });
        row.shownWhen(() -> seed.getAsBoolean() || model.getMode().isStage() && !model.getMode().hasOwnStage());
        return row.hint(() -> seed.getAsBoolean() ? model.text("launcher.hint.seed") : state.get());
    }

    /**
     * Get what the first panel says of the mode chosen.
     * 
     * @param model The model.
     * @return That this machine cannot play the mode, else the best time of what is chosen for a mode against the
     *         clock or held in an arena, what to do in a mode of two players or how the last network game ended, else
     *         nothing.
     */
    private static String getState(LauncherModel model)
    {
        final String state;
        if (!model.isAvailable())
        {
            state = model.text(model.getFeatures().view() ? NO_NETWORK : UNAVAILABLE);
        }
        else if (model.getMode().isTimed() || model.getMode().isHeld())
        {
            state = model.getBestText();
        }
        else if (model.getMode().isDuel())
        {
            state = model.getDuelText();
        }
        else if (model.getMode().isCoop())
        {
            state = model.text(model.getOptions().splitScreen() ? COOP_SPLIT : COOP);
        }
        else
        {
            state = model.getMode().isNetwork() ? model.getNetwork().getEndText(NETWORK) : null;
        }
        return state;
    }

    /**
     * Create the panel of the options: the language, the level of the sword in the panel of the play (requirement S1),
     * which the option "Original game" hides, and a row per subject.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The panel.
     */
    public static LauncherPanel options(LauncherModel model, LauncherNavigator navigator)
    {
        final List<LauncherRow> rows = new ArrayList<>();
        rows.add(row(model, "launcher.language").value(model::getLanguageText).onChange(model::changeLanguage));
        final LauncherRow sword = toggle(model,
                                         "launcher.sword-level",
                                         model.getPicture()::isSwordLevelShown,
                                         model.getPicture()::toggleSwordLevel);
        rows.add(sword.enabledWhen(model.getPicture()::isViewChosen).hint(set(model, "launcher.hint.sword-level")));
        rows.add(LauncherRow.space());
        rows.add(link(model, navigator, DISPLAY, LauncherPanels::display));
        rows.add(link(model, navigator, SOUND, LauncherPanels::sound));
        rows.add(link(model, navigator, CONTROLS, LauncherPanels::controls));
        return new LauncherPanel(() -> model.text(OPTIONS), rows, List.of(done(model, navigator)));
    }

    /**
     * Create the panel of the display: the option "Original game" (docs/remake/views.md, "Decisions"), first, then the
     * view (requirement V1), the output filter (V7), the scaling by whole multiples, the vertical synchronization where
     * the platform can turn it on and off (V12), the dynamic effects of the cinematics (S8) and the ambience of the
     * worlds (S10). The option "Original game" sets the view, the effects and
     * the ambience, which then show its values with the hint {@value #SET_BY_ORIGINAL}; the original display fixes the
     * four ({@value #VIEW_FIXED}).
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The panel.
     */
    public static LauncherPanel display(LauncherModel model, LauncherNavigator navigator)
    {
        final BooleanSupplier display = () -> model.getFeatures().view();
        final BooleanSupplier chosen = model.getPicture()::isViewChosen;
        final List<LauncherRow> rows = new ArrayList<>();
        final LauncherRow original = toggle(model,
                                            "launcher.original-game",
                                            model.getPicture()::isOriginalGame,
                                            model.getPicture()::toggleOriginalGame);
        rows.add(original.enabledWhen(display)
                         .hint(pick(model, display, "launcher.hint.original-game", VIEW_FIXED)));
        rows.add(row(model, "launcher.view").value(model.getPicture()::getViewText)
                                            .onChange(model.getPicture()::changeView)
                                            .enabledWhen(chosen)
                                            .hint(set(model, "launcher.hint.view")));
        rows.add(row(model, "launcher.filter").value(model.getPicture()::getFilterText)
                                              .onChange(model.getPicture()::changeFilter));
        rows.add(toggle(model,
                        "launcher.scaling",
                        () -> model.getOptions().wholeScaling(),
                        model.getPicture()::toggleScaling));
        rows.add(toggle(model,
                        "launcher.vertical-sync",
                        () -> model.getOptions().verticalSync(),
                        model.getPicture()::toggleVerticalSync).shownWhen(() -> model.getFeatures().verticalSync()));
        final LauncherRow effects = toggle(model,
                                           "launcher.dynamic-effects",
                                           model.getPicture()::isDynamicEffectsShown,
                                           model.getPicture()::toggleDynamicEffects);
        rows.add(effects.enabledWhen(chosen).hint(set(model, "launcher.hint.dynamic-effects")));
        return new LauncherPanel(() -> model.text(DISPLAY), rows, List.of(done(model, navigator)));
    }

    /**
     * Get what the panel says of a row that the option "Original game" sets and the original display fixes.
     * 
     * @param model The model.
     * @param chosen The key of the text when the player chooses the value.
     * @return The text: {@value #VIEW_FIXED} on the original display, {@value #SET_BY_ORIGINAL} with the option
     *         "Original game", else the one of the key given.
     */
    private static Supplier<String> set(LauncherModel model, String chosen)
    {
        return () ->
        {
            final String key;
            if (!model.getFeatures().view())
            {
                key = VIEW_FIXED;
            }
            else if (model.getPicture().isOriginalGame())
            {
                key = SET_BY_ORIGINAL;
            }
            else
            {
                key = chosen;
            }
            return model.text(key);
        };
    }

    /**
     * Create the panel of the sound: the volume of the music and of the effects, as bars.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The panel.
     */
    public static LauncherPanel sound(LauncherModel model, LauncherNavigator navigator)
    {
        final List<LauncherRow> rows = new ArrayList<>();
        rows.add(row(model, "launcher.music").bar(() -> LauncherValues.getLevel(model.getOptions().musicVolume()),
                                                  LauncherValues.VOLUME_LEVELS)
                                             .onRepeatedChange(model::changeMusic));
        rows.add(row(model, "launcher.effects").bar(() -> LauncherValues.getLevel(model.getOptions().effectsVolume()),
                                                    LauncherValues.VOLUME_LEVELS)
                                               .onRepeatedChange(model::changeEffects));
        return new LauncherPanel(() -> model.text(SOUND), rows, List.of(done(model, navigator)));
    }

    /**
     * Create the panel of the controls: the joystick of the original options (one or two buttons), the assisted jump
     * (requirement P4), the keys of each player of the keyboard, and the touch controls on a device that has them.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The panel.
     */
    public static LauncherPanel controls(LauncherModel model, LauncherNavigator navigator)
    {
        final BooleanSupplier touch = () -> model.getFeatures().touch();
        final BooleanSupplier up = () -> model.getOptions().jumpWithUp();
        final BooleanSupplier left = () -> model.getOptions().touchLeftHanded();
        final List<LauncherRow> rows = new ArrayList<>();
        rows.add(row(model, "menu.joystick").value(pick(model, up, "menu.joystick-1", "menu.joystick-2"))
                                            .onChange(direction -> model.getControls().toggleJoystick())
                                            .hint(pick(model,
                                                       up,
                                                       "launcher.hint.joystick-1",
                                                       "launcher.hint.joystick-2")));
        rows.add(toggle(model,
                        "launcher.assisted-jump",
                        () -> model.getOptions().assistedJump(),
                        model.getControls()::toggleAssistedJump));
        rows.add(row(model, "launcher.touch-size").value(model.getControls()::getTouchSizeText)
                                                  .onChange(model.getControls()::changeTouchSize)
                                                  .shownWhen(touch));
        rows.add(row(model, "launcher.touch-side").value(pick(model, left, "launcher.side.left", "launcher.side.right"))
                                                  .onChange(direction -> model.getControls().toggleTouchSide())
                                                  .shownWhen(touch));
        rows.add(LauncherRow.space());
        for (int i = 0; i < PlayerBindings.PLAYERS; i++)
        {
            final int player = i;
            final Runnable open = () -> navigator.open(() -> keys(model, navigator, player));
            rows.add(new LauncherRow(getKeysTitle(model, player)).onActivate(open));
        }
        return new LauncherPanel(() -> model.text(CONTROLS), rows, List.of(done(model, navigator)));
    }

    /**
     * Create the panel of the keys of a player: a row per action of {@link PlayerBindings#getActions(int)} with its
     * keys and its buttons of the gamepad, whose confirmation waits for the key or the button to give it, its value
     * then {@value #WAITED}, and the keys and buttons of a first start.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @param player The index of the player.
     * @return The panel.
     */
    public static LauncherPanel keys(LauncherModel model, LauncherNavigator navigator, int player)
    {
        final List<LauncherRow> rows = new ArrayList<>();
        final AtomicReference<Action> waited = new AtomicReference<>();
        final Supplier<String> waiting = () -> navigator.isCapturing() ? model.text("launcher.hint.press") : null;
        for (final Action action : PlayerBindings.getActions(player))
        {
            final BooleanSupplier asked = () -> navigator.isCapturing() && action.equals(waited.get());
            final Runnable capture = () ->
            {
                waited.set(action);
                navigator.capture(code -> LauncherKeys.give(model, player, action, code));
            };
            final Supplier<String> keys = () -> asked.getAsBoolean() ? WAITED : getKeys(model, player, action);
            rows.add(row(model, KEY_PREFIX + action.name()).value(keys)
                                                           .reserve(() -> getKeys(model, player, action))
                                                           .onActivate(capture)
                                                           .hint(waiting));
        }
        final Runnable restore = () -> LauncherKeys.reset(model, player);
        final LauncherRow reset = row(model, "launcher.keys-reset").onActivate(restore);
        return new LauncherPanel(getKeysTitle(model, player), rows, List.of(reset, done(model, navigator)));
    }

    /**
     * Get the title of the keys of a player, which is also the text of the row that opens their panel.
     * 
     * @param model The model.
     * @param player The index of the player.
     * @return The text, which names the players after the first one.
     */
    private static Supplier<String> getKeysTitle(LauncherModel model, int player)
    {
        return () -> player == 0 ? model.text(KEYS) : model.text(KEYS_OF_PLAYER, Integer.valueOf(player + 1));
    }

    /**
     * Get the keys and the buttons of an action of a player as the panel shows them.
     * 
     * @param model The model.
     * @param player The index of the player.
     * @param action The action.
     * @return The names of its keys and of its buttons.
     */
    private static String getKeys(LauncherModel model, int player, Action action)
    {
        return LauncherKeys.getFullText(model.getOptions().getBindingsOf(player + 1).get(player), action);
    }

    /**
     * Create a row.
     * 
     * @param model The model.
     * @param key The key of the text of the row.
     * @return The row.
     */
    private static LauncherRow row(LauncherModel model, String key)
    {
        return new LauncherRow(() -> model.text(key));
    }

    /**
     * Get a text that depends on a condition.
     * 
     * @param model The model.
     * @param condition The condition.
     * @param met The key of the text when the condition is met.
     * @param other The key of the text when it is not.
     * @return The text.
     */
    private static Supplier<String> pick(LauncherModel model, BooleanSupplier condition, String met, String other)
    {
        return () -> model.text(condition.getAsBoolean() ? met : other);
    }

    /**
     * Create a row whose value is on or off, switched by left, right and the confirmation, with what the panel says
     * of it under the key {@code launcher.hint.<name>} for the row {@code launcher.<name>}.
     * 
     * @param model The model.
     * @param key The key of the text of the row.
     * @param value Tells the value.
     * @param toggle Switches the value.
     * @return The row.
     */
    private static LauncherRow toggle(LauncherModel model, String key, BooleanSupplier value, Runnable toggle)
    {
        final String hint = key.replace(PREFIX, HINT_PREFIX);
        return row(model, key).value(pick(model, value, "launcher.on", "launcher.off"))
                              .onChange(direction -> toggle.run())
                              .hint(() -> model.text(hint));
    }

    /**
     * Create a row that opens a panel.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @param key The key of the text of the row.
     * @param panel Creates the panel.
     * @return The row.
     */
    private static LauncherRow link(LauncherModel model,
                                    LauncherNavigator navigator,
                                    String key,
                                    BiFunction<LauncherModel, LauncherNavigator, LauncherPanel> panel)
    {
        return row(model, key).onActivate(() -> navigator.open(() -> panel.apply(model, navigator)));
    }

    /**
     * Create the row that comes back to the panel before.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The row.
     */
    private static LauncherRow done(LauncherModel model, LauncherNavigator navigator)
    {
        return row(model, DONE).onActivate(navigator::back);
    }

    /**
     * Get what creates the first panel for a page.
     * 
     * @param model The model.
     * @return The factory, given the navigator.
     */
    public static Function<LauncherNavigator, LauncherPanel> first(LauncherModel model)
    {
        return navigator -> home(model, navigator);
    }
}
