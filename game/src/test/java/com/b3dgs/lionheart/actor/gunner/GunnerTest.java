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
package com.b3dgs.lionheart.actor.gunner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the guns and guards of the airship 5_e (docs/reference/specs/objects-castle-flight.md, "65 ShipHead", "71
 * Laser" to "76 Killer").
 */
final class GunnerTest
{
    /** Tolerance of the positions. */
    private static final double EPSILON = 1.0E-6;
    /** Enemy index of the shots of the turret. */
    private static final int SHOT_ENEMY = 1;
    /** Enemy index of the flashes. */
    private static final int FLASH_ENEMY = 21;
    /** Enemy index of the beam. */
    private static final int BEAM_ENEMY = 22;
    /** Enemy index of the dust. */
    private static final int DUST_ENEMY = 23;
    /** Steps of "hurt" and "somersault" of the guard (33 + 65). */
    private static final int HURT_AND_SOMERSAULT = 98;

    /**
     * Make a play with kinds by enemy index.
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
        return new ActorFixture(1, new ActorSet(enemies, Map.of()));
    }

    /**
     * Create a placed actor, alive at once.
     *
     * @param play The play.
     * @param kind The kind.
     * @param x The left, meters.
     * @param top The top, meters.
     * @param flags The flags of its record.
     * @param params The parameters.
     * @return The object.
     */
    private static long place(ActorFixture play, ActorKind kind, double x, double top, int flags, int... params)
    {
        final Placed placed = new Placed(3,
                                         kind.getType(),
                                         kind.getType(),
                                         new PlacedArea(x, top - 1.0, 1.0, 1.0),
                                         0,
                                         0,
                                         flags,
                                         params);
        final long id = play.getActors().create(kind, placed, x, top, 0, false);
        play.getSimulation().getWorld().flush();
        return id;
    }

    /**
     * Make the kind of the guard.
     *
     * @return The kind.
     */
    private static ActorKind guard()
    {
        final String[] animations =
        {
            "warn 1 1 loop", "star 1 1 loop", "star-2 1 1 loop", "move 1 1 loop", "move-2 1 1 loop", "salt 1 1 loop", "salt-2 1 1 loop",
            "atck 1 1 loop", "atck-2 1 1 loop", "gehi 1 1 loop", "gehi-2 1 1 loop", "turn 1 1 loop", "turn-2 1 1 loop"
        };
        return ActorFixture.kind(GunnerRegistry.AREA_GUARD,
                                 32,
                                 48,
                                 0,
                                 "{\"hitSound\": 55, \"attackSound\": 56, \"landSound\": 2}",
                                 animations);
    }

    /**
     * Place the hero by his {@code heroX}.
     *
     * @param play The play.
     * @param heroX The middle of the hero less 16 pixels.
     */
    private static void hero(ActorFixture play, int heroX)
    {
        play.hero(0, Scale.toMeters(heroX + 16.0), 5.0);
    }

    /**
     * Test the turret head ("65 ShipHead"): it opens in its first step, shoots 11 steps later, then every p1 + 12
     * steps; it can be stood on and does not look at hits.
     */
    @Test
    void testTurretHead()
    {
        final ActorKind head = ActorFixture.kind(GunnerRegistry.TURRET_HEAD,
                                                 32,
                                                 32,
                                                 0,
                                                 "{\"shotEnemy\": 1, \"shotSound\": 51}",
                                                 "move 1 1 loop",
                                                 "move-2 4 6 once",
                                                 "move-2-loop 1 1 loop");
        final ActorKind shot = ActorFixture.kind(19, null, "move 1 1 loop");
        final ActorFixture play = play(Integer.valueOf(GunnerRegistry.TURRET_HEAD),
                                       head,
                                       Integer.valueOf(SHOT_ENEMY),
                                       shot);
        final long id = place(play, head, 5.0, 8.0, 0, 30);
        final TurretHead behaviour = play.behaviour(id, TurretHead.class);
        final Actor actor = play.getActors().get(id);
        assertEquals(Actor.CHECKING | Actor.WALKABLE, actor.getBits());
        assertFalse(actor.strike(10, Actor.RIGHT), "hits have no effect");
        play.step(1);
        assertTrue(behaviour.isOpen());
        play.step(10);
        assertEquals(0, behaviour.getShots());
        play.takeEvents();
        play.step(1);
        assertEquals(1, behaviour.getShots(), "11 steps after the opening");
        assertFalse(behaviour.isOpen());
        assertEquals(1, play.countEvents(EventKind.SOUND, 51));
        assertEquals("move-2", actor.getAnimation().getName(), "the mouth closes by the end of its animation");
        play.step(12);
        assertEquals("move-2", actor.getAnimation().getName());
        play.step(1);
        assertEquals("move-2-loop", actor.getAnimation().getName(), "then it stays closed");
        play.step(17);
        assertEquals("move-2-loop", actor.getAnimation().getName());
        play.step(11);
        assertEquals("move-2", actor.getAnimation().getName(), "the next opening");
        assertEquals(1, behaviour.getShots());
        play.step(1);
        assertEquals(2, behaviour.getShots(), "period p1 + 12");
    }

    /**
     * Test the laser ("71 Laser", "72, 73 LaserFlash"): x rounded to 16 less 3; off for p1 + 1 steps, then two flashes
     * at ((x + 15) & ~15, y + 16) and sound 52; warn for 31 steps; the flash goes down by 8 pixels until under the
     * ground less 10, then the beam at y + 24 burns for p2 + 1 steps; then its parts are removed and it is off again.
     */
    @Test
    void testLaser()
    {
        final LaserCase laser = createLaser();
        final ActorFixture play = laser.play();
        final long id = laser.id();
        final Laser behaviour = laser.behaviour();
        final Actor actor = laser.actor();
        assertEquals(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING, actor.getBits());
        play.step(20);
        assertEquals(Scale.toMeters(77.0), play.getActors().getTransformable(id).getX(), EPSILON, "(x & ~15) - 3");
        assertEquals(Laser.OFF, behaviour.getPhase());
        play.takeEvents();
        play.step(1);
        assertEquals(Laser.WARN, behaviour.getPhase(), "p1 + 1 steps");
        assertEquals(2, play.count(GunnerRegistry.LASER_FLASH));
        assertEquals(1, play.countEvents(EventKind.SOUND, 52));
        final Transformable flashA = play.getActors().getTransformable(behaviour.getFlash());
        assertEquals(5.0, flashA.getX(), EPSILON);
        assertEquals(7.0, flashA.getY(), EPSILON);
        assertEquals(0, play.getActors().get(behaviour.getFlash()).getBits(), "the flashes do not hurt");
        play.step(30);
        assertEquals(Laser.WARN, behaviour.getPhase());
        play.step(1);
        assertEquals(Laser.LOWER, behaviour.getPhase(), "31 steps later");
        assertEquals(7.0 - 0.5, flashA.getY(), EPSILON, "8 pixels down in the same step");
        play.step(9);
        assertEquals(Laser.LOWER, behaviour.getPhase());
        play.step(1);
        assertEquals(Laser.BURN, behaviour.getPhase());
        assertEquals(Scale.toMeters(26.0), flashA.getY(), EPSILON, "the ground less 10 pixels");
        assertEquals(1, play.count(GunnerRegistry.LASER_BEAM));
        final long ray = behaviour.getBeam();
        assertEquals(Actor.CHECKING | Actor.DAMAGING, play.getActors().get(ray).getBits(), "the beam hurts");
        assertEquals(8.0 - 1.5, play.getActors().getTransformable(ray).getY(), EPSILON, "y + 24");
        play.step(40);
        assertEquals(Laser.BURN, behaviour.getPhase());
        play.step(1);
        assertEquals(Laser.OFF, behaviour.getPhase(), "p2 + 1 steps");
        assertEquals(0, play.count(GunnerRegistry.LASER_FLASH));
        assertEquals(0, play.count(GunnerRegistry.LASER_BEAM));
    }

    /**
     * Test the hits on the laser: the flash of 15 steps without a sound, no hit while it flashes, the explosion with
     * its parts.
     */
    @Test
    void testLaserHit()
    {
        final LaserCase laser = createLaser();
        final ActorFixture play = laser.play();
        final Actor actor = laser.actor();
        play.step(103);
        play.takeEvents();
        actor.strike(10, Actor.RIGHT);
        play.step(1);
        assertEquals(55, actor.getHitPoints());
        assertEquals(15, actor.getFlashSteps(), "flash 15, no sound");
        assertEquals(0, play.takeEvents().stream().filter(event -> event.startsWith("SOUND")).count());
        actor.strike(10, Actor.RIGHT);
        play.step(1);
        assertEquals(55, actor.getHitPoints(), "no hit while it flashes");
        play.step(25);
        assertEquals(2, play.count(GunnerRegistry.LASER_FLASH));
        actor.strike(55, Actor.RIGHT);
        play.step(1);
        assertEquals(0, play.count(GunnerRegistry.LASER), "0 or less: explodes");
        assertEquals(0, play.count(GunnerRegistry.LASER_FLASH), "with its parts");
    }

    /**
     * Test the dust made by the laser (requirement P9; "71 Laser", with a 68020 or better): only while it burns, at
     * (A.x + 3, A.y + 3), every 4 to 7 steps at random, the same at each play, without a random number of the play.
     */
    @Test
    void testLaserSparks()
    {
        final List<Integer> steps = sparks();
        assertTrue(steps.size() >= 41 / 7 && steps.size() <= 41 / 4 + 1, () -> "41 steps of burning: " + steps);
        final Set<Integer> times = new HashSet<>();
        for (int i = 1; i < steps.size(); i++)
        {
            times.add(steps.get(i) - steps.get(i - 1));
        }
        assertTrue(times.stream().allMatch(time -> time >= 4 && time <= 7), () -> "4 to 7 steps: " + times);
        assertTrue(times.size() > 1, () -> "at random: " + times);
        assertEquals(steps, sparks(), "the same at each play");
    }

    /**
     * Run the laser of the tests for a whole burning.
     *
     * @return The steps of the dusts, counted from the first burning step.
     */
    private List<Integer> sparks()
    {
        final LaserCase laser = createLaser();
        final ActorFixture play = laser.play();
        final Laser behaviour = laser.behaviour();
        final int still = createLaser().play().getActors().getRandom().nextInt(Integer.MAX_VALUE);
        while (behaviour.getPhase() != Laser.BURN)
        {
            assertEquals(0, play.count(GunnerRegistry.LASER_DUST), "none before the beam");
            play.step(1);
        }
        final Transformable flash = play.getActors().getTransformable(behaviour.getFlash());
        final double x = flash.getX() + Scale.toMeters(Laser.DUST_SHIFT);
        final double y = flash.getY() - Scale.toMeters(Laser.DUST_SHIFT);
        final Set<Long> seen = new HashSet<>();
        final List<Integer> steps = new ArrayList<>();
        for (int step = 0; step < 80; step++)
        {
            play.step(1);
            for (int i = 0; i < play.getActors().getCount(); i++)
            {
                final long id = play.getActors().getOrdered(i);
                if (play.getActors().exists(id)
                    && play.getActors().get(id).getType() == GunnerRegistry.LASER_DUST
                    && seen.add(id))
                {
                    steps.add(step);
                    assertEquals(x, play.getActors().getTransformable(id).getX(), EPSILON);
                    assertEquals(y, play.getActors().getTransformable(id).getY(), EPSILON);
                }
            }
        }
        assertEquals(0, play.count(GunnerRegistry.LASER_DUST), "none once it is off");
        assertEquals(still, play.getActors().getRandom().nextInt(Integer.MAX_VALUE), "no random number of the play");
        return steps;
    }

    /**
     * The laser of the tests of the laser.
     *
     * @param play The play of the laser.
     * @param id The laser.
     * @param behaviour Its behaviour.
     * @param actor Its trait.
     */
    private record LaserCase(ActorFixture play, long id, Laser behaviour, Actor actor)
    {
    }

    /**
     * Create the laser of the tests: 65 hit points, at x 85, y 8.
     *
     * @return The play and the laser.
     */
    private LaserCase createLaser()
    {
        final ActorKind laser = ActorFixture.kind(GunnerRegistry.LASER,
                                                  16,
                                                  32,
                                                  0,
                                                  "{\"flashEnemy\": 21, \"beamEnemy\": 22, \"dustEnemy\": 23, "
                                                      + "\"warnSound\": 52}",
                                                  "move 1 1 loop");
        final ActorKind flash = ActorFixture.kind(GunnerRegistry.LASER_FLASH, null, "move 1 1 loop");
        final ActorKind beam = ActorFixture.kind(GunnerRegistry.LASER_BEAM, 16, 128, 0, null, "move 1 1 loop");
        final ActorKind dust = ActorFixture.kind(GunnerRegistry.LASER_DUST, null, "move 20 1 once");
        final ActorFixture play = play(Integer.valueOf(GunnerRegistry.LASER),
                                       laser,
                                       Integer.valueOf(FLASH_ENEMY),
                                       flash,
                                       Integer.valueOf(BEAM_ENEMY),
                                       beam,
                                       Integer.valueOf(DUST_ENEMY),
                                       dust);
        play.getActors().getGround().setRide(1.0);
        final long id = place(play, laser, Scale.toMeters(85.0), 8.0, 0, 20, 40);
        final Laser behaviour = play.behaviour(id, Laser.class);
        final Actor actor = play.getActors().get(id);
        actor.setHitPoints(65);
        return new LaserCase(play, id, behaviour, actor);
    }

    /**
     * Test the dust of the laser ("74 LaserDust"): harmless, (-4, -1) per step, removed at the end of its animation.
     */
    @Test
    void testLaserDust()
    {
        final ActorKind dust = ActorFixture.kind(GunnerRegistry.LASER_DUST, null, "move 20 1 once");
        final ActorFixture play = play(Integer.valueOf(GunnerRegistry.LASER_DUST), dust);
        final long id = place(play, dust, 5.0, 8.0, 0);
        final Transformable place = play.getActors().getTransformable(id);
        assertEquals(0, play.getActors().get(id).getBits());
        play.step(1);
        assertEquals(5.0 - 0.25, place.getX(), EPSILON);
        assertEquals(8.0 + Scale.toMeters(1.0), place.getY(), EPSILON, "1 pixel up");
        play.step(30);
        assertEquals(0, play.count(GunnerRegistry.LASER_DUST));
    }

    /**
     * Test the diving flyer ("75 ShipFlugi"): its speed changes by 0.125 per step up to p1 / 16 to the left; it goes
     * down by 2 pixels floor(p2 / 2) + 1 times from its first step; p1 below 0 takes the first animation.
     */
    @Test
    void testDivingFlyer()
    {
        final ActorKind flyer = ActorFixture.kind(GunnerRegistry.DIVING_FLYER,
                                                  null,
                                                  "move 1 1 loop",
                                                  "move-2 1 1 loop");
        final ActorFixture play = play(Integer.valueOf(GunnerRegistry.DIVING_FLYER), flyer);
        final long id = place(play, flyer, 10.0, 8.0, 0, 32, 8);
        final Transformable place = play.getActors().getTransformable(id);
        final DivingFlyer behaviour = play.behaviour(id, DivingFlyer.class);
        assertEquals(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING, play.getActors().get(id).getBits());
        assertEquals(1, play.getActors().get(id).getAnimation().getPart());
        play.step(1);
        assertEquals(0x2000, behaviour.getSpeed());
        assertEquals(10.0 - Scale.toMeters(0.125), place.getX(), EPSILON);
        assertEquals(8.0 - Scale.toMeters(2.0), place.getY(), EPSILON);
        play.step(4);
        assertEquals(8.0 - Scale.toMeters(10.0), place.getY(), EPSILON, "5 times 2 pixels");
        play.step(1);
        assertEquals(8.0 - Scale.toMeters(10.0), place.getY(), EPSILON);
        play.step(20);
        assertEquals(2 << 16, behaviour.getSpeed(), "p1 / 16");

        final long left = place(play, flyer, 10.0, 8.0, 0, -32, 0);
        assertEquals(0, play.getActors().get(left).getAnimation().getPart(), "p1 < 0: first animation");
    }

    /**
     * Test the decisions of a guard ("76 Killer"): it stands 50 steps; the hero nearer than 56 makes it attack, sound 56
     * 11 steps later, a stroke of 20 steps, then a somersault of 65 steps at 1 pixel, then it stands; the hero behind
     * makes it turn for 15 steps first, and the stroke then starts without sound.
     */
    @Test
    void testGuard()
    {
        final ActorKind kind = guard();
        final ActorFixture play = play(Integer.valueOf(GunnerRegistry.AREA_GUARD), kind);
        hero(play, 120);
        final long id = place(play, kind, 5.0, 8.0, 0, 90, 64);
        final AreaGuard guard = play.behaviour(id, AreaGuard.class);
        final Actor actor = play.getActors().get(id);
        final Transformable place = play.getActors().getTransformable(id);
        assertEquals(90, actor.getHitPoints());
        assertEquals(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING, actor.getBits(), "contact hurts");
        assertFalse(guard.isHelmsman());
        play.step(50);
        assertEquals(AreaGuard.STAND, guard.getMode(), "t = 50 at the start");
        play.step(1);
        assertEquals(AreaGuard.ATTACK, guard.getMode(), "dist < 56");
        play.takeEvents();
        play.step(10);
        assertEquals(0, play.countEvents(EventKind.SOUND, 56));
        play.step(1);
        assertEquals(1, play.countEvents(EventKind.SOUND, 56), "11 steps after t = 10");
        assertTrue(actor.getAnimation().is("atck"));
        play.step(19);
        assertEquals(AreaGuard.ATTACK, guard.getMode());
        final double x = place.getX();
        play.step(1);
        assertEquals(AreaGuard.SOMERSAULT, guard.getMode(), "a stroke of 20 steps");
        assertTrue(guard.getHeight() < 0, "in the air");
        play.step(1);
        assertEquals(1.0, Scale.toPixels(place.getX() - x), EPSILON, "1 pixel per step");
        play.step(63);
        assertEquals(AreaGuard.SOMERSAULT, guard.getMode());
        play.takeEvents();
        play.step(1);
        assertEquals(AreaGuard.STAND, guard.getMode(), "landed 65 steps after its start");
        assertEquals(1, play.countEvents(EventKind.SOUND, 2));

        final ActorFixture behind = play(Integer.valueOf(GunnerRegistry.AREA_GUARD), kind);
        hero(behind, 120);
        final long other = place(behind, kind, 5.0, 8.0, 0, 90, 64);
        final AreaGuard turning = behind.behaviour(other, AreaGuard.class);
        behind.step(50);
        hero(behind, 60);
        behind.takeEvents();
        behind.step(1);
        assertEquals(AreaGuard.TURN, turning.getMode(), "it looks away: turn first");
        final double still = behind.getActors().getTransformable(other).getX();
        behind.step(14);
        assertEquals(AreaGuard.TURN, turning.getMode());
        assertEquals(still, behind.getActors().getTransformable(other).getX(), EPSILON, "no movement");
        behind.step(1);
        assertEquals(AreaGuard.ATTACK, turning.getMode(), "15 steps");
        assertEquals("atck-2", behind.getActors().get(other).getAnimation().getName(), "the stroke at once, to the left");
        behind.step(19);
        assertEquals(AreaGuard.ATTACK, turning.getMode());
        behind.step(1);
        assertEquals(AreaGuard.SOMERSAULT, turning.getMode());
        assertEquals(0, behind.countEvents(EventKind.SOUND, 56), "without sound 56");
    }

    /**
     * Test the somersault of a guard when the hero goes away ("76 Killer", "Decision"): the hero nearer makes it walk,
     * then going away 108 pixels or more makes it somersault at 2 pixels per step.
     */
    @Test
    void testGuardSomersault()
    {
        final ActorKind kind = guard();
        final ActorFixture play = play(Integer.valueOf(GunnerRegistry.AREA_GUARD), kind);
        hero(play, 150);
        final long id = place(play, kind, 5.0, 8.0, 0, 90, 64);
        final AreaGuard guard = play.behaviour(id, AreaGuard.class);
        final Transformable place = play.getActors().getTransformable(id);
        play.step(51);
        assertEquals(AreaGuard.WALK, guard.getMode(), "nearer, far from the limit of its area");
        hero(play, 220);
        int steps = 0;
        while (guard.getMode() == AreaGuard.WALK && steps < 20)
        {
            play.step(1);
            steps++;
        }
        assertEquals(AreaGuard.SOMERSAULT, guard.getMode(), "going away, 108 pixels or more");
        final double x = place.getX();
        play.step(1);
        assertEquals(2.0, Scale.toPixels(place.getX() - x), EPSILON, "2 pixels per step");
    }

    /**
     * Test the helmsman, boss of the airship ("76 Killer", bosses.md "Metal dragon and airship"): 210 hit points, at
     * the wheel until his first hit; each hit sound 55, flash 9, the hit points kept; hurt and somersault for 98 steps,
     * hits ignored; beaten after the sixth hit of 40: the victory with a pose of 150 steps.
     */
    @Test
    void testHelmsman()
    {
        final ActorKind kind = guard();
        final ActorFixture play = play(Integer.valueOf(GunnerRegistry.AREA_GUARD), kind);
        hero(play, 120);
        final long id = place(play, kind, 5.0, 8.0, AreaGuard.HELMSMAN, 210, 64);
        final AreaGuard helmsman = play.behaviour(id, AreaGuard.class);
        final Actor actor = play.getActors().get(id);
        final Transformable place = play.getActors().getTransformable(id);
        final BossPart boss = BossPart.get(play.getActors());
        assertTrue(helmsman.isHelmsman());
        assertEquals(210, actor.getHitPoints());
        assertEquals(id, boss.getBoss());
        play.step(200);
        assertEquals(AreaGuard.WHEEL, helmsman.getMode(), "at the wheel until hit");
        assertEquals("warn", actor.getAnimation().getName(), "in the pose of the wheel");
        assertEquals(5.0, place.getX(), EPSILON);
        assertEquals(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING, actor.getBits(), "contact hurts");
        hero(play, 400);

        for (int hit = 1; hit <= 5; hit++)
        {
            play.takeEvents();
            actor.strike(40, Actor.RIGHT);
            play.step(1);
            assertEquals(1, play.countEvents(EventKind.SOUND, 55));
            assertEquals(AreaGuard.HURT, helmsman.getMode());
            assertEquals(210 - 40 * hit, helmsman.getLife());
            assertEquals(210 - 40 * hit, boss.getKept(), "the damage is kept");
            assertEquals(9, actor.getFlashSteps());
            assertEquals(0, actor.getBits() & Actor.DAMAGING, "contact does not hurt while hurt");
            play.step(20);
            actor.strike(40, Actor.RIGHT);
            play.step(1);
            assertEquals(210 - 40 * hit, actor.getHitPoints(), "hits ignored while hurt");
            play.step(HURT_AND_SOMERSAULT - 22);
            assertEquals(AreaGuard.SOMERSAULT, helmsman.getMode(), "hurt then somersault");
            play.step(1);
            assertTrue(helmsman.getMode() != AreaGuard.SOMERSAULT && helmsman.getMode() != AreaGuard.HURT,
                       "98 steps after the hit");
            play.step(10);
        }
        assertFalse(boss.isVictory());
        assertEquals(AreaGuard.STAND, helmsman.getMode(), "the hero out of his area");
        actor.strike(40, Actor.RIGHT);
        play.step(1);
        assertEquals(-30, helmsman.getLife(), "0 is alive");
        assertEquals(-30, boss.getKept());
        assertEquals(0, play.count(GunnerRegistry.AREA_GUARD), "below 0: explosion");
        assertTrue(boss.isVictory());
        assertEquals(AreaGuard.VICTORY_POSE, boss.getHappy());
        assertEquals(150, boss.getHappy());

        final ActorFixture again = play(Integer.valueOf(GunnerRegistry.AREA_GUARD), kind);
        BossPart.get(again.getActors()).keep(90);
        final long next = place(again, kind, 5.0, 8.0, AreaGuard.HELMSMAN, 210, 64);
        assertEquals(90, again.getActors().get(next).getHitPoints(), "the hit points kept after a death of the hero");
    }

    /**
     * Test the height of the hero a guard ignores ("76 Killer", "Decision": {@code heroY > y + 75} does nothing): it
     * attacks a near hero whose feet are 75 pixels under its top, not one pixel lower.
     */
    @Test
    void testGuardIgnoresLowerFeet()
    {
        for (final int under : new int[] { 75, 76 })
        {
            final ActorKind kind = guard();
            final ActorFixture play = play(Integer.valueOf(GunnerRegistry.AREA_GUARD), kind);
            play.hero(0, Scale.toMeters(120.0 + 16.0), 8.0 - Scale.toMeters(under));
            final long id = place(play, kind, 5.0, 8.0, 0, 90, 64);
            play.step(51);
            assertEquals(under == 75 ? AreaGuard.ATTACK : AreaGuard.STAND,
                         play.behaviour(id, AreaGuard.class).getMode(),
                         under + " pixels");
        }
    }
}
