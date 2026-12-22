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
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.memory.MemoryProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the end of a story set in the scenes of the game ({@code ending} of a story file, docs/remake/underworld.md,
 * "Story set"): the Underworld goes back to the launcher menu, the others play the ending of the game.
 */
final class UnderworldStoryTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Frame size. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Steps to wait at most. */
    private static final int LIMIT = 1500;

    /** Hit points of the boss. */
    private static final int BOSS = 200;

    /** The scenes switched to. */
    private final List<Scene> switched = new ArrayList<>();
    /** The actions. */
    private final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));

    /**
     * Create the saves of a storage.
     * 
     * @param storage The storage.
     * @return The saves.
     */
    private static Saves createSaves(MemoryProvider storage)
    {
        return new Saves(storage, new Log((level, message, error) ->
        {
            // Silent
        }));
    }

    /**
     * Create the play scene of a story at a stage.
     * 
     * @param story The story.
     * @param stage The stage.
     * @param launcher The launcher menu.
     * @param extro The ending of the game.
     * @return The scene.
     */
    private PlayScene create(String story, String stage, Scene launcher, Scene extro)
    {
        final MemoryProvider storage = new MemoryProvider();
        final Saves saves = createSaves(storage);
        saves.setOptions(Options.DEFAULT.change().story(story).build());
        saves.setProgress(story, "normal", new Progress(stage, Progress.NO_CHECKPOINT, 4, 4, 2, 2, 7, 1, 0L, false));
        saves.write();
        final PlayServices base = new PlayServices(RESOURCES,
                                                   new RecordingBackend(),
                                                   Strings.load(RESOURCES, Strings.REFERENCE),
                                                   null,
                                                   null,
                                                   null,
                                                   false,
                                                   createSaves(storage));
        base.saves().loadOptions();
        final MenuScenes menus = new MenuScenes(base,
                                                switched::add,
                                                new CommandBuffer(SIZE.width(), SIZE.height(), 1024),
                                                SIZE,
                                                Actions.createPlayers(1),
                                                false,
                                                filter -> true,
                                                60);
        menus.setLauncher(() -> launcher);
        menus.setExtro(next -> extro);
        return (PlayScene) menus.play();
    }

    /**
     * Step the scene.
     * 
     * @param scene The scene.
     * @param pressed The action pressed, {@code null} for none.
     */
    private void step(PlayScene scene, Action pressed)
    {
        inputs.get(0).clear();
        if (pressed != null)
        {
            inputs.get(0).setDigital(pressed, true, true, false);
        }
        scene.step(inputs);
    }

    /**
     * Strike the boss of the stage, if it has one, with all its hit points.
     * 
     * @param actors The actors of the play.
     */
    private static void strikeBoss(Actors actors)
    {
        final long boss = BossPart.get(actors).getBoss();
        if (actors.exists(boss))
        {
            actors.get(boss).strike(BOSS, Actor.RIGHT);
        }
    }

    /**
     * Test the end of a story: the hero is put at the exit of its last stage, or on a ledge while its boss is beaten.
     * 
     * @param story The story.
     * @param stage Its last stage.
     * @param x The place of the hero, tiles.
     * @param feet The feet of the hero there.
     * @param ending {@code true} if the ending of the game plays.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "underworld, u-e, 23.5, 7, false", "third-cave, 2-3, 260, 8, true"
    })
    void testEnd(String story, String stage, double x, double feet, boolean ending)
    {
        final Scene launcher = new EmptyScene();
        final Scene extro = new EmptyScene();
        final PlayScene scene = create(story, stage, launcher, extro);
        scene.enter();
        try
        {
            for (int i = 0; i < LIMIT && (scene.isLoading() || scene.getPlay().isBlack()); i++)
            {
                step(scene, i % 2 == 0 ? Actions.ATTACK : null);
            }
            assertFalse(scene.isLoading());
            final Transformable place = scene.getPlay().getPlace(0);
            for (int i = 0; i < LIMIT && switched.isEmpty(); i++)
            {
                place.setPosition(x, feet + place.getHeight() / 2.0);
                place.setPreviousPosition(x, feet + place.getHeight() / 2.0);
                strikeBoss(scene.getPlay().getActors());
                step(scene, null);
            }
        }
        finally
        {
            scene.dispose();
        }
        assertEquals(1, switched.size());
        assertSame(ending ? extro : launcher, switched.get(0));
    }

    /**
     * A scene that does nothing.
     */
    private static final class EmptyScene implements Scene
    {
        /**
         * Create the scene.
         */
        private EmptyScene()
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

        @Override
        public void dispose()
        {
            // Nothing
        }
    }
}
