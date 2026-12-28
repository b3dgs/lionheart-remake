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
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.LogicalSize;
import com.b3dgs.lionengine.platform.PresentationGeometry;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionengine.render.ScalingPolicy;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.DenseTextures;
import com.b3dgs.lionheart.view.EdgeFade;
import com.b3dgs.lionheart.view.PlayerView;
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
                        final int number = actors.get(actor).getRecord().getRecord();
                        final float opacity = getOpacity(edges, view, actors, actor);
                        if (number > 0 && calm && opacity < 1.0F)
                        {
                            seen++;
                            assertTrue(opacity <= FAINT, id + " record " + number + " " + opacity);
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
     * Tell if a pixel is one of a full heart of the panel.
     * 
     * @param argb The colour.
     * @return {@code true} for its red.
     */
    private static boolean isHeart(int argb)
    {
        return (argb >> 16 & 0xFF) > 0xC0 && (argb >> 8 & 0xFF) < 0x40 && (argb & 0xFF) < 0x40;
    }

    /**
     * Test a frame of several pixels for one of the picture: every pixel of the picture under the panel is the one of
     * the frame of one pixel for one, as many times, the colours of the lines and the wobble of the water included; and
     * the panel over it has the size it has without zoom.
     * 
     * @param id The stage.
     */
    @ParameterizedTest
    @ValueSource(strings = {"1-1", "2-1"})
    void testDense(String id)
    {
        try (DrawnStage plain = new DrawnStage(id, WIDE, UnaryOperator.identity());
             DrawnStage dense = new DrawnStage(id, WIDE, PlayServices::withDensity))
        {
            plain.step(TURN);
            dense.step(TURN);
            final int[] own = plain.drawWithoutHints(1.0);
            // The nearest notch, 160 lines: a frame of 480, twice the lines without zoom
            for (int i = 0; i < 3; i++)
            {
                plain.zoom(Actions.ZOOM_IN);
                dense.zoom(Actions.ZOOM_IN);
            }
            dense.present(WIDE.width() * 2, WIDE.height() * 2);
            assertEquals(new ViewSize(WIDE.width() * 2, WIDE.height() * 2), dense.getFrame());
            final int[] near = plain.drawWithoutHints(1.0);
            final int[] pixels = dense.drawWithoutHints(1.0);
            final int width = dense.getFrame().width();
            final int density = DenseTextures.DENSEST;
            int far = 0;
            for (int line = PANEL * density; line < dense.getFrame().height(); line++)
            {
                for (int column = 0; column < width; column++)
                {
                    final int from = line / density * plain.getSize().width() + column / density;
                    far += pixels[line * width + column] == near[from] ? 0 : 1;
                }
            }
            assertEquals(0, far, "pixels of the picture that differ");
            int hearts = 0;
            for (int line = 0; line < PANEL; line++)
            {
                for (int column = 0; column < PANEL * 2; column++)
                {
                    final int drawn = own[line * WIDE.width() + column];
                    if (isHeart(drawn))
                    {
                        assertEquals(drawn, pixels[line * 2 * width + column * 2], column + ", " + line);
                        hearts++;
                    }
                }
            }
            assertTrue(hearts > PANEL, "the hearts of the panel: " + hearts);
        }
    }

    /**
     * Test the slide of the picture to a notch, by the time of the frames whatever their rate: by a little at each
     * frame, two notches being the fastest, never back nor past the notch, slow at both ends, and going on when the wheel turns again.
     * 
     * @param rate The frames by second.
     */
    @ParameterizedTest
    @ValueSource(ints = { 50, 60, 144 })
    void testSlide(int rate)
    {
        try (DrawnStage stage = new DrawnStage("1-1", WIDE, UnaryOperator.identity()))
        {
            final StagePlay play = stage.getPlay();
            final PlayZoom zoom = new PlayZoom(List.of(play.getView(0)), WIDE, true);
            final ActionFrame wheel = new ActionFrame(Actions.LIST);
            wheel.setDigital(Actions.ZOOM_IN, true, true, false);
            zoom.step(play, wheel);
            assertTrue(zoom.isZoomed());
            final List<Integer> heights = new ArrayList<>();
            int last = WIDE.height();
            for (int i = 0; i < rate / 2; i++)
            {
                if (i == rate / 10)
                {
                    zoom.step(play, wheel);
                }
                zoom.slide(play, 1.0 / rate);
                final int height = zoom.getSize().height();
                assertTrue(height <= last && last - height <= 6, "from " + last + " to " + height);
                assertEquals(0, height % 2 + zoom.getSize().width() % 2);
                assertEquals(height, play.getView(0).getHeight());
                last = height;
                heights.add(Integer.valueOf(height));
            }
            assertTrue(heights.get(0).intValue() >= WIDE.height() - 4, "slow at first " + heights);
            assertTrue(Set.copyOf(heights).size() > 15, "by small moves " + heights);
            assertEquals(180, last, "in half a second");

            wheel.clear();
            wheel.setDigital(Actions.ZOOM_RESET, true, true, false);
            zoom.step(play, wheel);
            assertTrue(zoom.isZoomed(), "until the picture has its size back");
            for (int i = 0; i < rate; i++)
            {
                zoom.slide(play, 1.0 / rate);
            }
            assertEquals(WIDE, zoom.getSize());
            assertFalse(zoom.isZoomed());
        }
    }

    /**
     * Test a slide between the steps of a hero who runs: the view keeps the move of its camera in the step, and is in
     * the map at both ends of the step.
     * 
     * @param id The stage.
     */
    @ParameterizedTest
    @ValueSource(strings = { "1-1", "5-1" })
    void testSlideInMove(String id)
    {
        try (DrawnStage still = new DrawnStage(id, WIDE, UnaryOperator.identity());
             DrawnStage zoomed = new DrawnStage(id, WIDE, UnaryOperator.identity()))
        {
            final StagePlay play = zoomed.getPlay();
            final PlayerView view = play.getView(0);
            final PlayerView own = still.getPlay().getView(0);
            final PlayZoom zoom = new PlayZoom(List.of(view), WIDE, true);
            final ActionFrame wheel = new ActionFrame(Actions.LIST);
            int moves = 0;
            for (int step = 0; step < TURN * 12; step++)
            {
                final Action notch = getNotch(step);
                wheel.clear();
                if (notch != null)
                {
                    wheel.setDigital(notch, true, true, false);
                }
                zoom.step(play, wheel);
                still.getInput().setDigital(Actions.RIGHT, true, false, false);
                zoomed.getInput().setDigital(Actions.RIGHT, true, false, false);
                still.step(1);
                zoomed.step(1);
                zoom.slide(play, 1.0 / Scale.RATE);
                final int move = view.getPixelLeft(1.0) - view.getPixelLeft(0.0);
                final int right = play.getStage().getWidthPixels() - view.getWidth();
                assertTrue(view.getPixelLeft(0.0) >= 0 && view.getPixelLeft(0.0) <= right, id + " step " + step);
                assertTrue(view.getPixelTop(0.0) >= view.getHeight(), id + " step " + step);
                assertTrue(view.getPixelTop(0.0) <= play.getStage().getHeightPixels(), id + " step " + step);
                if (move != 0 && move == own.getPixelLeft(1.0) - own.getPixelLeft(0.0))
                {
                    moves++;
                }
            }
            assertTrue(moves > TURN * 4, id + ": the move of the camera " + moves);
        }
    }

    /**
     * Test the part of the window that the picture fills, at every size: the one it fills without zoom, but for less
     * than a pixel of the frame, whatever the window and the scaling of the options; no border where there was none.
     * 
     * @param policy The scaling of the options.
     * @param width The width of the window.
     * @param height The height of the window.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "INTEGER, 1920, 1080", "INTEGER, 1280, 800", "INTEGER, 2560, 1440", "INTEGER, 1366, 768", "INTEGER, 1200, 540",
        "FIT, 1920, 1080", "FIT, 1280, 800", "FIT, 1024, 768", "FIT, 3440, 1440", "STRETCH, 1280, 800"
    })
    void testWindow(ScalingPolicy policy, int width, int height)
    {
        for (final ViewSize size : List.of(BASE, WIDE))
        {
            try (DrawnStage stage = new DrawnStage("1-1", size, UnaryOperator.identity()))
            {
                final StagePlay play = stage.getPlay();
                final PlayerView view = play.getView(0);
                final PlayZoom zoom = new PlayZoom(List.of(view), size, true);
                assertEquals(size, zoom.getFrame(), "no border until the frame is stretched");
                zoom.present(policy, width, height, 1);
                final PresentationGeometry own = PresentationGeometry.of(policy,
                                                                         size.width(),
                                                                         size.height(),
                                                                         width,
                                                                         height);
                final ActionFrame wheel = new ActionFrame(Actions.LIST);
                for (int step = 0; step < TURN * 9; step++)
                {
                    final Action notch = getNotch(step);
                    wheel.clear();
                    if (notch != null)
                    {
                        wheel.setDigital(notch, true, true, false);
                    }
                    zoom.step(play, wheel);
                    zoom.slide(play, 1.0 / Scale.RATE);
                    final ViewSize frame = zoom.getFrame();
                    final Viewport shown = view.getView().getViewport();
                    assertEquals(zoom.getSize().width(), shown.width());
                    assertEquals(zoom.getSize().height(), shown.height());
                    final double x = width / (double) frame.width();
                    final double y = height / (double) frame.height();
                    final String message = policy + " " + width + " " + height + " " + frame + " " + shown;
                    assertEquals(own.x(), shown.x() * x, x, message);
                    assertEquals(own.y(), shown.y() * y, y, message);
                    assertEquals((double) own.x() + own.width(), (shown.x() + shown.width()) * x, x, message);
                    assertEquals((double) own.y() + own.height(), (shown.y() + shown.height()) * y, y, message);
                    assertTrue(own.x() > 0 || shown.x() == 0, message);
                    assertTrue(own.y() > 0 || shown.y() == 0, message);
                    assertTrue(frame.height() <= view.getLargest().height(), message);
                }
            }
        }
    }

    /**
     * Test the scaling of the window: the frame stretched while the play is zoomed, the one of the options once it has
     * its own size back, over another scene, and after a change of the options in between.
     */
    @Test
    void testStretched()
    {
        final HeadlessPlatform platform = new HeadlessPlatform(BASE.width() * 3,
                                                               BASE.height() * 3,
                                                               Game.display().withScalingPolicy(ScalingPolicy.INTEGER),
                                                               new Log().getSink());
        platform.setLogicalSize(new LogicalSize(BASE.width(), BASE.height()));
        final CommandBuffer frame = new CommandBuffer(BASE.width(), BASE.height(), Game.COMMAND_CAPACITY);
        final FrameSwitch window = new FrameSwitch(platform, frame);
        final PlayScene scene = createScene(frame, 1000);
        run(scene, Actions.PAUSE);
        window.follow(scene);
        assertEquals(ScalingPolicy.INTEGER, platform.getDisplayRequest().scalingPolicy());
        run(scene, Actions.ZOOM_IN);
        window.follow(scene);
        assertEquals(ScalingPolicy.STRETCH, platform.getDisplayRequest().scalingPolicy());
        assertTrue(window.follow(scene));
        window.follow(null);
        assertTrue(window.follow(null), "one frame at most is black");
        assertEquals(ScalingPolicy.INTEGER, platform.getDisplayRequest().scalingPolicy());
        platform.apply(platform.getDisplayRequest().withScalingPolicy(ScalingPolicy.FIT));
        window.follow(scene);
        assertEquals(ScalingPolicy.STRETCH, platform.getDisplayRequest().scalingPolicy());
        run(scene, Actions.ZOOM_RESET);
        window.follow(scene);
        assertEquals(ScalingPolicy.FIT, platform.getDisplayRequest().scalingPolicy());
        scene.exit();
    }

    /**
     * Test the pixels of the frame for one of the picture: as many as the window has room for while the play is zoomed,
     * the panel then of its own size; one with a filter, in a play at its own size, and in a small window.
     * 
     * @param scale The size of the window, in frames of the play without zoom.
     * @param filter The filter of the display.
     * @param density The pixels expected.
     */
    @ParameterizedTest
    @CsvSource({ "1, none, 1", "2, none, 2", "3, none, 3", "5, none, 3", "3, crt, 1" })
    void testPanel(int scale, String filter, int density)
    {
        final DisplayRequest display = Game.display().withScalingPolicy(ScalingPolicy.FIT);
        final HeadlessPlatform platform = new HeadlessPlatform(BASE.width() * scale,
                                                               BASE.height() * scale,
                                                               "crt".equals(filter)
                                                                   ? display.withFilters(List.of(OutputFilter.CRT))
                                                                   : display,
                                                               new Log().getSink());
        platform.setLogicalSize(new LogicalSize(BASE.width(), BASE.height()));
        final GameLoop loop = new GameLoop(Game.loop(Scale.RATE, LoopDriver.UNCAPPED), () -> 0L, new Log(), step ->
        {
            // The scene is stepped by the test
        }, (alpha, seconds) ->
        {
            // And drawn by it
        });
        platform.start(loop, loop.getInbox());
        platform.resize(BASE.width() * scale, BASE.height() * scale);
        platform.iterate();
        final CommandBuffer frame = new CommandBuffer(BASE.width(), BASE.height(), Game.COMMAND_CAPACITY);
        final FrameSwitch window = new FrameSwitch(platform, frame);
        final PlayScene scene = createScene(frame, BASE.height() * scale);
        final PlayerView view = scene.getPlay().getView(0);
        run(scene, Actions.ZOOM_IN);
        window.follow(scene);
        // The platform applies the scaling between two frames
        platform.iterate();
        window.follow(scene);
        scene.render(1.0, 1.0 / Scale.RATE);
        assertEquals(density, view.getDensity());
        assertEquals(new ViewSize(288, 216), new ViewSize(view.getWidth(), view.getHeight()));
        assertEquals(288 * density, frame.getLogicalWidth());
        assertEquals(216 * density, frame.getLogicalHeight());
        final ViewSize front = density == 1 ? new ViewSize(288, 216) : BASE;
        assertEquals(front, new ViewSize(view.getFront().width(), view.getFront().height()));
        run(scene, Actions.ZOOM_RESET);
        window.follow(scene);
        platform.iterate();
        window.follow(scene);
        scene.render(1.0, 1.0 / Scale.RATE);
        assertEquals(1, view.getDensity());
        assertEquals(BASE.height(), frame.getLogicalHeight());
        scene.exit();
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
            scene.render(1.0, 1.0 / Scale.RATE);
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
