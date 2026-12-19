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

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.core.DataExamples;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;

/**
 * The stroke 10 on the mount of world 5 (docs/reference/specs/hero-fight.md, "Which stroke routine runs", "Hanging,
 * mount, dragon, slide"; hero.md, "10. Fight", rule A): it starts in the first step with fire, keeps his moves, and
 * the body of the rider is 40 pixels high (collisions.md, "Contacts with the objects").
 */
final class MountStrokeTest
{
    /** Line of the ride in the test, pixels, above the floor of the stage. */
    private static final double RIDE = 100.0;

    /**
     * Make a stage with a ride, the hero on its line.
     * 
     * @return The stage.
     */
    private static FightStage ride()
    {
        final FightStage stage = new FightStage(FightStage.FLAT_X, RIDE);
        stage.heroes().setRideGround(Scale.toMeters(RIDE));
        stage.step(2);
        return stage;
    }

    /**
     * Fire on the mount plays the stroke 10 from its first step, with the pictures of its table (113 to 116 and back),
     * and he looks right.
     */
    @Test
    void testStroke()
    {
        final FightStage stage = ride();
        assertTrue(stage.hero().isRiding());
        stage.hold(Actions.ATTACK, true);
        stage.step(1);
        assertEquals(Strokes.MOUNT, stage.fighter().getType());
        final Strokes strokes = new Strokes(StrokesFile.load(DataExamples.resources(), StrokesFile.FILE));
        final List<Integer> expected = new ArrayList<>();
        final List<Integer> pictures = new ArrayList<>();
        for (int index = 1; index < strokes.get(Strokes.MOUNT).length(); index++)
        {
            expected.add(Integer.valueOf(strokes.getPicture(Strokes.MOUNT, index)));
            pictures.add(Integer.valueOf(stage.hero().getPicture()));
            stage.step(1);
        }
        assertEquals(expected, pictures);
        assertEquals(17, strokes.get(Strokes.MOUNT).length());
        assertTrue(stage.hero().isFacingRight());
        stage.close();
    }

    /**
     * He moves during the stroke on the mount: right and fire held, his speed grows.
     */
    @Test
    void testMovesDuringStroke()
    {
        final FightStage stage = ride();
        final double x = stage.x();
        stage.hold(Actions.RIGHT, true).hold(Actions.ATTACK, true).step(10);
        assertEquals(Strokes.MOUNT, stage.fighter().getType());
        assertTrue(stage.hero().getSpeedX() > 0.0);
        assertTrue(stage.x() > x);
        stage.close();
    }

    /**
     * The body of the rider is 40 pixels high, 56 standing.
     */
    @Test
    void testBody()
    {
        final FightStage stage = ride();
        final HeroBodies bodies = new HeroBodies(stage.heroes().getStorage(), stage.simulation().getTransformables());
        final long id = stage.simulation().getHero(0);
        assertEquals(Scale.toMeters(40.0), bodies.getTop(id) - bodies.getBottom(id), 1.0E-9);
        stage.close();
    }
}
