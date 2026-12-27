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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.GamepadAxis;
import com.b3dgs.lionengine.input.GamepadButton;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.save.BestTime;
import com.b3dgs.lionheart.save.BestTimes;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.OptionsFile;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.view.ViewMode;

/**
 * Test {@link LauncherModel}: each change of an option, what it asks of the game, and what is written.
 */
final class LauncherModelTest
{
    /** The fixture. */
    private final LauncherFixture fixture = new LauncherFixture();
    /** The model under test. */
    private final LauncherModel model = fixture.model();

    /**
     * Get the keys of an action of the first player as the panel shows them.
     * 
     * @param action The action.
     * @return The names of its keys.
     */
    private String keys(Action action)
    {
        return LauncherKeys.getText(fixture.options().getBindings(0), action);
    }

    /**
     * Test the mode: a ring over every mode, kept in the options; only a mode the game can play starts, the options
     * written first.
     * 
     * @throws IOException If the options written cannot be read.
     */
    @Test
    void testMode() throws IOException
    {
        assertEquals(GameMode.STORY, model.getMode());
        model.changeMode(-1);
        assertEquals(GameMode.NETWORK, model.getMode());
        model.start();
        assertTrue(fixture.asked.isEmpty(), "not available yet");

        model.changeMode(1);
        model.changeMode(1);
        model.changeMode(1);
        assertEquals(GameMode.RANDOM, model.getMode());
        model.changeMode(1);
        assertEquals(GameMode.SPEEDRUN, model.getMode());
        assertEquals("speedrun", fixture.options().mode());
        assertEquals(5, fixture.pings.size());
        assertFalse(fixture.storage.has(Saves.OPTIONS_KEY));
        model.start();
        assertEquals(List.of("start"), fixture.asked);
        final Options written = OptionsFile.decode(Saves.OPTIONS_KEY, fixture.storage.open(Saves.OPTIONS_KEY).readAllBytes());
        assertEquals("speedrun", written.mode());
    }

    /**
     * Test the quit: the options are written first, so that a choice of the first panel is kept.
     * 
     * @throws IOException If the options written cannot be read.
     */
    @Test
    void testQuit() throws IOException
    {
        model.changeMode(1);
        assertFalse(fixture.storage.has(Saves.OPTIONS_KEY));
        model.quit();

        assertEquals(List.of("quit"), fixture.asked);
        final byte[] written = fixture.storage.open(Saves.OPTIONS_KEY).readAllBytes();
        assertEquals("training", OptionsFile.decode(Saves.OPTIONS_KEY, written).mode());
    }

    /**
     * Test options that name a story set or a difficulty the game does not have, written by another version or by
     * hand: the model takes the first story set and its first difficulty, which the story can load; a stage the story
     * does not have is its first one.
     */
    @Test
    void testUnknownNames()
    {
        final LauncherFixture other = new LauncherFixture();
        other.saves.setOptions(other.options().change().story("gone").difficulty("nightmare").stage("9-9").build());
        final LauncherModel settled = other.model();

        assertEquals("lionheart", other.options().story());
        assertEquals(Options.DEFAULT_DIFFICULTY, other.options().difficulty());
        assertEquals("Normal", settled.getDifficultyText());
        assertEquals("1-1", settled.getStage());
        assertTrue(other.pings.isEmpty());

        final LauncherFixture known = new LauncherFixture();
        known.saves.setOptions(known.options().change().story("custom").difficulty("nightmare").build());
        final LauncherModel custom = known.model();
        assertEquals("custom", known.options().story());
        assertEquals(Options.DEFAULT_DIFFICULTY, known.options().difficulty());
        assertTrue(custom.getDifficulties().contains(Options.DEFAULT_DIFFICULTY));
        assertEquals("dusk", custom.getStage());
    }

    /**
     * Test the story set: a ring over the story sets of the game; the stage of the stage modes goes back to the first
     * of the new story, the difficulty is kept when the story has it.
     */
    @Test
    void testStory()
    {
        assertEquals(List.of("lionheart", "underworld", "desert", "third-cave", "custom"), model.getStories());
        assertEquals("lionheart", model.getStory());
        assertEquals("Original", model.getStoryText());
        assertEquals(new ResourceKey("stories/lionheart/story.json"), model.getStoryFile());
        assertEquals("1-1", model.getStage());

        model.changeDifficulty(1);
        model.changeStage(1);
        assertEquals("2-1", fixture.options().stage());
        model.changeStory(1);
        assertEquals("underworld", fixture.options().story());
        assertEquals("Underworld", model.getStoryText());
        assertEquals(List.of("u-1", "u-2", "u-e"), model.getStages());
        model.changeStory(1);
        assertEquals("desert", fixture.options().story());
        model.changeStory(1);
        assertEquals("third-cave", fixture.options().story());
        assertEquals("Third cave", model.getStoryText());
        assertEquals(List.of("2-3"), model.getStages());
        model.changeStage(1);
        assertEquals("2-3", model.getStage(), "a ring of one stage");
        model.changeStory(1);
        assertEquals("custom", fixture.options().story());
        assertEquals("Custom", model.getStoryText());
        assertEquals("hard", fixture.options().difficulty(), "kept");
        assertEquals("", fixture.options().stage());
        assertEquals("dusk", model.getStage());
        assertEquals(List.of("dusk", "meet-1", "meet-2"), model.getStages());
        assertEquals(new ResourceKey("worlds/custom/levels/dusk/stage.json"), model.getStageFile());
        model.changeStage(1);
        assertEquals("meet-1", model.getStage());

        model.changeStory(1);
        assertEquals("lionheart", model.getStory());
        fixture.saves.setOptions(fixture.options().change().story("unknown").build());
        assertEquals("lionheart", model.getStory(), "the first story set for a name the game does not have");
    }

    /**
     * Test the training: its own story and stage, whatever the story set and the stage chosen, which are kept.
     */
    @Test
    void testOwnStage()
    {
        fixture.saves.setOptions(fixture.options()
                                        .change()
                                        .mode(GameMode.TRAINING.getId())
                                        .story("custom")
                                        .stage("dusk")
                                        .build());
        assertEquals(new ResourceKey("stories/training/story.json"), model.getStoryFile());
        assertEquals(new ResourceKey("worlds/training/levels/training/stage.json"), model.getStageFile());
        assertEquals("custom", model.getStory());
        assertFalse(model.getStories().contains("training"), "not a story set of the menu");
        model.changeMode(1);
        assertEquals(new ResourceKey("stories/random/story.json"), model.getStoryFile());
        assertEquals(new ResourceKey("worlds/random/stage.json"), model.getStageFile());
        assertFalse(model.getStories().contains("random"), "not a story set of the menu");
        model.changeMode(1);
        assertEquals(new ResourceKey("worlds/custom/levels/dusk/stage.json"), model.getStageFile());
    }

    /**
     * Test the seed of the random mode: a ring from 0 to 9999, kept in the options; the next one after a level ended is
     * written at once, without a sound.
     * 
     * @throws IOException If the options written cannot be read.
     */
    @Test
    void testSeed() throws IOException
    {
        assertEquals(0, model.getSeed().get());
        model.getSeed().change(-1);
        assertEquals(9999, model.getSeed().get());
        model.getSeed().change(1);
        model.getSeed().change(1);
        assertEquals(1, model.getSeed().get());
        assertEquals(3, fixture.pings.size());
        assertFalse(fixture.storage.has(Saves.OPTIONS_KEY));

        model.getSeed().next();
        assertEquals(2, model.getSeed().get());
        assertEquals(3, fixture.pings.size());
        final byte[] written = fixture.storage.open(Saves.OPTIONS_KEY).readAllBytes();
        assertEquals(2, OptionsFile.decode(Saves.OPTIONS_KEY, written).seed());
        fixture.saves.setOptions(fixture.options().change().seed(Options.SEEDS - 1).build());
        model.getSeed().next();
        assertEquals(0, model.getSeed().get(), "a ring");
    }

    /**
     * Test the difficulty and the stage of the stage modes: rings over those of the story.
     */
    @Test
    void testDifficultyAndStage()
    {
        assertEquals(List.of("beginner", "normal", "hard", "lionhard"), model.getDifficulties());
        assertEquals("Normal", model.getDifficultyText());
        model.changeDifficulty(-1);
        model.changeDifficulty(-1);
        assertEquals("lionhard", fixture.options().difficulty());
        assertEquals("Lionhard", model.getDifficultyText());
        assertEquals(new ResourceKey("difficulties/lionhard.json"), model.getDifficultyFile());

        assertEquals(17, model.getStages().size());
        model.changeStage(-1);
        assertEquals("7-2", model.getStage());
        assertEquals(new ResourceKey("worlds/world-7/levels/7-2/stage.json"), model.getStageFile());
        model.changeStage(1);
        assertEquals("1-1", model.getStage());
    }

    /**
     * Test the language: a ring over the language of the system and the languages of the game; the texts follow at
     * once, and the game is told.
     */
    @Test
    void testLanguage()
    {
        assertEquals(7, LauncherModel.getLanguages().size());
        assertEquals("System", model.getLanguageText());
        assertEquals("Game mode", model.text("launcher.mode"));

        model.changeLanguage(1);
        assertEquals("en", fixture.options().language());
        assertEquals("English", model.getLanguageText());
        model.changeLanguage(1);
        assertEquals("fr", fixture.options().language());
        assertEquals("Mode de jeu", model.text("launcher.mode"));
        assertEquals("Français", model.getLanguageText());
        assertEquals(List.of("language en", "language fr"), fixture.asked);

        model.changeLanguage(-1);
        model.changeLanguage(-1);
        assertEquals(Options.SYSTEM_LANGUAGE, fixture.options().language());
        assertEquals("Mode de jeu", model.text("launcher.mode"), "the language of the system of the fixture");
        assertEquals("Temps 0:01.00", model.text("speedrun.time", "0:01.00"));
    }

    /**
     * Test the display: the view as a ring, not changed when the display fixes it; the filter as a ring over those
     * the renderer supports, and the scaling, told to the display at once; the flicker only where it is offered.
     */
    @Test
    void testDisplay()
    {
        assertEquals("Wide", model.getPicture().getViewText());
        model.getPicture().changeView(1);
        assertEquals(ViewMode.BASE, fixture.options().view(), "Base and Wide only, as a ring");
        model.getPicture().changeView(-1);
        assertEquals(ViewMode.WIDE, fixture.options().view());
        model.getPicture().changeView(-1);
        assertEquals(ViewMode.BASE, fixture.options().view());

        assertEquals(5, model.getPicture().getFilters().size());
        assertEquals("None", model.getPicture().getFilterText());
        model.getPicture().changeFilter(-1);
        assertEquals(OutputFilter.CRT.id(), fixture.options().filter());
        assertEquals("CRT", model.getPicture().getFilterText());
        model.getPicture().toggleScaling();
        assertEquals(List.of("display lionengine:crt false", "display lionengine:crt true"), fixture.asked);

        assertTrue(model.getPicture().isDynamicEffectsShown(), "on at a first start");
        model.getPicture().toggleDynamicEffects();
        assertFalse(fixture.options().dynamicEffects());
        assertFalse(model.getPicture().isDynamicEffectsShown());

        final LauncherFixture plain = new LauncherFixture();
        final LauncherModel fixed = plain.model(new LauncherModel.Features(filter -> false, false, false, false, "en"), false);
        fixed.getPicture().changeView(1);
        fixed.getPicture().toggleOriginalGame();
        fixed.getPicture().toggleDynamicEffects();
        assertTrue(plain.options().dynamicEffects(), "not written");
        assertFalse(fixed.getPicture().isDynamicEffectsShown(), "never on the original display");
        assertEquals(Options.DEFAULT_VIEW, plain.options().view(), "fixed by the display");
        assertFalse(plain.options().originalGame(), "not written");
        assertTrue(fixed.getPicture().isOriginalGame(), "forced by the original display");
        assertEquals("Original", fixed.getPicture().getViewText());
        assertEquals(List.of(OutputFilter.NONE.id()), fixed.getPicture().getFilters());
        assertNull(fixed.getRequests().quit());
        assertTrue(plain.pings.isEmpty());
    }

    /**
     * Test the vertical synchronization: on at a first start, told to the display at once, also in the original game;
     * nothing changes where the platform fixes it.
     */
    @Test
    void testVerticalSync()
    {
        assertTrue(fixture.options().verticalSync(), "on at a first start");
        model.getPicture().toggleVerticalSync();
        assertFalse(fixture.options().verticalSync());
        model.getPicture().toggleOriginalGame();
        model.getPicture().toggleVerticalSync();
        assertTrue(fixture.options().verticalSync(), "how the screen shows the picture, free in the original game");
        assertEquals(List.of("display lionengine:none false unsynchronized", "display lionengine:none false"),
                     fixture.asked);

        final LauncherFixture plain = new LauncherFixture();
        final LauncherModel fixed = plain.model(new LauncherModel.Features(filter -> true, false, true, false, "en"),
                                                true);
        fixed.getPicture().toggleVerticalSync();
        assertTrue(plain.options().verticalSync());
        assertTrue(plain.asked.isEmpty());
        assertTrue(plain.pings.isEmpty());
    }

    /**
     * Test the option "Original game": on, the view of the original shown and the view and the dynamic effects
     * set, the view chosen kept for the way back; off, the view chosen again.
     */
    @Test
    void testOriginalGame()
    {
        final LauncherModel played = fixture.model();
        assertFalse(played.getPicture().isOriginalGame());
        assertTrue(played.getPicture().isViewChosen());

        played.getPicture().toggleOriginalGame();
        assertTrue(fixture.options().originalGame());
        assertTrue(played.getPicture().isOriginalGame());
        assertFalse(played.getPicture().isViewChosen(), "set by the original game");
        assertEquals(ViewMode.ORIGINAL, fixture.options().playedView());
        assertEquals("Original", played.getPicture().getViewText());
        assertFalse(played.getPicture().isDynamicEffectsShown(), "none in the original game");
        played.getPicture().changeView(1);
        played.getPicture().toggleDynamicEffects();
        assertEquals(Options.DEFAULT_VIEW, fixture.options().view(), "set by the original game");
        assertTrue(fixture.options().dynamicEffects(), "kept for the way back");

        played.getPicture().toggleOriginalGame();
        assertFalse(fixture.options().originalGame());
        assertEquals(Options.DEFAULT_VIEW, fixture.options().playedView(), "the view chosen again");
        assertTrue(played.getPicture().isDynamicEffectsShown());
    }

    /**
     * Test the volumes: ten levels, one at a time, kept from 0 to 1, heard at once.
     */
    @Test
    void testVolumes()
    {
        assertEquals(10, LauncherValues.getLevel(fixture.options().musicVolume()));
        model.changeMusic(1);
        assertEquals(1.0, fixture.options().musicVolume());
        model.changeMusic(-1);
        model.changeMusic(-1);
        assertEquals(0.8, fixture.options().musicVolume());
        assertEquals(8, LauncherValues.getLevel(0.8));
        for (int i = 0; i < 12; i++)
        {
            model.changeEffects(-1);
        }
        assertEquals(0.0, fixture.options().effectsVolume());
        assertEquals("volumes 0.8 0.0", fixture.asked.get(fixture.asked.size() - 1));
        assertEquals(15, fixture.asked.size());
    }

    /**
     * Test the controls: the joystick, the assisted jump, the size and the hand of the touch controls.
     */
    @Test
    void testControls()
    {
        model.getControls().toggleJoystick();
        model.getControls().toggleAssistedJump();
        model.getControls().toggleTouchSide();
        assertFalse(fixture.options().jumpWithUp());
        assertTrue(fixture.options().assistedJump());
        assertTrue(fixture.options().touchLeftHanded());

        assertEquals("Medium", model.getControls().getTouchSizeText());
        model.getControls().changeTouchSize(1);
        assertEquals("Large", model.getControls().getTouchSizeText());
        model.getControls().changeTouchSize(1);
        assertEquals(0, fixture.options().touchSize());
        model.getControls().changeTouchSize(-1);
        assertEquals(Options.TOUCH_SIZES - 1, fixture.options().touchSize());
    }

    /**
     * Test the keys: a key then a button of the gamepad given to an action of the first player, who has them at once; a
     * button of the pointer and a stick change nothing; the keys and buttons of a first start.
     */
    @Test
    void testKeys()
    {
        assertEquals("SPACE", keys(Actions.JUMP));
        LauncherKeys.give(model, 0, Actions.JUMP, Key.W);
        assertEquals("W", keys(Actions.JUMP));
        assertEquals(List.of("bindings 2"), fixture.asked);
        assertArrayEquals(new int[]
        {
            GamepadButton.A, Key.W
        }, fixture.options().getBindings(0).getCodes(Actions.JUMP));

        LauncherKeys.give(model, 0, Actions.JUMP, PointerButton.RIGHT);
        LauncherKeys.give(model, 0, Actions.JUMP, GamepadAxis.LEFT_X);
        assertEquals(1, fixture.asked.size());
        LauncherKeys.give(model, 0, Actions.JUMP, GamepadButton.B);
        assertArrayEquals(new int[]
        {
            Key.W, GamepadButton.B
        }, fixture.options().getBindings(0).getCodes(Actions.JUMP));
        LauncherKeys.reset(model, 0);
        assertEquals("SPACE", keys(Actions.JUMP));
        assertEquals(3, fixture.asked.size());
    }

    /**
     * Test the buttons of the second player: his own, kept in the options, and not taken from the first player, as each
     * has his gamepad; his keys are exchanged with those of the first player.
     */
    @Test
    void testButtonsOfTheSecondPlayer()
    {
        LauncherKeys.give(model, 1, Actions.ATTACK, GamepadButton.A);
        LauncherKeys.give(model, 1, Actions.JUMP, Key.SPACE);
        final Bindings second = fixture.options().getBindings(1);
        assertEquals("G / A", LauncherKeys.getFullText(second, Actions.ATTACK));
        assertEquals("SPACE / -", LauncherKeys.getFullText(second, Actions.JUMP));
        final Bindings first = fixture.options().getBindings(0);
        assertEquals("V / A", LauncherKeys.getFullText(first, Actions.JUMP));
        assertEquals("CTRL RIGHT / X", LauncherKeys.getFullText(first, Actions.ATTACK));

        LauncherKeys.reset(model, 0);
        LauncherKeys.reset(model, 1);
        assertEquals("V / A", LauncherKeys.getFullText(fixture.options().getBindings(1), Actions.JUMP));
        assertEquals("G / X", LauncherKeys.getFullText(fixture.options().getBindings(1), Actions.ATTACK));
    }

    /**
     * Test the best time of the stage chosen: it follows the story set, the stage and the difficulty.
     */
    @Test
    void testBestTime()
    {
        final String none = "No best time yet";
        assertEquals(none, model.getBestText());
        fixture.saves.setBestTimes(BestTimes.NONE.with(new BestTime("lionheart", "1-1", "normal", 4173L))
                                                 .with(new BestTime("lionheart", "2-1", "normal", 50L))
                                                 .with(new BestTime("lionheart", "1-1", "hard", 100L)));
        assertEquals("Best time 1:23.46", model.getBestText());
        model.changeStage(1);
        assertEquals("Best time 0:01.00", model.getBestText());
        model.changeStage(-1);
        model.changeDifficulty(1);
        assertEquals("Best time 0:02.00", model.getBestText());
        model.changeDifficulty(1);
        assertEquals(none, model.getBestText());
        model.changeDifficulty(-1);
        model.changeStory(1);
        assertEquals(none, model.getBestText(), "another story set");
    }

    /**
     * Test the values: a time as minutes, seconds and hundredths of the steps at 50 per second, a ring.
     */
    @Test
    void testValues()
    {
        assertEquals("0:00.00", LauncherValues.formatTime(0L));
        assertEquals("0:00.98", LauncherValues.formatTime(49L));
        assertEquals("10:00.02", LauncherValues.formatTime(30001L));
        assertEquals("b", LauncherValues.next(List.of("a", "b"), "a", 1));
        assertEquals("b", LauncherValues.next(List.of("a", "b"), "a", -1));
        assertEquals("b", LauncherValues.next(List.of("a", "b"), "unknown", 1), "an unknown value counts as the first");
        assertEquals(1.0, LauncherValues.step(1.0, 1));
        assertEquals(0.0, LauncherValues.step(0.0, -1));
        assertEquals(0.5, LauncherValues.step(0.4, 1));
    }
}
