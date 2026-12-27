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
package com.b3dgs.lionheart.menu;

import java.util.Locale;

/**
 * The modes of the game the launcher menu offers (docs/requirements.md, "Modes after the story"). A mode is played
 * in one of two ways: the story goes through the introduction, the stages of the story set and its end; a stage mode
 * plays one stage at once, without introduction, menu nor loading picture, and comes back to the launcher menu when
 * the stage ends. The stage is one the player chooses, or the one of the mode itself: the start of the story set in
 * the folder of {@code stories/} that has the id of the mode, which the menu does not list. The network mode plays a
 * duel or the story with another machine; without a network it is listed and cannot be started.
 */
public enum GameMode
{
    /** The story of the story set chosen. */
    STORY(Flow.STORY),
    /** The level that teaches each move. */
    TRAINING(Flow.OWN_STAGE),
    /** A level made from a seed. */
    RANDOM(Flow.SEED_STAGE),
    /** One stage against the clock. */
    SPEEDRUN(Flow.STAGE),
    /** The waves of enemies of an arena. */
    BATTLE(Flow.ARENA),
    /** Two players against each other. */
    VERSUS(Flow.DUEL),
    /** The story of the story set chosen, for two players together. */
    COOP(Flow.SHARED_STORY),
    /** Two players over the network, a duel or the story together. */
    NETWORK(Flow.REMOTE);

    /** Players of a mode played by two. */
    private static final int TWO = 2;
    /** Prefix of the key of the name of a mode in the strings files. */
    private static final String KEY = "launcher.mode.";

    /** How the mode is played. */
    private final Flow flow;

    /**
     * Create a mode.
     * 
     * @param flow How the mode is played.
     */
    GameMode(Flow flow)
    {
        this.flow = flow;
    }

    /**
     * Get the mode of an id of the options.
     * 
     * @param id The id, as {@link #getId()} gives it.
     * @return The mode, {@link #STORY} for an id that names none.
     */
    public static GameMode of(String id)
    {
        GameMode found = STORY;
        for (final GameMode mode : values())
        {
            if (mode.getId().equals(id))
            {
                found = mode;
            }
        }
        return found;
    }

    /**
     * Get the id of the mode in the options.
     * 
     * @return The name of the mode in lower case.
     */
    public String getId()
    {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * Get the key of the name of the mode in the strings files.
     * 
     * @return The key.
     */
    public String getKey()
    {
        return KEY + getId();
    }

    /**
     * Tell if the mode plays one stage at once and comes back to the launcher menu at its end.
     * 
     * @return {@code true} for a stage mode, {@code false} for the story, the co-op and the network.
     */
    public boolean isStage()
    {
        return isTimed() || hasOwnStage();
    }

    /**
     * Tell if the mode plays a story set from its save, for one player or two on this machine.
     * 
     * @return {@code true} if so.
     */
    public boolean isStory()
    {
        return flow == Flow.STORY || isCoop();
    }

    /**
     * Tell if the mode plays a stage against the clock: its time is shown and the best one kept
     * (docs/remake/speedrun.md).
     * 
     * @return {@code true} for the stage mode where the player chooses the stage.
     */
    public boolean isTimed()
    {
        return flow == Flow.STAGE;
    }

    /**
     * Tell if the mode is won by holding in an arena: the time held is shown and the longest one kept
     * (docs/remake/battle.md).
     * 
     * @return {@code true} for a mode whose own stage is an arena.
     */
    public boolean isHeld()
    {
        return flow == Flow.ARENA;
    }

    /**
     * Tell if the mode is won by the last player alive: nothing of it is kept (docs/remake/versus.md).
     * 
     * @return {@code true} for a mode whose players fight each other.
     */
    public boolean isDuel()
    {
        return flow == Flow.DUEL;
    }

    /**
     * Tell if the players of the mode play the story together (docs/remake/coop.md).
     * 
     * @return {@code true} if they do.
     */
    public boolean isCoop()
    {
        return flow == Flow.SHARED_STORY;
    }

    /**
     * Tell if the players of the mode are on two devices (docs/remake/network.md).
     * 
     * @return {@code true} if they are.
     */
    public boolean isNetwork()
    {
        return flow == Flow.REMOTE;
    }

    /**
     * Get the number of players on this device.
     * 
     * @return The count, at least 1.
     */
    public int getPlayers()
    {
        return isDuel() || isCoop() ? TWO : 1;
    }

    /**
     * Tell if the difficulty changes something in the mode.
     * 
     * @return {@code true} if the player chooses it.
     */
    public boolean hasDifficulty()
    {
        return !isDuel();
    }

    /**
     * Tell if the mode plays its own stage: the start of the story set of its id, instead of the stage chosen in the
     * story set chosen.
     * 
     * @return {@code true} for a stage mode without a choice of the stage.
     */
    public boolean hasOwnStage()
    {
        return flow == Flow.OWN_STAGE || flow == Flow.ARENA || isDuel() || hasSeed();
    }

    /**
     * Tell if the level of the stage of the mode is made from a seed, which the player chooses.
     * 
     * @return {@code true} for a mode with its own stage and a seed.
     */
    public boolean hasSeed()
    {
        return flow == Flow.SEED_STAGE;
    }

    /**
     * How a mode is played.
     */
    private enum Flow
    {
        /** The introduction, the stages of the story. */
        STORY,
        /** The same for players together, on a save of its own. */
        SHARED_STORY,
        /** One stage at once, against the clock, then the launcher menu. */
        STAGE,
        /** The stage of the mode itself at once, then the launcher menu. */
        OWN_STAGE,
        /** The arena of the mode itself at once, held as long as the hero can, then the launcher menu. */
        ARENA,
        /** The arena of the mode itself at once, until one player at most is alive, then the launcher menu. */
        DUEL,
        /** The stage of the mode itself at once, its level made from the seed chosen, then the launcher menu. */
        SEED_STAGE,
        /** A duel or the story together with a player of another device. */
        REMOTE
    }
}
