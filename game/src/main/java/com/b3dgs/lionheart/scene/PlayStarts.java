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

import java.util.List;

import com.b3dgs.lionheart.core.Scale;

/**
 * Where the heroes of a play start: at the start of each in an arena (docs/remake/versus.md), else at the farthest
 * checkpoint, where they come back after a death (game-loop.md, "Start position and checkpoints").
 */
final class PlayStarts
{
    /** The play. */
    private final StagePlay play;

    /**
     * Create the starts of a play.
     * 
     * @param play The play.
     */
    private PlayStarts(StagePlay play)
    {
        super();

        this.play = play;
    }

    /**
     * Create the starts of a play.
     * 
     * @param play The play.
     * @return The starts.
     */
    static PlayStarts create(StagePlay play)
    {
        return new PlayStarts(play);
    }

    /**
     * Get the starts of the heroes in an arena.
     * 
     * @return The middle of each hero, by player, meters, empty for a stage that gives none.
     */
    private List<Double> getMiddles()
    {
        return play.getArena() == null ? List.of() : play.getStage().getFile().arena().starts();
    }

    /**
     * Create the hero of a player: at his start of the arena, else at the farthest checkpoint.
     * 
     * @param player The index of the player.
     * @return The object of the hero.
     */
    long createHero(int player)
    {
        final List<Double> starts = getMiddles();
        final double x = player < starts.size() ? starts.get(player).doubleValue() : getRestartX();
        return play.getHeroes().create(player, x, getStartFeet(x, play.getProgress().getRestartY()), false);
    }

    /**
     * Turn the heroes who have a start in the arena to the middle of the starts.
     */
    void lookAtOthers()
    {
        final List<Double> starts = getMiddles();
        final double middle = starts.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        for (int player = 0; player < Math.min(play.getPlayerCount(), starts.size()); player++)
        {
            play.getHeroes().get(play.getHero(player)).setRight(starts.get(player).doubleValue() <= middle);
        }
    }

    /**
     * Get the x of the middle of a hero at the restart.
     * 
     * @return The x, m.
     */
    double getRestartX()
    {
        return play.getProgress().getRestartX() + Scale.toMeters(StageLevel.HERO_MIDDLE);
    }

    /**
     * Get the feet of a hero at a start or a restart: on the ground under the entry or the checkpoint
     * ({@link HeroPlace#findFeet(com.b3dgs.lionheart.actor.ActorGround, double, double, double)}), but in a stage of
     * the flight, where the dragon is created over the feet of the entry (docs/game.md, "Open points": the start of the
     * flight).
     * 
     * @param x The x of the middle of the hero, m.
     * @param feet The feet of the entry or the checkpoint, m, y upwards.
     * @return The feet where he starts, m, y upwards.
     */
    double getStartFeet(double x, double feet)
    {
        if (play.isFlight())
        {
            return feet;
        }
        return HeroPlace.findFeet(play.getActors().getGround(), x, feet, play.getHeroes().getRideGround());
    }
}
