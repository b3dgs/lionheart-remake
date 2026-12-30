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
package com.b3dgs.lionheart.actor.boss.weakpoint;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBox;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.ActorTypeFile;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test the metal dragon of 6_e (docs/reference/specs/objects-castle-flight.md, "89 DracheHead, the metal dragon", "98
 * DracheBeam", "101 Laterne"): its neck, its watch, its beam, its attack, the hits of its lantern with the retreat, and
 * the boss beaten by four scripted hits.
 */
final class MetalDragonTest
{
    /** Height of the map of 6_e, pixels. */
    private static final int MAP_HEIGHT = 432;
    /** Enemy index of the head. */
    private static final int HEAD = 6;
    /** Enemy index of a neck part. */
    private static final int NECK = 7;
    /** Enemy index of the beam. */
    private static final int BEAM = 12;
    /** Enemy index of the lantern. */
    private static final int LANTERN = 16;
    /** Enemy index of a last explosion. */
    private static final int EXPLOSION = 17;
    /** Record of the head, pixels. */
    private static final int HEAD_X = 460;
    /** Record of the head, pixels. */
    private static final int HEAD_Y = 193;
    /** The type file of the beam of the game. */
    private static final ResourceKey BEAM_TYPE = new ResourceKey("worlds/world-6/sprites/head-beam-type.json");
    /** The type file of the lantern of the game. */
    private static final ResourceKey LANTERN_TYPE = new ResourceKey("worlds/world-6/sprites/weak-point-type.json");
    /** "Flash colours, entries 0 to 15" of "101 Laterne". */
    private static final int[] FLASH_COLOURS =
    {
        0x000, 0xCFF, 0x7EE, 0x5CC, 0x5AA, 0x388, 0x066, 0xDA0, 0xB60, 0x930, 0x164, 0x5FF, 0x0DF, 0x09C, 0x610, 0x420
    };
    /** Type of a passive part. */
    private static final int PART = 25;
    /** Type of a last explosion. */
    private static final int RISING = 53;

    /**
     * Make the play of the fight: the kinds of the set 6_e, the boss part started on its map.
     *
     * @return The play.
     */
    private static ActorFixture play()
    {
        final Map<Integer, ActorKind> enemies = new HashMap<>();
        enemies.put(Integer.valueOf(HEAD),
                    ActorFixture.kind(WeakPointRegistry.NECK_HEAD,
                                      48,
                                      48,
                                      0,
                                      "{\"neckEnemy\": 7, \"beamEnemy\": 12}",
                                      "move 1 1 once",
                                      "move-2 1 1 once",
                                      "move-3 1 1 once",
                                      "atck 1 1 once",
                                      "atck-2 6 5 once"));
        enemies.put(Integer.valueOf(NECK), ActorFixture.kind(PART, null, "move 1 1 once"));
        enemies.put(Integer.valueOf(BEAM), ActorFixture.kind(WeakPointRegistry.HEAD_BEAM, 288, 11, 0, null, "move 17 3 once"));
        enemies.put(Integer.valueOf(LANTERN),
                    ActorFixture.kind(WeakPointRegistry.WEAK_POINT,
                                      "{\"explosionEnemy\": 17, \"hitSound\": 25, \"happy\": 200,"
                                      + " \"flashColours\": [0, 3327, 2030]}",
                                      "warn 7 4 once",
                                      "move 7 4 once"));
        enemies.put(Integer.valueOf(EXPLOSION), ActorFixture.kind(RISING, 32, 32, 0, null, "move 10 4 once"));
        final ActorSet set = new ActorSet(enemies, Map.of());
        final ActorFixture play = new ActorFixture(1, set);
        play.view(0, Scale.toMeters(300.0), 5.0);
        BossPart.get(play.getActors()).start(set, MAP_HEIGHT);
        return play;
    }

    /**
     * Place a record of the set at a point of the map.
     *
     * @param play The play.
     * @param enemy The enemy index.
     * @param x The x, pixels.
     * @param y The y, pixels from the top of the map.
     * @return The object.
     */
    private static long place(ActorFixture play, int enemy, int x, int y)
    {
        final ActorKind kind = play.getActors().getSet().getEnemy(enemy);
        final double left = Scale.toMeters(x);
        final double top = Scale.toMetersY(y, MAP_HEIGHT);
        final Placed placed = new Placed(enemy,
                                         enemy,
                                         kind.getType(),
                                         new PlacedArea(left, top - 1.0, 1.0, 1.0),
                                         0,
                                         0,
                                         Placed.LARGE_WINDOW,
                                         new int[0]);
        final long id = play.getActors().create(kind, placed, left, top, 0, false);
        play.getSimulation().getWorld().flush();
        return id;
    }

    /**
     * Place the hero, {@code heroX} and his feet.
     *
     * @param play The play.
     * @param heroX His {@code heroX}, pixels.
     * @param feet His feet, pixels from the top of the map.
     */
    private static void hero(ActorFixture play, int heroX, int feet)
    {
        play.hero(0, Scale.toMeters(heroX + 16.0), Scale.toMetersY(feet, MAP_HEIGHT));
    }

    /**
     * Test the start of the head: the 15 points of the neck at (record x + 44, record y + 22), 6 neck parts at its first
     * step at the points 11, 9, 7, 5, 3, 1; once per picture the points 1 to 11 become the mean of their neighbours,
     * the point 12 stays; its contact hurts and it cannot be hit outside an attack.
     */
    @Test
    void testNeck()
    {
        final ActorFixture play = play();
        hero(play, HEAD_X - 100, HEAD_Y + 30);
        final long id = place(play, HEAD, HEAD_X, HEAD_Y);
        final NeckHead head = play.behaviour(id, NeckHead.class);
        assertEquals(Actor.CHECKING | Actor.DAMAGING, play.getActors().get(id).getBits());
        play.step(1);
        assertEquals(6, play.count(PART), "six neck parts");
        assertEquals(6, head.getParts().length);
        play.step(1);
        assertEquals(HEAD_X + NeckHead.NECK_X, head.getPoint(12)[0], "the point 12 stays");
        assertEquals(HEAD_Y + NeckHead.NECK_Y, head.getPoint(12)[1]);
        assertEquals(NeckHead.mean(head.getPoint(0)[0], HEAD_X + NeckHead.NECK_X), head.getPoint(1)[0]);
        assertEquals(3, NeckHead.mean(3, 4), "rounded down");
        play.step(200);
        final int[] first = head.getPoint(1);
        final int[] last = head.getPoint(11);
        assertTrue(Math.abs(first[0] - head.getX()) < Math.abs(last[0] - head.getX()), "the neck follows the head");
    }

    /**
     * Test the beam: with the heading at 0 the counter of 100 starts the beam; the mouth opens 24 steps, the beam of
     * type 98 comes, with the sound 23 only once it is turned on, the state lasts 89 steps; the beam hurts from its
     * 24th to its 41st step and lasts 66 steps; the next counter is 50 + random 0 to 127.
     * 
     * @param sounds {@code true} to turn on the effects that the original never asks.
     */
    @ParameterizedTest
    @ValueSource(booleans =
    {
        false, true
    })
    void testBeam(boolean sounds)
    {
        final ActorFixture play = play();
        play.getActors().getSimulation().getEvents().setNewSounds(sounds);
        hero(play, HEAD_X - 100, HEAD_Y + 30);
        final long id = place(play, HEAD, HEAD_X, HEAD_Y);
        final NeckHead head = play.behaviour(id, NeckHead.class);
        play.step(NeckHead.BEAM_FIRST - 1);
        assertEquals(0, head.getHeading(), "h < 60: heading 0");
        assertEquals(NeckHead.WATCH, head.getState());
        play.step(1);
        assertEquals(NeckHead.BEAM, head.getState(), "100 steps");
        assertEquals(0, play.getActors().get(id).getAnimation().getIndex(), "the mouth closed");
        play.step(NeckHead.BEAM_OPEN - 1);
        assertEquals(1, play.getActors().get(id).getAnimation().getPart(), "the pictures of the beam");
        assertEquals(4, play.getActors().get(id).getAnimation().getIndex(), "the mouth opens, a picture every 5 steps");
        assertEquals(0, play.count(WeakPointRegistry.HEAD_BEAM));
        assertEquals(0, play.countEvents(EventKind.SOUND, NeckHead.SOUND_BEAM));
        play.step(1);
        assertEquals(sounds ? 1 : 0, play.countEvents(EventKind.SOUND, NeckHead.SOUND_BEAM));
        play.step(1);
        assertEquals(0, play.countEvents(EventKind.SOUND, NeckHead.SOUND_BEAM), "once");
        assertEquals(1, play.count(WeakPointRegistry.HEAD_BEAM), "24 steps of the open mouth");
        assertEquals(5, play.getActors().get(id).getAnimation().getIndex(), "the open mouth, kept during the beam");
        long beam = -1;
        for (int i = 0; i < play.getActors().getCount(); i++)
        {
            final long other = play.getActors().getOrdered(i);
            if (play.getActors().exists(other) && play.getActors().get(other).getType() == WeakPointRegistry.HEAD_BEAM)
            {
                beam = other;
            }
        }
        final HeadBeam behaviour = play.behaviour(beam, HeadBeam.class);
        while (behaviour.getSteps() < HeadBeam.HURT_FIRST - 1)
        {
            play.step(1);
        }
        assertEquals(0, play.getActors().get(beam).getBits());
        play.step(1);
        assertEquals(Actor.CHECKING | Actor.DAMAGING, play.getActors().get(beam).getBits(), "it hurts from step 24");
        play.step(HeadBeam.HURT_LAST - HeadBeam.HURT_FIRST + 1);
        assertEquals(0, play.getActors().get(beam).getBits(), "to step 41");
        assertEquals(NeckHead.BEAM, head.getState());
        play.step(NeckHead.BEAM_STEPS - HeadBeam.HURT_LAST - 1);
        assertEquals(NeckHead.WATCH, head.getState(), "89 steps");
        assertTrue(head.getBeamCounter() >= NeckHead.BEAM_NEXT && head.getBeamCounter() < NeckHead.BEAM_NEXT + 128);
        play.step(HeadBeam.STEPS - NeckHead.BEAM_STEPS + NeckHead.BEAM_OPEN + 2);
        assertEquals(0, play.count(WeakPointRegistry.HEAD_BEAM), "66 steps");

        assertEquals(116, HeadBeam.getX(500, 100), "the smaller");
        assertEquals(110, HeadBeam.getX(400, 300));
        assertEquals(116, HeadBeam.getX(250, 100), "unsigned: a head left of 290 gives screenX + 16");
    }

    /**
     * Test the reach of the beam for a view wider than the original (docs/remake/views.md, "Beam of the metal dragon"):
     * at {@code screenX + 16} it is drawn up to 2 columns left of the head, its picture alone when the head is near;
     * its box stays the one of its picture, 288 x 11 from its left, in every view.
     */
    @Test
    void testBeamReach()
    {
        final int screenX = 100;
        final int far = 900;
        assertEquals(far - 2 - (screenX + HeadBeam.SCREEN), HeadBeam.getReach(far, HeadBeam.getX(far, screenX)));
        assertEquals(HeadBeam.WIDTH, HeadBeam.getReach(400, HeadBeam.getX(400, 300)), "the head near");
        assertEquals(HeadBeam.WIDTH, HeadBeam.getReach(250, HeadBeam.getX(250, screenX)), "a head left of 290");
        final ActorBox box = ActorTypeFile.load(Game.createResources(), BEAM_TYPE).box();
        assertEquals(0.0, box.x());
        assertEquals(Scale.toMeters(HeadBeam.WIDTH), box.width(), "the box of its picture");
        assertEquals(Scale.toMeters(11), box.height());
    }

    /**
     * Test the heading of the watch: towards 48 when the hero is right of the head, 1 by step; the picture is
     * {@code heading >> 2}; the counter of the beam waits while the heading is not 0.
     */
    @Test
    void testHeading()
    {
        final ActorFixture play = play();
        hero(play, HEAD_X + 200, HEAD_Y + 30);
        final long id = place(play, HEAD, HEAD_X, HEAD_Y);
        final NeckHead head = play.behaviour(id, NeckHead.class);
        play.step(10);
        assertEquals(10, head.getHeading(), "1 by step");
        assertEquals(2, play.getActors().get(id).getAnimation().getPart(), "the picture heading >> 2");
        play.step(100);
        assertEquals(NeckHead.HEADING_RIGHT, head.getHeading());
        assertEquals(NeckHead.WATCH, head.getState(), "no beam while the heading is not 0");
    }

    /**
     * Test the attack: once the hero stands on the ground of the map the head goes to him by 3 pixels by step and can
     * be hit; a hit sends it back with effect 7, a flash of 20 and a pause of 150 steps.
     */
    @Test
    void testAttack()
    {
        final ActorFixture play = play();
        hero(play, HEAD_X - 100, HEAD_Y + 30);
        final long id = place(play, HEAD, HEAD_X, HEAD_Y);
        final NeckHead head = play.behaviour(id, NeckHead.class);
        play.step(10);
        DragonFight.get(play.getActors()).setGrounded(0);
        play.step(1);
        assertEquals(NeckHead.ATTACK, head.getState());
        assertTrue(play.getActors().get(id).has(Actor.HITABLE), "it can be hit in its attack");
        final int x = head.getX();
        play.step(1);
        assertEquals(x - NeckHead.SPEED_ATTACK, head.getX(), "3 pixels by step");
        play.takeEvents();
        play.getActors().get(id).strike(10, Actor.RIGHT);
        play.step(2);
        assertEquals(NeckHead.WATCH, head.getState(), "sent back");
        assertFalse(play.getActors().get(id).has(Actor.HITABLE));
        assertEquals(1, play.countEvents(EventKind.SOUND, 7));
        assertTrue(head.getPause() > NeckHead.PAUSE - 3, "a pause of 150 steps");
    }

    /**
     * Strike the lantern, as the sword would, and wait for the end of its flash.
     *
     * @param play The play.
     * @param id The lantern.
     */
    private static void strike(ActorFixture play, long id)
    {
        assertTrue(play.getActors().get(id).strike(1, Actor.RIGHT), "it can be hit");
        play.step(2);
    }

    /**
     * Test the boss beaten by four scripted hits on the lantern: each hit gives effect 25, an earthquake and a flash of
     * 20 pictures; the first three a retreat of 106 steps at -4 pixels by picture without ground, then {@code forceX}
     * 0; the fourth the victory with its pose of 200 steps, the head and the neck explode in the next step and the last
     * explosions come every 4 steps.
     */
    @Test
    void testBeaten()
    {
        final ActorFixture play = play();
        hero(play, HEAD_X - 100, HEAD_Y + 30);
        final long head = place(play, HEAD, HEAD_X, HEAD_Y);
        final long lantern = place(play, LANTERN, 512, 192);
        play.step(2);
        final WeakPoint weak = play.behaviour(lantern, WeakPoint.class);
        final DragonFight fight = DragonFight.get(play.getActors());
        assertEquals(WeakPoint.HIT_POINTS, weak.getHitPoints());
        assertEquals(0, play.getActors().get(lantern).getBits() & Actor.DAMAGING, "its contact does not hurt");
        for (int hit = 1; hit < WeakPoint.HIT_POINTS; hit++)
        {
            play.takeEvents();
            strike(play, lantern);
            assertEquals(WeakPoint.HIT_POINTS - hit, BossPart.get(play.getActors()).getKept(), "the hits kept");
            assertEquals(1, play.countEvents(EventKind.SOUND, 25));
            assertTrue(BossPart.get(play.getActors()).takeEarthquake());
            assertEquals(WeakPoint.RETREAT, fight.getForceX(), "-4 by picture");
            assertTrue(fight.isNoGround());
            assertFalse(play.getActors().get(lantern).has(Actor.HITABLE), "no hit while it flashes");
            int steps = 0;
            while (fight.isNoGround() && steps < 200)
            {
                play.step(1);
                steps++;
            }
            assertTrue(steps >= WeakPoint.RETREAT_STEPS - 3 && steps <= WeakPoint.RETREAT_STEPS, "106 steps");
            assertEquals(0, fight.getForceX(), "then 0");
            assertTrue(play.getActors().get(lantern).has(Actor.HITABLE), "the flash of 20 pictures is over");
        }
        assertFalse(BossPart.get(play.getActors()).isVictory());
        strike(play, lantern);
        assertTrue(BossPart.get(play.getActors()).isVictory(), "the fourth hit");
        assertEquals(WeakPoint.HAPPY, BossPart.get(play.getActors()).getHappy(), "a pose of 200 steps");
        assertFalse(play.getActors().exists(head), "the head exploded");
        assertEquals(0, play.count(PART), "and the neck");
        play.step(WeakPoint.FAST * 3);
        assertTrue(play.count(RISING) >= 2, "the last explosions every 4 steps");
    }

    /**
     * Test the colours of the flash in the type file of the game: the entries 0 to 15 of the spec.
     */
    @Test
    void testFlashColoursOfTheGame()
    {
        final ActorTypeFile file = ActorTypeFile.load(Game.createResources(), LANTERN_TYPE);
        final JsonArray colours = new Configuration(file.values().asObject()).getArray(WeakPoint.FLASH_COLOURS, null);
        assertEquals(FLASH_COLOURS.length, colours.size());
        for (int i = 0; i < FLASH_COLOURS.length; i++)
        {
            assertEquals(FLASH_COLOURS[i], colours.get(i).asInt(), "colour " + i);
        }
    }

    /**
     * Test the flash of the scenery ("101 Laterne", 5): the counter of 20 loses 1 in the first step of each frame of two
     * steps, and the colours are those of the flash while it is odd: 10 times 2 steps on, 2 steps off between them,
     * from the first frame after the hit, then those of the stage. A lantern removed in the middle gives them back.
     */
    @Test
    void testFlash()
    {
        final ActorFixture play = play();
        hero(play, HEAD_X - 100, HEAD_Y + 30);
        final long lantern = place(play, LANTERN, 512, 192);
        play.step(2);
        final Actors actors = play.getActors();
        final DragonFight fight = DragonFight.get(actors);
        assertEquals(0, fight.getFlashColours(actors).length, "the colours of the stage before the hit");
        assertTrue(actors.get(lantern).strike(1, Actor.RIGHT));
        while (actors.get(lantern).getFlashSteps() == 0)
        {
            play.step(1);
        }
        assertEquals(WeakPoint.FLASH, actors.get(lantern).getFlashSteps());
        assertEquals(0, fight.getFlashColours(actors).length, "not in the step of the hit");
        while (!fight.isFlashColors())
        {
            play.step(1);
        }
        for (int step = 0; step < 2 * WeakPoint.FLASH; step++)
        {
            final int[] shown = step % 4 < 2 ? new int[]
            {
                0x000, 0xCFF, 0x7EE
            } : new int[0];
            assertArrayEquals(shown, fight.getFlashColours(actors), "step " + step);
            play.step(1);
        }
        assertEquals(0, actors.get(lantern).getFlashSteps(), "the end of the flash");
        play.step(1);
        assertEquals(0, fight.getFlashColours(actors).length, "the colours of the stage after it");
        assertTrue(actors.get(lantern).strike(1, Actor.RIGHT), "it can be hit again");
        while (!fight.isFlashColors())
        {
            play.step(1);
        }
        actors.erase(lantern);
        play.getSimulation().getWorld().flush();
        assertEquals(0, fight.getFlashColours(actors).length, "a lantern removed writes none");
    }

    /**
     * Test the guard of the lantern: with the feet of the hero on the line 208 and on a rope it plays "warn" and cannot
     * be hit.
     */
    @Test
    void testGuard()
    {
        final ActorFixture play = play();
        final long lantern = place(play, LANTERN, 512, 192);
        final WeakPoint weak = play.behaviour(lantern, WeakPoint.class);
        hero(play, 500, WeakPoint.HANG_LINE);
        DragonFight.get(play.getActors()).setOnRope(0);
        play.step(1);
        assertTrue(weak.isGuarded());
        assertEquals("warn", play.getActors().get(lantern).getAnimation().getChunk());
        assertFalse(play.getActors().get(lantern).has(Actor.HITABLE));
        hero(play, 500, WeakPoint.HANG_LINE - 1);
        play.step(1);
        assertFalse(weak.isGuarded(), "exactly on the line only");
        assertTrue(play.getActors().get(lantern).has(Actor.HITABLE));
    }

    /**
     * Test the line of the attack ("89 DracheHead": {@code iy = heroY - 30}): with the feet of the hero 30 pixels under
     * the point 0 of the neck, the head stays on its line within its wander of 16 pixels ({@code value >> 2}, -64 to
     * 63) while it goes to him.
     */
    @Test
    void testAttackLineFromTheFeet()
    {
        final ActorFixture play = play();
        final int line = HEAD_Y;
        hero(play, HEAD_X - 220, line + 30);
        final long id = place(play, HEAD, HEAD_X, HEAD_Y);
        final NeckHead head = play.behaviour(id, NeckHead.class);
        play.step(1);
        DragonFight.get(play.getActors()).setGrounded(0);
        int steps = 0;
        while (steps < 60)
        {
            play.step(1);
            steps++;
            final int y = DragonFight.get(play.getActors()).getHeadY();
            assertEquals(line, y, 17.0, "step " + steps);
        }
        assertEquals(NeckHead.ATTACK, head.getState());
    }
}
