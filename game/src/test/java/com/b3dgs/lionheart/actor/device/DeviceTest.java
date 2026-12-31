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
package com.b3dgs.lionheart.actor.device;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.physics.Box;
import com.b3dgs.lionengine.physics.MarkQuery;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorSpawn;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.HeroLook;
import com.b3dgs.lionheart.actor.HeroSight;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.effect.EffectRegistry;
import com.b3dgs.lionheart.actor.walker.WalkerRegistry;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Marks;

/**
 * Test of the devices (objects-common.md, "Type 6", "Type 12", "Type 13", "Types 14 and 15"; requirements P3, B8).
 */
final class DeviceTest
{
    /** A plain animation. */
    private static final String STILL = "star 1 1 loop";

    /**
     * Test the target: a hit makes it flash 30 steps; an actor that cannot be hit refuses the stroke.
     */
    @Test
    void testTarget()
    {
        final ActorKind target = ActorFixture.kind(DeviceRegistry.TARGET, null, STILL);
        final ActorKind eater = ActorFixture.kind(WalkerRegistry.EATER, null, STILL, "move 2 1 once");
        final ActorFixture play = new ActorFixture(target, eater);
        final long id = play.create(target, 5.0, 8.0);
        final long other = play.create(eater, 8.0, 8.0);
        play.step(2);

        final Actor actor = play.getActors().get(id);
        assertTrue(actor.strike(1, Actor.RIGHT));
        assertFalse(play.getActors().get(other).strike(1, Actor.RIGHT));
        play.step(1);
        assertEquals(Target.FLASH, actor.getFlashSteps());
        play.step(1);
        assertEquals(Target.FLASH - 1, actor.getFlashSteps());
    }

    /**
     * Test the checkpoints (requirement P3): touched, they keep the farthest; the column checkpoint of world 6 is
     * reached by the x of a hero; a parameter below 0 is no checkpoint.
     */
    @Test
    void testCheckpoints()
    {
        final ActorKind checkpoint = ActorFixture.kind(DeviceRegistry.CHECKPOINT, null, STILL);
        final ActorFixture play = new ActorFixture(checkpoint);
        play.getActors()
            .getSpawn()
            .setPlacement(ActorFixture.placement(ActorFixture.placed(1, DeviceRegistry.CHECKPOINT, 5.0, 8.0, 0, 0, 1),
                                                 ActorFixture.placed(2, DeviceRegistry.CHECKPOINT, 12.0, 8.0, 0, 0, 2),
                                                 ActorFixture.placed(3,
                                                                     DeviceRegistry.CHECKPOINT,
                                                                     15.0,
                                                                     8.0,
                                                                     0,
                                                                     0,
                                                                     -1)));
        play.step(1);
        final Actors actors = play.getActors();

        play.hero(0, 12.5, 7.5);
        play.step(2);
        assertEquals(2, actors.getCheckpoint().getRecord());
        play.hero(0, 5.5, 7.5);
        play.step(2);
        assertEquals(2, actors.getCheckpoint().getRecord(), "the farthest is kept");
        play.hero(0, 15.5, 7.5);
        play.step(2);
        assertEquals(2, actors.getCheckpoint().getRecord());
        final List<Placed> reached = Checkpoint.getReached(actors);
        assertEquals(List.of(Integer.valueOf(2), Integer.valueOf(1), Integer.valueOf(3)),
                     reached.stream().map(placed -> Integer.valueOf(placed.getRecord())).toList());
        assertEquals(0, play.count(DeviceRegistry.CHECKPOINT));

        final ActorFixture column = new ActorFixture(ActorFixture.kind(DeviceRegistry.CHECKPOINT,
                                                                       "{\"column\": true}",
                                                                       STILL));
        column.getActors()
              .getSpawn()
              .setPlacement(ActorFixture.placement(ActorFixture.placed(1,
                                                                       DeviceRegistry.CHECKPOINT,
                                                                       10.0,
                                                                       8.0,
                                                                       0,
                                                                       0,
                                                                       Checkpoint.START)));
        column.hero(0, 9.5, 1.0);
        column.step(3);
        assertNull(column.getActors().getCheckpoint());
        final Look look = new Look();
        HeroSight.get(column.getActors()).setLook(look);
        column.hero(0, 10.0, 1.0);
        column.step(1);
        assertNull(column.getActors().getCheckpoint(), "a hero who dies or flies by the cheat mode reaches none");
        look.reaching = true;
        column.step(1);
        assertEquals(Checkpoint.START, column.getActors().getCheckpoint().getParam(1));
    }

    /**
     * Test the generator: its first object at once, then one every period, as many as its parameter 1, out of the
     * view only.
     */
    @Test
    void testGenerator()
    {
        final ActorFixture play = new ActorFixture(ActorFixture.kind(DeviceRegistry.GENERATOR, null, STILL),
                                                   ActorFixture.kind(DeviceRegistry.TARGET, null, STILL));
        play.getActors()
            .getSpawn()
            .setPlacement(ActorFixture.placement(ActorFixture.placed(1, DeviceRegistry.GENERATOR, 5.0, 8.0, 0, 2, 3, 10),
                                                 ActorFixture.placed(2,
                                                                     DeviceRegistry.TARGET,
                                                                     21.5,
                                                                     8.0,
                                                                     Placed.GENERATED_ONLY,
                                                                     0),
                                                 ActorFixture.placed(3, DeviceRegistry.GENERATOR, 6.0, 8.0, 0, 4, 3, 10),
                                                 ActorFixture.placed(4,
                                                                     DeviceRegistry.TARGET,
                                                                     10.0,
                                                                     8.0,
                                                                     Placed.GENERATED_ONLY,
                                                                     0)));
        play.step(2);
        assertEquals(1, play.count(DeviceRegistry.TARGET));
        play.step(9);
        assertEquals(1, play.count(DeviceRegistry.TARGET));
        play.step(1);
        assertEquals(2, play.count(DeviceRegistry.TARGET));
        play.step(10);
        assertEquals(3, play.count(DeviceRegistry.TARGET));
        final long generator = play.getActors().getSpawn().getObject(1);
        assertEquals(0, play.behaviour(generator, Generator.class).getRemaining());
        play.step(40);
        assertEquals(3, play.count(DeviceRegistry.TARGET), "none in the view, none after the last");
    }

    /**
     * Test the generator that creates even in view: it waits until its area touches the window of the original of a
     * player plus 16 pixels for its first attempt, plus its margin of removal after, whatever the width of the view.
     */
    @Test
    void testGeneratorWindow()
    {
        final ActorFixture play = new ActorFixture(ActorFixture.kind(DeviceRegistry.GENERATOR, null, STILL),
                                                   ActorFixture.kind(DeviceRegistry.TARGET, null, STILL));
        final ActorSpawn spawn = play.getActors().getSpawn();
        spawn.setPlacement(ActorFixture.placement(ActorFixture.placed(1,
                                                                      DeviceRegistry.GENERATOR,
                                                                      5.0,
                                                                      8.0,
                                                                      Generator.FLAG_IN_VIEW,
                                                                      2,
                                                                      3,
                                                                      1),
                                                  ActorFixture.placed(2,
                                                                      DeviceRegistry.TARGET,
                                                                      10.0,
                                                                      8.0,
                                                                      Placed.GENERATED_ONLY,
                                                                      0)));
        spawn.setWindow(0, 7.5, 14.0);
        play.step(3);
        assertEquals(0, play.count(DeviceRegistry.TARGET), "6 m < 7.5 m - 1 m");
        spawn.setWindow(0, 7.0, 14.0);
        play.step(1);
        assertEquals(1, play.count(DeviceRegistry.TARGET));
        spawn.setWindow(0, 6.0 + 4.0, 14.0);
        play.step(1);
        assertEquals(2, play.count(DeviceRegistry.TARGET), "in the window of removal of 64 pixels");
        spawn.setWindow(0, 6.0 + 4.5, 14.0);
        play.step(3);
        assertEquals(2, play.count(DeviceRegistry.TARGET));
        spawn.setWindow(0, 6.0, 14.0);
        play.step(1);
        assertEquals(3, play.count(DeviceRegistry.TARGET));
    }

    /**
     * Test the breakable tiles: a part on each destructible cell near a hero; a part hit changes its tile and its
     * neighbours by the tables of its type and throws debris; the tiles stay broken after a restart (B8).
     */
    @Test
    void testBreakable()
    {
        final ActorKind part = ActorFixture.kind(DeviceRegistry.BREAKABLE_PART,
                                                 "{\"middle\": [40, 41], \"above\": [50, 51], \"below\": [60, 61]}",
                                                 STILL);
        final ActorFixture play = new ActorFixture(ActorFixture.kind(DeviceRegistry.BREAKABLE_TILES, null, STILL),
                                                   part,
                                                   ActorFixture.kind(EffectRegistry.DEBRIS, null, STILL));
        play.getSimulation().getCollision().setMarkQuery(new Destructible());
        play.getCells().setTile(3, 2, 40, true);
        play.getCells().setTile(3, 3, 50, true);
        play.getCells().setTile(3, 1, 60, true);
        play.getActors()
            .getSpawn()
            .setPlacement(ActorFixture.placement(ActorFixture.placed(1,
                                                                     DeviceRegistry.BREAKABLE_TILES,
                                                                     1.0,
                                                                     12.0,
                                                                     0,
                                                                     0)));
        play.hero(0, 4.0, 2.0);
        play.step(3);
        assertEquals(2, play.count(DeviceRegistry.BREAKABLE_PART));

        long lower = 0L;
        for (int i = 0; i < play.getActors().getCount(); i++)
        {
            final long id = play.getActors().getOrdered(i);
            if (play.getActors().get(id).getType() == DeviceRegistry.BREAKABLE_PART
                && play.getSimulation().getTransformables().get(id).getY() == 3.0)
            {
                lower = id;
            }
        }
        assertTrue(play.getActors().get(lower).strike(1, Actor.LEFT));
        play.takeEvents();
        play.step(1);
        assertEquals(1, play.countEvents(EventKind.SOUND, 7));
        assertEquals(List.of("3 2"), play.getCells().getCleared());
        assertEquals(41, play.getCells().getTile(3, 2));
        assertEquals(51, play.getCells().getTile(3, 3));
        assertEquals(61, play.getCells().getTile(3, 1));
        play.step(1);
        assertEquals(1, play.count(EffectRegistry.DEBRIS));

        play.getActors().getSpawn().restart(true);
        play.step(1);
        assertEquals(41, play.getCells().getTile(3, 2));

        play.hero(0, 40.0, 2.0);
        play.step(3);
        assertEquals(0, play.count(DeviceRegistry.BREAKABLE_PART), "dismissed far from the heroes");
    }

    /**
     * Test the tables of the tiles: the pairs of a table, the value when missing.
     */
    @Test
    void testTables()
    {
        final int[] table =
        {
            1, 2, 3, 4
        };
        assertEquals(4, BreakablePart.change(table, 3, -1));
        assertEquals(2, BreakablePart.change(table, 1, -1));
        assertEquals(-1, BreakablePart.change(table, 5, -1));
        assertEquals(5, BreakablePart.change(new int[0], 5, 5));
    }

    /**
     * The cells (3, 2) and (3, 3) destructible.
     */
    private static final class Destructible implements MarkQuery
    {
        /**
         * Create the marks.
         */
        Destructible()
        {
            super();
        }

        @Override
        public int getMarks(double x, double y)
        {
            final int column = (int) Math.floor(x);
            final int row = (int) Math.floor(y);
            return column == 3 && (row == 2 || row == 3) ? Marks.DESTRUCTIBLE : 0;
        }

        @Override
        public int query(Box area, int mask, Box[] results)
        {
            return 0;
        }
    }

    /**
     * A look of heroes who reach the checkpoints or not.
     */
    private static final class Look implements HeroLook
    {
        /** {@code true} if they reach them. */
        private boolean reaching;

        /**
         * Create the look.
         */
        Look()
        {
            super();
        }

        @Override
        public boolean isFacingRight(long hero)
        {
            return true;
        }

        @Override
        public int getFightType(long hero)
        {
            return 0;
        }

        @Override
        public boolean isPushed(long hero)
        {
            return false;
        }

        @Override
        public boolean isReaching(long hero)
        {
            return reaching;
        }
    }
}
