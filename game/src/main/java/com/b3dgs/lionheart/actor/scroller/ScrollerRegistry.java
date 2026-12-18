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

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: actors of the stages where the screen moves by itself: the mount and the flyers that
 * move with the screen. Owner: batch G19. Specs: docs/reference/specs/objects-castle-flight.md, one section per type.
 */
public final class ScrollerRegistry implements ActorRegistry
{
    /** Type 82: the flying mount of the hero (section "82 Flugdrache"). */
    public static final int MOUNT = 82;
    /** Type 83: flies to a point and drops balls (section "83 ReitFlugi1"). */
    public static final int AIMING_FLYER = 83;
    /** Type 84: turns and shoots around itself (section "84 ReitFlugi2"). */
    public static final int CIRCLING_SHOOTER = 84;
    /** Type 85: a falling shot (section "85 DragonBall"). */
    public static final int DROPPED_BALL = 85;
    /** Type 86: a fire ball of the mount (section "86 FireBall"). */
    public static final int MOUNT_FIRE_BALL = 86;
    /** Type 90: flies in a wave (section "90 FlyShadow"). */
    public static final int WAVE_FLYER = 90;
    /** Type 91: moves with the screen and throws magic fire (section "91 ShadowBoss"). */
    public static final int MAGIC_CASTER = 91;
    /** Type 92: spits fire shots (section "92 FeuerKotzer1"). */
    public static final int FIRE_SPITTER = 92;
    /** Type 93: turns and spits fire (section "93 FeuerKotzer2"). */
    public static final int TURNING_FIRE_SPITTER = 93;
    /** Type 94: crosses the screen (section "94 QuerDurch"). */
    public static final int CROSSING_FLYER = 94;
    /** Type 95: stands still in the map (section "95 FlyingMine"). */
    public static final int DRIFTING_MINE = 95;
    /** Type 96: waits, then explodes (section "96 BadExplo"). */
    public static final int DELAYED_EXPLOSION = 96;
    /** Type 97: moves by the speed its caster gives (section "97 MagicFire"). */
    public static final int MAGIC_FIRE = 97;
    /** Class of the behaviour Mount. */
    private static final String MOUNT_CLASS = "Mount";
    /** Class of the behaviour AimingFlyer. */
    private static final String AIMING_FLYER_CLASS = "AimingFlyer";
    /** Class of the behaviour CirclingShooter. */
    private static final String CIRCLING_SHOOTER_CLASS = "CirclingShooter";
    /** Class of the behaviour DroppedBall. */
    private static final String DROPPED_BALL_CLASS = "DroppedBall";
    /** Class of the behaviour MountFireBall. */
    private static final String MOUNT_FIRE_BALL_CLASS = "MountFireBall";
    /** Class of the behaviour WaveFlyer. */
    private static final String WAVE_FLYER_CLASS = "WaveFlyer";
    /** Class of the behaviour MagicCaster. */
    private static final String MAGIC_CASTER_CLASS = "MagicCaster";
    /** Class of the behaviour FireSpitter. */
    private static final String FIRE_SPITTER_CLASS = "FireSpitter";
    /** Class of the behaviour TurningFireSpitter. */
    private static final String TURNING_FIRE_SPITTER_CLASS = "TurningFireSpitter";
    /** Class of the behaviour CrossingFlyer. */
    private static final String CROSSING_FLYER_CLASS = "CrossingFlyer";
    /** Class of the behaviour DriftingMine. */
    private static final String DRIFTING_MINE_CLASS = "DriftingMine";
    /** Class of the behaviour DelayedExplosion. */
    private static final String DELAYED_EXPLOSION_CLASS = "DelayedExplosion";
    /** Class of the behaviour MagicFire. */
    private static final String MAGIC_FIRE_CLASS = "MagicFire";
    /** The class of each type. */
    private static final NavigableMap<Integer, String> CLASSES;

    static
    {
        final NavigableMap<Integer, String> classes = new TreeMap<>();
        classes.put(Integer.valueOf(MOUNT), MOUNT_CLASS);
        classes.put(Integer.valueOf(AIMING_FLYER), AIMING_FLYER_CLASS);
        classes.put(Integer.valueOf(CIRCLING_SHOOTER), CIRCLING_SHOOTER_CLASS);
        classes.put(Integer.valueOf(DROPPED_BALL), DROPPED_BALL_CLASS);
        classes.put(Integer.valueOf(MOUNT_FIRE_BALL), MOUNT_FIRE_BALL_CLASS);
        classes.put(Integer.valueOf(WAVE_FLYER), WAVE_FLYER_CLASS);
        classes.put(Integer.valueOf(MAGIC_CASTER), MAGIC_CASTER_CLASS);
        classes.put(Integer.valueOf(FIRE_SPITTER), FIRE_SPITTER_CLASS);
        classes.put(Integer.valueOf(TURNING_FIRE_SPITTER), TURNING_FIRE_SPITTER_CLASS);
        classes.put(Integer.valueOf(CROSSING_FLYER), CROSSING_FLYER_CLASS);
        classes.put(Integer.valueOf(DRIFTING_MINE), DRIFTING_MINE_CLASS);
        classes.put(Integer.valueOf(DELAYED_EXPLOSION), DELAYED_EXPLOSION_CLASS);
        classes.put(Integer.valueOf(MAGIC_FIRE), MAGIC_FIRE_CLASS);
        CLASSES = Collections.unmodifiableNavigableMap(classes);
    }

    /**
     * Create the registry.
     */
    public ScrollerRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, String> getClasses()
    {
        return CLASSES;
    }
}
