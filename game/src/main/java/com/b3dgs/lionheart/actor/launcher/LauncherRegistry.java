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
package com.b3dgs.lionheart.actor.launcher;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: launchers of balls, shots and stones, and what they launch. Owner: batch G17. Specs:
 * docs/reference/specs/objects-swamp-tower.md, one section per type.
 */
public final class LauncherRegistry implements ActorRegistry
{
    /** Type 29: launches balls at a rhythm, can be walked on (section "Type 29: ball launcher"). */
    public static final int BALL_LAUNCHER = 29;
    /** Type 30: a thrown ball, also made by generators (section "Type 30: ball"). */
    public static final int BOUNCING_BALL = 30;
    /** Type 31: lifts its lid and shoots (section "Type 31: kettle"). */
    public static final int LID_SHOOTER = 31;
    /** Type 32: a shot thrown upwards that falls (section "Type 32: kettle shot"). */
    public static final int ARC_SHOT = 32;
    /** Type 33: shoots along the wall at a rhythm (section "Type 33: wall cannon"). */
    public static final int WALL_CANNON = 33;
    /** Type 43: hides, rises and throws stones (section "Type 43: window man"). */
    public static final int HIDING_THROWER = 43;
    /** Type 44: a thrown stone (section "Type 44: stone of the window man"). */
    public static final int THROWN_STONE = 44;
    /** Class of the behaviour BallLauncher. */
    private static final String BALL_LAUNCHER_CLASS = "BallLauncher";
    /** Class of the behaviour BouncingBall. */
    private static final String BOUNCING_BALL_CLASS = "BouncingBall";
    /** Class of the behaviour LidShooter. */
    private static final String LID_SHOOTER_CLASS = "LidShooter";
    /** Class of the behaviour ArcShot. */
    private static final String ARC_SHOT_CLASS = "ArcShot";
    /** Class of the behaviour WallCannon. */
    private static final String WALL_CANNON_CLASS = "WallCannon";
    /** Class of the behaviour HidingThrower. */
    private static final String HIDING_THROWER_CLASS = "HidingThrower";
    /** Class of the behaviour ThrownStone. */
    private static final String THROWN_STONE_CLASS = "ThrownStone";
    /** The class of each type. */
    private static final NavigableMap<Integer, String> CLASSES;

    static
    {
        final NavigableMap<Integer, String> classes = new TreeMap<>();
        classes.put(Integer.valueOf(BALL_LAUNCHER), BALL_LAUNCHER_CLASS);
        classes.put(Integer.valueOf(BOUNCING_BALL), BOUNCING_BALL_CLASS);
        classes.put(Integer.valueOf(LID_SHOOTER), LID_SHOOTER_CLASS);
        classes.put(Integer.valueOf(ARC_SHOT), ARC_SHOT_CLASS);
        classes.put(Integer.valueOf(WALL_CANNON), WALL_CANNON_CLASS);
        classes.put(Integer.valueOf(HIDING_THROWER), HIDING_THROWER_CLASS);
        classes.put(Integer.valueOf(THROWN_STONE), THROWN_STONE_CLASS);
        CLASSES = Collections.unmodifiableNavigableMap(classes);
    }

    /**
     * Create the registry.
     */
    public LauncherRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, String> getClasses()
    {
        return CLASSES;
    }
}
