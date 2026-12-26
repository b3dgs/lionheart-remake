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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.EdgeFade;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.StageCamera;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the zoom of the picture of the play by the wheel (docs/remake/views.md, "Zoom"): its sizes, the logic that it
 * never changes, the map it never leaves, the actors that never appear in it at once, its pixels, and the views that
 * have none.
 */
final class PlayZoomTest
{
    /** The base view. */
    private static final ViewSize BASE = new ViewSize(320, 240);
    /** The widest view. */
    private static final ViewSize WIDE = new ViewSize(426, 240);
    /** The original view. */
    private static final ViewSize ORIGINAL = new ViewSize(280, 208);
    /** Steps between two notches of the runs. */
    private static final int TURN = 25;
    /** A stage whose map is lower than the picture zoomed out. */
    private static final ResourceKey LOW = new ResourceKey("worlds/desert/levels/d-e/stage.json");
    /** Lines at the top of the frame with the panel. */
    private static final int PANEL = 20;
    /** Opacity of a picture hardly seen. */
    private static final float FAINT = 0.25F;
    /** Most lines the camera moves by in a step without a fall: the lines a fall goes by are not looked at. */
    private static final int CALM = 3;

    /** The sizes asked for by a scene. */
    private final List<ViewSize> asked = new ArrayList<>();

    /**
     * Get the notch turned at a step of a run: to the nearest, back, then to the farthest.
     * 
     * @param step The step.
     * @return The action, {@code null} for none.
     */
    private static Action getNotch(int step)
    {
        if (step % TURN != 0)
        {
            return null;
        }
        return switch (step / TURN % 9)
        {
            case 0, 1, 2 -> Actions.ZOOM_IN;
            case 3, 4, 5, 6 -> Actions.ZOOM_OUT;
            case 7 -> null;
            default -> Actions.ZOOM_RESET;
        };
    }

    /**
     * Describe the state of the play: the hero, the camera of the logic and every actor.
     * 
     * @param play The play.
     * @return The state.
     */
    private static String describe(StagePlay play)
    {
        final StringBuilder text = new StringBuilder();
        final Transformable hero = play.getPlace(0);
        text.append(hero.getX()).append(' ').append(hero.getY()).append(' ');
        text.append(play.getCamera(0).getScreenX()).append(' ').append(play.getCamera(0).getScreenY());
        final Actors actors = play.getActors();
        final World world = play.getSimulation().getWorld();
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (world.isAlive(id))
            {
                final Transformable place = actors.getTransformable(id);
                text.append(' ').append(id).append(' ').append(place.getX()).append(' ').append(place.getY());
            }
        }
        return text.toString();
    }

    /**
     * Test the sizes of the notches in both views, their limits, the wheel back to the picture without zoom, and its
     * press.
     */
    @Test
    void testSizes()
    {
        for (final ViewSize size : List.of(BASE, WIDE))
        {
            try (DrawnStage stage = new DrawnStage("1-1", size, UnaryOperator.identity()))
            {
                final List<Integer> heights = new ArrayList<>();
                stage.zoom(Actions.ZOOM_OUT);
                heights.add(Integer.valueOf(stage.getSize().height()));
                stage.zoom(Actions.ZOOM_OUT);
                for (int i = 0; i < 6; i++)
                {
                    heights.add(Integer.valueOf(stage.getSize().height()));
                    assertEquals(size.width() / (double) size.height(),
                                 stage.getSize().width() / (double) stage.getSize().height(),
                                 0.01,
                                 "the proportion of the view");
                    stage.zoom(Actions.ZOOM_IN);
                }
                assertEquals(List.of(270, 270, 240, 216, 180, 160, 160), heights);
                stage.zoom(Actions.ZOOM_RESET);
                assertEquals(size, stage.getSize());
                stage.zoom(Actions.ZOOM_IN);
                stage.zoom(Actions.ZOOM_OUT);
                assertEquals(size, stage.getSize());
            }
        }
    }

    /**
     * Test that the zoom changes neither the hero, nor the camera of the logic, nor an actor, on foot, on the ride and
     * in the flight; that the view stays in the map, and shows the hero.
     * 
     * @param id The stage.
     * @param width The width of the view.
     */
    @ParameterizedTest
    @CsvSource({ "1-2, 426", "1-2, 320", "5-1, 426", "6-1, 320", "7-1, 426" })
    void testLogic(String id, int width)
    {
        final ViewSize size = new ViewSize(width, 240);
        try (DrawnStage still = new DrawnStage(id, size, UnaryOperator.identity());
             DrawnStage zoomed = new DrawnStage(id, size, UnaryOperator.identity()))
        {
            for (int step = 0; step < TURN * 27; step++)
            {
                final Action notch = getNotch(step);
                if (notch != null)
                {
                    zoomed.zoom(notch);
                }
                still.getInput().setDigital(Actions.RIGHT, true, false, false);
                zoomed.getInput().setDigital(Actions.RIGHT, true, false, false);
                still.step(1);
                zoomed.step(1);
                assertEquals(describe(still.getPlay()), describe(zoomed.getPlay()), id + " step " + step);
                assertView(zoomed.getPlay(), id + " step " + step + " " + zoomed.getSize());
            }
        }
    }

    /**
     * Check that a view is inside the map and shows the hero.
     * 
     * @param play The play.
     * @param message The message of a failure.
     */
    private static void assertView(StagePlay play, String message)
    {
        final PlayerView view = play.getView(0);
        final int left = view.getPixelLeft(1.0);
        final int bottom = view.getPixelTop(1.0) - view.getHeight();
        assertTrue(left >= 0 && left + view.getWidth() <= play.getStage().getWidthPixels(), message);
        assertTrue(bottom >= 0 && bottom + view.getHeight() <= play.getStage().getHeightPixels(), message);
        final Transformable hero = play.getPlace(0);
        final double x = Scale.toPixels(hero.getX()) - left;
        final double feet = Scale.toPixels(hero.getY() - hero.getHeight() / 2.0) - bottom;
        if (feet > 0.0)
        {
            assertTrue(x > 0.0 && x < view.getWidth(), message + " hero " + x);
            assertTrue(feet < view.getHeight(), message + " hero " + feet);
        }
    }

    /**
     * Test that an actor of the level never appears at once in the picture zoomed out: when it is created outside the
     * window of the logic, its picture is out of the view or hardly seen.
     * 
     * @param id The stage.
     */
    @ParameterizedTest
    @ValueSource(strings = { "1-1", "3-1", "5-1" })
    void testNoSuddenActor(String id)
    {
        try (DrawnStage stage = new DrawnStage(id, WIDE, UnaryOperator.identity()))
        {
            stage.zoom(Actions.ZOOM_OUT);
            final StagePlay play = stage.getPlay();
            final Actors actors = play.getActors();
            final PlayerView view = play.getView(0);
            final EdgeFade edges = new EdgeFade();
            final Set<Long> known = new HashSet<>();
            int seen = 0;
            int line = play.getCamera(0).getScreenY();
            for (int step = 0; step < 600; step++)
            {
                stage.getInput().setDigital(Actions.RIGHT, true, false, false);
                stage.step(1);
                final boolean calm = Math.abs(play.getCamera(0).getScreenY() - line) <= CALM;
                line = play.getCamera(0).getScreenY();
                edges.place(play.getSimulation().getWindow(0), view);
                for (int i = 0; i < actors.getCount(); i++)
                {
                    final long actor = actors.getOrdered(i);
                    if (play.getSimulation().getWorld().isAlive(actor) && known.add(Long.valueOf(actor)) && step > 0)
                    {
                        final int record = actors.get(actor).getRecord().getRecord();
                        final float opacity = getOpacity(edges, view, actors, actor);
                        if (record > 0 && calm && opacity < 1.0F)
                        {
                            seen++;
                            assertTrue(opacity <= FAINT, id + " record " + record + " " + opacity);
                        }
                    }
                }
            }
            assertTrue(seen > 2, id + ": actors came " + seen);
        }
    }

    /**
     * Get the opacity of the picture of an actor.
     * 
     * @param edges The opacity at the edges.
     * @param view The view.
     * @param actors The actors.
     * @param id The actor.
     * @return The opacity.
     */
    private static float getOpacity(EdgeFade edges, PlayerView view, Actors actors, long id)
    {
        final Actor actor = actors.get(id);
        final Transformable place = actors.getTransformable(id);
        return edges.getOpacity(view.getScreenX(place, 1.0) + view.getGuardLeft() + Scale.toPixels(actor.getOffsetX()),
                                view.getScreenY(place, 1.0) - Scale.toPixels(actor.getOffsetY()),
                                Scale.toPixels(actor.getKind().getFile().box().width()),
                                Scale.toPixels(actor.getKind().getFile().box().height()));
    }

    /**
     * Test the pixels of a zoom in: those of the map shown are the ones of the picture without zoom, one for one, with
     * the colours of their lines; and back at its own size, the picture is the one of a stage never zoomed.
     */
    @Test
    void testPixels()
    {
        try (DrawnStage still = new DrawnStage("2-1", WIDE, UnaryOperator.identity());
             DrawnStage zoomed = new DrawnStage("2-1", WIDE, UnaryOperator.identity()))
        {
            still.step(TURN);
            zoomed.step(TURN);
            final int[] whole = still.drawWithoutHints(1.0);
            zoomed.zoom(Actions.ZOOM_IN);
            zoomed.zoom(Actions.ZOOM_IN);
            final int[] near = zoomed.drawWithoutHints(1.0);
            final PlayerView from = still.getPlay().getView(0);
            final PlayerView to = zoomed.getPlay().getView(0);
            final int x = to.getPixelLeft(1.0) - from.getPixelLeft(1.0);
            final int y = from.getPixelTop(1.0) - to.getPixelTop(1.0);
            assertTrue(x > 0 && y > 0);
            int far = 0;
            for (int line = PANEL; line < to.getHeight(); line++)
            {
                for (int column = 0; column < to.getWidth(); column++)
                {
                    if (near[line * to.getWidth() + column] != whole[(line + y) * from.getWidth() + column + x])
                    {
                        far++;
                    }
                }
            }
            assertEquals(0, far, "pixels that differ");
            zoomed.zoom(Actions.ZOOM_RESET);
            assertArrayEquals(whole, zoomed.drawWithoutHints(1.0));
        }
    }

    /**
     * Test the plays without zoom: the view of the original, two players, a frame that cannot change its size.
     */
    @Test
    void testNone()
    {
        final ActionFrame wheel = new ActionFrame(Actions.LIST);
        wheel.setDigital(Actions.ZOOM_IN, true, true, false);
        for (final PlayZoom zoom : List.of(new PlayZoom(PlayTouch.split(ORIGINAL, 1), ORIGINAL, true),
                                           new PlayZoom(PlayTouch.split(BASE, 2), BASE, true),
                                           new PlayZoom(PlayTouch.split(BASE, 1), BASE, false)))
        {
            final ViewSize size = zoom.getSize();
            zoom.step(null, wheel);
            assertEquals(size, zoom.getSize());
        }
    }

    /**
     * Test a zoom out in a map without room for it: a map lower than the picture.
     */
    @Test
    void testNoRoom()
    {
        try (DrawnStage stage = new DrawnStage(LOW, BASE, UnaryOperator.identity()))
        {
            stage.zoom(Actions.ZOOM_OUT);
            assertEquals(BASE, stage.getSize());
            stage.zoom(Actions.ZOOM_IN);
            assertEquals(216, stage.getSize().height());
        }
    }

    /**
     * Create the scene of a play whose frame notes the sizes asked for.
     * 
     * @param frame The frame.
     * @param largest The most lines the platform accepts.
     * @return The scene, entered.
     */
    private PlayScene createScene(CommandBuffer frame, int largest)
    {
        final PlayServices services = new PlayServices(Game.createResources(),
                                                       new RecordingBackend(),
                                                       Strings.load(Game.createResources(), Strings.REFERENCE),
                                                       AudioSetup.createSilent(Game.createResources()),
                                                       null,
                                                       null,
                                                       false,
                                                       new Saves(new MemoryProvider(), new Log()));
        final MenuScenes menus = new MenuScenes(services, scene ->
        {
            // No other scene
        }, new MenuScenes.Frame(frame, BASE, wanted ->
        {
            asked.add(wanted);
            final ViewSize applied = wanted.height() > largest ? BASE : wanted;
            frame.resize(applied.width(), applied.height());
            return applied;
        }), Actions.createPlayers(1), false, filter -> true, Scale.RATE);
        final PlayScene scene = new PlayScene(frame,
                                              BASE,
                                              Actions.createPlayers(1),
                                              menus.getServices(),
                                              PlaySetup.TEST);
        scene.enter();
        return scene;
    }

    /**
     * Run steps of a scene, each drawn.
     * 
     * @param scene The scene.
     * @param action The action pressed at the first step.
     */
    private void run(PlayScene scene, Action action)
    {
        final ActionFrame input = new ActionFrame(Actions.LIST);
        input.setDigital(action, true, true, false);
        for (int i = 0; i < TURN; i++)
        {
            scene.step(List.of(input));
            scene.render(1.0, 0.0);
            input.clear();
        }
    }

    /**
     * Test the wheel in the scene of the play: the frame follows the view by even sizes, in the pause too, and a size
     * refused by the platform is given up.
     */
    @Test
    void testScene()
    {
        final CommandBuffer frame = new CommandBuffer(BASE.width(), BASE.height(), Game.COMMAND_CAPACITY);
        final PlayScene scene = createScene(frame, BASE.height());
        run(scene, Actions.PAUSE);
        asked.clear();
        run(scene, Actions.ZOOM_IN);
        assertEquals(new ViewSize(288, 216), asked.getLast());
        assertEquals(216, frame.getLogicalHeight());
        assertEquals(216, scene.getPlay().getView(0).getHeight());
        assertTrue(Set.copyOf(asked).size() > 3, "by steps: " + asked);
        assertTrue(asked.stream().allMatch(size -> size.width() % 2 == 0 && size.height() % 2 == 0));
        run(scene, Actions.ZOOM_RESET);
        assertEquals(BASE.height(), frame.getLogicalHeight());

        run(scene, Actions.ZOOM_OUT);
        assertEquals(BASE, asked.getLast(), "refused: a window smaller than the frame");
        assertEquals(BASE.height(), scene.getPlay().getView(0).getHeight());
        asked.clear();
        run(scene, Actions.ZOOM_OUT);
        assertEquals(Set.of(BASE), Set.copyOf(asked), "not asked again");
        scene.exit();
    }
}
