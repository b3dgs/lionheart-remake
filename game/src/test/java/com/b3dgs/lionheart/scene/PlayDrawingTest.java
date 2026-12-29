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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordedCommand;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossBody;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.walker.WalkerRegistry;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.BossColours;
import com.b3dgs.lionheart.view.BossPalette;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.StagePicture;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test where {@link PlayDrawing} draws the hero between two steps: against the camera of the same step, at whole
 * pixels (hero.md, "Position", "Display between steps"), so the hero the camera follows does not shake in the view;
 * and not between two places when he catches a rope.
 */
final class PlayDrawingTest
{
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Parts of a step drawn. */
    private static final double[] ALPHAS =
    {
        0.0, 0.2, 0.4, 0.5, 0.6, 0.8, 1.0
    };
    /** Steps of the start before the walk: the hero lands. */
    private static final int LAND = 60;
    /** Steps of the walk to the right. */
    private static final int WALK = 150;
    /** Largest size of the playtest. */
    private static final int MAX_SCRIPT = 1 << 20;
    /** Least jump of the box when the hero catches a rope, pixels (hero.md, "Display between steps": about 52). */
    private static final int LEAST_JUMP = 40;
    /** Precision of a place, pixels. */
    private static final double PRECISION = 1.0E-6;
    /** Capacity of the buffer of a frame. */
    private static final int CAPACITY = 8192;
    /** Middle of the hero near the plants of 1-2 (records 91 to 96, columns 374 to 382), m. */
    private static final double EATER_X = 376.0;
    /** Feet of the hero near the plants of 1-2, m. */
    private static final double EATER_FEET = 30.0;
    /** Most steps of the boss part played without input. */
    private static final int BOSS_STEPS = 2000;
    /** Steps between two drawings of the boss part. */
    private static final int BOSS_PERIOD = 5;
    /** Objects drawn in the colours of the boss, at least, over the frames checked. */
    private static final int BOSS_SHOWN = 2;
    /** Opaque alpha. */
    private static final int OPAQUE = 0xFF000000;

    /**
     * Create the play of 1_1.
     * 
     * @param size The size of the view.
     * @param cache The images.
     * @return The play.
     */
    private static StagePlay create(ViewSize size, ImageCache cache)
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(cache),
                             new StageStart(StoryPlayTest.STAGE,
                                            StageStart.NORMAL,
                                            1.0,
                                            LevelProgress.NO_ORDER,
                                            false),
                             Actions.createPlayers(1),
                             PlayTouch.split(size, 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Set the actions held in a step.
     * 
     * @param input The actions of the step.
     * @param down The actions held, by id.
     * @param before The actions held in the previous step, by id, updated.
     */
    private static void hold(ActionFrame input, boolean[] down, boolean[] before)
    {
        input.clear();
        for (final Action action : Actions.LIST)
        {
            final int i = action.id();
            input.setDigital(action, down[i], down[i] && !before[i], !down[i] && before[i]);
            before[i] = down[i];
        }
    }

    /**
     * Walk to the right and check that, while the view follows the hero pixel by pixel, the hero is at the same
     * place of the view at every part of the step, and at his whole column against the view at its end.
     * 
     * @param size The size of the view.
     */
    private static void checkWalk(ViewSize size)
    {
        final RecordingBackend backend = new RecordingBackend();
        final ImageCache cache = new ImageCache(RESOURCES, backend);
        try (StagePlay play = create(size, cache);
             PlayDrawing drawing = new PlayDrawing(play, RESOURCES, cache, new SheetGroup(cache), backend, size.height()))
        {
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            final boolean[] down = new boolean[Actions.LIST.size()];
            final boolean[] before = new boolean[Actions.LIST.size()];
            final PlayerView view = play.getView(0);
            int followed = 0;
            for (int step = 0; step < LAND + WALK; step++)
            {
                down[Actions.RIGHT.id()] = step >= LAND;
                hold(inputs.get(0), down, before);
                final int column = HeroPlace.getColumn(play.getPlace(0).getX());
                if (play.step(inputs))
                {
                    drawing.step();
                }
                final int moved = view.getPixelLeft(1.0) - view.getPixelLeft(0.0);
                final double end = drawing.getHeroX(view, 0, 1.0);
                assertEquals(HeroPlace.getColumn(play.getPlace(0).getX()) - view.getPixelLeft(1.0), end, PRECISION);
                if (moved != 0 && moved == HeroPlace.getColumn(play.getPlace(0).getX()) - column)
                {
                    followed++;
                    for (final double alpha : ALPHAS)
                    {
                        assertEquals(end, drawing.getHeroX(view, 0, alpha), PRECISION, () -> "Alpha " + alpha);
                    }
                }
            }
            final int count = followed;
            assertTrue(count > WALK / 2, () -> "Followed " + count);
        }
    }

    /**
     * Test the walk in the view of 320 x 240.
     */
    @Test
    void testWalkBase()
    {
        checkWalk(ViewMode.BASE.size(320, 240));
    }

    /**
     * Test the walk in the wide view of a frame of 1280 x 720.
     */
    @Test
    void testWalkWide()
    {
        checkWalk(ViewMode.WIDE.size(1280, 720));
    }

    /**
     * Test the catch of a rope in the playtest of 1_1: in the step of the catch, the box jumps up to the hands (about
     * 52 pixels) and the hero is drawn where the step ends at every part of it, not between the two places.
     */
    @Test
    void testCatch()
    {
        final JsonObject script = new JsonReader().read(RESOURCES.readBytes(StagePlaytestTest.SCRIPT, MAX_SCRIPT),
                                                        StagePlaytestTest.SCRIPT.path())
                                                  .asObject();
        final JsonArray events = script.get("input").asArray();
        final int steps = script.get("steps").asInt();
        final ViewSize size = new ViewSize(320, 240);
        final RecordingBackend backend = new RecordingBackend();
        final ImageCache cache = new ImageCache(RESOURCES, backend);
        try (StagePlay play = create(size, cache);
             PlayDrawing drawing = new PlayDrawing(play, RESOURCES, cache, new SheetGroup(cache), backend, size.height()))
        {
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            final boolean[] down = new boolean[Actions.LIST.size()];
            final boolean[] before = new boolean[Actions.LIST.size()];
            final PlayerView view = play.getView(0);
            int next = 0;
            boolean caught = false;
            for (int step = 0; step < steps && !caught; step++)
            {
                while (next < events.size() && events.get(next).asObject().get("step").asInt() == step)
                {
                    final JsonObject event = events.get(next).asObject();
                    for (final Action action : Actions.LIST)
                    {
                        if (action.name().equals(event.get("action").asString()))
                        {
                            down[action.id()] = event.get("down").asBoolean();
                        }
                    }
                    next++;
                }
                hold(inputs.get(0), down, before);
                if (play.step(inputs))
                {
                    drawing.step();
                }
                caught = play.getHeroes().get(play.getHero(0)).isHanging();
            }
            assertTrue(caught, "No rope caught in the playtest");
            final int line = HeroPlace.getLine(play.getPlace(0).getY(), play.getPlace(0).getHeight());
            final int jump = line - HeroPlace.getLine(play.getPlace(0).getPreviousY(), play.getPlace(0).getHeight());
            assertTrue(jump >= LEAST_JUMP, () -> "Jump " + jump);
            for (final double alpha : ALPHAS)
            {
                assertEquals(view.getScreenY(Scale.toMeters(line), alpha),
                             drawing.getHeroFeet(view, 0, alpha),
                             PRECISION,
                             () -> "Alpha " + alpha);
            }
        }
    }

    /**
     * Test the layer of a hero swallowed by a plant of 1-2 (objects-common.md, "Type 8: Mampfer", point 1:
     * {@code sprPri}; camera-display.md, "Layers, from front to back"): drawn on the layer of the second playfield,
     * after it, so behind the tiles and the objects, the plant included; never on the layer of the hero (regression
     * of the owner play of world 1: he was drawn in front of the plant).
     */
    @Test
    void testSwallowedBehind()
    {
        final ViewSize size = new ViewSize(320, 240);
        final RecordingBackend backend = new RecordingBackend();
        final ImageCache cache = new ImageCache(RESOURCES, backend);
        try (StagePlay play = new StagePlay(RESOURCES,
                                            new SheetGroup(cache),
                                            StageStart.of(new ResourceKey("worlds/world-1/levels/1-2/stage.json")),
                                            Actions.createPlayers(1),
                                            PlayTouch.split(size, 1),
                                            Strings.load(RESOURCES, Strings.REFERENCE));
             PlayDrawing drawing = new PlayDrawing(play, RESOURCES, cache, new SheetGroup(cache), backend, size.height()))
        {
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            play.place(0, EATER_X, EATER_FEET);
            long plant = World.NO_OBJECT;
            for (int step = 0; step < LAND && plant == World.NO_OBJECT; step++)
            {
                play.step(inputs);
                plant = find(play.getActors(), WalkerRegistry.EATER);
            }
            assertNotEquals(World.NO_OBJECT, plant, "a plant near the hero");
            final Actors actors = play.getActors();
            play.place(0, actors.getCenterX(plant), actors.getTop(plant) + Scale.toMeters(2.0));
            for (int step = 0; step < LAND && !play.getFights().isSwallowed(0); step++)
            {
                play.step(inputs);
            }
            assertTrue(play.getFights().isSwallowed(0), "swallowed");
            drawing.step();
            final CommandBuffer commands = new CommandBuffer(size.width(), size.height(), CAPACITY);
            drawing.render(commands, 1.0);
            backend.present(commands);
            int behind = 0;
            for (final RecordedCommand command : backend.getLastFrame())
            {
                assertNotEquals(StagePicture.LAYER_HERO, command.getLayer(), "not in front of the plant");
                behind += command.getLayer() == StagePicture.LAYER_BACKGROUND
                          && command.getLinePalette() != drawing.getPicture(0).getForegroundPalette() ? 1 : 0;
            }
            assertTrue(behind > 0, "drawn on the layer of the second playfield");
        }
    }

    /**
     * Find an actor of a type.
     * 
     * @param actors The actors.
     * @param type The type.
     * @return The actor, {@link World#NO_OBJECT} for none.
     */
    private static long find(Actors actors, int type)
    {
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && actors.get(id).getType() == type)
            {
                return id;
            }
        }
        return World.NO_OBJECT;
    }

    /**
     * Test the colours of the actors and of the hero in the frame of 1_1: every actor that does not flash is drawn
     * with the line palette of the tiles of its view and an index map of its registers, the hero with the line palette
     * of the water of the view (copper.md, "Water", "Colours under the surface").
     */
    @Test
    void testColors()
    {
        final ViewSize size = new ViewSize(320, 240);
        final RecordingBackend backend = new RecordingBackend();
        final ImageCache cache = new ImageCache(RESOURCES, backend);
        try (StagePlay play = create(size, cache);
             PlayDrawing drawing = new PlayDrawing(play, RESOURCES, cache, new SheetGroup(cache), backend, size.height()))
        {
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            final boolean[] down = new boolean[Actions.LIST.size()];
            final boolean[] before = new boolean[Actions.LIST.size()];
            final CommandBuffer commands = new CommandBuffer(size.width(), size.height(), CAPACITY);
            final int palette = drawing.getPicture(0).getForegroundPalette();
            int actors = 0;
            int heroes = 0;
            for (int step = 0; step < LAND + WALK * 4 && actors == 0; step++)
            {
                down[Actions.RIGHT.id()] = step >= LAND;
                hold(inputs.get(0), down, before);
                if (play.step(inputs))
                {
                    drawing.step();
                }
                commands.clear();
                drawing.render(commands, 1.0);
                backend.present(commands);
                for (final RecordedCommand command : backend.getLastFrame())
                {
                    if (command.getLayer() == StagePicture.LAYER_OBJECTS)
                    {
                        actors++;
                        assertEquals(palette, command.getLinePalette());
                        assertNotEquals(CommandBuffer.NO_RASTER, command.getIndexMap());
                    }
                    else if (command.getLayer() == StagePicture.LAYER_HERO)
                    {
                        heroes++;
                        assertNotEquals(CommandBuffer.NO_RASTER, command.getLinePalette());
                        assertNotEquals(palette, command.getLinePalette());
                    }
                }
            }
            final int drawn = actors;
            assertTrue(drawn > 0, () -> "Actors " + drawn);
            assertTrue(heroes > 0);
        }
    }

    /**
     * Test the colours of the boss part of 1_e: the objects of the set of the boss part are drawn in the colours the
     * boss writes to the registers 0 to 7 (bosses.md, "Hardware"), never in the colours of their sheets, and the colours
     * of a flash give the renderer nothing new.
     */
    @Test
    void testBossColours()
    {
        final ViewSize size = new ViewSize(320, 240);
        final RecordingBackend backend = new RecordingBackend();
        final PassagePlay.Textures textures = new PassagePlay.Textures(backend);
        final ImageCache cache = new ImageCache(RESOURCES, textures);
        try (StagePlay play = new StagePlay(RESOURCES,
                                            new SheetGroup(cache),
                                            StageStart.of(BossSwitchTest.BOSS_PART),
                                            Actions.createPlayers(1),
                                            PlayTouch.split(size, 1),
                                            Strings.load(RESOURCES, Strings.REFERENCE));
             PlayDrawing drawing = new PlayDrawing(play, RESOURCES, cache, new SheetGroup(cache), textures, size.height()))
        {
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            final CommandBuffer commands = new CommandBuffer(size.width(), size.height(), CAPACITY);
            final Actors actors = play.getActors();
            final int[] colours = new int[BossBody.COLOURS];
            final Set<Integer> sheet = new HashSet<>();
            int coloured = 0;
            for (int step = 0; step < BOSS_STEPS && coloured < BOSS_SHOWN; step++)
            {
                if (play.step(inputs))
                {
                    drawing.step();
                }
                final long boss = BossPart.get(actors).getBoss();
                if (step % BOSS_PERIOD == 0
                    && actors.exists(boss)
                    && actors.get(boss).getBehaviour() instanceof final BossBody body)
                {
                    body.getColours(colours);
                    final Set<Integer> shown = new HashSet<>();
                    for (int i = 1; i < colours.length; i++)
                    {
                        shown.add(Integer.valueOf(BossColours.toArgb(colours[i])));
                    }
                    sheet.clear();
                    for (final int key : actors.get(boss).getKind().getInts(BossBody.PALETTE))
                    {
                        sheet.add(Integer.valueOf(BossColours.toArgb(key)));
                    }
                    sheet.removeAll(shown);
                    commands.clear();
                    drawing.render(commands, 1.0);
                    backend.present(commands);
                    coloured += countColoured(backend, shown, sheet);
                }
            }
            final int count = coloured;
            assertTrue(count >= BOSS_SHOWN, () -> "Coloured " + count);

            final long boss = BossPart.get(actors).getBoss();
            final Set<List<Integer>> palettes = new HashSet<>();
            for (int step = 0; step < BOSS_STEPS && palettes.size() < 2; step++)
            {
                play.getStock(0).setHitPoints(play.getStock(0).getHearts());
                for (int i = 0; i < actors.getCount(); i++)
                {
                    if (actors.exists(actors.getOrdered(i)))
                    {
                        actors.get(actors.getOrdered(i)).strike(1, Actor.RIGHT);
                    }
                }
                assertTrue(play.step(inputs));
                drawing.step();
                ((BossBody) actors.get(boss).getBehaviour()).getColours(colours);
                palettes.add(Arrays.stream(colours).boxed().toList());
                commands.clear();
                textures.start();
                drawing.render(commands, 1.0);
            }
            assertEquals(2, palettes.size(), "the colours of the flash");
            assertEquals(0, textures.getGiven(), "textures given for the flash");
        }
    }

    /**
     * Count the objects of the last frame drawn in the colours of the boss: on the layer of the objects, with its line
     * palette, with a colour of the boss and none of the colours of the sheets.
     * 
     * @param backend The backend.
     * @param shown The colours 1 to 7 of the boss, ARGB.
     * @param sheet The colours of the sheets the boss does not show, ARGB.
     * @return The objects drawn in the colours of the boss.
     */
    private static int countColoured(RecordingBackend backend, Set<Integer> shown, Set<Integer> sheet)
    {
        int coloured = 0;
        for (final RecordedCommand command : backend.getLastFrame())
        {
            if (command.getLayer() == StagePicture.LAYER_OBJECTS
                && backend.getIndexMap(command.getIndexMap()).colors() == BossPalette.COLORS)
            {
                final byte[] slots = backend.getSlots(command.getIndexMap());
                final int[] lines = backend.getLineColors(command.getLinePalette());
                final int[] pixels = backend.getPixels(command.getTexture());
                final int width = backend.getTextureWidth(command.getTexture());
                boolean boss = false;
                for (int y = 0; y < command.getSourceHeight(); y++)
                {
                    for (int x = 0; x < command.getSourceWidth(); x++)
                    {
                        final int place = (command.getSourceY() + y) * width + command.getSourceX() + x;
                        final Integer pixel = Integer.valueOf(slots[place] == 0 ? pixels[place]
                                                                                : OPAQUE | lines[slots[place] - 1]);
                        assertTrue(!sheet.contains(pixel), () -> "Colour of the sheet " + Integer.toHexString(pixel));
                        boss |= shown.contains(pixel);
                    }
                }
                if (boss)
                {
                    coloured++;
                }
            }
        }
        return coloured;
    }
}
