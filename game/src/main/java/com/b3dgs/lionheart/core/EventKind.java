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

/**
 * The kinds of {@link Event}: what a step tells the parts of the game that do not own the state (sounds, panel, flow of
 * the stages). Adding a kind is a change of the contract, made through the lead.
 */
public enum EventKind
{
    /** A sound effect: value is the number of the effect (docs/reference/specs/audio.md), x and y its place. */
    SOUND,
    /** A hit: source is the object that strikes, target the object struck, value the strength. */
    HIT,
    /** A pickup: player is the index of the player who takes it, source the actor taken, value its type. */
    PICKUP,
    /** The end of the stage: player is the index of the player who ends it, value the number of the exit taken. */
    STAGE_END,
    /**
     * A checkpoint reached (requirement P3), posted by the rules of the stage: player is the index of the player who
     * reaches it, no source, value the order of the checkpoint in the level file; the stage restarts there.
     */
    CHECKPOINT,
    /** A hero eaten (objects-common.md, "Type 8"): player is the index of the player eaten, source the plant. */
    EATEN,
    /**
     * A change of the note of the sound effect that waits for the end of the step (objects-common.md, "Type 10", 2.2):
     * value is the change in half tones, x and y the place of the object that asks it.
     */
    SOUND_NOTE;
}
