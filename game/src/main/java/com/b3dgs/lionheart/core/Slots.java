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
package com.b3dgs.lionheart.core;

import com.b3dgs.lionengine.ecs.GameSystem;
import com.b3dgs.lionengine.ecs.World;

/**
 * The order of the systems in one step: the slot of each owner in the world of the {@link Simulation}, added with
 * {@link World#addSystem(GameSystem, int)}. Lower slots run first, equal slots in the order they were added.
 * 
 * <p>
 * The engine systems keep their own slots: capture of the positions first, jump 1000, gravity 2000, movement 3000,
 * collision 4000, lifetime 5000. The game slots follow the bands of the engine: input and intent below 1000, decisions
 * on the speeds from 1000 to 2000, reactions to the contacts from 4000 to 5000, bookkeeping after 5000. An owner may
 * add several systems in its band, never in the band of another owner. The original order of one frame
 * (docs/reference/specs/game-loop.md, "Each frame") is kept: the hero, then the objects, then the rules of the stage.
 */
public final class Slots
{
    /** Hero, from the actions of his player to his intent (package hero). */
    public static final int HERO = 500;
    /** Behaviours of the actors, their speeds and states (package actor and its packages). */
    public static final int ACTORS = 1500;
    /**
     * Hero on the ropes and the ledges, just after the collision of the engine: its {@code HangSystem}, added after the
     * push-out so that he only catches a line his hands reach (package hero).
     */
    public static final int HERO_HANG = 4050;
    /**
     * Hero against the map and the objects, just after the collision of the engine: ropes, ledges, landing, picture
     * (package hero).
     */
    public static final int HERO_CONTACTS = 4100;
    /** Strokes of the hero, hits given and taken (package fight). */
    public static final int FIGHT = 4500;
    /** Pickups taken by a hero (package actor). */
    public static final int PICKUPS = 4600;
    /** Actors created near a view and removed far from every view (package actor). */
    public static final int SPAWN = 6000;
    /** Rules of the stage: checkpoints, exits, death and restart (package stage). */
    public static final int STAGE = 7000;

    /**
     * Private constructor.
     */
    private Slots()
    {
        throw new UnsupportedOperationException();
    }
}
