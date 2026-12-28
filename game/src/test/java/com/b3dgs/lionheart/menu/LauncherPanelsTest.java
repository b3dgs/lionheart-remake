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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.input.GamepadAxis;
import com.b3dgs.lionengine.input.GamepadButton;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.save.BestTime;
import com.b3dgs.lionheart.save.BestTimes;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link LauncherPanels}: the rows of each panel over the model, and their place in the frame in every language.
 */
final class LauncherPanelsTest
{
    /** The panels, by their factory. */
    private static final List<BiFunction<LauncherModel, LauncherNavigator, LauncherPanel>> PANELS =
            List.of(LauncherPanels::home,
                    LauncherPanels::options,
                    LauncherPanels::display,
                    LauncherPanels::sound,
                    LauncherPanels::controls,
                    (launcher, navigator) -> LauncherPanels.keys(launcher, navigator, 0),
                    (launcher, navigator) -> LauncherPanels.keys(launcher, navigator, 1));
    /** A measure of 12 pixels per character in the large font and 7 in the small one. */
    private static final LauncherLayout.Measure MEASURE = (text, large) -> text.length() * (large ? 12 : 7);
    /** The layout of the frame of the base view. */
    private static final LauncherLayout LAYOUT = new LauncherLayout(640, 480, true);

    /** The fixture. */
    private final LauncherFixture fixture = new LauncherFixture();
    /** The model. */
    private final LauncherModel model = fixture.model();
    /** What the player did. */
    private final MenuInput input = new MenuInput();

    /**
     * Find a row of a panel by its text.
     * 
     * @param panel The panel.
     * @param label The text of the row.
     * @return The row.
     */
    private static LauncherRow row(LauncherPanel panel, String label)
    {
        return panel.getAll().stream().filter(row -> label.equals(row.getLabel())).findFirst().orElseThrow();
    }

    /**
     * Get the texts of the rows shown of a panel.
     * 
     * @param panel The panel.
     * @return The texts.
     */
    private static List<String> labels(LauncherPanel panel)
    {
        return panel.getShown().stream().map(LauncherRow::getLabel).toList();
    }

    /**
     * Press the confirmation on a row of the page.
     * 
     * @param page The page.
     * @param label The text of the row.
     */
    private void confirm(LauncherPage page, String label)
    {
        final LauncherPlan plan = LAYOUT.plan(page.getPanel(), MEASURE);
        final int index = labels(page.getPanel()).indexOf(label);
        page.hover(plan, plan.getCenterX(), plan.getRowY(index - page.getScroll()) + 2.0);
        assertEquals(label, page.getCursorRow().getLabel());
        page.update(input.clear().act(true, false), plan);
        input.clear();
    }

    /**
     * Test the first panel: what is played, then the actions; neither the story set nor the stage is shown for
     * the training, which has its own.
     */
    @Test
    void testHome()
    {
        final LauncherPage page = new LauncherPage(LauncherPanels.first(model));
        final LauncherPanel home = page.getPanel();

        assertTrue(home.logo());
        assertEquals("Lionheart Remake", home.heading().get());
        assertEquals(List.of("Game mode", "Story set", "Difficulty", "Start game", "Options", "Quit"), labels(home));
        assertEquals(List.of("Continue", "Start game", "Options", "Quit"),
                     home.actions().stream().map(LauncherRow::getLabel).toList());
        assertFalse(row(home, "Continue").isShown(), "no saved story");
        assertEquals("Story", row(home, "Game mode").getValue());
        assertEquals("Original", row(home, "Story set").getValue());
        assertEquals("Normal", row(home, "Difficulty").getValue());
        assertNull(row(home, "Game mode").getHint());

        row(home, "Game mode").change(1);
        assertEquals("Training", row(home, "Game mode").getValue());
        assertEquals(List.of("Game mode", "Difficulty", "Start game", "Options", "Quit"), labels(home));
        assertTrue(row(home, "Start game").isEnabled());
        assertNull(row(home, "Start game").getHint(), "no time for the training");
    }

    /**
     * Test the first panel for the random mode: the seed, with what the panel says of it, neither the story set nor the
     * stage.
     */
    @Test
    void testHomeRandom()
    {
        final LauncherPage page = new LauncherPage(LauncherPanels.first(model));
        final LauncherPanel home = page.getPanel();

        row(home, "Game mode").change(1);
        row(home, "Game mode").change(1);
        assertEquals("Random", row(home, "Game mode").getValue());
        assertEquals(List.of("Game mode", "Difficulty", "Seed", "Start game", "Options", "Quit"), labels(home));
        assertEquals("0", row(home, "Seed").getValue());
        assertTrue(row(home, "Seed").isRepeating());
        assertEquals("The same number makes the same level", row(home, "Seed").getHint());
        assertNull(row(home, "Start game").getHint());
        row(home, "Seed").change(-1);
        assertEquals("9999", row(home, "Seed").getValue());
    }

    /**
     * Test the first panel for the speedrun: the stage, its best time, the start and the quit.
     */
    @Test
    void testHomeSpeedrun()
    {
        final LauncherPage page = new LauncherPage(LauncherPanels.first(model));
        final LauncherPanel home = page.getPanel();

        model.changeMode(3);
        assertEquals("Speedrun", row(home, "Game mode").getValue());
        assertEquals(List.of("Game mode", "Story set", "Difficulty", "Stage", "Start game", "Options", "Quit"),
                     labels(home));
        assertEquals("1-1", row(home, "Stage").getValue());
        assertTrue(row(home, "Stage").isRepeating());
        assertEquals("No best time yet", row(home, "Game mode").getHint());
        fixture.saves.setBestTimes(BestTimes.NONE.with(new BestTime("lionheart", "1-1", "normal", 150L)));
        assertEquals("Best time 0:03.00", row(home, "Start game").getHint());

        confirm(page, "Start game");
        confirm(page, "Quit");
        assertEquals(List.of("start", "quit"), fixture.asked);
    }

    /**
     * Test the first panel for the battle: no story set nor stage, what to do before a first time, then the longest
     * time held in the difficulty chosen.
     */
    @Test
    void testHomeBattle()
    {
        final LauncherPage page = new LauncherPage(LauncherPanels.first(model));
        final LauncherPanel home = page.getPanel();

        model.changeMode(4);
        assertEquals("Battle", row(home, "Game mode").getValue());
        assertEquals(List.of("Game mode", "Difficulty", "Start game", "Options", "Quit"), labels(home));
        assertEquals("Stay alive until the last wave", row(home, "Game mode").getHint());
        fixture.saves.setBestTimes(BestTimes.NONE.with(new BestTime("battle", "battle", "normal", 1900L)));
        assertEquals("Best time 0:38.00", row(home, "Start game").getHint());

        confirm(page, "Start game");
        assertEquals(List.of("start"), fixture.asked);
    }

    /**
     * Test the first panel for the versus: the mode alone, no difficulty, and what decides it.
     */
    @Test
    void testHomeVersus()
    {
        final LauncherPage page = new LauncherPage(LauncherPanels.first(model));
        final LauncherPanel home = page.getPanel();

        model.changeMode(5);
        assertEquals("Versus", row(home, "Game mode").getValue());
        assertEquals(List.of("Game mode", "Start game", "Options", "Quit"), labels(home));
        assertEquals("Two players: the last one alive wins", row(home, "Start game").getHint());

        confirm(page, "Start game");
        assertEquals(List.of("start"), fixture.asked);
    }

    /**
     * Test the first panel for the co-op: the rows of the story and the choice of the views, written with the options,
     * and what it is.
     */
    @Test
    void testHomeCoop()
    {
        final LauncherPage page = new LauncherPage(LauncherPanels.first(model));
        final LauncherPanel home = page.getPanel();
        final List<String> story = new ArrayList<>(labels(home));

        model.changeMode(6);
        assertEquals("Co-op", row(home, "Game mode").getValue());
        story.add(3, "Screen");
        assertEquals(story, labels(home));
        assertEquals("Shared", row(home, "Screen").getValue());
        assertEquals("Two players on one screen", row(home, "Start game").getHint());

        row(home, "Screen").change(1);
        assertTrue(model.getOptions().splitScreen());
        assertEquals("Split", row(home, "Screen").getValue());
        assertEquals("Two players, half of the screen each", row(home, "Start game").getHint());
        row(home, "Screen").change(-1);
        assertEquals("Shared", row(home, "Screen").getValue());

        confirm(page, "Start game");
        assertEquals(List.of("start"), fixture.asked);
    }

    /**
     * Test the first panel for a mode the game cannot play yet: it cannot be started and the panel says so. A platform
     * that cannot quit has no such row.
     */
    @Test
    void testHomeUnavailable()
    {
        final LauncherPage page = new LauncherPage(LauncherPanels.first(model));
        final LauncherPanel home = page.getPanel();

        model.changeMode(7);
        assertEquals("Network", row(home, "Game mode").getValue());
        assertFalse(row(home, "Start game").isEnabled());
        assertEquals("The network cannot be used", row(home, "Start game").getHint());
        row(home, "Start game").activate();
        assertTrue(fixture.asked.isEmpty());

        final LauncherFixture plain = new LauncherFixture();
        final LauncherModel fixed = plain.model(new LauncherModel.Features(filter -> false, false, false, false, "en"), true);
        final LauncherPanel original = new LauncherPage(LauncherPanels.first(fixed)).getPanel();
        fixed.changeMode(7);
        assertEquals("Not with the original display", row(original, "Start game").getHint());

        final LauncherModel other = new LauncherFixture().model(model.getFeatures(), false);
        assertFalse(labels(LauncherPanels.home(other, page)).contains("Quit"), "a platform that cannot quit");
    }

    /**
     * Test the options: the language, the level of the sword, a space, then a row per subject that opens its panel, and
     * the way back.
     */
    @Test
    void testOptions()
    {
        final LauncherPage page = new LauncherPage(LauncherPanels.first(model));
        confirm(page, "Options");

        assertEquals("Options", page.getPanel().heading().get());
        assertFalse(page.getPanel().logo());
        assertEquals(List.of("Language", "Sword level", "", "Display", "Sound", "Controls", "Done"), labels(page.getPanel()));
        for (final String subject : List.of("Display", "Sound", "Controls"))
        {
            confirm(page, subject);
            assertEquals(subject, page.getPanel().heading().get());
            assertEquals(2, page.getDepth());
            confirm(page, "Done");
            assertEquals(1, page.getDepth());
        }
        confirm(page, "Done");
        assertEquals(0, page.getDepth());
        assertTrue(page.getPanel().logo());
    }

    /**
     * Test the level of the sword in the options: on at a first start, switched by its row, off and set by the option
     * "Original game", then back with the choice of the player.
     */
    @Test
    void testSwordLevel()
    {
        final LauncherPanel panel = LauncherPanels.options(model, new LauncherPage(LauncherPanels.first(model)));
        final LauncherRow sword = row(panel, "Sword level");

        assertEquals("On", sword.getValue());
        assertEquals("The sword and its level in the panel", sword.getHint());
        sword.change(1);
        assertFalse(fixture.options().swordLevel());
        assertEquals("Off", sword.getValue());
        sword.change(1);
        assertTrue(fixture.options().swordLevel());
        assertEquals("On", sword.getValue());

        model.getPicture().toggleOriginalGame();
        assertEquals("Off", sword.getValue(), "never in the original game");
        assertFalse(sword.isEnabled());
        assertEquals("Set by Original game", sword.getHint());
        model.getPicture().toggleSwordLevel();
        assertTrue(fixture.options().swordLevel(), "the choice is kept");
        model.getPicture().toggleOriginalGame();
        assertEquals("On", sword.getValue());
        sword.activate();
        assertFalse(fixture.options().swordLevel());
    }

    /**
     * Test the display: its rows and their values, switched by the rows, and what the panel says of them.
     */
    @Test
    void testDisplay()
    {
        final LauncherPanel panel = LauncherPanels.display(model, new LauncherPage(LauncherPanels.first(model)));

        assertEquals(List.of("Original game", "View", "Filter", "Whole scaling", "Vsync", "Dynamic effects", "Done"),
                     labels(panel));
        assertEquals("Off", row(panel, "Original game").getValue());
        assertEquals("The whole game as on the Amiga", row(panel, "Original game").getHint());
        assertEquals("Wide", row(panel, "View").getValue());
        assertEquals("Applied when the game starts", row(panel, "View").getHint());
        row(panel, "Filter").change(1);
        assertEquals("Smooth", row(panel, "Filter").getValue());
        assertEquals("Off", row(panel, "Whole scaling").getValue());
        row(panel, "Whole scaling").activate();
        assertEquals("On", row(panel, "Whole scaling").getValue());
        assertEquals("Whole pixels only, with borders", row(panel, "Whole scaling").getHint());
        assertEquals("On", row(panel, "Dynamic effects").getValue());
        row(panel, "Dynamic effects").activate();
        assertEquals("Off", row(panel, "Dynamic effects").getValue());
        assertFalse(fixture.options().dynamicEffects());
        assertEquals("Effects of the cinematics and the play", row(panel, "Dynamic effects").getHint());
    }

    /**
     * Test the row of the vertical synchronization: on at a first start, with what the panel says of it, after the
     * scaling; it is not there where the platform fixes the synchronization.
     */
    @Test
    void testVerticalSync()
    {
        final LauncherPanel panel = LauncherPanels.display(model, new LauncherPage(LauncherPanels.first(model)));
        assertEquals(List.of("Original game", "View", "Filter", "Whole scaling", "Vsync", "Dynamic effects", "Done"),
                     labels(panel));
        assertEquals("On", row(panel, "Vsync").getValue());
        assertEquals("Avoids tears in the picture", row(panel, "Vsync").getHint());
        row(panel, "Vsync").change(1);
        assertEquals("Off", row(panel, "Vsync").getValue());
        assertFalse(fixture.options().verticalSync());

        final LauncherModel fixed = new LauncherFixture().model(new LauncherModel.Features(filter -> true,
                                                                                           false,
                                                                                           true,
                                                                                           false,
                                                                                           "en"),
                                                                true);
        assertEquals(List.of("Original game", "View", "Filter", "Whole scaling", "Dynamic effects", "Done"),
                     labels(LauncherPanels.display(fixed, new LauncherPage(LauncherPanels.first(fixed)))));
    }

    /**
     * Test the display in the original game: the view and the dynamic effects set by the option, the filter free, the
     * choices back when the option is off.
     */
    @Test
    void testDisplayOriginalGame()
    {
        final LauncherPanel panel = LauncherPanels.display(model, new LauncherPage(LauncherPanels.first(model)));

        row(panel, "Original game").change(-1);
        assertTrue(fixture.options().originalGame());
        assertEquals("On", row(panel, "Original game").getValue());
        assertEquals("Original", row(panel, "View").getValue());
        assertFalse(row(panel, "View").isEnabled());
        assertEquals("Set by Original game", row(panel, "View").getHint());
        assertEquals("Off", row(panel, "Dynamic effects").getValue(), "none in the original game");
        assertFalse(row(panel, "Dynamic effects").isEnabled());
        assertEquals("Set by Original game", row(panel, "Dynamic effects").getHint());
        assertTrue(row(panel, "Filter").isEnabled(), "the filter stays free");
        row(panel, "Original game").activate();
        assertFalse(fixture.options().originalGame());
        assertEquals("Wide", row(panel, "View").getValue());
        assertEquals("On", row(panel, "Dynamic effects").getValue());
    }

    /**
     * Test the display on the original display: the option "Original game" forced, the view and the dynamic effects
     * fixed, the cursor on the first row that is enabled.
     */
    @Test
    void testDisplayFixed()
    {
        final LauncherFixture plain = new LauncherFixture();
        final LauncherModel fixed = plain.model(new LauncherModel.Features(filter -> false, false, false, false, "en"), true);
        final LauncherPanel other = LauncherPanels.display(fixed, new LauncherPage(LauncherPanels.first(fixed)));
        assertFalse(row(other, "Original game").isEnabled());
        assertEquals("On", row(other, "Original game").getValue(), "forced by the original display");
        assertEquals("Fixed by the original display", row(other, "Original game").getHint());
        assertFalse(row(other, "Original game").activate());
        assertFalse(row(other, "View").isEnabled());
        assertEquals("Original", row(other, "View").getValue());
        assertEquals("Fixed by the original display", row(other, "View").getHint());
        assertTrue(row(other, "View").isChoice(), "the cursor goes there to read why");
        assertFalse(row(other, "Dynamic effects").isEnabled());
        assertEquals("Fixed by the original display", row(other, "Dynamic effects").getHint());
        assertFalse(row(other, "Dynamic effects").activate());
        assertTrue(plain.options().dynamicEffects(), "not written");
        final LauncherPage page = new LauncherPage(navigator -> other);
        assertEquals("Filter", page.getCursorRow().getLabel(), "the cursor starts on the first row that is enabled");
    }

    /**
     * Test the sound: a bar per volume, changed by its row while the direction is held.
     */
    @Test
    void testSound()
    {
        final LauncherPanel panel = LauncherPanels.sound(model, new LauncherPage(LauncherPanels.first(model)));

        assertEquals(List.of("Music", "Sound effects", "Done"), labels(panel));
        assertEquals(10, row(panel, "Music").getBar());
        assertEquals(LauncherValues.VOLUME_LEVELS, row(panel, "Music").getLevels());
        assertTrue(row(panel, "Music").isRepeating());
        row(panel, "Music").change(-1);
        row(panel, "Sound effects").change(-1);
        row(panel, "Sound effects").change(-1);
        assertEquals(9, row(panel, "Music").getBar());
        assertEquals(8, row(panel, "Sound effects").getBar());
    }

    /**
     * Test the controls: the joystick, the assisted jump, the keys, and the touch controls only on a device that has
     * them.
     */
    @Test
    void testControls()
    {
        final LauncherPanel panel = LauncherPanels.controls(model, new LauncherPage(LauncherPanels.first(model)));

        assertEquals(List.of("Joystick",
                             "Assisted jump",
                             "Touch size",
                             "Touch pad",
                             "",
                             "Keys",
                             "Keys of player 2",
                             "Done"),
                     labels(panel));
        assertEquals("1 Button", row(panel, "Joystick").getValue());
        assertEquals("Up jumps, as in the original", row(panel, "Joystick").getHint());
        row(panel, "Joystick").change(1);
        assertEquals("2 Buttons", row(panel, "Joystick").getValue());
        assertEquals("Only the jump button jumps", row(panel, "Joystick").getHint());
        row(panel, "Assisted jump").activate();
        assertEquals("On", row(panel, "Assisted jump").getValue());
        assertEquals("Medium", row(panel, "Touch size").getValue());
        assertEquals("Right hand", row(panel, "Touch pad").getValue());
        row(panel, "Touch pad").change(1);
        assertEquals("Left hand", row(panel, "Touch pad").getValue());

        final LauncherModel desktop = new LauncherFixture().model(new LauncherModel.Features(filter -> true,
                                                                                             false,
                                                                                             true,
                                                                                             true,
                                                                                             "en"),
                                                                  true);
        assertEquals(List.of("Joystick", "Assisted jump", "", "Keys", "Keys of player 2", "Done"),
                     labels(LauncherPanels.controls(desktop, new LauncherPage(LauncherPanels.first(desktop)))));
    }

    /**
     * Test the keys of the second player: the actions of the play only, on keys that the first one does not have; a
     * key of the first one given to him goes to the first one in exchange, and the keys of a first start.
     */
    @Test
    void testKeysOfSecondPlayer()
    {
        final LauncherPage page = new LauncherPage(LauncherPanels.first(model));
        page.open(() -> LauncherPanels.controls(model, page));
        assertTrue(row(page.getPanel(), "Keys of player 2").activate());
        final LauncherPanel panel = page.getPanel();

        assertEquals("Keys of player 2", panel.heading().get());
        assertEquals(List.of("Left", "Right", "Up", "Down", "Jump", "Sword", "Default keys", "Done"), labels(panel));
        assertEquals("Z / PAD LEFT", row(panel, "Left").getValue());
        assertEquals("V / A", row(panel, "Jump").getValue());

        confirm(page, "Jump");
        page.update(input.clear().code(Key.SPACE), LAYOUT.plan(panel, MEASURE));
        assertEquals("SPACE / A", row(panel, "Jump").getValue());
        final LauncherPanel first = LauncherPanels.keys(model, page, 0);
        assertEquals("V / A", row(first, "Jump").getValue(), "exchanged");

        assertTrue(row(panel, "Default keys").activate());
        assertEquals("Q / A", row(panel, "Jump").getValue(), "the first player keeps V");
        assertTrue(row(first, "Default keys").activate());
        assertEquals("SPACE / A", row(first, "Jump").getValue());
        assertTrue(row(panel, "Default keys").activate());
        assertEquals("V / A", row(panel, "Jump").getValue());
    }

    /**
     * Test the keys: a row per action with its keys and its buttons; its confirmation waits for one, the panel says so,
     * and the key or the button pressed is given to the action, the other one kept; the keys of a first start.
     */
    @Test
    void testKeys()
    {
        final LauncherPage page = new LauncherPage(LauncherPanels.first(model));
        page.open(() -> LauncherPanels.keys(model, page, 0));
        final LauncherPanel panel = page.getPanel();

        assertEquals(List.of("Left", "Right", "Up", "Down", "Jump", "Sword", "Pause", "Quit", "Default keys", "Done"),
                     labels(panel));
        assertEquals("Keys", panel.heading().get());
        assertEquals("SPACE / A", row(panel, "Jump").getValue());
        assertNull(row(panel, "Jump").getHint());

        confirm(page, "Jump");
        assertTrue(page.isCapturing());
        assertEquals("...", row(panel, "Jump").getValue());
        assertEquals("LEFT / PAD LEFT", row(panel, "Left").getValue());
        assertEquals("Press a key or a pad button", row(panel, "Jump").getHint());
        page.update(input.clear().code(Key.J), LAYOUT.plan(panel, MEASURE));
        assertFalse(page.isCapturing());
        assertEquals("J / A", row(panel, "Jump").getValue());
        assertEquals(List.of("bindings 2"), fixture.asked);

        confirm(page, "Jump");
        page.update(input.clear().code(GamepadAxis.RIGHT_TRIGGER), LAYOUT.plan(panel, MEASURE));
        assertEquals("J / RT", row(panel, "Jump").getValue());

        confirm(page, "Default keys");
        assertEquals("SPACE / A", row(panel, "Jump").getValue());
    }

    /**
     * Test the longest names of a key and of a button given to an action, in every language: the panel keeps all its rows
     * and the value stays inside the frame picture; the columns do not move while the key is waited for.
     */
    @Test
    void testLongestKeysFit()
    {
        final ViewSize play = new ViewSize(320, 240);
        final LauncherLayout layout = LauncherLayout.of(MenuFrame.doubled(play), play);
        final LauncherScreen screen = new LauncherScreen(LauncherFixture.RESOURCES, new RecordingBackend(), layout);
        for (final String language : Strings.LANGUAGES)
        {
            final LauncherModel translated = new LauncherFixture().model(new LauncherModel.Features(filter -> true,
                                                                                                    true,
                                                                                                    true,
                                                                                                    true,
                                                                                                    language),
                                                                         true);
            LauncherKeys.give(translated, 0, Actions.LEFT, Key.NUMPAD_SUBTRACT);
            LauncherKeys.give(translated, 0, Actions.LEFT, GamepadButton.DPAD_DOWN);
            LauncherKeys.give(translated, 0, Actions.JUMP, Key.CONTROL_RIGHT);
            final LauncherPage page = new LauncherPage(LauncherPanels.first(translated));
            page.open(() -> LauncherPanels.keys(translated, page, 0));
            final LauncherPlan plan = screen.plan(page.getPanel());
            final String value = page.getPanel().rows().get(0).getValue();
            assertEquals("NUM SUBTRACT / PAD DOWN", value);
            assertTrue(plan.getValueTextX() + screen.getWidth(value, plan.isLarge())
                       <= layout.getBoxX() + layout.getBoxWidth() - LauncherLayout.EDGE, language);
            assertEquals(page.getPanel().getShown().size(), plan.getRows(), language);

            page.getPanel().rows().get(0).activate();
            assertEquals("...", page.getPanel().rows().get(0).getValue());
            assertEquals(plan.getValueX(), screen.plan(page.getPanel()).getValueX(), language);
        }
        screen.close();
    }

    /**
     * Test the place of the panels in every language, with the fonts of the game, the option "Original game" off and
     * on: in the frames of the original and base views and of the wide view every panel is drawn in the large font, all
     * its rows shown, the text of every row ends before the values and every value is inside its room.
     */
    @Test
    void testPanelsFitInEveryLanguage()
    {
        final List<String> problems = new ArrayList<>();
        for (final ViewSize play : List.of(new ViewSize(320, 240), new ViewSize(426, 240)))
        {
            final LauncherLayout layout = LauncherLayout.of(MenuFrame.doubled(play), play);
            final LauncherScreen screen = new LauncherScreen(LauncherFixture.RESOURCES, new RecordingBackend(), layout);
            for (final String language : Strings.LANGUAGES)
            {
                final LauncherFixture other = new LauncherFixture();
                final LauncherModel translated = other.model(new LauncherModel.Features(filter -> true,
                                                                                        true,
                                                                                        true,
                                                                                        true,
                                                                                        language),
                                                             true);
                translated.changeLanguage(-1);
                translated.changeLanguage(1);
                translated.getSeed().change(-1);
                LauncherContinueTest.save(other.saves, "lionheart", "normal", "7-2", 1);
                assertTrue(translated.getContinue().isOffered());
                for (final int modes : new int[]
                {
                    2, 1, 0
                })
                {
                    translated.changeMode(modes);
                    if (modes == 0)
                    {
                        translated.getPicture().toggleOriginalGame();
                    }
                    final LauncherPage page = new LauncherPage(LauncherPanels.first(translated));
                    final List<BiFunction<LauncherModel, LauncherNavigator, LauncherPanel>> panels =
                                                                                                   new ArrayList<>(PANELS);
                    panels.addAll(ShownNetwork.createPanels().values());
                    for (final BiFunction<LauncherModel, LauncherNavigator, LauncherPanel> factory : panels)
                    {
                        final LauncherPanel panel = factory.apply(translated, page);
                        final LauncherPlan plan = screen.plan(panel);
                        final String name = play.width() + " " + language + " " + panel.heading().get();
                        if (!plan.isLarge())
                        {
                            problems.add(name + ": small font");
                        }
                        if (panel.getShown().size() > plan.getRows())
                        {
                            problems.add(name + ": " + panel.getShown().size() + " rows for " + plan.getRows());
                        }
                        for (final LauncherRow row : panel.getShown())
                        {
                            final int label = screen.getWidth(row.getLabel(), plan.isLarge());
                            if (row.hasValue() && plan.getLabelX() + label > plan.getValueX())
                            {
                                problems.add(name + ": text " + row.getLabel());
                            }
                            if (row.getValue() != null && screen.getWidth(row.getValue(), plan.isLarge()) > plan.getValueWidth())
                            {
                                problems.add(name + ": value " + row.getValue());
                            }
                        }
                    }
                }
            }
            screen.close();
        }
        assertEquals(List.of(), problems);
    }
}
