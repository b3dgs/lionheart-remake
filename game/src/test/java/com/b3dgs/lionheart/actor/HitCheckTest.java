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
package com.b3dgs.lionheart.actor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.climber.ClimberRegistry;
import com.b3dgs.lionheart.actor.effect.EffectRegistry;
import com.b3dgs.lionheart.actor.walker.WalkerRegistry;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test the common reaction to the strokes ({@code GegnerHitCheck}, docs/reference/specs/objects.md): the landing of a
 * pushed object searches from the row of its feet minus 16 pixels (B.3), and an object that dies by falling explodes
 * under the water line (C, {@code m > realWaterLine}).
 */
final class HitCheckTest
{
    /** Precision of a place, meters. */
    private static final double EPSILON = 1.0E-9;
    /** A pixel, meters. */
    private static final double PIXEL = Scale.toMeters(1.0);
    /** Animations of a walker. */
    private static final String[] WALKER =
    {
        "move 2 4 loop", "move-2 2 4 loop", "turn 2 2 once", "turn-2 2 2 once", "jump 1 1 once", "jump-2 1 1 once",
        "jump-3 1 1 once", "jump-4 1 1 once", "jump-5 1 1 once", "slid 1 1 loop", "slid-2 1 1 loop"
    };
    /** Animations of the small spider. */
    private static final String[] SPIDER =
    {
        "move 2 4 loop", "move-2 2 4 loop", "move-3 2 4 loop", "move-4 2 4 loop", "turn 3 4 once", "turn-2 3 4 once"
    };

    /**
     * Test a slope walker pushed by a hit while it stands on a cell boundary, a shelf in the cell over its feet plus 16
     * pixels: the search of B.3 starts in the cell under that line, so it stays on its ground (it was put on the
     * shelf, its search one cell higher than {@code y >> 4}).
     */
    @Test
    void testLandFromCellBoundary()
    {
        final ActorKind kind = ActorFixture.kind(WalkerRegistry.SLOPE_WALKER, 16, 16, 16, null, WALKER);
        final ActorFixture play = new ActorFixture(kind);
        play.solid(0.0, 0.0, 40.0, 2.0);
        play.solid(0.0, 3.0, 40.0, 0.5);
        final long id = play.getActors()
                            .create(kind, ActorFixture.placed(1, 7, 5.0, 3.0, 0, 0, 100, 1, 2), 5.0, 3.0, 0, false);
        play.step(1);
        final Actor actor = play.getActors().get(id);
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        assertEquals(3.0, transformable.getY(), EPSILON);
        assertTrue(actor.strike(1, Actor.LEFT));
        play.step(1);
        assertEquals(1, actor.getHitPoints());
        for (int i = 0; i < HitCheck.FLASH_HIT; i++)
        {
            play.step(1);
            assertEquals(3.0, transformable.getY(), PIXEL, "on its ground, under the shelf");
        }
    }

    /**
     * Test a small spider killed on the ceiling over the water: it falls and explodes in the first step its middle is a
     * pixel under the water line, before it reaches the ground.
     */
    @Test
    void testFallsIntoWater()
    {
        final ActorKind kind = ActorFixture.kind(ClimberRegistry.DROPPING_CLIMBER, 16, 16, 14, null, SPIDER);
        final ActorKind small = ActorFixture.kind(EffectRegistry.SMALL_EXPLOSION, null, "star 6 1 once");
        final ActorFixture play = new ActorFixture(kind, small);
        play.solid(0.0, -50.0, 40.0, 50.0);
        play.solid(0.0, 8.0, 40.0, 1.0);
        play.hero(0, 30.0, 0.0);
        final double water = 4.0 + Scale.toMeters(3.0);
        play.getActors().getGround().setWater(() -> water);
        play.getSimulation().getWorld().flush();
        final long id = play.getActors()
                            .create(kind,
                                    ActorFixture.placed(1, ClimberRegistry.DROPPING_CLIMBER, 10.0, 8.5, 1, 0, 16, 0, 20, 1),
                                    10.0,
                                    8.5,
                                    0,
                                    false);
        play.getSimulation().getWorld().flush();
        play.step(1);
        assertTrue(play.getActors().get(id).strike(1, Actor.RIGHT));
        play.step(1);
        assertTrue(play.getActors().get(id).isDead());
        double middle = Double.NaN;
        int steps = 0;
        while (play.getActors().exists(id) && steps < 200)
        {
            middle = (play.getActors().getTop(id) + play.getActors().getBottom(id)) / 2.0;
            play.step(1);
            steps++;
        }
        assertFalse(play.getActors().exists(id));
        assertEquals(1, play.count(EffectRegistry.SMALL_EXPLOSION));
        assertTrue(middle <= water - PIXEL + EPSILON, "a pixel under the line at least: " + middle);
        assertTrue(middle > water - PIXEL - Scale.toMeters(8.0), "in the first step it is: " + middle);
    }
}
