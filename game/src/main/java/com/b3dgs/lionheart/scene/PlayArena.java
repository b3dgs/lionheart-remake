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
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.arena.WaveFile;
import com.b3dgs.lionheart.arena.Waves;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Slots;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.stage.StageArena;

/**
 * The rules of a play in an arena ({@link StageArena}, docs/remake/battle.md): each hero starts with the hearts of the
 * arena, all full, and no life; the actors live in the whole level; the waves come, and once they are over the fight is
 * won if a hero is alive: nothing hurts any more and the pose of the end is that of the victory over a boss
 * ({@link BossSwitch#win(int)}). An arena without waves has no victory.
 */
final class PlayArena implements GameSystem
{
    /** Slot: after the rules of the stage, before the boss part that ends it. */
    static final int SLOT = Slots.STAGE + 50;
    /** Steps of the pose of the victory, those of the amulet. */
    static final int POSE = BossVictory.AMULET_POSE;

    /** The play. */
    private final Simulation simulation;
    /** The heroes. */
    private final Heroes heroes;
    /** The end of the stage. */
    private final BossSwitch boss;
    /** The waves, {@code null} without. */
    private final Waves waves;
    /** The fight is won. */
    private boolean won;

    /**
     * Create the rules.
     * 
     * @param simulation The play.
     * @param heroes The heroes.
     * @param boss The end of the stage.
     * @param waves The waves, {@code null} without.
     */
    private PlayArena(Simulation simulation, Heroes heroes, BossSwitch boss, Waves waves)
    {
        super();

        this.simulation = simulation;
        this.heroes = heroes;
        this.boss = boss;
        this.waves = waves;
    }

    /**
     * Create the rules of a play whose stage is an arena, and give it its hearts, its actors and its waves: call it
     * before the panels.
     * 
     * @param resources The resources of the game.
     * @param simulation The play.
     * @param heroes The heroes.
     * @param actors The actors.
     * @param boss The end of the stage.
     * @param stage The stage.
     * @return The rules, {@code null} for a stage that is no arena.
     */
    static PlayArena create(Resources resources,
                            Simulation simulation,
                            Heroes heroes,
                            Actors actors,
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
        final PlayArena rules = new PlayArena(simulation, heroes, boss, waves);
        simulation.getWorld().addSystem(rules, SLOT);
        return rules;
    }

    @Override
    public void update(double stepSeconds)
    {
        if (!won && waves != null && waves.isOver() && isHeroAlive())
        {
            won = true;
            boss.win(POSE);
        }
    }

    /**
     * Tell if a hero is alive.
     * 
     * @return {@code true} if one is not dying nor dead.
     */
    private boolean isHeroAlive()
    {
        boolean alive = false;
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            final long id = simulation.getHero(player);
            alive |= id != World.NO_OBJECT && !heroes.get(id).isDying();
        }
        return alive;
    }

    /**
     * Tell if the fight is decided: won, or lost as no hero is alive.
     * 
     * @return {@code true} once decided: the time held stands.
     */
    boolean isDecided()
    {
        return won || !isHeroAlive();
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
