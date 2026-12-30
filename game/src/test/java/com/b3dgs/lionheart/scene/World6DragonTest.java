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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.weakpoint.WeakPoint;
import com.b3dgs.lionheart.actor.boss.weakpoint.WeakPointRegistry;
import com.b3dgs.lionheart.actor.thrower.ThrowerRegistry;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the metal dragon in its stage (objects-castle-flight.md, "89 DracheHead", "101 Laterne"; requirement B17): after
 * the switch at 7777 the records of 6_e spawn from the set 6_e, the lantern takes four scripted hits, and a victory
 * starts while the hero rides his dragon: the stage ends 200 steps later.
 */
final class World6DragonTest
{
    /** The metal dragon: 6_1 from its boss point. */
    private static final ResourceKey DRAGON = new ResourceKey("worlds/world-6/levels/6-e/stage.json");
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** The first picture of the flight. */
    private static final int FLYING = 117;
    /** Number of pictures of the flight. */
    private static final int FLYING_PICTURES = 4;
    /** Steps of the search of an event, at most. */
    private static final int LIMIT = 2000;
    /** Column of the screen that shows the deck, pixels. */
    private static final int SCREEN_X = 24 * 16;
    /** Column of a hero who hangs from the edge of the deck, m. */
    private static final double EDGE_X = 35.43;
    /** Line of the edge of the deck, m from the bottom of the map: 208 pixels from its top. */
    private static final double EDGE_Y = 14.0;
    /** Distance from the edge to the middle of a hero whose hands are over it, m. */
    private static final double EDGE_REACH = 1.0;
    /** Most steps of the fall to the edge. */
    private static final int EDGE_STEPS = 40;

    /**
     * Create a play.
     *
     * @return The play.
     */
    private static StagePlay create()
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             StageStart.of(DRAGON),
                             Actions.createPlayers(1),
                             PlayTouch.split(new ViewSize(320, 240), 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Run a step without action, the hero kept alive.
     *
     * @param play The play.
     */
    private static void step(StagePlay play)
    {
        play.getStock(0).setHitPoints(play.getStock(0).getHearts());
        final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
        play.step(inputs);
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
     * Test the fight: the records of 6_e spawn from its set (the head, the lantern, the thrower), four hits on the
     * lantern beat the boss and the head explodes.
     */
    @Test
    void testBeaten()
    {
        try (StagePlay play = create())
        {
            int steps = 0;
            while (find(play.getActors(), WeakPointRegistry.WEAK_POINT) == World.NO_OBJECT && steps < LIMIT)
            {
                step(play);
                steps++;
            }
            final Actors actors = play.getActors();
            assertTrue(play.getBossSwitch().hasOwnMap());
            assertEquals(WeakPointRegistry.NECK_HEAD, actors.getSet().getEnemy(6).getType(), "the set of 6_e");
            final long lantern = find(actors, WeakPointRegistry.WEAK_POINT);
            assertNotEquals(World.NO_OBJECT, lantern, "the lantern, record of 6_e");
            assertNotEquals(World.NO_OBJECT, find(actors, WeakPointRegistry.NECK_HEAD), "the head");
            steps = 0;
            while (find(actors, ThrowerRegistry.GRENADE_THROWER) == World.NO_OBJECT && steps < LIMIT)
            {
                step(play);
                steps++;
            }
            assertNotEquals(World.NO_OBJECT, find(actors, ThrowerRegistry.GRENADE_THROWER), "the thrower");
            int hits = 0;
            steps = 0;
            while (!BossPart.get(actors).isVictory() && steps < LIMIT * 4)
            {
                if (actors.exists(lantern) && actors.get(lantern).has(Actor.HITABLE))
                {
                    actors.get(lantern).strike(1, Actor.RIGHT);
                    hits++;
                }
                step(play);
                steps++;
            }
            assertTrue(BossPart.get(actors).isVictory(), "beaten");
            assertEquals(4, hits, "four hits");
            step(play);
            step(play);
            assertEquals(World.NO_OBJECT, find(actors, WeakPointRegistry.NECK_HEAD), "the head exploded");
        }
    }

    /**
     * Test requirement B17: a victory given while the hero rides his dragon starts its pose at once, where the original
     * waits for a hero who stands: the stage ends 200 steps later. On his dragon he keeps the pictures of the flight
     * (owner): the picture of the victory is for a hero on his feet.
     */
    @Test
    void testVictoryOnDragon()
    {
        try (StagePlay play = create())
        {
            int steps = 0;
            while (!play.getBossSwitch().isSwitched() && steps < LIMIT)
            {
                step(play);
                steps++;
            }
            final Hero hero = play.getHeroes().get(play.getHero(0));
            steps = 0;
            while (!hero.isFlying() && steps < LIMIT)
            {
                step(play);
                steps++;
            }
            assertTrue(hero.isFlying(), "on his dragon");
            BossPart.get(play.getActors()).win(200);
            int end = 0;
            int riding = 0;
            while (!play.isEnded() && end < LIMIT)
            {
                step(play);
                end++;
                if (Heroes.isHappy(hero) && hero.isFlying() && !hero.isInAir())
                {
                    riding++;
                    final int picture = hero.getPicture();
                    assertTrue(picture >= FLYING && picture < FLYING + FLYING_PICTURES,
                               () -> "the pictures of the flight during the victory on the dragon: " + picture);
                }
            }
            assertTrue(riding > 100, "steps of the victory on the dragon: " + riding);
            assertTrue(play.getBossSwitch().isEnded(), "the stage ends");
            final int last = end;
            assertTrue(last >= 200 && last <= 203, () -> "the pose of 200 steps at once: " + last);
        }
    }

    /**
     * Test the guard of the lantern in the stage ("101 Laterne", 1): the hero who hangs from the edge of the deck has
     * {@code heroY}, his hands, on the line 208, so the lantern plays "warn" and cannot be hit; before he catches the
     * edge it can.
     */
    @Test
    void testLanternGuardedWhileHanging()
    {
        try (StagePlay play = create())
        {
            final Actors actors = play.getActors();
            int steps = 0;
            while ((play.getCamera(0).getScreenX() < SCREEN_X
                    || find(actors, WeakPointRegistry.WEAK_POINT) == World.NO_OBJECT)
                   && steps < LIMIT)
            {
                step(play);
                steps++;
            }
            final long lantern = find(actors, WeakPointRegistry.WEAK_POINT);
            final WeakPoint weak = (WeakPoint) actors.get(lantern).getBehaviour();
            assertFalse(weak.isGuarded(), "he flies");
            final Hero hero = play.getHeroes().get(play.getHero(0));
            play.getPlace(0).setPosition(EDGE_X, EDGE_Y - EDGE_REACH);
            steps = 0;
            while (!hero.isHanging() && steps < EDGE_STEPS)
            {
                step(play);
                steps++;
            }
            assertTrue(hero.isHanging(), "he catches the edge of the deck");
            step(play);
            assertEquals(EDGE_Y, ActorUnits.feet(actors, play.getHero(0)), 0.0, "the line 208 of the map");
            assertTrue(weak.isGuarded(), "guarded");
            assertFalse(actors.get(lantern).has(Actor.HITABLE), "it cannot be hit");
        }
    }
}
