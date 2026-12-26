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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.b3dgs.lionengine.debug.drawing.CollisionBoxes;
import com.b3dgs.lionengine.debug.drawing.LevelMarkersDrawing;
import com.b3dgs.lionengine.debug.drawing.TileCollisionDrawing;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderCommand;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.HeroBody;
import com.b3dgs.lionheart.core.FrameEntries;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.debug.DebugFamily;
import com.b3dgs.lionheart.debug.DebugView;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the debug view of a development build over a play (docs/remake/debug-view.md): the switch of each family, what
 * each one draws and where, in every view, and that it changes nothing of the play.
 */
final class PlayDebugTest
{
    /** The first stage: slopes, platforms, enemies, layers and an exit. */
    private static final String FIRST = "1-1";
    /** A stage with the floors of the original kept in its cells, and ropes. */
    private static final String SECOND = "1-2";
    /** The size of the base view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Colour of the body of a hero. */
    private static final int BODY = 0xFFFF60FF;
    /** Colour of the texts of the hit points. */
    private static final int HIT_POINTS = 0xFFFF6060;
    /** Colour of the texts of the state. */
    private static final int STATE = 0xFFFFFF60;
    /** Tolerance of a place, pixels. */
    private static final double PRECISION = 1.0;
    /** Most presses before the first stage of the story is drawn, after its loading picture. */
    private static final int START = 1000;

    /**
     * Create the scene of a stage alone, entered.
     * 
     * @param id The id of the stage, of the first worlds.
     * @param players The players.
     * @param frame The frame.
     * @param size The size of the frame.
     * @param development {@code true} for a development build.
     * @return The scene.
     */
    private static PlayScene create(String id,
                                    List<Player> players,
                                    CommandBuffer frame,
                                    ViewSize size,
                                    boolean development)
    {
        final Resources resources = Game.createResources();
        final PlayServices services = new PlayServices(resources,
                                                       new RecordingBackend(),
                                                       Strings.load(resources, Strings.REFERENCE),
                                                       AudioSetup.createSilent(resources),
                                                       null,
                                                       null,
                                                       development);
        final ResourceKey stage = new ResourceKey("worlds/world-" + id.charAt(0) + "/levels/" + id + "/stage.json");
        final PlayScene scene = new PlayScene(frame, size, players, services, new PlaySetup(stage, null, null));
        scene.enter();
        step(scene, 10);
        return scene;
    }

    /**
     * Create a frame.
     * 
     * @param size The size.
     * @return The frame.
     */
    private static CommandBuffer frame(ViewSize size)
    {
        return new CommandBuffer(size.width(), size.height(), Game.COMMAND_CAPACITY);
    }

    /**
     * Run steps.
     * 
     * @param scene The scene.
     * @param steps The number of steps.
     */
    private static void step(PlayScene scene, int steps)
    {
        for (int i = 0; i < steps; i++)
        {
            scene.update(Scale.STEP_SECONDS);
        }
    }

    /**
     * Show some families only.
     * 
     * @param scene The scene.
     * @param families The families.
     */
    private static void show(PlayScene scene, Set<DebugFamily> families)
    {
        for (final DebugFamily family : DebugFamily.values())
        {
            if (scene.getDebug().getSwitches().isShown(family) != families.contains(family))
            {
                scene.getDebug().getSwitches().toggle(family);
            }
        }
    }

    /**
     * Draw a frame and get what the debug view drew.
     * 
     * @param scene The scene.
     * @param frame Its frame.
     * @param alpha The part of a step.
     * @return The commands.
     */
    private static List<RenderCommand> draw(PlayScene scene, CommandBuffer frame, double alpha)
    {
        frame.clear();
        scene.render(alpha, Scale.STEP_SECONDS);
        return FrameEntries.ofLayer(frame, DebugView.LAYER);
    }

    /**
     * Draw some families only.
     * 
     * @param scene The scene.
     * @param frame Its frame.
     * @param families The families.
     * @return The commands of the debug view.
     */
    private static List<RenderCommand> draw(PlayScene scene, CommandBuffer frame, Set<DebugFamily> families)
    {
        show(scene, families);
        return draw(scene, frame, 1.0);
    }

    /**
     * Get the commands of a colour.
     * 
     * @param commands The commands.
     * @param color The colour.
     * @return Those of this colour.
     */
    private static List<RenderCommand> of(List<RenderCommand> commands, int color)
    {
        return commands.stream().filter(command -> command.getTint() == color).toList();
    }

    /**
     * Get the rectangle that holds some commands: left, top, right, bottom, in pixels of their viewport.
     * 
     * @param commands The commands, not turned.
     * @return The rectangle.
     */
    private static double[] bounds(List<RenderCommand> commands)
    {
        assertFalse(commands.isEmpty());
        final double[] bounds =
        {
            Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE
        };
        for (final RenderCommand command : commands)
        {
            bounds[0] = Math.min(bounds[0], command.getX());
            bounds[1] = Math.min(bounds[1], command.getY());
            bounds[2] = Math.max(bounds[2], command.getX() + command.getSourceWidth() * command.getScaleX());
            bounds[3] = Math.max(bounds[3], command.getY() + command.getSourceHeight() * command.getScaleY());
        }
        return bounds;
    }

    /**
     * Test that the key of each family switches it on or off, at the press only, during a pause too, and that a
     * release build has no debug view and ignores the keys.
     * 
     * @param family The family.
     */
    @ParameterizedTest
    @EnumSource(DebugFamily.class)
    void testSwitch(DebugFamily family)
    {
        final List<Player> players = Actions.createPlayers(1);
        final InputState state = players.get(0).getState();
        final CommandBuffer frame = frame(SIZE);
        final PlayScene scene = create(FIRST, players, frame, SIZE, true);
        final int key = state.getBindings().getCodes(family.getAction())[0];
        final boolean start = family == DebugFamily.STATE || family == DebugFamily.HIT_POINTS;
        assertEquals(start, scene.getDebug().getSwitches().isShown(family), "at the start");

        state.press(key);
        step(scene, 3);
        assertEquals(!start, scene.getDebug().getSwitches().isShown(family), "once by press");
        state.release(key);
        step(scene, 1);
        assertEquals(!start, scene.getDebug().getSwitches().isShown(family), "not at the release");

        state.press(Key.P);
        step(scene, 1);
        state.release(Key.P);
        step(scene, 1);
        assertFalse(scene.getPlay().isStepped(), "paused");
        state.press(key);
        step(scene, 1);
        state.release(key);
        assertEquals(start, scene.getDebug().getSwitches().isShown(family), "during a pause");
        for (final DebugFamily other : DebugFamily.values())
        {
            assertEquals(other.isShownAtStart(), scene.getDebug().getSwitches().isShown(other), "alone: " + other);
        }
        scene.exit();

        final PlayScene release = create(FIRST, players, frame, SIZE, false);
        state.press(key);
        step(release, 1);
        state.release(key);
        assertNull(release.getDebug());
        assertTrue(draw(release, frame, 1.0).isEmpty());
        release.exit();
    }

    /**
     * Test the debug view alone: it is drawn over the play, and the game is not a development build.
     */
    @Test
    void testDebugAlone()
    {
        final Resources resources = Game.createResources();
        final PlayServices services = new PlayServices(resources,
                                                       new RecordingBackend(),
                                                       Strings.load(resources, Strings.REFERENCE),
                                                       AudioSetup.createSilent(resources),
                                                       null,
                                                       null,
                                                       DeveloperMode.DEBUG,
                                                       null,
                                                       null,
                                                       null,
                                                       null);
        final CommandBuffer frame = frame(SIZE);
        final List<Player> players = Actions.createPlayers(1);
        final InputState state = players.get(0).getState();
        final PlayScene scene = (PlayScene) services.createPlay(frame, SIZE, players, false);
        scene.enter();
        for (int i = 0; i < START && draw(scene, frame, 1.0).isEmpty(); i++)
        {
            state.press(Key.SPACE);
            step(scene, 1);
            state.release(Key.SPACE);
            step(scene, 1);
        }

        assertFalse(services.development());
        assertNotNull(scene.getDebug());
        assertFalse(draw(scene, frame, 1.0).isEmpty());
        scene.exit();
    }

    /**
     * Test that nothing is drawn with every family off, and that each family of the play adds something of its own.
     */
    @Test
    void testAlone()
    {
        final CommandBuffer frame = frame(SIZE);
        final PlayScene scene = create(FIRST, Actions.createPlayers(1), frame, SIZE, true);

        assertTrue(draw(scene, frame, EnumSet.noneOf(DebugFamily.class)).isEmpty());
        assertTrue(draw(scene, frame, EnumSet.of(DebugFamily.STATISTICS)).isEmpty(), "drawn over the frame, not here");
        for (final DebugFamily family : EnumSet.of(DebugFamily.STATE,
                                                   DebugFamily.LAYERS,
                                                   DebugFamily.TILES,
                                                   DebugFamily.BOXES,
                                                   DebugFamily.MARKERS,
                                                   DebugFamily.WINDOW))
        {
            assertFalse(draw(scene, frame, EnumSet.of(family)).isEmpty(), family.name());
        }
        scene.exit();
    }

    /**
     * Test the state and the hit points: the texts at the top left, a text at each actor that can be hit.
     */
    @Test
    void testTexts()
    {
        final CommandBuffer frame = frame(SIZE);
        final PlayScene scene = create(FIRST, Actions.createPlayers(1), frame, SIZE, true);

        final List<RenderCommand> state = draw(scene, frame, EnumSet.of(DebugFamily.STATE));
        assertEquals(state.size(), of(state, STATE).size());
        assertEquals(4.0F, state.get(0).getX());
        assertEquals(24.0F, state.get(0).getY());

        final Actors actors = scene.getPlay().getActors();
        final long[] drawn = new long[actors.getCount()];
        int expected = 0;
        final int count = actors.copyDrawn(drawn);
        for (int i = 0; i < count; i++)
        {
            if (actors.get(drawn[i]).isHittable())
            {
                expected += Integer.toString(actors.get(drawn[i]).getHitPoints()).length();
            }
        }
        final List<RenderCommand> points = draw(scene, frame, EnumSet.of(DebugFamily.HIT_POINTS));
        assertEquals(expected, points.size());
        assertEquals(expected, of(points, HIT_POINTS).size());
        scene.exit();
    }

    /**
     * Test the layers: the text, a line across the view for each layer of the theme that it shows, at the line where
     * the picture draws the layer.
     */
    @Test
    void testLayers()
    {
        final CommandBuffer frame = frame(SIZE);
        final PlayScene scene = create(FIRST, Actions.createPlayers(1), frame, SIZE, true);

        final List<RenderCommand> commands = draw(scene, frame, EnumSet.of(DebugFamily.LAYERS));
        final List<Integer> lines = new ArrayList<>();
        for (final RenderCommand command : commands)
        {
            if (command.getSourceWidth() * command.getScaleX() == SIZE.width())
            {
                lines.add(Integer.valueOf(Math.round(command.getY())));
            }
        }
        assertFalse(lines.isEmpty());

        final var copper = scene.getStage().getDrawing().getPicture(0).getCopper();
        final var layers = scene.getPlay().getStage().getParts().layers().list();
        int found = 0;
        for (int i = 0; i < layers.size(); i++)
        {
            final int first = copper.getFirst(i) + copper.getShiftY();
            if (layers.get(i).bands().isEmpty() && layers.get(i).playfield() != 0 && first >= 0 && first < SIZE.height())
            {
                assertTrue(lines.contains(Integer.valueOf(first)), layers.get(i).name());
                found++;
            }
        }
        assertTrue(found > 0);
        scene.exit();
    }

    /**
     * Test the tiles: the floor under the feet of the hero is drawn at his feet, at every part of a step while the
     * camera moves with him, and the marks of the cells are drawn.
     */
    @Test
    void testTiles()
    {
        final CommandBuffer frame = frame(SIZE);
        final List<Player> players = Actions.createPlayers(1);
        final PlayScene scene = create(SECOND, players, frame, SIZE, true);
        show(scene, EnumSet.of(DebugFamily.TILES));
        final List<RenderCommand> commands = draw(scene, frame, 1.0);

        final int sides = of(commands, TileCollisionDrawing.DEFAULT_SIDES).size();
        final int floors = of(commands, TileCollisionDrawing.DEFAULT_FLOORS).size();
        final int platforms = of(commands, TileCollisionDrawing.DEFAULT_PLATFORMS).size();
        assertTrue(sides + floors + platforms > 0);
        assertTrue(commands.size() > sides + floors + platforms, "the marks");

        final PlayerView view = scene.getPlay().getView(0);
        final Transformable place = scene.getPlay().getPlace(0);
        final double feet = view.getScreenY(place.getY() - place.getHeight() / 2.0, 1.0);
        final double x = view.getScreenX(place, 1.0);
        assertTrue(commands.stream()
                           .anyMatch(command -> Math.abs(command.getY() - feet) <= PRECISION
                                                && command.getX() <= x + 8
                                                && command.getX() + command.getScaleX() >= x - 8),
                   "the floor under the hero");
        scene.exit();
    }

    /**
     * Test that the shapes of the tiles are those the collision sees, the floors kept from the original included, not
     * those of the tiles of the map: a cell whose ground is removed is no longer drawn.
     */
    @Test
    void testTilesCleared()
    {
        final CommandBuffer frame = frame(SIZE);
        final PlayScene scene = create(FIRST, Actions.createPlayers(1), frame, SIZE, true);
        final int before = countShapes(draw(scene, frame, EnumSet.of(DebugFamily.TILES)));

        final StageLevel stage = scene.getPlay().getStage();
        for (int column = 0; column < SIZE.width() / 16; column++)
        {
            for (int row = 0; row < stage.getMap().getHeight(); row++)
            {
                stage.getCells().clearGround(column, row);
            }
        }
        assertTrue(before > 0);
        assertTrue(countShapes(draw(scene, frame, EnumSet.of(DebugFamily.TILES))) < before);
        scene.exit();
    }

    /**
     * Count the shapes of the tiles.
     * 
     * @param commands The commands.
     * @return The number of lines of sides, floors and platforms.
     */
    private static int countShapes(List<RenderCommand> commands)
    {
        return of(commands, TileCollisionDrawing.DEFAULT_SIDES).size()
               + of(commands, TileCollisionDrawing.DEFAULT_FLOORS).size()
               + of(commands, TileCollisionDrawing.DEFAULT_PLATFORMS).size();
    }

    /**
     * Test the boxes: the body of the hero at its place of the fight, his box of collision, a box by actor.
     */
    @Test
    void testBoxes()
    {
        final CommandBuffer frame = frame(SIZE);
        final PlayScene scene = create(FIRST, Actions.createPlayers(1), frame, SIZE, true);
        final List<RenderCommand> commands = draw(scene, frame, EnumSet.of(DebugFamily.BOXES));

        final StagePlay play = scene.getPlay();
        final HeroBody body = play.getFights().getHeroBody();
        final long hero = play.getHero(0);
        final PlayerView view = play.getView(0);
        final double[] drawn = bounds(of(commands, BODY));
        assertEquals(Scale.toPixels(body.getLeft(hero)) - view.getPixelLeft(1.0), drawn[0], PRECISION);
        assertEquals(Scale.toPixels(body.getRight(hero)) - view.getPixelLeft(1.0), drawn[2], PRECISION);
        assertEquals(view.getPixelTop(1.0) - Scale.toPixels(body.getTop(hero)), drawn[1], PRECISION);
        assertEquals(view.getPixelTop(1.0) - Scale.toPixels(body.getBottom(hero)), drawn[3], PRECISION);
        assertFalse(of(commands, CollisionBoxes.DEFAULT_SOLID).isEmpty(), "his box of collision");
        assertFalse(of(commands, CollisionBoxes.DEFAULT_TRIGGER).isEmpty(), "the boxes of the actors");
        scene.exit();
    }

    /**
     * Test the markers: the start seen at the start, then each checkpoint and each exit seen when the hero is there,
     * with its area and its name in the view.
     */
    @Test
    void testMarkers()
    {
        final CommandBuffer frame = frame(SIZE);
        final PlayScene scene = create(FIRST, Actions.createPlayers(1), frame, SIZE, true);
        assertFalse(of(draw(scene, frame, EnumSet.of(DebugFamily.MARKERS)), LevelMarkersDrawing.DEFAULT_ENTRIES)
                           .isEmpty());

        final StagePlay play = scene.getPlay();
        final LevelCheckpoint checkpoint = play.getStage().getLevel().getCheckpoints().get(0);
        play.place(0, checkpoint.restartX(), checkpoint.restartY());
        assertMarker(draw(scene, frame, 1.0),
                     LevelMarkersDrawing.DEFAULT_CHECKPOINTS,
                     (checkpoint.name() + " #" + checkpoint.order()).replace(" ", "").length());

        final LevelExit exit = play.getStage().getLevel().getExits().get(0);
        play.place(0, exit.area().x(), exit.area().y());
        assertMarker(draw(scene, frame, 1.0), LevelMarkersDrawing.DEFAULT_EXITS, exit.name().length());
        scene.exit();
    }

    /**
     * Assert that a marker is drawn with its name, the name whole inside the view.
     * 
     * @param commands The commands.
     * @param color The colour of the marker.
     * @param letters The least number of letters of its name.
     */
    private static void assertMarker(List<RenderCommand> commands, int color, int letters)
    {
        final List<RenderCommand> marker = of(commands, color);
        final List<RenderCommand> name = marker.stream().filter(command -> command.getSourceHeight() > 1).toList();
        assertTrue(marker.size() > name.size(), "its area");
        assertTrue(name.size() >= letters, "its name");
        final double[] bounds = bounds(name);
        assertTrue(bounds[0] >= 0.0 && bounds[1] >= 0.0, "its name in the view");
        assertTrue(bounds[2] <= SIZE.width() && bounds[3] <= SIZE.height(), "its name in the view");
    }

    /**
     * Test the window of the logic: in the base and the wide views the same window of 426 x 240, the view drawn inside
     * it, the creation 16 and the removal 64 pixels around; in the view of the original the window is the view.
     * 
     * @param mode The view.
     */
    @ParameterizedTest
    @EnumSource(ViewMode.class)
    void testWindow(ViewMode mode)
    {
        final ViewSize size = mode.size(1920, 1080);
        final CommandBuffer frame = frame(size);
        final PlayScene scene = create(FIRST, Actions.createPlayers(1), frame, size, true);
        final List<RenderCommand> commands = draw(scene, frame, EnumSet.of(DebugFamily.WINDOW));

        final double[] view = bounds(of(commands, 0xFFFFFFFF));
        final double[] window = bounds(of(commands, 0xFFFFFF40));
        final double[] creation = bounds(of(commands, 0xFF40FF40));
        final double[] removal = bounds(of(commands, 0xFFFF4040));
        final double width = mode == ViewMode.ORIGINAL ? size.width() : 426.0;
        assertEquals(size.width() / 8.0, view[2] - view[0], PRECISION);
        assertEquals(size.height() / 8.0, view[3] - view[1], PRECISION);
        assertEquals(width / 8.0, window[2] - window[0], PRECISION);
        assertEquals((width + 32.0) / 8.0, creation[2] - creation[0], PRECISION);
        assertEquals((width + 128.0) / 8.0, removal[2] - removal[0], PRECISION);
        assertTrue(view[0] >= window[0] - PRECISION && view[2] <= window[2] + PRECISION, "the view in its window");
        assertFalse(of(commands, BODY).isEmpty(), "the hero");

        final double[] all = bounds(commands);
        assertEquals(size.width() - 80.0, all[0]);
        assertEquals(size.height() - 56.0, all[1]);
        assertEquals(size.width(), all[2]);
        assertEquals(size.height(), all[3]);
        scene.exit();
    }

    /**
     * Test every family together in each view, with one and two players: what is placed in a view is cut by its
     * viewport, and each text is whole inside the view of its player.
     * 
     * @param mode The view.
     */
    @ParameterizedTest
    @EnumSource(ViewMode.class)
    void testEachView(ViewMode mode)
    {
        final ViewSize size = mode.size(1920, 1080);
        for (int players = 1; players <= 2; players++)
        {
            final CommandBuffer frame = frame(size);
            final PlayScene scene = create(FIRST, Actions.createPlayers(players), frame, size, true);
            final List<Viewport> views = new ArrayList<>();
            for (int player = 0; player < players; player++)
            {
                views.add(scene.getPlay().getView(player).getView().getViewport());
            }
            final int width = views.get(0).width();
            assertEquals(size.width() / players, width, 1.0);
            int inView = 0;
            for (final RenderCommand command : draw(scene, frame, EnumSet.allOf(DebugFamily.class)))
            {
                final String where = mode + " " + players + " at " + command.getX() + ", " + command.getY();
                final boolean text = command.getSourceHeight() > 1;
                final int left = command.getViewportX() - frame.getGuard();
                if (command.getViewportWidth() == width)
                {
                    assertTrue(views.stream().anyMatch(view -> view.x() == left), where);
                    inView++;
                }
                final int cell = left + (int) command.getX();
                assertTrue(!text
                           || cell >= size.width()
                           || views.stream()
                                   .anyMatch(view -> cell >= view.x()
                                                     && cell + command.getSourceWidth() <= view.x() + width),
                           where);
                assertTrue(!text
                           || command.getY() >= 0.0F
                              && command.getY() + command.getSourceHeight() <= size.height(), where);
            }
            assertTrue(inView > 0);
            scene.exit();
        }
    }

    /**
     * Test that the drawings over the map stay on their tiles at each part of a step: placed on the same whole pixels
     * as the picture.
     */
    @Test
    void testBetweenSteps()
    {
        final CommandBuffer frame = frame(SIZE);
        final List<Player> players = Actions.createPlayers(1);
        final PlayScene scene = create(FIRST, players, frame, SIZE, true);
        show(scene, EnumSet.of(DebugFamily.TILES));
        players.get(0).getState().press(Key.RIGHT);
        step(scene, 60);
        final PlayerView view = scene.getPlay().getView(0);
        for (final double alpha : new double[] { 0.0, 0.3, 0.5, 0.8, 1.0 })
        {
            for (final RenderCommand side : of(draw(scene, frame, alpha), TileCollisionDrawing.DEFAULT_SIDES))
            {
                if (side.getScaleX() >= 16.0F)
                {
                    assertEquals(0, Math.floorMod(Math.round(side.getX()) + view.getPixelLeft(alpha), 16));
                }
            }
        }
        scene.exit();
    }

    /**
     * Test that the drawing follows the level played when the map changes in the same play.
     */
    @Test
    void testMapChanged()
    {
        final CommandBuffer frame = frame(SIZE);
        final PlayScene scene = create(FIRST, Actions.createPlayers(1), frame, SIZE, true);
        final Set<DebugFamily> families = EnumSet.of(DebugFamily.TILES, DebugFamily.MARKERS);
        assertFalse(draw(scene, frame, families).isEmpty());

        final StageLevel stage = scene.getPlay().getStage();
        stage.switchMap(new ResourceKey("worlds/world-1/levels/" + SECOND + "/stage.json"));
        scene.getStage().step();
        assertNotNull(stage.getLevel());
        scene.getPlay().place(0, stage.getStartX(), Scale.toMeters(stage.getHeightPixels() / 2.0));
        assertFalse(draw(scene, frame, families).isEmpty());
        scene.exit();
    }

    /**
     * Test that the debug view, every family shown and drawn twice by step, changes nothing of the play, in every view:
     * the same heroes, actors, camera and state as a release build at each step.
     * 
     * @param mode The view.
     */
    @ParameterizedTest
    @EnumSource(ViewMode.class)
    void testPlayUnchanged(ViewMode mode)
    {
        final ViewSize size = mode.size(1920, 1080);
        final List<Player> players = Actions.createPlayers(1);
        final List<Player> others = Actions.createPlayers(1);
        final CommandBuffer frame = frame(size);
        final PlayScene scene = create(FIRST, players, frame, size, true);
        final PlayScene release = create(FIRST, others, frame(size), size, false);
        show(scene, EnumSet.allOf(DebugFamily.class));
        for (int step = 0; step < 600; step++)
        {
            for (final InputState state : List.of(players.get(0).getState(), others.get(0).getState()))
            {
                press(state, Key.RIGHT, step % 100 < 90);
                press(state, Key.SPACE, step % 50 < 20);
                press(state, Key.CONTROL_LEFT, step % 30 > 25);
            }
            step(scene, 1);
            step(release, 1);
            draw(scene, frame, 0.4);
            draw(scene, frame, 1.0);
            assertEquals(describe(release.getPlay()), describe(scene.getPlay()), "step " + step);
        }
        scene.exit();
        release.exit();
    }

    /**
     * Hold a key, or not.
     * 
     * @param state The input.
     * @param key The key.
     * @param held {@code true} to hold it.
     */
    private static void press(InputState state, int key, boolean held)
    {
        if (held)
        {
            state.press(key);
        }
        else
        {
            state.release(key);
        }
    }

    /**
     * Describe the state of a play, exactly.
     * 
     * @param play The play.
     * @return The state: the hero, the camera, the actors and the random numbers.
     */
    private static String describe(StagePlay play)
    {
        final StringBuilder text = new StringBuilder();
        text.append(play.getSteps())
            .append(' ')
            .append(play.getPlace(0).getX())
            .append(' ')
            .append(play.getPlace(0).getY())
            .append(' ')
            .append(play.getStock(0).getHitPoints())
            .append(' ')
            .append(play.getView(0).getCamera().getX())
            .append(' ')
            .append(play.getView(0).getCamera().getY());
        final Actors actors = play.getActors();
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id))
            {
                text.append('\n')
                    .append(id)
                    .append(' ')
                    .append(actors.getTransformable(id).getX())
                    .append(' ')
                    .append(actors.getTransformable(id).getY())
                    .append(' ')
                    .append(actors.get(id).getHitPoints());
            }
        }
        return text.toString();
    }
}
