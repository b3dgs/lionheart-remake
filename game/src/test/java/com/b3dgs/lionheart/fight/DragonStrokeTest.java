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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;

/**
 * The stroke 11 on the dragon of world 6 (docs/reference/specs/hero-fight.md, "Which stroke routine runs", "Hanging,
 * mount, dragon, slide"; hero.md, "8. Flight"): fire while he flies on the saddle plays it, not the stroke 10 of the
 * mount, and the body of the flying hero is 40 pixels high (collisions.md, "Contacts with the objects").
 */
final class DragonStrokeTest
{
    /** Line of the saddle in the test, pixels, above the floor of the stage. */
    private static final double SADDLE = 100.0;

    /**
     * Make a stage of the flight, the hero flying on its line.
     * 
     * @return The stage.
     */
    private static FightStage flight()
    {
        final FightStage stage = new FightStage(FightStage.FLAT_X, SADDLE);
        stage.heroes().setRideGround(Scale.toMeters(SADDLE));
        stage.heroes().setFlight(true, false);
        stage.step(2);
        stage.hero().getSteed().setFlying(true);
        return stage;
    }

    /**
     * Fire while flying plays the stroke 11.
     */
    @Test
    void testStroke()
    {
        final FightStage stage = flight();
        assertTrue(stage.hero().isFlying());
        stage.hold(Actions.ATTACK, true);
        stage.step(1);
        assertEquals(Strokes.DRAGON, stage.fighter().getType());
        stage.close();
    }

    /**
     * The body of the flying hero is 40 pixels high.
     */
    @Test
    void testBody()
    {
        final FightStage stage = flight();
        final HeroBodies bodies = new HeroBodies(stage.heroes().getStorage(), stage.simulation().getTransformables());
        final long id = stage.simulation().getHero(0);
        assertEquals(Scale.toMeters(40.0), bodies.getTop(id) - bodies.getBottom(id), 1.0E-9);
        stage.close();
    }
}
