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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.walker.Eater;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Stock;

/**
 * The protection of the heroes from a victory (requirement P11): none of the ways to lose a heart or a life of
 * docs/reference/specs/hero-fight.md ("Sources of damage", "Death") works any more, he always finds a ground, and a
 * death that runs takes no life. The same places without the protection are in {@link DamageTest}.
 */
final class ProtectionTest
{
    /** Steps under each danger, more than the invincibility of a hit (135) and the drowning (49). */
    private static final int STEPS = 200;
    /** Precision of a place, pixels. */
    private static final double EXACT = 1.0E-6;
    /** Middle of the hero touching the left of the dummy, pixels. */
    private static final double TOUCH = 158.0;
    /** Depth of the feet where a hero drowns, pixels (hero.md, "4. Water and lava": 64). */
    private static final double DROWN_DEPTH = 64.0;
    /** Depth of the feet where the lava hurts, pixels (hero.md, "4. Water and lava": 20). */
    private static final double LAVA_DEPTH = 20.0;
    /** Steps of the death (hero-fight.md, "Damage and death": 75). */
    private static final int DEATH = 75;

    /**
     * Load the stage with a hero protected as from a victory.
     * 
     * @param x His middle, pixels.
     * @param feet His feet, pixels.
     * @return The stage.
     */
    private static FightStage protect(double x, double feet)
    {
        final FightStage stage = new FightStage(x, feet);
        assertFalse(stage.hero().isProtected(), "a new play starts without protection");
        stage.heroes().protect(Double.NEGATIVE_INFINITY);
        assertTrue(stage.hero().isProtected());
        return stage;
    }

    /**
     * Check that a hero lost nothing and stands.
     * 
     * @param stage The stage.
     */
    private static void checkSafe(FightStage stage)
    {
        final Stock stock = stage.simulation().getStock(0);
        assertEquals(Stock.HEARTS_NEW_GAME, stock.getHitPoints());
        assertEquals(Stock.LIVES_NEW_GAME, stock.getLives());
        assertFalse(stage.hero().isDying());
        assertFalse(stage.hero().isEaten());
        assertFalse(stage.hero().isInAir(), "he stands");
        assertEquals(0, stage.hero().getPushed());
        assertFalse(stage.fights().isRestartWanted(0));
    }

    /**
     * On the damaging and the deadly ground he stands as on any other.
     */
    @Test
    void testGround()
    {
        for (final double x : new double[] {FightStage.DAMAGING_X, FightStage.DEADLY_X})
        {
            final FightStage stage = protect(x, FightStage.FLOOR);
            stage.step(STEPS);
            checkSafe(stage);
            assertEquals(FightStage.FLOOR, stage.feet(), EXACT);
            stage.close();
        }
    }

    /**
     * An enemy that touches him neither hurts nor throws him.
     */
    @Test
    void testEnemy()
    {
        final FightStage stage = protect(TOUCH, FightStage.FLOOR);
        final long dummy = stage.addDummy();
        stage.step(1);
        stage.actors().get(dummy).set(Actor.DAMAGING);
        stage.step(STEPS);
        checkSafe(stage);
        assertEquals(TOUCH, stage.x(), EXACT);
        stage.close();
    }

    /**
     * Under the water he does not drown: on a bottom he stands on it; without one, or deeper than 64 pixels, the water
     * holds him at 64 pixels, so that he can always take the pose of the victory.
     */
    @Test
    void testWater()
    {
        final FightStage bottom = protect(FightStage.PIT_X, FightStage.PIT);
        bottom.heroes().setWaterLine(Scale.toMeters(FightStage.PIT + DROWN_DEPTH));
        bottom.step(STEPS);
        checkSafe(bottom);
        assertEquals(FightStage.PIT, bottom.feet(), EXACT);
        bottom.close();

        final FightStage deep = protect(FightStage.PIT_X, FightStage.PIT);
        final double line = -500.0;
        deep.heroes().setWaterLine(Scale.toMeters(line));
        deep.drop(FightStage.PIT_X, line - 300.0);
        deep.step(STEPS);
        checkSafe(deep);
        assertEquals(line - DROWN_DEPTH, deep.feet(), EXACT);
        assertFalse(deep.hero().isRiding(), "not the ground of the ride");
        deep.close();
    }

    /**
     * In the lava, 30 pixels under its line, he is neither hurt nor thrown up: it holds him at 20 pixels; without the
     * protection the same place takes a heart.
     */
    @Test
    void testLava()
    {
        final double line = FightStage.FLOOR + 30.0;
        final FightStage before = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        lava(before, line);
        before.step(1);
        assertEquals(Stock.HEARTS_NEW_GAME - 1, before.simulation().getStock(0).getHitPoints());
        before.close();

        final FightStage stage = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        lava(stage, line);
        stage.heroes().protect(Scale.toMeters(line));
        stage.step(STEPS);
        checkSafe(stage);
        assertEquals(line - LAVA_DEPTH, stage.feet(), EXACT);
        stage.close();
    }

    /**
     * Put lava in a stage.
     * 
     * @param stage The stage.
     * @param line Its line, pixels.
     */
    private static void lava(FightStage stage, double line)
    {
        final WaterLine water = WaterLine.get(stage.actors());
        water.set(Scale.toMeters(line));
        water.setLava(true);
    }

    /**
     * An eater bites him once, without effect: he is neither swallowed nor drawn behind it.
     */
    @Test
    void testEater()
    {
        final FightStage stage = protect(316.0, FightStage.FLOOR + 40.0);
        stage.addEater(300.0, FightStage.FLOOR + 32.0);
        stage.step(STEPS);
        assertNotEquals(0L, Eater.getEaten(stage.actors(), 0), "bitten");
        assertFalse(stage.fights().isSwallowed(0));
        checkSafe(stage);
        stage.close();
    }

    /**
     * The key of the cheat mode that kills does nothing; a restart keeps the protection.
     */
    @Test
    void testKillAndRestart()
    {
        final FightStage stage = protect(FightStage.FLAT_X, FightStage.FLOOR);
        stage.fights().kill(0);
        stage.step(1);
        checkSafe(stage);
        stage.fights().restart(0);
        assertTrue(stage.hero().isProtected());
        stage.close();
    }

    /**
     * Dying at the victory, the life of this death is given back once, and he restarts at the end of his 75 steps; no
     * life is given back when the cheat mode kept it.
     */
    @Test
    void testDying()
    {
        for (final boolean kept : new boolean[] {false, true})
        {
            final FightStage stage = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
            final Stock stock = stage.simulation().getStock(0);
            stage.fights().setLivesKept(kept);
            stage.fights().kill(0);
            assertEquals(Stock.LIVES_NEW_GAME - (kept ? 0 : 1), stock.getLives());
            stage.heroes().protect(Double.NEGATIVE_INFINITY);
            stage.step(1);
            assertEquals(Stock.LIVES_NEW_GAME, stock.getLives());
            stage.step(DEATH - 1);
            assertTrue(stage.fights().isRestartWanted(0));
            stage.fights().restart(0);
            stage.step(1);
            assertEquals(Stock.LIVES_NEW_GAME, stock.getLives());
            assertFalse(stage.hero().isDying());
            stage.close();
        }
    }

    /**
     * Drowning at the victory, he sinks to the end and restarts, no life lost.
     */
    @Test
    void testDrowning()
    {
        final FightStage stage = new FightStage(FightStage.PIT_X, FightStage.PIT);
        stage.heroes().setWaterLine(Scale.toMeters(FightStage.PIT + DROWN_DEPTH));
        stage.step(1);
        assertTrue(stage.hero().isEaten());
        stage.heroes().protect(Double.NEGATIVE_INFINITY);
        stage.step(DEATH);
        assertTrue(stage.fights().isRestartWanted(0));
        assertEquals(Stock.LIVES_NEW_GAME, stage.simulation().getStock(0).getLives());
        stage.close();
    }
}
