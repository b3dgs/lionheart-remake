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
package com.b3dgs.lionheart.actor.climber;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.effect.EffectRegistry;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the small spider (docs/reference/specs/objects-swamp-tower.md, "Type 27: small spider").
 */
final class DroppingClimberTest
{
    /** Animations of the small spider. */
    private static final String[] SPIDER =
    {
        "move 2 4 loop", "move-2 2 4 loop", "move-3 2 4 loop", "move-4 2 4 loop", "turn 3 4 once", "turn-2 3 4 once"
    };
    /** Tolerance of the positions. */
    private static final double EPSILON = 1.0E-6;
    /** Pixels from the top to the feet. */
    private static final double BASE = Scale.toMeters(14.0);

    /**
     * Make the kind of the small spider.
     * 
     * @return The kind.
     */
    private static ActorKind kind()
    {
        return ActorFixture.kind(ClimberRegistry.DROPPING_CLIMBER, 16, 16, 14, null, SPIDER);
    }

    /**
     * Create a small spider.
     * 
     * @param play The play.
     * @param kind The kind.
     * @param x The left, meters.
     * @param top The top, meters.
     * @param flags The flags of the record.
     * @param params The parameters of the record.
     * @return The object.
     */
    private static long create(ActorFixture play, ActorKind kind, double x, double top, int flags, int... params)
    {
        play.getSimulation().getWorld().flush();
        final long id = play.getActors()
                            .create(kind,
                                    ActorFixture.placed(1, ClimberRegistry.DROPPING_CLIMBER, x, top, flags, 0, params),
                                    x,
                                    top,
                                    0,
                                    false);
        play.getSimulation().getWorld().flush();
        return id;
    }

    /**
     * Test that the first step puts it on the ground found by a scan of 6 cells from 16 pixels over its feet, and
     * that it looks left when its x is at least the x of the hero.
     */
    @Test
    void testFirstStepOnGround()
    {
        final ActorKind kind = kind();
        final ActorFixture play = new ActorFixture(kind);
        play.solid(0.0, -5.0, 40.0, 7.0);
        play.hero(0, 5.0, 2.0);
        final long id = create(play, kind, 10.0, 2.0 + BASE + Scale.toMeters(3.0), 0, 16, 50, 0, 10);
        final DroppingClimber spider = play.behaviour(id, DroppingClimber.class);
        assertTrue(spider.isLeft());
        assertEquals(10, play.getActors().get(id).getHitPoints());
        assertEquals(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING, play.getActors().get(id).getBits());
        play.step(1);
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        assertEquals(2.0 + BASE, transformable.getY(), EPSILON);
        assertFalse(spider.isHunting());
    }

    /**
     * Test the walk around its start: speed parameter 1 x 4096 (1 pixel per step for 16), it turns at the half width
     * and does not turn again for that many steps; with a width of 0 it waits.
     */
    @Test
    void testWalk()
    {
        final ActorKind kind = kind();
        final ActorFixture play = new ActorFixture(kind);
        play.solid(0.0, -5.0, 40.0, 7.0);
        play.hero(0, 5.0, 2.0);
        final long id = create(play, kind, 10.0, 2.0 + BASE, 0, 16, 0, 8, 10);
        final long still = create(play, kind, 20.0, 2.0 + BASE, 0, 16, 50, 0, 10);
        final DroppingClimber spider = play.behaviour(id, DroppingClimber.class);
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        assertTrue(spider.isLeft());
        play.step(5);
        assertEquals(10.0 - Scale.toMeters(5.0), transformable.getX(), EPSILON, "left at 1 pixel per step");
        assertEquals(1, play.getActors().get(id).getAnimation().getPart());
        play.step(4);
        assertFalse(spider.isLeft(), "turns once 8 pixels away");
        assertEquals(0, play.getActors().get(id).getAnimation().getPart());
        final double turned = transformable.getX();
        play.step(7);
        assertEquals(turned + Scale.toMeters(7.0), transformable.getX(), EPSILON);
        assertFalse(spider.isLeft(), "no turn for the next 8 steps");
        assertEquals(20.0, play.getSimulation().getTransformables().get(still).getX(), EPSILON);
        assertTrue(play.getActors().get(still).getAnimation().is(Chunks.MOVE));
    }

    /**
     * Test the scans from a cell boundary: on a ground at 2 meters, its scan of 5 cells starts 48 pixels over its feet,
     * on the boundary of 5 meters, so in the cell under it ({@code y >> 4}, objects.md, "EnemyGroundCheck"); a shelf
     * in the cell over it is not seen, and it walks on under it (it climbed onto the shelf, its scan one cell higher).
     */
    @Test
    void testScanFromCellBoundary()
    {
        final ActorKind kind = kind();
        final ActorFixture play = new ActorFixture(kind);
        play.solid(0.0, -5.0, 40.0, 7.0);
        play.solid(0.0, 5.0, 40.0, 0.5);
        play.hero(0, 5.0, 2.0);
        final long id = create(play, kind, 10.0, 2.0 + BASE, 0, 16, 0, 8, 10);
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        for (int i = 0; i < 20; i++)
        {
            play.step(1);
            assertEquals(2.0 + BASE, transformable.getY(), EPSILON, "on its ground, under the shelf");
        }
        assertTrue(Math.abs(transformable.getX() - 10.0) > EPSILON, "it walks");
    }

    /**
     * Test the hunt: the hero within parameter 2 horizontally and 32 pixels vertically starts it with a jump
     * ({@code vy} = -262,144), it looks at the hero; with both parameters 2 and 3 at 0 it hunts at once.
     */
    @Test
    void testHunt()
    {
        final ActorKind kind = kind();
        final ActorFixture play = new ActorFixture(kind);
        play.solid(0.0, -5.0, 40.0, 7.0);
        play.hero(0, 30.0, 2.0);
        final long far = create(play, kind, 10.0, 2.0 + BASE, 0, 16, 100, 0, 10);
        final DroppingClimber spider = play.behaviour(far, DroppingClimber.class);
        play.step(3);
        assertFalse(spider.isHunting(), "320 pixels away");
        play.hero(0, 14.0, 2.0);
        play.step(1);
        assertTrue(spider.isHunting(), "56 pixels from the middle of the hero, parameter 2 is 100");
        assertEquals(DroppingClimber.JUMP + DroppingClimber.GRAVITY, spider.getVy());
        assertFalse(spider.isLeft());

        final long once = create(play, kind, 20.0, 2.0 + BASE, 0, 16, 0, 0, 10);
        final DroppingClimber now = play.behaviour(once, DroppingClimber.class);
        assertTrue(now.isHunting());
        play.step(1);
        assertTrue(now.isFalling());
        assertEquals(DroppingClimber.JUMP + DroppingClimber.GRAVITY, now.getVy());
    }

    /**
     * Test that it stands on a step lower than 8 pixels and falls from its end.
     */
    @Test
    void testFallsAtEdge()
    {
        final ActorKind kind = kind();
        final ActorFixture play = new ActorFixture(kind);
        play.solid(0.0, -5.0, 11.0, 7.0);
        play.hero(0, 5.0, 2.0);
        final long id = create(play, kind, 9.0, 2.0 + BASE, 0, 16, 0, 40, 10);
        final DroppingClimber spider = play.behaviour(id, DroppingClimber.class);
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        play.step(10);
        assertFalse(spider.isFalling());
        assertEquals(2.0 + BASE, transformable.getY(), EPSILON);
        int steps = 0;
        while (!spider.isFalling() && steps < 200)
        {
            play.step(1);
            steps++;
        }
        assertTrue(spider.isFalling(), "no ground under it");
        assertEquals(DroppingClimber.GRAVITY, spider.getVy());
    }

    /**
     * Test the ceiling: the first step puts the top 24 pixels under the line found from 40 pixels over it; the hero
     * under it (middle within 8 pixels) makes it turn and drop, 25 steps without scan, then it stands on the ground.
     */
    @Test
    void testCeilingDrop()
    {
        final ActorKind kind = kind();
        final ActorFixture play = new ActorFixture(kind);
        play.solid(0.0, -50.0, 40.0, 50.0);
        play.solid(0.0, 8.0, 40.0, 1.0);
        play.hero(0, 50.0, 0.0);
        final long id = create(play, kind, 10.0, 8.5, 1, 16, 0, 20, 10);
        final DroppingClimber spider = play.behaviour(id, DroppingClimber.class);
        assertTrue(spider.isCeiling());
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        assertEquals(2, play.getActors().get(id).getAnimation().getPart() & 2);
        play.step(1);
        assertEquals(9.0 - Scale.toMeters(24.0), transformable.getY(), EPSILON);
        assertFalse(spider.isFalling());
        play.hero(0, 10.5, 0.0);
        play.step(1);
        assertTrue(spider.isFalling());
        assertEquals(DroppingClimber.NO_SCAN - 1, spider.getNoscan());
        assertTrue(play.getActors().get(id).getAnimation().is(Chunks.TURN));
        play.step(150);
        assertFalse(spider.isFalling());
        assertFalse(spider.isCeiling());
        assertEquals(0, spider.getVy());
        assertEquals(BASE, transformable.getY(), 1.0 / 16.0);
    }

    /**
     * Test that a hit takes hit points and that it falls dead.
     */
    @Test
    void testHit()
    {
        final ActorKind kind = kind();
        final ActorFixture play = new ActorFixture(kind);
        play.solid(0.0, -5.0, 40.0, 7.0);
        play.hero(0, 5.0, 2.0);
        final long id = create(play, kind, 10.0, 2.0 + BASE, 0, 16, 0, 8, 2);
        final Actor actor = play.getActors().get(id);
        play.step(1);
        assertTrue(actor.strike(1, Actor.RIGHT));
        play.step(1);
        assertEquals(1, actor.getHitPoints());
        assertTrue(actor.getFlashSteps() > 0);
        play.step(20);
        assertTrue(actor.strike(1, Actor.RIGHT));
        play.step(60);
        assertEquals(0, play.count(ClimberRegistry.DROPPING_CLIMBER));
    }

    /**
     * Test the sounds, actor and sound: effect 26 when the hunt starts in view, effect 7 when it is hit.
     */
    @Test
    void testSounds()
    {
        final ActorKind kind = kind();
        final ActorFixture play = new ActorFixture(kind);
        play.solid(0.0, -5.0, 40.0, 7.0);
        play.view(0, 0.0, 0.0);
        play.hero(0, 18.0, 2.0);
        final long id = create(play, kind, 6.0, 2.0 + BASE, 0, 16, 100, 0, 10);
        play.step(3);
        play.takeEvents();
        play.hero(0, 4.0, 2.0);
        play.step(1);
        assertEquals(1, play.countEvents(EventKind.SOUND, DroppingClimber.SOUND_HUNT));
        assertTrue(play.getActors().get(id).strike(1, Actor.RIGHT));
        play.step(2);
        assertEquals(1, play.countEvents(EventKind.SOUND, 7));
    }

    /**
     * Test that a spider killed on the ceiling is not erased at once but falls dead, with a gravity of 0.125 pixel per
     * step ({@code pushY -= $2000}, objects.md, "GegnerHitCheck", C), and explodes once its bottom reaches the ground:
     * the search of the ground starts in the row under the ceiling, not in the ceiling (recording of 2_1, frames 1136
     * to 1172).
     */
    @Test
    void testCeilingHitFallsThenExplodes()
    {
        final ActorKind kind = kind();
        final ActorKind small = ActorFixture.kind(EffectRegistry.SMALL_EXPLOSION, null, "star 6 1 once");
        final ActorFixture play = new ActorFixture(kind, small);
        play.solid(0.0, -50.0, 40.0, 50.0);
        play.solid(0.0, 8.0, 40.0, 1.0);
        play.hero(0, 30.0, 0.0);
        final long id = create(play, kind, 10.0, 8.5, 1, 16, 0, 20, 1);
        final Actor actor = play.getActors().get(id);
        play.step(1);
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        final double top = 9.0 - Scale.toMeters(24.0);
        assertEquals(top, transformable.getY(), EPSILON);
        assertTrue(actor.strike(1, Actor.RIGHT));
        play.step(1);
        assertTrue(actor.isDead());
        assertEquals(top, transformable.getY(), EPSILON);
        play.step(20);
        assertTrue(play.getActors().exists(id));
        assertEquals(top - Scale.toMeters(0.125 * 20 * 21 / 2.0), transformable.getY(), EPSILON);
        assertEquals(0, play.count(EffectRegistry.SMALL_EXPLOSION));
        play.step(21);
        assertTrue(play.getActors().exists(id));
        assertTrue(transformable.getY() - Scale.toMeters(16.0) <= 0.0);
        play.step(1);
        assertFalse(play.getActors().exists(id));
        assertEquals(1, play.count(EffectRegistry.SMALL_EXPLOSION));
    }

    /**
     * Test that a spider killed on the ground explodes in the next step (recording of 2_1, frames 902 to 904).
     */
    @Test
    void testGroundHitExplodes()
    {
        final ActorKind kind = kind();
        final ActorKind small = ActorFixture.kind(EffectRegistry.SMALL_EXPLOSION, null, "star 6 1 once");
        final ActorFixture play = new ActorFixture(kind, small);
        play.solid(0.0, -5.0, 40.0, 7.0);
        play.hero(0, 30.0, 2.0);
        final long id = create(play, kind, 10.0, 2.0 + BASE, 0, 16, 0, 8, 1);
        play.step(1);
        assertTrue(play.getActors().get(id).strike(1, Actor.RIGHT));
        play.step(1);
        assertTrue(play.getActors().exists(id));
        play.step(1);
        assertFalse(play.getActors().exists(id));
        assertEquals(1, play.count(EffectRegistry.SMALL_EXPLOSION));
    }

    /**
     * Test the height of the hunt ("Type 27", step 5: {@code |y + 14 - heroY| <= 32}): the hero standing 32 pixels over
     * the ground of the spider starts it, one pixel higher he does not.
     */
    @Test
    void testHuntHeightFromTheFeet()
    {
        for (final int over : new int[] { 32, 33 })
        {
            final ActorKind kind = kind();
            final ActorFixture play = new ActorFixture(kind);
            play.solid(0.0, -5.0, 40.0, 7.0);
            play.hero(0, 14.0, 2.0 + Scale.toMeters(over));
            final long id = create(play, kind, 10.0, 2.0 + BASE, 0, 16, 100, 0, 10);
            play.step(1);
            assertEquals(over == 32, play.behaviour(id, DroppingClimber.class).isHunting(), over + " pixels");
        }
    }

    /**
     * Test that a spider of the ceiling drops only on a hero whose feet are not over its top ("Type 27", step 3:
     * {@code heroY >= y}).
     */
    @Test
    void testCeilingDropFromTheFeet()
    {
        final ActorKind kind = kind();
        final ActorFixture play = new ActorFixture(kind);
        play.solid(0.0, 8.0, 40.0, 1.0);
        final long id = create(play, kind, 10.0, 8.5, 1, 16, 0, 20, 10);
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        play.step(1);
        play.hero(0, 10.5, transformable.getY() + Scale.toMeters(1.0));
        play.step(1);
        assertFalse(play.getActors().get(id).getAnimation().is(Chunks.TURN), "his feet one pixel over its top");
        play.hero(0, 10.5, transformable.getY());
        play.step(1);
        assertTrue(play.getActors().get(id).getAnimation().is(Chunks.TURN), "his feet on the line of its top");
    }
}
