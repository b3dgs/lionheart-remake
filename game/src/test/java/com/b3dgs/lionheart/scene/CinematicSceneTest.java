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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.cinematic.Effect;
import com.b3dgs.lionheart.cinematic.Shot;
import com.b3dgs.lionheart.cinematic.effect.EffectFilter;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.FadeCover;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the intro as a scene: it plays to its end, or a press skips it to the scene after it, the main menu
 * (requirement S3, specs/cinematics.md 12).
 */
final class CinematicSceneTest
{
    /** Steps of the intro before its first picture, at most. */
    private static final int FIRST_PICTURE = 10;
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** The size of the frame. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Most steps of the intro. */
    private static final int MOST_STEPS = 10_300;

    /** The scenes switched to. */
    private final List<Scene> switched = new ArrayList<>();
    /** The scene after the intro. */
    private final Scene next = new Next();

    /**
     * Create the intro.
     * 
     * @param input The input of the first player.
     * @return The intro.
     */
    private CinematicScene create(InputState input)
    {
        final PlayServices services = new PlayServices(RESOURCES,
                                                       new RecordingBackend(),
                                                       Strings.load(RESOURCES, Strings.REFERENCE),
                                                       AudioSetup.createSilent(RESOURCES),
                                                       null,
                                                       null,
                                                       false,
                                                       null);
        final Scene scene = CinematicScene.intro(() -> services,
                                                 new CommandBuffer(SIZE.width(), SIZE.height(), 4096),
                                                 SIZE,
                                                 input,
                                                 switched::add)
                                          .apply(() -> next);
        return (CinematicScene) scene;
    }

    /**
     * Create the intro with the dynamic effects of the remake on a renderer.
     * 
     * @param renderer The renderer, on which the effects are registered.
     * @param chosen Tells if the player chose the effects.
     * @return The intro.
     */
    private CinematicScene create(RecordingBackend renderer, BooleanSupplier chosen)
    {
        final PlayServices services = new PlayServices(RESOURCES,
                                                       renderer,
                                                       Strings.load(RESOURCES, Strings.REFERENCE),
                                                       AudioSetup.createSilent(RESOURCES),
                                                       null,
                                                       null,
                                                       false,
                                                       null);
        final CommandBuffer frame = new CommandBuffer(SIZE.width(), SIZE.height(), 4096);
        final Scene scene = CinematicScene.intro(() -> services,
                                                 frame,
                                                 SIZE,
                                                 Actions.createPlayers(1).get(0).getState(),
                                                 switched::add,
                                                 new CinematicEffects(renderer, chosen))
                                          .apply(() -> next);
        final CinematicScene intro = (CinematicScene) scene;
        intro.enter();
        for (int i = 0; i < 500; i++)
        {
            intro.update(1.0 / 50);
        }
        frame.clear();
        intro.render(1.0, 1.0 / 50);
        renderer.present(frame);
        intro.exit();
        return intro;
    }

    /**
     * Test the dynamic effects of the remake: chosen when the intro is entered, its shots hold them and the frame
     * gives them to the renderer; not chosen, or without a renderer, the intro is the original one. Without saves the
     * services choose none.
     */
    @Test
    void testEffects()
    {
        final RecordingBackend chosen = new RecordingBackend();
        EffectFilter.register(chosen);
        final CinematicScene dynamic = create(chosen, () -> true);
        assertEquals(EffectFilter.lights(),
                     dynamic.getPlayer().getShot().getEffects().stream().map(Effect::filter).toList());
        assertEquals(4, chosen.getStages(0).size());
        assertEquals(EffectFilter.RAYS.getFilter(), chosen.getStages(0).get(0).filter());

        final RecordingBackend refused = new RecordingBackend();
        EffectFilter.register(refused);
        final CinematicScene plain = create(refused, () -> false);
        assertTrue(plain.getPlayer().getShot().getEffects().isEmpty());
        assertTrue(refused.getStages(0).isEmpty());

        assertFalse(CinematicEffects.NONE.isShown());
        assertFalse(new CinematicEffects(null, () -> true).isShown());
        assertTrue(new CinematicEffects(chosen, () -> true).isShown());
        assertFalse(new PlayServices(RESOURCES, chosen, null, AudioSetup.createSilent(RESOURCES), null, null, false, null).cinematicEffects());
    }

    /**
     * Test the whole intro: it goes to the next scene once, at its end.
     */
    @Test
    void testWhole()
    {
        final InputState input = Actions.createPlayers(1).get(0).getState();
        final CinematicScene intro = create(input);
        intro.enter();
        int steps = 0;
        while (switched.isEmpty() && steps < MOST_STEPS)
        {
            intro.update(1.0 / 50);
            intro.render(1.0, 1.0 / 50);
            steps++;
        }
        assertEquals(List.of(next), switched);
        assertEquals(intro.getPlayer().getTimeline().getEnd() + 1 - intro.getPlayer().getMusicStep(), steps);
        assertFalse(intro.getPlayer().isSkipped());
        intro.update(1.0 / 50);
        assertEquals(1, switched.size());
        intro.exit();
    }

    /**
     * Test the start of the intro (owner 2026-12-24): the 168 black steps of its setup are run at the entry, so the
     * music starts at the first step and the first picture shows within {@value #FIRST_PICTURE} steps, where the
     * original showed 171 black steps.
     */
    @Test
    void testStartsAtOnce()
    {
        final InputState input = Actions.createPlayers(1).get(0).getState();
        final CinematicScene intro = create(input);
        intro.enter();
        assertEquals(intro.getPlayer().getMusicStep() - 1, intro.getPlayer().getStep(), "the setup run at the entry");
        intro.update(1.0 / 50);
        assertEquals(intro.getPlayer().getMusicStep(), intro.getPlayer().getStep(), "the music at the first step");
        int steps = 1;
        while (!isShown(intro.getPlayer().getShot()) && steps < MOST_STEPS)
        {
            intro.update(1.0 / 50);
            steps++;
        }
        assertTrue(steps <= FIRST_PICTURE, "first picture after " + steps + " steps");
        intro.exit();
    }

    /**
     * Tell if a shot shows a picture: a picture drawn and a colour that is not black.
     * 
     * @param shot The shot.
     * @return {@code true} if something shows.
     */
    private static boolean isShown(Shot shot)
    {
        return !shot.getDraws().isEmpty() && Arrays.stream(shot.getColors()).anyMatch(color -> (color & 0xFFFFFF) != 0);
    }

    /**
     * Test one press in the scroll of the landscape: the screen fades to black, then the next scene.
     */
    @Test
    void testSkip()
    {
        final InputState input = Actions.createPlayers(1).get(0).getState();
        final CinematicScene intro = create(input);
        intro.enter();
        for (int i = 0; i < 400; i++)
        {
            intro.update(1.0 / 50);
        }
        input.press(Key.SPACE);
        intro.update(1.0 / 50);
        input.release(Key.SPACE);
        assertTrue(intro.getPlayer().isSkipped());
        int steps = 0;
        while (switched.isEmpty() && steps < 100)
        {
            intro.update(1.0 / 50);
            intro.render(1.0, 1.0 / 50);
            steps++;
        }
        assertEquals(1, switched.size());
        assertSame(next, switched.get(0));
        intro.exit();
    }

    /**
     * Test the black of the fade of the screen in each view: after a press, 7 levels of 2 frames, the last entry of
     * the frame is the black over the whole frame at 7 / 15.
     */
    @Test
    void testBlackOverTheFrame()
    {
        for (final ViewMode mode : ViewMode.values())
        {
            final ViewSize size = mode.size(1920, 1080);
            final PlayServices services = new PlayServices(RESOURCES,
                                                           new RecordingBackend(),
                                                           Strings.load(RESOURCES, Strings.REFERENCE),
                                                           AudioSetup.createSilent(RESOURCES),
                                                           null,
                                                           null,
                                                           false,
                                                           null);
            final InputState input = Actions.createPlayers(1).get(0).getState();
            final CommandBuffer frame = new CommandBuffer(size.width(), size.height(), 4096);
            final CinematicScene intro = (CinematicScene) CinematicScene.intro(() -> services,
                                                                               frame,
                                                                               size,
                                                                               input,
                                                                               switched::add)
                                                                        .apply(() -> next);
            intro.enter();
            for (int i = 0; i < 400; i++)
            {
                intro.update(1.0 / 50);
            }
            frame.clear();
            intro.render(1.0, 1.0 / 50);
            FadeCover.assertNoBlack(frame);
            input.press(Key.SPACE);
            intro.update(1.0 / 50);
            input.release(Key.SPACE);
            for (int i = 0; i < 7 * 2; i++)
            {
                intro.update(1.0 / 50);
            }
            frame.clear();
            intro.render(1.0, 1.0 / 50);
            FadeCover.assertBlackLast(frame, 7.0 / 15);
            intro.exit();
        }
    }

    /**
     * The scene after the intro, which does nothing.
     */
    private static final class Next implements Scene
    {
        /**
         * Create the scene.
         */
        Next()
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
