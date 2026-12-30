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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.weakpoint.DragonFight;
import com.b3dgs.lionheart.actor.scroller.Mount;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the fight of the metal dragon from its deck (objects-castle-flight.md, "82 Flugdrache", 2, and "Phases of the
 * fight"): near the metal dragon the dragon of the hero is kept back above the line 170 and pushed down under it, so it
 * never hovers over the deck; the hero leaves his saddle, stands and walks on the deck, which is ground of the map,
 * strikes the lantern from it and falls through it onto his dragon during the retreat. The way of the original to the
 * deck goes by the claw under it: both are ledges of the map.
 */
final class World6DeckTest
{
    /** The metal dragon played alone. */
    private static final String STAGE = "worlds/world-6/levels/6-e/stage.json";
    /** Its playtest. */
    private static final ResourceKey SCRIPT = new ResourceKey("playtests/stage-6-e.json");
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Most bytes of a script. */
    private static final int MAX_SCRIPT = 1 << 20;
    /** Line of the deck, pixels from the top of the map. */
    private static final int DECK = 208;
    /** Column of the metal dragon from which the dragon of the hero is limited. */
    private static final int LIMIT_X = 400;
    /** Line above which the hero is stopped there, and from which his dragon is pushed down. */
    private static final int LIMIT_Y = 170;
    /** Lines from the dragon to the feet of its rider. */
    private static final int SADDLE = 72;
    /** Gain of a step from a speed of 0 on the saddle, pixels of 16.16 (hero.md, "Left and right": 10240 - 1024). */
    private static final int CREEP = 9216;
    /** Steps of the flight to the right of the test of the stop. */
    private static final int FLIGHT = 700;
    /** Steps stopped, at least, in the flight of the test of the stop. */
    private static final int STOPPED = 100;
    /** Steps of the way back to the left. */
    private static final int BACK = 20;
    /** Steps standing or running on the deck, at least. */
    private static final int WALK = 10;
    /** Pixels walked on the deck, at least. */
    private static final int WALKED = 16;
    /** Most steps from a hit on the lantern to the hero on his dragon (about 74 in {@code stage11_boss.avi}). */
    private static final int FALL = 74;
    /** Line of the claw under the deck, pixels from the top of the map. */
    private static final int CLAW = 304;
    /** Steps of the playtest replayed before the way by the claw: his dragon flies low under the metal dragon. */
    private static final int APPROACH = 409;
    /** Steps to the right on the saddle, to the left end of the claw. */
    private static final int UNDER_CLAW = 122;
    /** Steps of the attack held before a jump from the saddle. */
    private static final int LEAVE = 3;
    /** Steps of a jump held. */
    private static final int JUMP = 16;
    /** Steps of the stroke at the head. */
    private static final int STROKE = 10;
    /** Steps from the end of the stroke to the jump from the claw. */
    private static final int READY = 6;
    /** Most steps of a jump or of a climb. */
    private static final int LIMIT = 100;

    /**
     * Create the play of the metal dragon.
     *
     * @return The play.
     */
    private static StagePlay create()
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             new StageStart(new ResourceKey(STAGE),
                                            StageStart.NORMAL,
                                            1.0,
                                            LevelProgress.NO_ORDER,
                                            false),
                             Actions.createPlayers(1),
                             PlayTouch.split(new ViewSize(320, 240), 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Find the dragon of the hero.
     *
     * @param actors The actors.
     * @return The dragon, {@link World#NO_OBJECT} for none.
     */
    private static long findMount(Actors actors)
    {
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && actors.get(id).getBehaviour() instanceof Mount)
            {
                return id;
            }
        }
        return World.NO_OBJECT;
    }

    /**
     * Get the line of a height.
     *
     * @param play The play.
     * @param y The height as {@link ActorUnits} gives it, pixels.
     * @return The line, pixels from the top of the map.
     */
    private static int line(StagePlay play, int y)
    {
        return y + play.getStage().getHeightPixels();
    }

    /**
     * Tell if the hero rides his dragon.
     *
     * @param hero The hero.
     * @return {@code true} on the saddle.
     */
    private static boolean isOnSaddle(Hero hero)
    {
        return hero.isFlying() && !hero.isInAir() && hero.getGround() < 0;
    }

    /**
     * Tell if the hero stands on the deck: on the ground of the map at its line, on his feet, carried by no object.
     *
     * @param play The play.
     * @param hero The hero.
     * @return {@code true} on the deck.
     */
    private static boolean isOnDeck(StagePlay play, Hero hero)
    {
        return !hero.isInAir()
               && hero.getGround() >= 0
               && !hero.isFlying()
               && !hero.isHanging()
               && !hero.isClimbing()
               && !play.isCarried(0)
               && line(play, ActorUnits.heroY(play.getActors(), play.getHero(0))) == DECK;
    }

    /**
     * Play a step with keys held.
     *
     * @param play The play.
     * @param inputs The input of the player.
     * @param held The actions held.
     */
    private static void step(StagePlay play, List<ActionFrame> inputs, Action... held)
    {
        play.getStock(0).setHitPoints(play.getStock(0).getHearts());
        final ActionFrame input = inputs.get(0);
        input.clear();
        for (final Action action : held)
        {
            input.setDigital(action, true, false, false);
        }
        play.step(inputs);
    }

    /**
     * Replay the first steps of the playtest.
     *
     * @param play The play.
     * @param inputs The input of the player.
     * @param steps The steps replayed.
     */
    private static void replay(StagePlay play, List<ActionFrame> inputs, int steps)
    {
        final JsonArray events = new JsonReader().read(RESOURCES.readBytes(SCRIPT, MAX_SCRIPT), SCRIPT.path())
                                                 .asObject()
                                                 .get("input")
                                                 .asArray();
        final boolean[] down = new boolean[Actions.LIST.size()];
        int next = 0;
        for (int step = 0; step < steps; step++)
        {
            final boolean[] before = down.clone();
            while (next < events.size() && events.get(next).asObject().get("step").asInt() == step)
            {
                final JsonObject event = events.get(next).asObject();
                for (final Action action : Actions.LIST)
                {
                    if (action.name().equals(event.get("action").asString()))
                    {
                        down[action.id()] = event.get("down").asBoolean();
                    }
                }
                next++;
            }
            final ActionFrame input = inputs.get(0);
            input.clear();
            for (final Action action : Actions.LIST)
            {
                final int id = action.id();
                input.setDigital(action, down[id], down[id] && !before[id], !down[id] && before[id]);
            }
            play.step(inputs);
        }
    }

    /**
     * Play steps with keys pressed then held, the hero never hurt.
     *
     * @param play The play.
     * @param inputs The input of the player.
     * @param steps The steps.
     * @param held The actions held.
     */
    private static void hold(StagePlay play, List<ActionFrame> inputs, int steps, Action... held)
    {
        for (int step = 0; step < steps; step++)
        {
            final ActionFrame input = inputs.get(0);
            input.clear();
            for (final Action action : held)
            {
                input.setDigital(action, true, step == 0, false);
            }
            play.step(inputs);
            assertEquals(play.getStock(0).getHearts(), play.getStock(0).getHitPoints(), "never hurt");
        }
    }

    /**
     * Wait for the hero to hang, nothing held.
     *
     * @param play The play.
     * @param inputs The input of the player.
     * @param hero The hero.
     * @param line The line of the ledge expected, pixels from the top of the map.
     */
    private static void hang(StagePlay play, List<ActionFrame> inputs, Hero hero, int line)
    {
        for (int step = 0; step < LIMIT && !hero.isHanging(); step++)
        {
            hold(play, inputs, 1);
        }
        assertTrue(hero.isHanging(), "he hangs");
        assertTrue(hero.isAtLedge(), "at a ledge");
        assertEquals(line, line(play, ActorUnits.heroY(play.getActors(), play.getHero(0))));
    }

    /**
     * Climb from a ledge, up held, and stand on it.
     *
     * @param play The play.
     * @param inputs The input of the player.
     * @param hero The hero.
     * @param line The line of the ledge, pixels from the top of the map.
     */
    private static void climb(StagePlay play, List<ActionFrame> inputs, Hero hero, int line)
    {
        hold(play, inputs, 2);
        for (int step = 0; step < LIMIT && (hero.isHanging() || hero.isClimbing()); step++)
        {
            hold(play, inputs, 1, Actions.UP);
        }
        assertFalse(hero.isInAir(), "he stands");
        assertTrue(hero.getGround() >= 0, "on the ground of the map");
        assertFalse(play.isCarried(0), "not on his dragon");
        assertEquals(line, line(play, ActorUnits.heroY(play.getActors(), play.getHero(0))));
    }

    /**
     * Test that the dragon of the hero stops him near the metal dragon: past the column 400 and above the line 170 his
     * speed is 0 before his stick, so held to the right he only gains the 9216 of one step, whatever the steps, and
     * the stick to the left frees him.
     */
    @Test
    void testStoppedNearTheMetalDragon()
    {
        try (StagePlay play = create())
        {
            final Actors actors = play.getActors();
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            final Hero hero = play.getHeroes().get(play.getHero(0));
            final double creep = Scale.toMeters(CREEP / (double) ActorUnits.ONE) / Scale.STEP_SECONDS;
            int stopped = 0;
            boolean before = false;
            for (int i = 0; i < FLIGHT; i++)
            {
                step(play, inputs, Actions.RIGHT);
                final long mount = findMount(actors);
                final boolean near = mount != World.NO_OBJECT
                                     && isOnSaddle(hero)
                                     && ActorUnits.x(actors.getTransformable(mount).getX()) > LIMIT_X
                                     && line(play, ActorUnits.y(actors.getTransformable(mount).getY())) < LIMIT_Y;
                if (near && before)
                {
                    stopped++;
                    assertTrue(hero.getSpeedX() <= creep + 1e-9, "step " + i + ": " + hero.getSpeedX());
                }
                before = near;
            }
            assertTrue(stopped >= STOPPED, "steps stopped near the metal dragon: " + stopped);
            for (int i = 0; i < BACK; i++)
            {
                step(play, inputs, Actions.LEFT);
            }
            assertTrue(hero.getSpeedX() < -creep, "free to the left: " + hero.getSpeedX());
        }
    }

    /**
     * Test the fight from the deck with the playtest of 6_e: the hero leaves his saddle and stands on the deck, his
     * dragon lower than it; he stands or runs there and moves along it; a hit on the lantern comes while he stands on
     * the deck; without ground he then falls through it and lands on his dragon under it.
     */
    @Test
    void testFightFromTheDeck()
    {
        final JsonObject script = new JsonReader().read(RESOURCES.readBytes(SCRIPT, MAX_SCRIPT), SCRIPT.path()).asObject();
        assertEquals(STAGE, script.get("level").asString());
        final JsonArray events = script.get("input").asArray();
        final int steps = script.get("steps").asInt();
        try (StagePlay play = create())
        {
            final Actors actors = play.getActors();
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            final boolean[] down = new boolean[Actions.LIST.size()];
            final Hero hero = play.getHeroes().get(play.getHero(0));
            int next = 0;
            int walk = 0;
            int left = Integer.MAX_VALUE;
            int right = Integer.MIN_VALUE;
            int kept = -1;
            int hit = -1;
            int landed = -1;
            boolean deck = false;
            boolean fallen = false;
            for (int step = 0; step < steps && !play.isEnded(); step++)
            {
                final boolean[] before = down.clone();
                while (next < events.size() && events.get(next).asObject().get("step").asInt() == step)
                {
                    final JsonObject event = events.get(next).asObject();
                    for (final Action action : Actions.LIST)
                    {
                        if (action.name().equals(event.get("action").asString()))
                        {
                            down[action.id()] = event.get("down").asBoolean();
                        }
                    }
                    next++;
                }
                final ActionFrame input = inputs.get(0);
                input.clear();
                for (final Action action : Actions.LIST)
                {
                    final int i = action.id();
                    input.setDigital(action, down[i], down[i] && !before[i], !down[i] && before[i]);
                }
                final boolean stood = deck;
                play.step(inputs);
                deck = isOnDeck(play, hero);
                final int x = ActorUnits.heroX(actors, play.getHero(0));
                final int feet = line(play, ActorUnits.heroY(actors, play.getHero(0)));
                if (deck)
                {
                    final long mount = findMount(actors);
                    final int saddle = line(play, ActorUnits.y(actors.getTransformable(mount).getY())) + SADDLE;
                    assertTrue(saddle > DECK, "step " + step + ": the saddle under the deck, line " + saddle);
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    final String pose = play.getHeroes().getPose(hero);
                    if ("stand".equals(pose) || "run".equals(pose))
                    {
                        walk++;
                    }
                }
                final int now = BossPart.get(actors).getKept();
                if (hit < 0 && kept >= 0 && now >= 0 && now < kept && (deck || stood))
                {
                    hit = step;
                }
                if (now >= 0)
                {
                    kept = now;
                }
                if (hit >= 0 && landed < 0)
                {
                    fallen |= hero.isInAir() && feet > DECK && DragonFight.get(actors).isNoGround();
                    if (fallen && isOnSaddle(hero))
                    {
                        landed = step;
                        assertTrue(feet > DECK, "on his dragon under the deck: line " + feet);
                    }
                }
            }
            assertTrue(play.isEnded(), "the stage ends");
            assertFalse(play.isGameOver());
            assertEquals(0, play.getRestarts(0));
            assertTrue(walk >= WALK, "steps standing or running on the deck: " + walk);
            assertTrue(right - left >= WALKED, "pixels walked on the deck: " + left + " to " + right);
            assertTrue(hit >= 0, "the lantern hit from the deck");
            assertTrue(landed >= 0 && landed - hit <= FALL,
                       "through the deck onto his dragon: " + hit + " to " + landed);
        }
    }

    /**
     * Test the way of the original to the deck ({@code 6_e.mp4} of the owner): from his saddle under the metal dragon
     * the hero jumps, hangs on the left end of the claw and climbs on it; the head comes at him there, his sword sends
     * it back; he jumps straight up, hangs on the deck and climbs on it, never hurt.
     */
    @Test
    void testDeckByTheClaw()
    {
        try (StagePlay play = create())
        {
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            final Hero hero = play.getHeroes().get(play.getHero(0));
            replay(play, inputs, APPROACH);
            hold(play, inputs, UNDER_CLAW, Actions.RIGHT);
            assertTrue(isOnSaddle(hero), "he rides");
            hold(play, inputs, LEAVE, Actions.ATTACK);
            hold(play, inputs, JUMP, Actions.ATTACK, Actions.UP);
            hang(play, inputs, hero, CLAW);
            climb(play, inputs, hero, CLAW);

            hold(play, inputs, STROKE, Actions.ATTACK, Actions.LEFT);
            hold(play, inputs, READY);
            hold(play, inputs, JUMP, Actions.UP);
            hang(play, inputs, hero, DECK);
            climb(play, inputs, hero, DECK);
            assertTrue(isOnDeck(play, hero), "he stands on the deck");
        }
    }
}
