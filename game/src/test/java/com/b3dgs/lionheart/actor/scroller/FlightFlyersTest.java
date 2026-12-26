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
package com.b3dgs.lionheart.actor.scroller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorGround;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.ShotField;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test the flyers of 6_1 (docs/reference/specs/objects-castle-flight.md, "Hit rules" C, "90 FlyShadow" to "97
 * MagicFire"): their speeds are relative to the screen, which scrolls by 0.5 pixel by step (1 by picture of two steps).
 */
final class FlightFlyersTest
{
    /** Tolerance of the positions, pixels. */
    private static final double EPSILON = 1.0E-6;
    /** Forced scrolling of the flight, 16.16: 0.5 pixel by step. */
    private static final int FORCE = 0x8000;
    /** Strength of a fire ball of the dragon. */
    private static final int BALL = MountFireBall.STRENGTH;
    /** Enemy index of the shots of type 19. */
    private static final int SHOT_ENEMY = 19;
    /** Enemy index of the magic fires. */
    private static final int FIRE_ENEMY = 17;
    /** Enemy index of the delayed explosions. */
    private static final int EXPLOSION_ENEMY = 18;

    /**
     * Make a play with kinds by enemy index, the flight scrolling.
     *
     * @param kinds The enemy index then the kind, in turn.
     * @return The play.
     */
    private static ActorFixture play(Object... kinds)
    {
        final Map<Integer, ActorKind> enemies = new HashMap<>();
        for (int i = 0; i < kinds.length; i += 2)
        {
            enemies.put((Integer) kinds[i], (ActorKind) kinds[i + 1]);
        }
        final ActorFixture play = new ActorFixture(1, new ActorSet(enemies, Map.of()));
        ShotField.get(play.getActors()).setForceX(FORCE);
        return play;
    }

    /**
     * Create a placed actor with hit points, alive at once.
     *
     * @param play The play.
     * @param kind The kind.
     * @param hits The hit points.
     * @param x The left, meters.
     * @param top The top, meters.
     * @param params The parameters.
     * @return The object.
     */
    private static long place(ActorFixture play, ActorKind kind, int hits, double x, double top, int... params)
    {
        final Placed placed = new Placed(3,
                                         kind.getType(),
                                         kind.getType(),
                                         new PlacedArea(x, top - 1.0, 1.0, 1.0),
                                         0,
                                         0,
                                         0,
                                         params);
        final long id = play.getActors().create(kind, placed, x, top, 0, false);
        play.getSimulation().getWorld().flush();
        play.getActors().get(id).setHitPoints(hits);
        return id;
    }

    /**
     * Get the move of a step, pixels.
     *
     * @param play The play.
     * @param place The place.
     * @return The move x, pixels, to the right.
     */
    private static double moveX(ActorFixture play, Transformable place)
    {
        final double x = place.getX();
        play.step(1);
        return Scale.toPixels(place.getX() - x);
    }

    /**
     * Hit an object with a fire ball, then run steps until it can be hit again or is gone.
     *
     * @param play The play.
     * @param id The object.
     * @param type Its type.
     * @return The steps until it can be hit again, -1 if it is gone.
     */
    private static int hit(ActorFixture play, long id, int type)
    {
        play.getActors().get(id).strike(BALL, Actor.RIGHT);
        play.step(1);
        int steps = 0;
        while (play.count(type) > 0 && !play.getActors().get(id).has(Actor.HITABLE) && steps < 100)
        {
            play.step(1);
            steps++;
        }
        return play.count(type) == 0 ? -1 : steps;
    }

    /**
     * Test the picture of a fire ball of the dragon ("86 FireBall": animation part 1, 2 or 3 for straight, up, down),
     * regression of the owner play of 6-1: the parts of the specs count from 1, those of the animation from 0, so the
     * straight fire ball showed the picture going up, the one going up the picture going down and the one going down
     * none.
     */
    @Test
    void testFireBallPicture()
    {
        final ActorKind kind = ActorFixture.kind(ScrollerRegistry.MOUNT_FIRE_BALL,
                                                 null,
                                                 "move 1 1 loop",
                                                 "move-2 2 2 loop",
                                                 "move-3 3 3 loop");
        final ActorFixture play = play(Integer.valueOf(ScrollerRegistry.MOUNT_FIRE_BALL), kind);
        final String[] names =
        {
            "move", "move-2", "move-3"
        };
        for (int part = 1; part <= names.length; part++)
        {
            final long id = place(play, kind, 0, 5.0, 10.0, 0, 0, part);
            assertEquals(part - 1, play.getActors().get(id).getAnimation().getPart());
            assertEquals(names[part - 1], play.getActors().get(id).getAnimation().getName(), "part " + part);
        }
    }

    /**
     * Test the wave flyer ("90 FlyShadow"): 2 pixels to the left of the screen, drawn 0 to 128 pixels under its record,
     * a wave of 128 steps from the angle 128; 10 hit points, one fire ball kills it.
     */
    @Test
    void testWaveFlyer()
    {
        final ActorKind kind = ActorFixture.kind(ScrollerRegistry.WAVE_FLYER, null, "move 1 1 loop");
        final ActorFixture play = play(Integer.valueOf(ScrollerRegistry.WAVE_FLYER), kind);
        final long id = place(play, kind, 10, 15.0, 10.0);
        final WaveFlyer flyer = play.behaviour(id, WaveFlyer.class);
        assertEquals(128, WaveFlyer.drop(WaveFlyer.ANGLE_START), "angle 128: the lowest");
        assertEquals(0, WaveFlyer.drop(WaveFlyer.ANGLE_START + 256), "angle 384: on its record");
        assertEquals(-1.5, moveX(play, play.getActors().getTransformable(id)), EPSILON, "2 left, 0.5 of the screen");
        final int drop = flyer.getDrop();
        play.step(128);
        assertEquals(drop, flyer.getDrop(), "a wave of 128 steps");
        assertEquals(-1, hit(play, id, ScrollerRegistry.WAVE_FLYER), "10 hit points: one fire ball");
    }

    /**
     * Test hit rule C: the hit points less the strength, an explosion below 0 only, a flash of 7 pictures (9 for 94
     * and 95) counted in the first step of each picture, without hit; 4 fire balls for 115, 5 for 150.
     */
    @Test
    void testRuleC()
    {
        final ActorKind kind = ActorFixture.kind(ScrollerRegistry.WAVE_FLYER, null, "move 1 1 loop");
        final ActorFixture play = play(Integer.valueOf(ScrollerRegistry.WAVE_FLYER), kind);
        final long zero = place(play, kind, BALL, 5.0, 10.0);
        final int flash = hit(play, zero, ScrollerRegistry.WAVE_FLYER);
        assertTrue(flash >= FlashHits.FLASH * 2 - 2 && flash <= FlashHits.FLASH * 2, "7 pictures of 2 steps");
        assertEquals(0, play.getActors().get(zero).getHitPoints(), "exactly 0: it lives");
        assertEquals(-1, hit(play, zero, ScrollerRegistry.WAVE_FLYER), "below 0: it explodes");

        final ActorKind mine = ActorFixture.kind(ScrollerRegistry.DRIFTING_MINE,
                                                 "{\"explosionEnemy\": 18}",
                                                 "move 1 1 loop",
                                                 "move-2 1 1 once");
        final ActorFixture mines = play(Integer.valueOf(ScrollerRegistry.DRIFTING_MINE), mine);
        final long hard = place(mines, mine, 115, 15.0, 3.0);
        final int longFlash = hit(mines, hard, ScrollerRegistry.DRIFTING_MINE);
        assertTrue(longFlash >= FlashHits.FLASH_LONG * 2 - 2 && longFlash <= FlashHits.FLASH_LONG * 2, "9 pictures");
        hit(mines, hard, ScrollerRegistry.DRIFTING_MINE);
        hit(mines, hard, ScrollerRegistry.DRIFTING_MINE);
        assertEquals(10, mines.getActors().get(hard).getHitPoints());
        assertEquals(-1, hit(mines, hard, ScrollerRegistry.DRIFTING_MINE), "115: four fire balls");

        final long strong = place(play, kind, 150, 5.0, 10.0);
        for (int i = 0; i < 4; i++)
        {
            assertTrue(hit(play, strong, ScrollerRegistry.WAVE_FLYER) >= 0);
        }
        assertEquals(-1, hit(play, strong, ScrollerRegistry.WAVE_FLYER), "150: five fire balls");
    }

    /**
     * Test a fire ball of sword 4 on a flashing enemy (requirement B9: in the original it heals it): refused at each
     * step of the flash, the hit points unchanged, and the flash not longer.
     */
    @Test
    void testFlashNotHealed()
    {
        final ActorKind kind = ActorFixture.kind(ScrollerRegistry.WAVE_FLYER, null, "move 1 1 loop");
        final ActorFixture play = play(Integer.valueOf(ScrollerRegistry.WAVE_FLYER), kind);
        final int alone = hit(play, place(play, kind, 150, 5.0, 10.0), ScrollerRegistry.WAVE_FLYER);
        final long id = place(play, kind, 150, 5.0, 10.0);
        final Actor actor = play.getActors().get(id);
        assertTrue(actor.strike(BALL, Actor.RIGHT));
        play.step(1);
        assertEquals(150 - BALL, actor.getHitPoints());
        int steps = 0;
        while (!actor.has(Actor.HITABLE) && steps < 100)
        {
            assertTrue(actor.getFlashSteps() > 0);
            assertFalse(actor.strike(BALL, Actor.RIGHT), "refused while it flashes");
            play.step(1);
            assertEquals(150 - BALL, actor.getHitPoints(), "neither hurt nor healed");
            steps++;
        }
        assertEquals(alone, steps, 2.0, "the flash of one hit");
        assertTrue(actor.strike(BALL, Actor.RIGHT), "the next hit after the flash");
        play.step(1);
        assertEquals(150 - 2 * BALL, actor.getHitPoints());
    }

    /**
     * Test the magic caster ("91 ShadowBoss"): it flies at 2 pixels by step to (heroX, heroY - 120) for
     * {@code dist >> 1} steps, rests 29 steps, casts five magic fires 25 steps after the start of its spell with sound
     * 58, chooses the next place 40 steps after it; after three spells it flees 2 to the left.
     */
    @Test
    void testMagicCaster()
    {
        final ActorKind kind = ActorFixture.kind(ScrollerRegistry.MAGIC_CASTER,
                                                 "{\"fireEnemy\": 17, \"fireSound\": 58}",
                                                 "move 1 1 loop",
                                                 "atck 10 4 once");
        final ActorKind fire = ActorFixture.kind(ScrollerRegistry.MAGIC_FIRE, null, "move 1 1 loop");
        final ActorFixture play = play(Integer.valueOf(ScrollerRegistry.MAGIC_CASTER),
                                       kind,
                                       Integer.valueOf(FIRE_ENEMY),
                                       fire);
        // heroX is the middle less 16 pixels: 80; his feet at the line 48; the place 0 at (80, -72).
        play.hero(0, 6.0, -3.0);
        // The caster at (80, -112): 40 pixels above its place, 20 steps of 2 pixels.
        final long id = place(play, kind, 150, 5.0, 7.0);
        final MagicCaster caster = play.behaviour(id, MagicCaster.class);
        final Transformable place = play.getActors().getTransformable(id);
        final double y = place.getY();
        play.step(20);
        assertEquals(-40.0, Scale.toPixels(place.getY() - y), EPSILON, "40 pixels down");
        assertEquals(MagicCaster.MOVE, caster.getMode());
        play.step(MagicCaster.REST);
        assertEquals(MagicCaster.MOVE, caster.getMode(), "29 steps of rest");
        play.step(1);
        assertEquals(MagicCaster.CAST_MODE, caster.getMode());
        play.takeEvents();
        play.step(MagicCaster.CAST - 1);
        assertEquals(0, play.count(ScrollerRegistry.MAGIC_FIRE));
        play.step(1);
        assertEquals(5, play.count(ScrollerRegistry.MAGIC_FIRE), "five magic fires 25 steps after the start");
        assertEquals(1, play.countEvents(EventKind.SOUND, 58));
        play.step(MagicCaster.SPELL - MagicCaster.CAST - 1);
        assertEquals(1, caster.getPlace());
        play.step(1);
        assertEquals(2, caster.getPlace(), "the next place 40 steps after the start of the spell");
        int steps = 0;
        while (caster.getMode() != MagicCaster.FLEE_MODE && steps < 2000)
        {
            play.step(1);
            steps++;
        }
        assertEquals(MagicCaster.FLEE_MODE, caster.getMode(), "it flees after three spells");
        assertEquals(-1.5, moveX(play, place), EPSILON, "2 to the left of the screen");
    }

    /**
     * Test the magic fire ("97 MagicFire"): its speed in 1/16 relative to the screen; removed once x + 32 is left of
     * the screen; it hurts and cannot be hit.
     */
    @Test
    void testMagicFire()
    {
        final ActorKind kind = ActorFixture.kind(ScrollerRegistry.MAGIC_FIRE, null, "move 1 1 loop");
        final ActorFixture play = play(Integer.valueOf(ScrollerRegistry.MAGIC_FIRE), kind);
        final long id = place(play, kind, 0, 5.0, 10.0, -28, 48);
        assertEquals(Actor.CHECKING | Actor.DAMAGING, play.getActors().get(id).getBits());
        final Transformable place = play.getActors().getTransformable(id);
        final double y = place.getY();
        assertEquals(-1.25, moveX(play, place), EPSILON, "-1.75 and 0.5 of the screen");
        assertEquals(-3.0, Scale.toPixels(place.getY() - y), EPSILON, "3 down");
        play.getActors().getGround().setScreenX(place.getX() + Scale.toMeters(33.0));
        play.step(1);
        assertEquals(0, play.count(ScrollerRegistry.MAGIC_FIRE));
    }

    /**
     * Test the fire spitter ("92 FeuerKotzer1"): 2 to the left of the screen until {@code x <= screenX + 240}, then a
     * shot at once and one every p1 + 1 steps, p2 shots, leaving p1 + 1 steps after the last; the bob is +-32 pixels.
     */
    @Test
    void testFireSpitter()
    {
        final ActorKind kind = ActorFixture.kind(ScrollerRegistry.FIRE_SPITTER,
                                                 "{\"shotEnemy\": 19, \"shotSound\": 60}",
                                                 "move 1 1 loop");
        final ActorKind shot = ActorFixture.kind(SHOT_ENEMY, null, "move 1 1 loop");
        final ActorFixture play = play(Integer.valueOf(ScrollerRegistry.FIRE_SPITTER),
                                       kind,
                                       Integer.valueOf(SHOT_ENEMY),
                                       shot);
        final long id = place(play, kind, 150, 16.0, 6.0, 9, 3, 32);
        final FireSpitter spitter = play.behaviour(id, FireSpitter.class);
        final Transformable place = play.getActors().getTransformable(id);
        assertEquals(-1.5, moveX(play, place), EPSILON);
        int steps = 0;
        while (spitter.getPhase() == FireSpitter.ARRIVE && steps < 100)
        {
            play.step(1);
            steps++;
        }
        assertEquals(240, (int) Math.floor(Scale.toPixels(place.getX()) + EPSILON), "16 pixels: 11 steps");
        assertEquals(1, spitter.getShots(), "a shot at once");
        play.step(9);
        assertEquals(1, spitter.getShots());
        play.step(1);
        assertEquals(2, spitter.getShots(), "p1 + 1 steps later");
        play.step(10);
        assertEquals(3, spitter.getShots());
        play.step(9);
        assertEquals(FireSpitter.SHOOT, spitter.getPhase());
        play.step(1);
        assertEquals(FireSpitter.LEAVE, spitter.getPhase(), "p1 + 1 steps after the last shot");
        assertEquals(3, play.count(SHOT_ENEMY));
        int least = 0;
        int most = 0;
        final FireSpitter bobbing = play.behaviour(place(play, kind, 150, 5.0, 6.0, 1000, 1, 32), FireSpitter.class);
        for (int i = 0; i < 128; i++)
        {
            play.step(1);
            least = Math.min(least, bobbing.getBob());
            most = Math.max(most, bobbing.getBob());
        }
        assertEquals(-32, least);
        assertEquals(32, most);
    }

    /**
     * Test the turning spitter ("93 FeuerKotzer2"): it looks to the right; its first place, (30, 20) on the screen, is
     * behind it: a turn of 20 steps first, then its flight; it rests, turns to the hero behind it and shoots three
     * times, at 10, 30 and 50 steps, then chooses its next place 60 steps after the start of its attack.
     */
    @Test
    void testTurningFireSpitter()
    {
        final ActorKind kind = ActorFixture.kind(ScrollerRegistry.TURNING_FIRE_SPITTER,
                                                 "{\"shotEnemy\": 19, \"shotSound\": 60}",
                                                 "move 1 1 loop",
                                                 "move-2 1 1 loop",
                                                 "turn 5 4 once",
                                                 "turn-2 5 4 once");
        final ActorKind shot = ActorFixture.kind(SHOT_ENEMY, null, "move 1 1 loop");
        final ActorFixture play = play(Integer.valueOf(ScrollerRegistry.TURNING_FIRE_SPITTER),
                                       kind,
                                       Integer.valueOf(SHOT_ENEMY),
                                       shot);
        Flight.get(play.getActors()).getRider(0).setScreenTop(13.0);
        play.hero(0, -20.0, -20.0);
        final long id = place(play, kind, 150, 12.0, 10.0);
        final TurningFireSpitter spitter = play.behaviour(id, TurningFireSpitter.class);
        assertTrue(spitter.isRight(), "it looks to the right at the start");
        play.step(1);
        assertEquals(TurningFireSpitter.TURN_MODE, spitter.getMode(), "the place is behind it");
        assertFalse(spitter.isRight());
        play.step(TurningFireSpitter.TURN - 1);
        assertEquals(TurningFireSpitter.MOVE, spitter.getMode(), "20 steps of turn");
        int steps = 0;
        while (spitter.getMode() == TurningFireSpitter.MOVE && steps < 500)
        {
            play.step(1);
            steps++;
        }
        assertEquals(TurningFireSpitter.ATTACK_MODE, spitter.getMode(), "the hero is not behind it");
        play.step(TurningFireSpitter.SHOT_3);
        assertEquals(3, play.count(SHOT_ENEMY), "three shots");
        play.step(TurningFireSpitter.ATTACK - TurningFireSpitter.SHOT_3);
        assertEquals(2, spitter.getPlace(), "the next place");
    }

    /**
     * Test the crossing flyer ("94 QuerDurch"): placed at {@code screenX - 64} at its first step, 2 to the right of
     * the screen until inside, 49 steps of rest, then sound 59 and 4 to the right of the screen.
     */
    @Test
    void testCrossingFlyer()
    {
        final ActorKind kind = ActorFixture.kind(ScrollerRegistry.CROSSING_FLYER,
                                                 "{\"chargeSound\": 59}",
                                                 "move 2 1 loop");
        final ActorFixture play = play(Integer.valueOf(ScrollerRegistry.CROSSING_FLYER), kind);
        play.getActors().getGround().setScreenX(Scale.toMeters(64.0));
        final long id = place(play, kind, 10, 15.0, 10.0);
        final CrossingFlyer flyer = play.behaviour(id, CrossingFlyer.class);
        final Transformable place = play.getActors().getTransformable(id);
        play.step(1);
        assertEquals(2.5, Scale.toPixels(place.getX()), EPSILON, "screenX - 64, then 2 and 0.5");
        play.step(32);
        assertEquals(CrossingFlyer.REST_PHASE, flyer.getPhase(), "inside: it rests");
        assertEquals(0, play.getActors().get(id).getAnimation().getFrame(), "no animation while it enters");
        play.takeEvents();
        play.step(CrossingFlyer.REST);
        assertEquals(CrossingFlyer.CHARGE_PHASE, flyer.getPhase(), "49 steps of rest");
        assertEquals(4.5, moveX(play, place), EPSILON, "4 to the right of the screen");
        assertEquals(1, play.countEvents(EventKind.SOUND, 59));
    }

    /**
     * Test the drifting mine ("95 FlyingMine"): it stands still in the map, bobs by +-4 pixels; lit by the hero within
     * 70 pixels in the second step of a picture, its fuse of 20 burns out 21 steps later in five delayed explosions,
     * their delays 1, 8, 16, 24 and 32.
     */
    @Test
    void testDriftingMine()
    {
        final ActorKind kind = ActorFixture.kind(ScrollerRegistry.DRIFTING_MINE,
                                                 "{\"explosionEnemy\": 18}",
                                                 "move 1 1 loop",
                                                 "move-2 1 1 once");
        final ActorKind explosion = ActorFixture.kind(ScrollerRegistry.DELAYED_EXPLOSION, null, "move 8 4 once");
        final ActorFixture play = play(Integer.valueOf(ScrollerRegistry.DRIFTING_MINE),
                                       kind,
                                       Integer.valueOf(EXPLOSION_ENEMY),
                                       explosion);
        final long id = place(play, kind, 115, 10.0, 8.0);
        final DriftingMine mine = play.behaviour(id, DriftingMine.class);
        final Transformable place = play.getActors().getTransformable(id);
        assertEquals(0.0, moveX(play, place), EPSILON, "still in the map");
        play.step(4);
        assertFalse(mine.isLit(), "the hero is far");
        // The mine at (160, -128): heroX 160 and heroY - 22 = -128.
        play.hero(0, 11.0, 6.625);
        play.step(2);
        assertTrue(mine.isLit());
        assertEquals(1, play.getActors().get(id).getAnimation().getPart(), "its last picture");
        int steps = 0;
        while (play.count(ScrollerRegistry.DRIFTING_MINE) > 0 && steps < 100)
        {
            play.step(1);
            steps++;
        }
        assertTrue(steps >= 19 && steps <= 21, () -> "the fuse of 20: " + play.count(ScrollerRegistry.DRIFTING_MINE));
        play.step(1);
        assertEquals(5, play.count(ScrollerRegistry.DELAYED_EXPLOSION), "five explosions");
    }

    /**
     * Test the delayed explosion ("96 BadExplo"): it hurts at once, waits its delay, then sound 12 and its animation,
     * removed at its end.
     */
    @Test
    void testDelayedExplosion()
    {
        final ActorKind kind = ActorFixture.kind(ScrollerRegistry.DELAYED_EXPLOSION, null, "move 8 4 once");
        final ActorFixture play = play(Integer.valueOf(ScrollerRegistry.DELAYED_EXPLOSION), kind);
        final long id = place(play, kind, 0, 5.0, 10.0, 8);
        assertEquals(Actor.CHECKING | Actor.DAMAGING, play.getActors().get(id).getBits(), "it hurts at once");
        play.step(7);
        assertEquals(0, play.countEvents(EventKind.SOUND, 12));
        assertEquals(0, play.getActors().get(id).getAnimation().getFrame(), "it waits");
        play.step(1);
        assertEquals(1, play.countEvents(EventKind.SOUND, 12), "the sound at the end of its delay");
        int steps = 0;
        while (play.count(ScrollerRegistry.DELAYED_EXPLOSION) > 0 && steps < 100)
        {
            play.step(1);
            steps++;
        }
        final int played = steps;
        assertTrue(played >= 31 && played <= 33, () -> "removed at the end of its animation: " + played);
    }

    /**
     * Test the distance that lights the drifting mine ("95 FlyingMine", 2: {@code |heroX - x| + |heroY - 22 - y| <=
     * 70}): the feet of the hero 92 pixels under it light it, 93 do not.
     */
    @Test
    void testDriftingMineLitFromTheFeet()
    {
        for (final int under : new int[] { 92, 93 })
        {
            final ActorKind kind = ActorFixture.kind(ScrollerRegistry.DRIFTING_MINE,
                                                     "{\"explosionEnemy\": 18}",
                                                     "move 1 1 loop",
                                                     "move-2 1 1 once");
            final ActorFixture play = play(Integer.valueOf(ScrollerRegistry.DRIFTING_MINE), kind);
            final long id = place(play, kind, 115, 10.0, 8.0);
            play.hero(0, 11.0, 8.0 - Scale.toMeters(under));
            play.step(2);
            assertEquals(under == 92, play.behaviour(id, DriftingMine.class).isLit(), under + " pixels");
        }
    }

    /**
     * Test the shots of the turning fire spitter ("93 FeuerKotzer2", "Attack"): from (x, y + 24) towards
     * ({@code heroX}, {@code heroY - 22}), so level for a hero whose feet are 46 pixels under its top.
     */
    @Test
    void testTurningFireSpitterAimsAtTheFeet()
    {
        final ActorKind kind = ActorFixture.kind(ScrollerRegistry.TURNING_FIRE_SPITTER,
                                                 "{\"shotEnemy\": 19, \"shotSound\": 60}",
                                                 "move 1 1 loop",
                                                 "move-2 1 1 loop",
                                                 "turn 5 4 once",
                                                 "turn-2 5 4 once");
        final ActorKind shot = ActorFixture.kind(SHOT_ENEMY, null, "move 1 1 loop");
        final ActorFixture play = play(Integer.valueOf(ScrollerRegistry.TURNING_FIRE_SPITTER),
                                       kind,
                                       Integer.valueOf(SHOT_ENEMY),
                                       shot);
        Flight.get(play.getActors()).getRider(0).setScreenTop(13.0);
        final long id = place(play, kind, 150, 12.0, 10.0);
        final Transformable self = play.getActors().getTransformable(id);
        int steps = 0;
        while (play.count(SHOT_ENEMY) == 0 && steps < 1000)
        {
            play.hero(0, self.getX() - 5.0, self.getY() - Scale.toMeters(46.0));
            play.step(1);
            steps++;
        }
        assertEquals(1, play.count(SHOT_ENEMY));
        for (int i = 0; i < play.getActors().getCount(); i++)
        {
            final long other = play.getActors().getOrdered(i);
            if (play.getActors().get(other).getType() == SHOT_ENEMY)
            {
                final Placed placed = play.getActors().get(other).getRecord();
                assertEquals(0, placed.getParam(3), "the high word of its speed y");
                assertEquals(0, placed.getParam(4), "level");
                assertNotEquals(0, placed.getParam(1), "to the hero");
            }
        }
    }

    /**
     * Test the objects tied to the screen of the original by the window of the logic (docs/remake/views.md, "Decisions",
     * 3), here a window that shows 78 columns left of the picture of the original and 68 right of it, the margin 20:
     * the crossing flyer starts 64 pixels left of the window, the magic fire is removed 32 pixels left of it, the
     * fire ball of the dragon beyond its right, whatever the view drawn.
     */
    @Test
    void testWindowEdges()
    {
        final ActorKind fire = ActorFixture.kind(ScrollerRegistry.MAGIC_FIRE, null, "move 1 1 loop");
        final ActorKind crossing = ActorFixture.kind(ScrollerRegistry.CROSSING_FLYER,
                                                     "{\"chargeSound\": 59}",
                                                     "move 2 1 loop");
        final ActorKind ball = ActorFixture.kind(ScrollerRegistry.MOUNT_FIRE_BALL, null, "move 1 1 loop");
        final ActorFixture play = play(Integer.valueOf(ScrollerRegistry.MAGIC_FIRE),
                                       fire,
                                       Integer.valueOf(ScrollerRegistry.CROSSING_FLYER),
                                       crossing,
                                       Integer.valueOf(ScrollerRegistry.MOUNT_FIRE_BALL),
                                       ball);
        play.window(0, 0.0, 0.0, 1024, 240);
        final ActorGround ground = play.getActors().getGround();
        final int screenX = 400;
        final int left = screenX + 20 - 78;
        ground.setScreenX(Scale.toMeters(screenX));
        ground.setWindow(Scale.toMeters(left), Scale.toMeters(left + 426.0), Scale.toMeters(20.0));
        assertEquals(screenX - 78, Scale.toPixels(ground.getScreenLeft()), EPSILON);
        assertEquals(screenX + 68, Scale.toPixels(ground.getScreenRight()), EPSILON);

        final long flyer = place(play, crossing, 10, 30.0, 10.0);
        final long kept = place(play, fire, 0, Scale.toMeters(screenX - 40.0), 10.0, 0, 0);
        final long gone = place(play, fire, 0, Scale.toMeters(screenX - 78 - 33.0), 10.0, 0, 0);
        final long shot = place(play, ball, 0, Scale.toMeters(left + 426.0 - 2.0), 10.0, 0, 0, 1);
        play.step(1);
        assertEquals(screenX - 78 - 64 + 2.5,
                     Scale.toPixels(play.getActors().getTransformable(flyer).getX()),
                     EPSILON,
                     "64 left of the window, then 2 and 0.5");
        assertTrue(play.getSimulation().getWorld().isAlive(kept), "left of screenX, inside the window");
        assertFalse(play.getSimulation().getWorld().isAlive(gone), "32 pixels left of the window");
        assertTrue(play.getSimulation().getWorld().isAlive(shot), "beyond screenX + 280, inside the window");
        play.step(1);
        assertFalse(play.getSimulation().getWorld().isAlive(shot), "beyond the right of the window");
    }
}
