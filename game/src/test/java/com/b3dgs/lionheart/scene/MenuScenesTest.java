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
package com.b3dgs.lionheart.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.platform.DisplayMode;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.cinematic.Credits;
import com.b3dgs.lionheart.cinematic.CreditsLanguage;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.menu.MenuScene;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link MenuScenes}: the wiring of the menu in the scenes.
 */
final class MenuScenesTest
{
    /** Resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Frame size. */
    private static final ViewSize SIZE = new ViewSize(320, 240);

    /** Scenes switched to. */
    private final List<Scene> switched = new ArrayList<>();

    /**
     * Create the services.
     * 
     * @param saves The saves.
     * @return The services.
     */
    private static PlayServices services(Saves saves)
    {
        return new PlayServices(RESOURCES,
                                new RecordingBackend(),
                                Strings.load(RESOURCES, Strings.REFERENCE),
                                AudioSetup.createSilent(RESOURCES),
                                null,
                                null,
                                false,
                                saves);
    }

    /**
     * Create the saves.
     * 
     * @return The saves.
     */
    private static Saves saves()
    {
        return new Saves(new MemoryProvider(), new Log((level, message, error) ->
        {
            // Silent
        }));
    }

    /**
     * Create the menu scenes.
     * 
     * @param saves The saves.
     * @return The menu scenes.
     */
    private MenuScenes create(Saves saves)
    {
        return create(saves, 60);
    }

    /**
     * Create the menu scenes on a display.
     * 
     * @param saves The saves.
     * @param refreshRate The refresh rate of the display, hertz.
     * @return The menu scenes.
     */
    private MenuScenes create(Saves saves, int refreshRate)
    {
        return new MenuScenes(services(saves),
                              switched::add,
                              new CommandBuffer(SIZE.width(), SIZE.height(), 1024),
                              SIZE,
                              Actions.createPlayers(1),
                              false,
                              filter -> true,
                              refreshRate);
    }

    /**
     * Test that the menu needs the saves.
     */
    @Test
    void testNoSaves()
    {
        assertThrows(IllegalArgumentException.class, () -> create(null));
    }

    /**
     * Test the flicker of the option "Original game" (requirement V4): on a display of 50 hertz or a multiple of it
     * only, never when the rate is not known; with the 25 pictures of the flight (V5) at any rate. Without the option,
     * neither at any rate.
     */
    @Test
    void testFlicker()
    {
        final Saves saves = saves();
        for (final boolean original : new boolean[]
        {
            true, false
        })
        {
            saves.setOptions(saves.getOptions().change().originalGame(original).build());
            for (final int rate : new int[]
            {
                50, 100, 60, 144, DisplayMode.UNKNOWN
            })
            {
                final MenuScenes menus = create(saves, rate);
                final boolean offered = rate == 50 || rate == 100;
                assertEquals(offered, menus.getFeatures().flicker(), "Rate " + rate);
                assertEquals(original, menus.isOriginalGame(), "Rate " + rate);
                assertEquals(original && offered, menus.getServices().pictureOptions().flicker(), "Rate " + rate);
                assertEquals(original, menus.getServices().pictureOptions().halfRate(), "Rate " + rate);
            }
        }
        saves.setOptions(saves.getOptions().change().originalGame(true).build());
        assertFalse(services(saves).pictureOptions().flicker(), "no menus: the rate is not known");
        assertTrue(services(saves).pictureOptions().halfRate(), "no menus: the 25 pictures of the option");
    }

    /**
     * Test the original display: it forces the option "Original game", which the options do not hold.
     */
    @Test
    void testOriginalDisplay()
    {
        final Saves saves = saves();
        final MenuScenes menus = new MenuScenes(services(saves),
                                                switched::add,
                                                new CommandBuffer(SIZE.width(), SIZE.height(), 1024),
                                                SIZE,
                                                Actions.createPlayers(1),
                                                true,
                                                filter -> true,
                                                50);
        assertFalse(saves.getOptions().originalGame());
        assertTrue(menus.isOriginalGame());
        assertTrue(menus.getServices().pictureOptions().flicker());
        assertTrue(menus.getServices().pictureOptions().halfRate());
        assertFalse(menus.getServices().dynamicEffects());
    }

    /**
     * Test the credits of the extro: in the language of the texts, with the additions of the remake but in the original
     * game, which keeps the translations (docs/remake/credits.md).
     */
    @Test
    void testCredits()
    {
        final Saves saves = saves();
        final PlayServices base = new PlayServices(RESOURCES,
                                                   new RecordingBackend(),
                                                   Strings.load(RESOURCES, "fr"),
                                                   AudioSetup.createSilent(RESOURCES),
                                                   null,
                                                   null,
                                                   false,
                                                   saves);
        final Credits original = Credits.load(RESOURCES, Credits.EXTRO);
        final CreditsLanguage french = CreditsLanguage.load(RESOURCES, "fr");
        for (final boolean originalGame : new boolean[]
        {
            true, false
        })
        {
            final MenuScenes menus = new MenuScenes(base,
                                                    switched::add,
                                                    new CommandBuffer(SIZE.width(), SIZE.height(), 1024),
                                                    SIZE,
                                                    Actions.createPlayers(1),
                                                    originalGame,
                                                    filter -> true,
                                                    50);
            assertEquals(original.with(french, !originalGame),
                         CinematicScene.loadCredits(menus.getServices(), Credits.EXTRO));
        }
        assertEquals(Credits.NONE, CinematicScene.loadCredits(base, null));
    }

    /**
     * Test the first scene and the seams of the introduction and the extro.
     */
    @Test
    void testSeams()
    {
        final MenuScenes menus = create(saves());
        assertInstanceOf(MenuScene.class, menus.start());
        assertInstanceOf(MenuScene.class, menus.ending());

        final List<Scene> following = new ArrayList<>();
        final Scene intro = new MenuScenesTest.Blank();
        final Scene extro = new MenuScenesTest.Blank();
        menus.setIntro(next ->
        {
            following.add(next.get());
            return intro;
        });
        menus.setExtro(next ->
        {
            following.add(next.get());
            return extro;
        });
        assertSame(intro, menus.start());
        assertSame(extro, menus.ending());
        assertEquals(2, following.size());
        assertInstanceOf(MenuScene.class, following.get(0));
        assertSame(menus.getServices().menus(), menus);
    }

    /**
     * Test the switches to the main menu, the game over and the continue.
     */
    @Test
    void testSwitches()
    {
        final MenuScenes menus = create(saves());
        menus.toTitle();
        menus.end();
        menus.gameOver();
        final List<Boolean> answers = new ArrayList<>();
        assertThrows(IllegalStateException.class, () -> menus.askContinue(2, answers::add), "no overlay");
        final List<Scene> pushed = new ArrayList<>();
        menus.setOverlay(pushed::add, pushed::clear);
        menus.askContinue(2, answers::add);
        assertEquals(1, pushed.size());
        assertInstanceOf(MenuScene.class, pushed.get(0));
        menus.toPlay();
        assertTrue(pushed.isEmpty(), "the question closed");

        assertEquals(3, switched.size());
        switched.forEach(scene -> assertInstanceOf(MenuScene.class, scene));
        assertTrue(answers.isEmpty());
        assertNotNull(menus.getModel());
    }

    /**
     * Test that the play uses the story and the difficulty of the options.
     */
    @Test
    void testPlay()
    {
        final Saves saves = saves();
        saves.setOptions(saves.getOptions().change().difficulty("hard").build());
        final MenuScenes menus = create(saves);
        menus.title();
        final Scene play = menus.play();
        assertInstanceOf(PlayScene.class, play);
        assertEquals("hard", menus.getModel().getOptions().difficulty());
        assertEquals(Options.DEFAULT_STORY, menus.getModel().getOptions().story());
    }

    /**
     * Test that Start game starts a new game, as the original that has no save (menu.md, "Main menu"): the first stage
     * from its start with its loading picture, the save forgotten; only a continue goes on from the save.
     */
    @Test
    void testStartGameForgetsSave()
    {
        final Saves saves = saves();
        saves.setProgress("lionheart", "normal", new Progress("3-2", 1, 4, 4, 2, 3, 7, 2, 0L, false));
        saves.write();
        final MenuScenes menus = create(saves);
        menus.title();
        final PlayScene start = (PlayScene) menus.startGame();
        start.enter();
        assertEquals("1-1", start.getRun().getStage().id());
        assertEquals(LevelProgress.NO_ORDER, start.getRun().getCheckpoint());
        assertTrue(start.isLoading(), "the picture of the first stage");
        assertEquals("1-1", saves.loadProgress("lionheart", "normal").orElseThrow().stage());
        start.exit();

        saves.setProgress("lionheart", "normal", new Progress("3-2", 1, 4, 4, 2, 3, 7, 2, 0L, false));
        saves.write();
        final PlayScene resumed = (PlayScene) menus.play();
        resumed.enter();
        assertEquals("3-2", resumed.getRun().getStage().id());
        resumed.exit();
    }

    /**
     * A scene that does nothing.
     */
    private static final class Blank implements Scene
    {
        /**
         * Create the scene.
         */
        Blank()
        {
            super();
        }

        @Override
        public void enter()
        {
            // Nothing
        }

        @Override
        public void update(double stepSeconds)
        {
            // Nothing
        }

        @Override
        public void render(double alpha, double unscaledDeltaSeconds)
        {
            // Nothing
        }

        @Override
        public void exit()
        {
            // Nothing
        }
    }
}
