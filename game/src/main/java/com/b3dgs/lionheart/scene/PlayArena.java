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

import com.b3dgs.lionengine.ecs.GameSystem;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.arena.Supply;
import com.b3dgs.lionheart.arena.SupplyFile;
import com.b3dgs.lionheart.arena.WaveFile;
import com.b3dgs.lionheart.arena.Waves;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Slots;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.fight.Fights;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.stage.StageArena;

/**
 * The rules of a play in an arena ({@link StageArena}, docs/remake/battle.md, docs/remake/versus.md): each hero starts
 * with the hearts of the arena, all full, and no life; the actors live in the whole level; the waves and the supply
 * come. The fight is won by the heroes alive once the waves are over, or in a duel by the last hero alive: nothing
 * hurts any more and the pose of the end is that of the victory over a boss ({@link BossSwitch#win(int)}). Else it ends
 * when no hero is left: all of them died, in one step for the last two of a duel, which is a draw. An arena without
 * waves nor duel has no victory.
 * 
 * <p>
 * A dead hero does not come back: while the others play he stays on the ground ({@link Hero#setOut(boolean)}), and only
 * the death of the last one ends the play.
 */
final class PlayArena implements GameSystem
{
    /** Slot: after the rules of the stage, before the boss part that ends it. */
    static final int SLOT = Slots.STAGE + 50;
    /** Steps of the pose of the victory, those of the amulet. */
    static final int POSE = BossVictory.AMULET_POSE;
    /** No player: the winner of a fight not decided, of a draw and of a fight that is no duel. */
    static final int NOBODY = -1;
    /** Steps of its end a death waits in, until no other one is before them. */
    private static final int LAST_STEPS = 10;

    /** The play. */
    private final Simulation simulation;
    /** The heroes. */
    private final Heroes heroes;
    /** The end of the stage. */
    private final BossSwitch boss;
    /** The waves, {@code null} without. */
    private final Waves waves;
    /** The heroes fight each other. */
    private final boolean duel;
    /** The fight is won. */
    private boolean won;
    /** The player who won the duel, {@link #NOBODY} for none. */
    private int winner = NOBODY;

    /**
     * Create the rules.
     * 
     * @param simulation The play.
     * @param heroes The heroes.
     * @param boss The end of the stage.
     * @param waves The waves, {@code null} without.
     * @param duel {@code true} if the heroes fight each other.
     */
    private PlayArena(Simulation simulation, Heroes heroes, BossSwitch boss, Waves waves, boolean duel)
    {
        super();

        this.simulation = simulation;
        this.heroes = heroes;
        this.boss = boss;
        this.waves = waves;
        this.duel = duel;
    }

    /**
     * Create the rules of a play whose stage is an arena, and give it its hearts, its actors, its waves, its supply and
     * the strokes of its heroes on each other: call it before the panels.
     * 
     * @param resources The resources of the game.
     * @param simulation The play.
     * @param heroes The heroes.
     * @param actors The actors.
     * @param fights The fight of the heroes.
     * @param boss The end of the stage.
     * @param stage The stage.
     * @return The rules, {@code null} for a stage that is no arena.
     */
    static PlayArena create(Resources resources,
                            Simulation simulation,
                            Heroes heroes,
                            Actors actors,
                            Fights fights,
                            BossSwitch boss,
                            StageLevel stage)
    {
        final StageArena arena = stage.getFile().arena();
        if (arena == null)
        {
            return null;
        }
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            final Stock stock = simulation.getStock(player);
            stock.setHearts(arena.hearts());
            stock.setHitPoints(arena.hearts());
            stock.setLives(0);
        }
        actors.getSpawn().setWholeLevel(Scale.toMeters(stage.getWidthPixels()),
                                        Scale.toMeters(stage.getHeightPixels()));
        BossPart.get(actors).start(actors.getSet(), stage.getHeightPixels());
        Waves waves = null;
        if (arena.waves() != null)
        {
            waves = new Waves(WaveFile.load(resources, arena.waves()), actors);
            simulation.getWorld().addSystem(waves, Waves.SLOT);
        }
        if (arena.supply() != null)
        {
            simulation.getWorld()
                      .addSystem(new Supply(SupplyFile.load(resources, arena.supply()), actors), Supply.SLOT);
        }
        fights.setDuel(arena.duel());
        final PlayArena rules = new PlayArena(simulation, heroes, boss, waves, arena.duel());
        simulation.getWorld().addSystem(rules, SLOT);
        return rules;
    }

    @Override
    public void update(double stepSeconds)
    {
        final int alive = countAlive();
        if (!won && waves != null && waves.isOver() && alive > 0)
        {
            win(NOBODY);
        }
        else if (!won && duel && alive == 1 && simulation.getPlayerCount() > 1)
        {
            win(findAlive());
        }
        keepDead(alive > 0);
    }

    /**
     * Win the fight.
     * 
     * @param player The player who won the duel, {@link #NOBODY} when it is no duel.
     */
    private void win(int player)
    {
        won = true;
        winner = player;
        boss.win(POSE);
    }

    /**
     * Keep the dead heroes on the ground while the play goes on, for a hero alive or for another death that is not
     * near its end.
     * 
     * @param playing {@code true} if a hero is alive.
     */
    private void keepDead(boolean playing)
    {
        boolean going = playing;
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            going |= getHero(player).getDead() > LAST_STEPS;
        }
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            getHero(player).setOut(going);
        }
    }

    /**
     * Get the hero of a player.
     * 
     * @param player The index of the player.
     * @return The hero.
     */
    private Hero getHero(int player)
    {
        return heroes.get(simulation.getHero(player));
    }

    /**
     * Tell if the hero of a player is alive.
     * 
     * @param player The index of the player.
     * @return {@code true} if he is not dying nor dead.
     */
    private boolean isAlive(int player)
    {
        final Hero hero = getHero(player);
        return !hero.isDying() && !hero.isReallyDead();
    }

    /**
     * Count the heroes alive.
     * 
     * @return The count.
     */
    private int countAlive()
    {
        int alive = 0;
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            alive += isAlive(player) ? 1 : 0;
        }
        return alive;
    }

    /**
     * Find the first player alive.
     * 
     * @return The index of the player, {@link #NOBODY} for none.
     */
    private int findAlive()
    {
        int found = NOBODY;
        for (int player = 0; player < simulation.getPlayerCount() && found == NOBODY; player++)
        {
            found = isAlive(player) ? player : NOBODY;
        }
        return found;
    }

    /**
     * Tell if the fight is decided: won, or lost as no hero is alive.
     * 
     * @return {@code true} once decided: the time held stands.
     */
    boolean isDecided()
    {
        return won || countAlive() == 0;
    }

    /**
     * Get the player who won the duel.
     * 
     * @return The index of the player, {@link #NOBODY} before the end, for a draw and for a fight that is no duel.
     */
    int getWinner()
    {
        return winner;
    }

    /**
     * Show the winner of the host of a network game, in a play that is never stepped.
     * 
     * @param player The index of the player, {@link #NOBODY} for none.
     */
    void showWinner(int player)
    {
        winner = player;
    }

    /**
     * Get the waves.
     * 
     * @return The waves, {@code null} without.
     */
    Waves getWaves()
    {
        return waves;
    }
}
