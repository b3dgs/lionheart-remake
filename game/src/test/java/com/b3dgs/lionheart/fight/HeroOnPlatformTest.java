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
package com.b3dgs.lionheart.fight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.platform.PlatformRegistry;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;

/**
 * Test of the hero on the walkable objects of world 1: the wobble at the edge of an object as at the edge of the map
 * (collisions.md, "Objects" and "Balance"), and the turning platform that shakes before its turn and carries him
 * (objects-common.md, "Type 0: linear platform", "Spring", 4; collisions.md, "Carrying").
 */
final class HeroOnPlatformTest
{
    /** Platform of 1-1 that stays (object 1 of world 1, only {@code MOVE}). */
    private static final String PATH = "worlds/world-1/sprites/path-platform-type.json";
    /** Turning platform of 1-1 (object 10 of world 1, {@code MOVE}, {@code WARN}, {@code TURN}). */
    private static final String TURNING = "worlds/world-1/sprites/path-platform-3-type.json";
    /** Turning stone of 1-2 that the sword freezes (type 2). */
    private static final String STONE = "worlds/world-1/sprites/freezable-platform-type.json";
    /** Left of the objects, pixels: above the pit of the test stage. */
    private static final double LEFT = 1990.0;
    /** Top of the objects, pixels, y upwards. */
    private static final double TOP = 100.0;
    /** Pause of the turning platform, steps (objects-common.md: 75, 150 or 200 in the stages). */
    private static final int PAUSE = 150;
    /** Distance of a foot to the middle of the body, pixels (collisions.md: {@code heroX + 12} and {@code + 19}). */
    private static final double FOOT = 3.5;
    /** First picture of the wobble (hero.md, "Wobble"). */
    private static final int WOBBLE_FIRST = 19;
    /** Last picture of the wobble. */
    private static final int WOBBLE_LAST = 22;
    /** Steps to land and settle. */
    private static final int SETTLE = 40;
    /** Tolerance of a position, pixels. */
    private static final double EPSILON = 1.0E-6;

    /**
     * Create an object at {@link #LEFT}, {@link #TOP} and let it live one step.
     * 
     * @param stage The stage.
     * @param type The type file.
     * @param kind The type of its behaviour.
     * @param params The parameters of its record.
     * @return The object.
     */
    private static long add(FightStage stage, String type, int kind, int... params)
    {
        return add(stage, LEFT, TOP, type, kind, params);
    }

    /**
     * Create an object at a place and let it live one step.
     * 
     * @param stage The stage.
     * @param left The left of its record, pixels.
     * @param top The top of its record, pixels, y upwards.
     * @param type The type file.
     * @param kind The type of its behaviour.
     * @param params The parameters of its record.
     * @return The object.
     */
    private static long add(FightStage stage, double left, double top, String type, int kind, int... params)
    {
        final long id = stage.addActor(type, Placed.at(kind, Scale.toMeters(left), Scale.toMeters(top), 0, params));
        stage.step(1);
        return id;
    }

    /**
     * Drop the hero on the top of an object with his middle at a place, and let him settle.
     * 
     * @param stage The stage.
     * @param id The object.
     * @param x His middle, pixels.
     * @return His trait.
     */
    private static Hero settle(FightStage stage, long id, double x)
    {
        stage.drop(x, Scale.toPixels(stage.actors().getTop(id)) + 1.0).step(SETTLE);
        final Hero hero = stage.hero();
        assertFalse(hero.isInAir(), "stands on the object");
        assertEquals(Scale.toPixels(stage.actors().getTop(id)), stage.feet(), EPSILON);
        return hero;
    }

    /**
     * Check the wobble at both edges of an object and none in its middle.
     * 
     * @param stage The stage.
     * @param id The object.
     */
    private static void checkEdges(FightStage stage, long id)
    {
        final Actors actors = stage.actors();
        final double left = Scale.toPixels(actors.getLeft(id));
        final double right = Scale.toPixels(actors.getRight(id));

        Hero hero = settle(stage, id, right + FOOT - 1.0);
        assertTrue(hero.isWobbling(), "the right foot beyond the right edge");
        assertTrue(hero.isRight(), "looks at the ground on the right");
        assertWobblePicture(hero);

        hero = settle(stage, id, left - FOOT + 1.0);
        assertTrue(hero.isWobbling(), "the left foot beyond the left edge");
        assertFalse(hero.isRight(), "looks at the ground on the left");
        assertWobblePicture(hero);

        hero = settle(stage, id, (left + right) / 2.0);
        assertFalse(hero.isWobbling(), "both feet on it");
    }

    /**
     * Check that the picture wanted is one of the wobble.
     * 
     * @param hero The hero.
     */
    private static void assertWobblePicture(Hero hero)
    {
        final int picture = hero.getPictureWanted();
        assertTrue(picture >= WOBBLE_FIRST && picture <= WOBBLE_LAST, "picture of the wobble: " + picture);
    }

    /**
     * Test the wobble at the edges of the platform of 1-1 (object 1 of world 1): one foot beyond the side of its box,
     * still, he wobbles looking at the ground (collisions.md, "Balance": only the left foot, he looks to the right).
     */
    @Test
    void testPathEdge()
    {
        final FightStage stage = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        final long id = add(stage, PATH, PlatformRegistry.PATH_PLATFORM, 0, 0, 0, -1);
        checkEdges(stage, id);
    }

    /**
     * Test the wobble at the edges of the turning stone (type 2), frozen by a stroke so that it can be walked on.
     */
    @Test
    void testStoneEdge()
    {
        final FightStage stage = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        final long id = add(stage, STONE, PlatformRegistry.FREEZABLE_PLATFORM, 30_000);
        final Actor stone = stage.actors().get(id);
        assertTrue(stone.strike(1, Actor.RIGHT));
        int steps = 0;
        while (!stone.has(Actor.WALKABLE) && steps < 100)
        {
            stage.step(1);
            steps++;
        }
        assertTrue(stone.has(Actor.WALKABLE), "frozen");
        checkEdges(stage, id);
    }

    /**
     * Test the shake of the turning platform of 1-1 before its turn: during {@code WARN} its box moves by the offset
     * of the frame shown (objects-common.md, "Spring", 4, without the spring of bit 2), and the hero standing on it
     * moves with it in the same step (collisions.md, "Carrying"); with {@code TURN} it cannot be walked on and he
     * falls.
     */
    @Test
    void testTurningShift()
    {
        final FightStage stage = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        final long id = add(stage, TURNING, PlatformRegistry.PATH_PLATFORM, 0, 0, 0, PAUSE);
        final Actor platform = stage.actors().get(id);
        final ActorAnimation animation = platform.getAnimation();
        final double middle = Scale.toPixels(stage.actors().getLeft(id) + stage.actors().getRight(id)) / 2.0;
        stage.drop(middle, Scale.toPixels(stage.actors().getTop(id)) + 1.0);
        final double rest = Scale.toPixels(stage.actors().getTop(id) - platform.getOffsetY());

        int shifted = 0;
        boolean fell = false;
        for (int step = 0; step < PAUSE + 10 && !fell; step++)
        {
            stage.step(1);
            final double top = Scale.toPixels(stage.actors().getTop(id));
            if (animation.is(Chunks.WARN))
            {
                assertEquals(rest + Scale.toPixels(animation.getFrameOffsetY()), top, EPSILON);
                if (!stage.hero().isInAir())
                {
                    assertEquals(top, stage.feet(), EPSILON, "carried");
                }
                if (Math.abs(top - rest) > EPSILON)
                {
                    shifted++;
                }
            }
            fell = animation.is(Chunks.TURN) && stage.hero().isInAir();
        }
        assertTrue(shifted > 0, "shifted before the turn");
        assertTrue(fell, "falls when it turns");
    }

    /**
     * Test the wobble at the edge of an object whose top is the floor of the map beside it: the feet are tested against
     * the objects only, the ground of the map beside the object does not count for a foot (collisions.md, "Ground",
     * "On an object the same test runs").
     */
    @Test
    void testMapBesideObjectIsNoFoot()
    {
        final FightStage probe = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        final long first = add(probe, FightStage.FLAT_X, TOP, PATH, PlatformRegistry.PATH_PLATFORM, 0, 0, 0, -1);
        final double lift = Scale.toPixels(probe.actors().getTop(first)) - TOP;
        probe.close();

        final FightStage stage = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        final long id = add(stage,
                            FightStage.FLAT_X,
                            FightStage.FLOOR - lift,
                            PATH,
                            PlatformRegistry.PATH_PLATFORM,
                            0,
                            0,
                            0,
                            -1);
        assertEquals(FightStage.FLOOR, Scale.toPixels(stage.actors().getTop(id)), EPSILON, "flush with the floor");
        final double right = Scale.toPixels(stage.actors().getRight(id));
        final Hero hero = settle(stage, id, right + FOOT - 1.0);
        assertTrue(hero.isWobbling(), "the floor beside the object is no ground for the right foot");
        assertTrue(hero.isRight(), "looks at the ground on the right");
    }

    /**
     * Test two objects side by side, one under each foot: both feet stand, he does not wobble (collisions.md, "Ground",
     * "On an object the same test runs").
     */
    @Test
    void testObjectsSideBySide()
    {
        final FightStage stage = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        final long first = add(stage, PATH, PlatformRegistry.PATH_PLATFORM, 0, 0, 0, -1);
        final double width = Scale.toPixels(stage.actors().getRight(first) - stage.actors().getLeft(first));
        final long second = add(stage, LEFT + width, TOP, PATH, PlatformRegistry.PATH_PLATFORM, 0, 0, 0, -1);
        final double seam = Scale.toPixels(stage.actors().getRight(first));
        assertEquals(seam, Scale.toPixels(stage.actors().getLeft(second)), EPSILON, "side by side");
        assertEquals(stage.actors().getTop(first), stage.actors().getTop(second), EPSILON, "same top");

        Hero hero = settle(stage, first, seam);
        assertFalse(hero.isWobbling(), "one object under each foot");
        hero = settle(stage, first, seam + FOOT + 1.0);
        assertFalse(hero.isWobbling(), "both feet on the second object");
    }
}
