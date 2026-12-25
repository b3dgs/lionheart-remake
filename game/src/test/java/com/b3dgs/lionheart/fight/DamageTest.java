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
import com.b3dgs.lionheart.actor.Meals;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;

/**
 * The damage, the death and the restart (docs/reference/specs/hero-fight.md, "Sources of damage", "What a hit does",
 * "After a hit", "Death", "Water and eaters", "State").
 */
final class DamageTest
{
    /** Precision of a place, pixels. */
    private static final double EXACT = 1.0E-6;
    /** Middle of the hero touching the left of the dummy, pixels: the dummy starts at 160, his body ends at + 3. */
    private static final double TOUCH = 158.0;
    /** A rope of the stage, pixels. */
    private static final double ROPE_X = 89 * 16.0;
    /** Steps of invincibility ("Damage and death": 135). */
    private static final int PUSHED = 135;
    /** Steps of the death ("Damage and death": 75). */
    private static final int DEATH = 75;
    /** Steps to drown or be eaten ("Water and eaters": 49 after the first). */
    private static final int DROWN = 49;
    /** Rise from the end of the step of a mortal hit by an enemy to the freeze, pixels ("Dying by a hit"). */
    private static final double DEATH_RISE = 18.75;
    /** Distance away from the enemy at the freeze, pixels. */
    private static final double DEATH_AWAY = 29.6875;
    /** Pictures of the death by the steps left after the decrease, 74 to 1 ("Dying by a hit"). */
    private static final int[] FROZEN =
    {
        105, 105, 106, 106, 107, 107, 106, 106, 105, 105
    };

    /**
     * Make the dummy hurt by its contact.
     * 
     * @param stage The stage.
     * @return The dummy.
     */
    private static long hurtingDummy(FightStage stage)
    {
        final long dummy = stage.addDummy();
        stage.step(1);
        stage.actors().get(dummy).set(Actor.DAMAGING);
        return dummy;
    }

    /**
     * An enemy hurts: a heart, the sound 1, 135 steps of invincibility, thrown up at 6 and away at 2 pixels per step,
     * the event of the hit; no second heart while invincible.
     */
    @Test
    void testEnemy()
    {
        final FightStage stage = new FightStage(TOUCH, FightStage.FLOOR);
        final long dummy = hurtingDummy(stage);
        stage.takeEvents();
        stage.step(1);
        final Stock stock = stage.simulation().getStock(0);
        final Hero hero = stage.hero();
        assertEquals(Stock.HEARTS_NEW_GAME - 1, stock.getHitPoints());
        assertEquals(PUSHED, hero.getPushed());
        assertTrue(hero.isInAir());
        assertEquals(-2.0, Scale.toPixels(hero.getSpeedX() * Scale.STEP_SECONDS), EXACT);
        assertEquals(6.0, Scale.toPixels(hero.getSpeedY() * Scale.STEP_SECONDS), EXACT);
        final var events = stage.takeEvents();
        assertEquals(1, events.stream().filter(e -> e.kind() == EventKind.SOUND && e.value() == 1).count());
        assertEquals(1, events.stream().filter(e -> e.kind() == EventKind.HIT && e.source() == dummy).count());
        stage.place(0).setPosition(stage.place(0).getX() + Scale.toMeters(TOUCH - stage.x()), stage.place(0).getY());
        stage.step(10);
        assertEquals(Stock.HEARTS_NEW_GAME - 1, stock.getHitPoints());
        assertEquals(Stock.LIVES_NEW_GAME, stock.getLives());
        stage.close();
    }

    /**
     * An enemy with {@code DAMAGING_ONLY} (a shot) hurts without throwing him back while he has 2 hearts or more: a
     * heart, 135 steps of invincibility, thrown up at 3 pixels per step, his feet 2 pixels higher, his speed x kept
     * (hero-fight.md, "Sources of damage").
     */
    @Test
    void testDamagingOnly()
    {
        final FightStage stage = new FightStage(TOUCH, FightStage.FLOOR);
        final long dummy = hurtingDummy(stage);
        stage.actors().get(dummy).set(Actor.DAMAGING_ONLY);
        final Hero hero = stage.hero();
        final double feet = stage.feet();
        stage.step(1);
        assertEquals(Stock.HEARTS_NEW_GAME - 1, stage.simulation().getStock(0).getHitPoints());
        assertEquals(PUSHED, hero.getPushed());
        assertTrue(hero.isInAir());
        assertEquals(0.0, Scale.toPixels(hero.getSpeedX() * Scale.STEP_SECONDS), EXACT, "speed x kept");
        assertEquals(3.0, Scale.toPixels(hero.getSpeedY() * Scale.STEP_SECONDS), EXACT);
        assertEquals(2.0, stage.feet() - feet, EXACT, "heroY - 2");
        stage.close();
    }

    /**
     * With his last heart, an enemy with {@code DAMAGING_ONLY} throws him back as any enemy: the flight of the death is
     * the one of a hit at 6 up and 2 away (18.75 pixels higher, 29.6875 away at the freeze; hero-fight.md, "Sources of
     * damage").
     */
    @Test
    void testDamagingOnlyLastHeart()
    {
        final FightStage stage = new FightStage(TOUCH, FightStage.FLOOR);
        final long dummy = hurtingDummy(stage);
        stage.actors().get(dummy).set(Actor.DAMAGING_ONLY);
        stage.simulation().getStock(0).setHitPoints(1);
        stage.step(1);
        final Hero hero = stage.hero();
        assertTrue(hero.isDying());
        final double x = stage.x();
        final double feet = stage.feet();
        stage.step(DEATH - 50);
        assertEquals(DEATH_RISE, stage.feet() - feet, EXACT);
        assertEquals(-DEATH_AWAY, stage.x() - x, EXACT);
        stage.close();
    }

    /**
     * Being hit on guard strikes back at once (requirement B10, kept): the guard becomes a jump stroke at the counter
     * 7, its first hitting index.
     */
    @Test
    void testStrikeBack()
    {
        final FightStage stage = new FightStage(TOUCH, FightStage.FLOOR);
        final long dummy = stage.addDummy();
        stage.step(2);
        stage.hold(Actions.ATTACK, true).step(7);
        assertEquals(StrokeRoutines.GUARD, stage.fighter().getCounter());
        stage.actors().get(dummy).set(Actor.DAMAGING);
        stage.step(1);
        assertEquals(PUSHED, stage.hero().getPushed());
        assertEquals(Strokes.JUMP, stage.fighter().getType());
        assertTrue(stage.fighter().isZonePending());
        stage.close();
    }

    /**
     * The last heart lost: the death, a life less, the sound 13, the flight of 25 steps with the speeds of the hit
     * through the ground (18.75 pixels higher, 29.6875 away), the pictures of the death, then the restart wanted 75
     * steps after the hit; the restart puts the hearts back and keeps the lives.
     */
    @Test
    void testDeathByEnemy()
    {
        final FightStage stage = new FightStage(TOUCH, FightStage.FLOOR);
        hurtingDummy(stage);
        final Stock stock = stage.simulation().getStock(0);
        stock.setHitPoints(1);
        stage.takeEvents();
        stage.step(1);
        final Hero hero = stage.hero();
        assertEquals(0, stock.getHitPoints());
        assertEquals(Stock.LIVES_NEW_GAME - 1, stock.getLives());
        assertTrue(hero.isDying());
        assertEquals(DEATH, hero.getDead());
        assertEquals(1, stage.countSounds(HeroWounds.SOUND_DEATH));
        final double x = stage.x();
        final double feet = stage.feet();
        for (int dead = DEATH - 1; dead > 0; dead--)
        {
            stage.step(1);
            assertEquals(dead, hero.getDead());
            assertEquals(picture(dead), hero.getPicture(), "dead " + dead);
            assertEquals(dead < 50, hero.isFrozen());
            if (dead == 50)
            {
                assertEquals(DEATH_RISE, stage.feet() - feet, EXACT);
                assertEquals(-DEATH_AWAY, stage.x() - x, EXACT);
            }
            assertFalse(stage.fights().isRestartWanted(0));
        }
        stage.step(1);
        assertTrue(stage.fights().isRestartWanted(0));
        assertEquals(Stock.LIVES_NEW_GAME - 1, stock.getLives());
        stage.fights().restart(0);
        assertEquals(Stock.HEARTS_NEW_GAME, stock.getHitPoints());
        assertFalse(hero.isDying());
        assertFalse(hero.isReallyDead());
        assertEquals(0, hero.getPushed());
        stage.close();
    }

    /**
     * The last step of the death runs as a living one (hero-fight.md, "Edge cases"): an enemy that touches him there
     * never takes a second life.
     */
    @Test
    void testLastStepOfDeath()
    {
        final FightStage stage = new FightStage(TOUCH, FightStage.FLOOR);
        hurtingDummy(stage);
        final Stock stock = stage.simulation().getStock(0);
        stock.setHitPoints(1);
        stage.step(DEATH);
        assertTrue(stage.hero().isDying());
        stage.drop(TOUCH, FightStage.FLOOR + 2.0).step(1);
        assertTrue(stage.fights().isRestartWanted(0));
        assertFalse(stage.hero().isDying());
        assertEquals(Stock.LIVES_NEW_GAME - 1, stock.getLives());
        stage.close();
    }

    /**
     * Get the picture of the death.
     * 
     * @param dead The steps left after the decrease.
     * @return The picture of the spec.
     */
    private static int picture(int dead)
    {
        if (dead >= 67)
        {
            return 103;
        }
        if (dead >= 60)
        {
            return 104;
        }
        if (dead >= 50)
        {
            return 105;
        }
        return FROZEN[dead % FROZEN.length];
    }

    /**
     * Damaging ground: a heart, then one every 135 steps while he stays on it.
     */
    @Test
    void testDamagingGround()
    {
        final FightStage stage = new FightStage(FightStage.DAMAGING_X, FightStage.FLOOR);
        final Stock stock = stage.simulation().getStock(0);
        stage.step(1);
        assertEquals(Stock.HEARTS_NEW_GAME - 1, stock.getHitPoints());
        assertEquals(PUSHED, stage.hero().getPushed());
        stage.step(PUSHED - 1);
        assertEquals(Stock.HEARTS_NEW_GAME - 1, stock.getHitPoints());
        stage.step(1);
        assertEquals(Stock.HEARTS_NEW_GAME - 2, stock.getHitPoints());
        stage.close();
    }

    /**
     * Deadly ground kills whatever the invincibility: a life, the death of 75 steps.
     */
    @Test
    void testDeadlyGround()
    {
        final FightStage stage = new FightStage(FightStage.DEADLY_X, FightStage.FLOOR);
        stage.hero().setPushed(100);
        final Stock stock = stage.simulation().getStock(0);
        stage.step(1);
        assertTrue(stage.hero().isDying());
        assertEquals(Stock.LIVES_NEW_GAME - 1, stock.getLives());
        assertEquals(Stock.HEARTS_NEW_GAME, stock.getHitPoints());
        stage.step(DEATH - 1);
        assertFalse(stage.fights().isRestartWanted(0));
        stage.step(1);
        assertTrue(stage.fights().isRestartWanted(0));
        assertEquals(Stock.LIVES_NEW_GAME - 1, stock.getLives());
        stage.close();
    }

    /**
     * Drowned: 49 steps from the first under the water, a life and the restart, the sound 13 once.
     */
    @Test
    void testDrowned()
    {
        final FightStage stage = new FightStage(FightStage.PIT_X, FightStage.PIT);
        stage.heroes().setWaterLine(Scale.toMeters(FightStage.PIT + 64.0));
        final Stock stock = stage.simulation().getStock(0);
        stage.step(1);
        assertTrue(stage.hero().isEaten());
        stage.step(DROWN - 2);
        assertFalse(stage.fights().isRestartWanted(0));
        assertEquals(Stock.LIVES_NEW_GAME, stock.getLives());
        stage.step(1);
        assertTrue(stage.fights().isRestartWanted(0));
        assertEquals(Stock.LIVES_NEW_GAME - 1, stock.getLives());
        stage.step(10);
        assertEquals(Stock.LIVES_NEW_GAME - 1, stock.getLives());
        assertEquals(1, stage.countSounds(HeroWounds.SOUND_DEATH));
        stage.close();
    }

    /**
     * Eaten: the plant bites the hero standing on it, he sinks for 49 steps and dies, a life; the restart releases him.
     * While he is swallowed he is drawn behind the plant (regression of the owner play of world 1).
     */
    @Test
    void testEaten()
    {
        final FightStage stage = new FightStage(316.0, FightStage.FLOOR + 40.0);
        final long plant = stage.addEater(300.0, FightStage.FLOOR + 32.0);
        final Stock stock = stage.simulation().getStock(0);
        assertFalse(stage.fights().isSwallowed(0));
        int steps = 0;
        while (!stage.hero().isEaten() && steps < 100)
        {
            stage.step(1);
            steps++;
        }
        assertTrue(stage.hero().isEaten());
        assertEquals(plant, Meals.get(stage.actors()).getPlant(0));
        assertTrue(stage.fights().isSwallowed(0), "drawn behind the plant (camera-display.md, sprPri)");
        stage.step(DROWN + 1);
        assertTrue(stage.fights().isRestartWanted(0));
        assertEquals(Stock.LIVES_NEW_GAME - 1, stock.getLives());
        stage.fights().restart(0);
        assertEquals(0L, Meals.get(stage.actors()).getPlant(0));
        assertFalse(stage.hero().isEaten());
        assertFalse(stage.fights().isSwallowed(0));
        stage.close();
    }

    /**
     * Catch the rope of the stage.
     * 
     * @return The stage, the hero hanging.
     */
    private static FightStage hang()
    {
        final FightStage stage = new FightStage(ROPE_X, FightStage.FLOOR);
        stage.step(2).hold(Actions.UP, true);
        int steps = 0;
        while (!stage.hero().isHanging() && steps < 100)
        {
            stage.step(1);
            steps++;
        }
        stage.hold(Actions.UP, false).step(1);
        assertTrue(stage.hero().isHanging());
        return stage;
    }

    /**
     * A hit while climbing up stops the climb with the picture 103, he still hangs; dying while hanging drops him
     * from the rope, his feet where they were drawn, 52 pixels under it.
     */
    @Test
    void testHangingTransitions()
    {
        final FightStage stage = hang();
        final Hero hero = stage.hero();
        stage.hold(Actions.UP, true).step(10);
        assertTrue(hero.isClimbing());
        hero.stopClimb();
        assertFalse(hero.isClimbing());
        assertTrue(hero.isHanging());
        assertEquals(103, hero.getPictureWanted());
        final double rope = stage.feet();
        assertTrue(hero.die(stage.place(0)));
        assertFalse(hero.isHanging());
        assertTrue(hero.isInAir());
        assertEquals(rope - 52.0, stage.feet(), EXACT);
        assertFalse(hero.die(stage.place(0)));
        stage.close();
    }

    /**
     * Two players: the hit on one never changes the other.
     */
    @Test
    void testTwoPlayers()
    {
        final FightStage stage = new FightStage(FightStage.DAMAGING_X, FightStage.FLOOR, FightStage.FLAT_X,
                                                FightStage.FLOOR);
        stage.hold(1, Actions.ATTACK, true);
        stage.step(1);
        assertEquals(Stock.HEARTS_NEW_GAME - 1, stage.simulation().getStock(0).getHitPoints());
        assertEquals(Stock.HEARTS_NEW_GAME, stage.simulation().getStock(1).getHitPoints());
        assertEquals(PUSHED, stage.hero(0).getPushed());
        assertEquals(0, stage.hero(1).getPushed());
        assertEquals(0, stage.fights().get(0).getCounter());
        assertEquals(1, stage.fights().get(1).getCounter());
        stage.close();
    }
}
