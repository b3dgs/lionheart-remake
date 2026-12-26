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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.network.GameKind;
import com.b3dgs.lionheart.network.Shown;
import com.b3dgs.lionheart.network.ShownActor;
import com.b3dgs.lionheart.network.ShownBoss;
import com.b3dgs.lionheart.network.ShownField;
import com.b3dgs.lionheart.network.ShownHero;
import com.b3dgs.lionheart.network.ShownKind;
import com.b3dgs.lionheart.network.ShownMap;
import com.b3dgs.lionheart.network.ShownPlay;
import com.b3dgs.lionheart.network.ShownView;
import com.b3dgs.lionheart.network.ShownWorld;
import com.b3dgs.lionheart.network.TestNetwork;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.view.StageCamera;

/**
 * Test the guest of a host whose values are well formed and false: each one is shown without harm or refused.
 */
final class FalseHostTest
{
    /** Steps until the guest shows what is sent. */
    private static final int DELAY = 5;
    /** Steps until the boss parts have started. */
    private static final int START = 300;
    /** The stage without boss part started. */
    private static final String FIRST = "1-1";

    /** Write the right values again, the last one replaced first. */
    private final Deque<Runnable> rights = new ArrayDeque<>();
    /** The stage. */
    private MirroredStage stage;

    /**
     * Create the test.
     */
    FalseHostTest()
    {
        super();
    }

    /**
     * Close the stage.
     */
    @AfterEach
    void close()
    {
        if (stage != null)
        {
            stage.close();
        }
    }

    /**
     * Start a stage on both sides.
     * 
     * @param story The story.
     * @param id The stage.
     */
    private void start(String story, String id)
    {
        final ResourceKey key = new ResourceKey("stories/" + story + "/story.json");
        final ResourceKey file = StoryFile.load(Game.createResources(), key).getStage(id).stage();
        close();
        stage = new MirroredStage(new TestNetwork(),
                                  new StageStart(file, StageStart.NORMAL, 1.0, LevelProgress.NO_ORDER, false, key),
                                  "versus".equals(story) ? GameKind.VERSUS : GameKind.COOP);
        stage.press(0, List.of(Actions.RIGHT));
        stage.step(FIRST.equals(id) ? 60 : START, play ->
        {
            for (int player = 0; player < play.getPlayerCount(); player++)
            {
                play.getStock(player).setHitPoints(4);
            }
        });
        stage.settle(DELAY);
    }

    /**
     * Give a value to a field of every state of its kind.
     * 
     * @param world The world of the host.
     * @param kind The kind.
     * @param field The field.
     * @param value The value.
     */
    private void set(ShownWorld world, ShownKind kind, ShownField field, int value)
    {
        for (int i = 0; i < world.count(kind); i++)
        {
            final Shown shown = world.get(world.getObject(kind, i), kind);
            final int right = shown.get(field);
            rights.push(() -> shown.set(field, right));
            shown.set(field, value);
        }
    }

    /**
     * Send false values and draw them if they are not refused, then the right ones again.
     * 
     * @param what What is false.
     * @param falsify Writes the false values.
     * @return {@code true} if they were refused.
     */
    private boolean isRefused(String what, Consumer<ShownWorld> falsify)
    {
        boolean refused = false;
        try
        {
            stage.falsify(DELAY, falsify);
        }
        catch (final IllegalStateException exception)
        {
            assertTrue(exception.getMessage().startsWith("Not of this stage: "), what + ": " + exception);
            refused = true;
        }
        if (!refused)
        {
            assertDoesNotThrow(() -> stage.draw(true), what);
        }
        settle();
        return refused;
    }

    /**
     * Send the right values again, until none of the false ones is shown.
     */
    private void settle()
    {
        rights.forEach(Runnable::run);
        rights.clear();
        for (int i = 0; i < DELAY; i++)
        {
            try
            {
                stage.settle(1);
            }
            catch (final IllegalStateException exception)
            {
                assertTrue(i < DELAY - 1, "still refused");
            }
        }
    }

    /**
     * Test the lowest and the highest value of each field of each kind, in a stage, in the fight of a boss with a body
     * drawn from its map, in the one of a boss with a map of its own, on the ride and in the arena.
     * 
     * @param story The story.
     * @param id The stage.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "lionheart, 1-1", "lionheart, 1-e", "lionheart, 7-2", "lionheart, 5-1", "versus, versus"
    })
    void testLimits(String story, String id)
    {
        start(story, id);
        for (final ShownKind kind : List.of(ShownPlay.PLAY,
                                            ShownPlay.CLOCK,
                                            ShownPlay.HEARD,
                                            ShownHero.LOOK,
                                            ShownHero.PLACE,
                                            ShownHero.PANEL,
                                            ShownActor.LOOK,
                                            ShownActor.PLACE,
                                            ShownBoss.COLOURS,
                                            ShownBoss.WRITTEN,
                                            ShownView.CAMERA))
        {
            // The colours and the sounds which follow the first ones are read as those.
            for (final ShownField field : kind.getFields().stream().limit(StageCamera.STATE + 2L).toList())
            {
                if (field != ShownPlay.SWITCHED)
                {
                    final String what = id + " field " + kind.getFields().indexOf(field) + " of " + kind.getFields();
                    isRefused(what, world -> set(world, kind, field, field.low()));
                    isRefused(what, world -> set(world, kind, field, field.high()));
                }
            }
        }
    }

    /**
     * Test random values in all the fields of a kind at once, the same ones at each run.
     */
    @Test
    void testMixed()
    {
        start("lionheart", "1-e");
        final RandomSource random = new RandomSource(42L);
        for (final ShownKind kind : List.of(ShownPlay.CLOCK,
                                            ShownPlay.HEARD,
                                            ShownHero.LOOK,
                                            ShownHero.PLACE,
                                            ShownActor.LOOK,
                                            ShownActor.PLACE,
                                            ShownBoss.COLOURS,
                                            ShownBoss.WRITTEN,
                                            ShownView.CAMERA))
        {
            for (int turn = 0; turn < 30; turn++)
            {
                isRefused("turn " + turn, world -> kind.getFields().forEach(field ->
                {
                    final int most = (int) Math.min(field.high() - (long) field.low(), 20_000L << random.nextInt(8));
                    set(world, kind, field, field.low() + random.nextInt(most + 1));
                }));
            }
        }
    }

    /**
     * Test the values that name what the stage does not have: each one is refused, the next right one shown.
     */
    @Test
    void testNotOfStage()
    {
        start("lionheart", FIRST);
        assertTrue(isRefused("winner", world -> set(world, ShownPlay.PLAY, ShownPlay.WINNER, 0)));
        assertTrue(isRefused("music", world -> set(world, ShownPlay.PLAY, ShownPlay.MUSIC, ShownPlay.MUSIC.high())));
        assertTrue(isRefused("player", world -> set(world, ShownHero.LOOK, ShownHero.PLAYER, 2)));
        assertTrue(isRefused("view", world -> set(world, ShownView.CAMERA, ShownView.VIEW, 0)));
        for (final int index : new int[]
        {
            StageCamera.LEFT_LIMIT, StageCamera.VIEW_LIMIT
        })
        {
            final ShownField limit = ShownView.STATE.get(index);
            assertTrue(isRefused("limit " + index, world -> set(world, ShownView.CAMERA, limit, 60_000)));
            assertTrue(isRefused("limit " + index, world -> set(world, ShownView.CAMERA, limit, -60_000)));
        }
        assertEquals(0, stage.getGuest().getWait());

        start("versus", "versus");
        assertTrue(isRefused("winner", world -> set(world, ShownPlay.PLAY, ShownPlay.WINNER, 2)));
    }

    /**
     * Test the cells of the map: those out of it and the tiles that it does not have are refused.
     */
    @Test
    void testCells()
    {
        start("lionheart", FIRST);
        final int width = stage.getShown().getStage().getMap().getWidth();
        final int height = stage.getShown().getStage().getMap().getHeight();
        final int tiles = stage.getShown().getStage().getMap().getTileset().getTileCount();
        final int[][] wrong =
        {
            {
                width, 0, 0
            },
            {
                0, height, 0
            },
            {
                0, 0, tiles
            },
            {
                ShownMap.CELL_COLUMN.high(), ShownMap.CELL_ROW.high(), ShownMap.CELL_TILE.high()
            }
        };
        for (final int[] cell : wrong)
        {
            assertTrue(isCellRefused(cell), () -> cell[0] + " " + cell[1] + " " + cell[2]);
            start("lionheart", FIRST);
        }
        final int[] last =
        {
            width - 1, height - 1, tiles - 1
        };
        assertFalse(isCellRefused(last));
        assertEquals(tiles - 1, stage.getShown().getStage().getCells().getTile(width - 1, height - 1));
    }

    /**
     * Send one more cell.
     * 
     * @param values Its column, its row and its tile.
     * @return {@code true} if it was refused.
     */
    private boolean isCellRefused(int[] values)
    {
        final boolean[] sent = new boolean[1];
        try
        {
            stage.falsify(DELAY, world ->
            {
                if (!sent[0])
                {
                    sent[0] = true;
                    final Shown cell = world.add(world.create(ShownMap.OBJECT), ShownMap.CELL);
                    cell.set(ShownMap.CELL_VERSION, stage.getPlayed().getStage().getVersion());
                    cell.set(ShownMap.CELL_COLUMN, values[0]);
                    cell.set(ShownMap.CELL_ROW, values[1]);
                    cell.set(ShownMap.CELL_TILE, values[2]);
                }
            });
        }
        catch (final IllegalStateException exception)
        {
            return true;
        }
        stage.draw(true);
        return false;
    }

    /**
     * Test the start of a boss part that the stage does not have, and the boss drawn from its map: a picture out of
     * it, and more sets of colours than a boss has.
     */
    @Test
    void testBoss()
    {
        start("lionheart", "1-e");
        assertTrue(isRefused("picture",
                             world -> set(world, ShownBoss.COLOURS, ShownBoss.PICTURE, ShownBoss.PICTURE.high())));
        final int[] colour = new int[1];
        assertThrows(IllegalStateException.class,
                     () -> stage.falsify(MirrorCheck.MOST_COLOURS + DELAY, world ->
                     {
                         set(world, ShownBoss.COLOURS, ShownBoss.COLOURED, 1);
                         set(world, ShownBoss.COLOURS, ShownBoss.BODY_COLOURS.get(0), colour[0]);
                         colour[0]++;
                     }));

        start("lionheart", FIRST);
        assertThrows(IllegalStateException.class,
                     () -> stage.falsify(DELAY, world -> set(world, ShownPlay.PLAY, ShownPlay.SWITCHED, 3)));
    }
}
