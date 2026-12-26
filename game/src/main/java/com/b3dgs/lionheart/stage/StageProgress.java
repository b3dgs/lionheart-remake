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
package com.b3dgs.lionheart.stage;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.ecs.GameSystem;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelArea;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelEntry;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.physics.Box;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.HeroBody;
import com.b3dgs.lionheart.actor.device.Checkpoint;
import com.b3dgs.lionheart.actor.device.DeviceRegistry;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;

/**
 * The rules of a stage in each step, at {@code Slots.STAGE}: the checkpoints and the exits of its level file, met by
 * the body of each hero (docs/reference/specs/game-loop.md, "Start position and checkpoints", "End of a stage").
 * The body is the one of the contacts with the objects (collisions.md, "Contacts with the objects"): 56 pixels from the
 * feet standing, 32 kneeling, from 4 pixels left of the middle to 3 right; its sides count, its top and bottom do not
 * (objects-common.md, "Type 12: revive point").
 * 
 * <ul>
 * <li>The restart is at the farthest checkpoint reached, by its order in the level file, not at the last touched
 * (requirement P3): {@link #getRestartX()}, {@link #getRestartY()}. Each new farthest posts
 * {@code Events.checkpoint}. Where the revive points of the stage are reached by the column of the hero
 * ({@link Checkpoint#VALUE_COLUMN}, the flight), a checkpoint is too: his x at or right of the left of its area, the
 * place of the object, at any height (objects-common.md, "Type 12: revive point", "Conditions", 1).</li>
 * <li>An exit ends the stage once every player awaited reached it ({@link Arrivals}, docs/remake/coop.md, "Arrivals"),
 * at once for one player: {@code Events.stageEnd} with the index of the exit in the level file, then {@link
 * #getExit()}. Two exits to the same stage are one place. A hero who dies, drowns or is eaten meets neither: he dies
 * and restarts (requirement B1, the edge case "Dying at the exit" of the original is fixed). A hero flying by the
 * mouse of the cheat mode meets neither (owner): the exit is met once he lands on it.</li>
 * </ul>
 */
public final class StageProgress implements GameSystem
{
    /** Name of the entry where the heroes start. */
    public static final String START = "start";
    /** Name of the entry where the heroes start with the amulet, in the level that has it (4_1, after 8_1). */
    public static final String AMULET = "amulet";
    /** Margin of the sides of the body, so that a place touched by a side is met by the strict overlap, m. */
    private static final double SIDE = 1.0E-9;

    /** The play. */
    private final Simulation simulation;
    /** The heroes. */
    private final Heroes heroes;
    /** The progress through the places of the level. */
    private final LevelProgress progress;
    /** The exits of the level, in the order of the file. */
    private final List<LevelExit> exits = new ArrayList<>();
    /** The checkpoints of the level. */
    private final List<LevelCheckpoint> checkpoints = new ArrayList<>();
    /** The orders of the checkpoints of the level. */
    private final Set<Integer> orders = new HashSet<>();
    /** The orders of the checkpoints used: met once, they never count again in this play of the stage. */
    private final Set<Integer> used = new HashSet<>();
    /** The body of the heroes. */
    private final HeroBody body;
    /** The box of a hero, by its middle. */
    private final Box box = new Box();
    /** {@code true} when the heroes start at the entry {@value #AMULET}: the exits are plain checkpoints. */
    private final boolean atAmulet;
    /** {@code true} when the column of a hero reaches the checkpoints, at any height. */
    private boolean column;
    /** Who reached the exits. */
    private Arrivals arrivals;
    /** The last exit met, its index. */
    private int metExit;
    /** The player who met it. */
    private int metPlayer = -1;
    /** The exit taken, {@code null} until the stage ends. */
    private LevelExit exit;

    /**
     * Create the rules over a level, started at its entry {@value #START}.
     * 
     * @param simulation The play.
     * @param heroes The heroes.
     * @param body The body of the heroes, the one of the contacts.
     * @param level The level played, with its entry {@value #START}.
     * @throws IllegalArgumentException If the level has no entry {@value #START}.
     */
    public StageProgress(Simulation simulation, Heroes heroes, HeroBody body, Level level)
    {
        this(simulation, heroes, body, level, false);
    }

    /**
     * Create the rules over a level. With the amulet owned, a level that has the entry {@value #AMULET} starts there,
     * and its exits end nothing: the secret exit of 4_1 is then a plain checkpoint (game-loop.md, "Order of the
     * stages").
     * 
     * @param simulation The play.
     * @param heroes The heroes.
     * @param body The body of the heroes, the one of the contacts.
     * @param level The level played, with its entry {@value #START}.
     * @param amulet {@code true} if the heroes own the amulet.
     * @throws IllegalArgumentException If the level has no entry {@value #START}.
     */
    public StageProgress(Simulation simulation, Heroes heroes, HeroBody body, Level level, boolean amulet)
    {
        super();

        this.simulation = simulation;
        this.heroes = heroes;
        this.body = body;
        atAmulet = amulet && hasEntry(level, AMULET);
        progress = new LevelProgress(level, atAmulet ? AMULET : START);
        arrivals = Arrivals.create(simulation.getPlayerCount());
        for (final LevelLayer layer : level.layers())
        {
            if (layer instanceof final ObjectLayer objects)
            {
                exits.addAll(objects.exits());
                checkpoints.addAll(objects.checkpoints());
                for (final LevelCheckpoint checkpoint : objects.checkpoints())
                {
                    orders.add(Integer.valueOf(checkpoint.order()));
                }
            }
        }
    }

    /**
     * Tell if a level has an entry.
     * 
     * @param level The level.
     * @param name The name of the entry.
     * @return {@code true} if a layer of objects has it.
     */
    private static boolean hasEntry(Level level, String name)
    {
        for (final LevelLayer layer : level.layers())
        {
            if (layer instanceof final ObjectLayer objects && hasEntry(objects, name))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Tell if a layer of objects has an entry.
     * 
     * @param objects The layer.
     * @param name The name of the entry.
     * @return {@code true} if it has it.
     */
    private static boolean hasEntry(ObjectLayer objects, String name)
    {
        for (final LevelEntry entry : objects.entries())
        {
            if (name.equals(entry.name()))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Set how the checkpoints are reached, from the kind of the revive points of the stage: by the column of a hero, at
     * any height, when its type file says so ({@link Checkpoint#VALUE_COLUMN}), else by his body.
     * 
     * @param set The kinds of the actors of the stage.
     * @return This.
     */
    public StageProgress withKinds(ActorSet set)
    {
        column = false;
        for (final ActorKind kind : set.getEnemies().values())
        {
            column |= kind.getType() == DeviceRegistry.CHECKPOINT && kind.getBoolean(Checkpoint.VALUE_COLUMN, false);
        }
        return this;
    }

    /**
     * Set the arrivals of the play, forgotten at the start of the stage.
     * 
     * @param places Who reached the exits and the point of the boss.
     * @return This.
     */
    public StageProgress withArrivals(Arrivals places)
    {
        arrivals = places;
        arrivals.clear();
        return this;
    }

    /**
     * Tell if the heroes start at the entry {@value #AMULET}.
     * 
     * @return {@code true} if they do: the stage has no loading picture and its exits end nothing.
     */
    public boolean isAtAmulet()
    {
        return atAmulet;
    }

    /**
     * Set the farthest checkpoint, at the start of a stage from a save or after a continue. An order the level does not
     * have is the start of the stage (a save of another version of the level). The checkpoints used stay used: after a
     * continue the heroes restart at the start, and only the checkpoints not met yet still count (game-loop.md, "Game
     * over and continue").
     * 
     * @param order The order of the checkpoint in the level file, {@link LevelProgress#NO_ORDER} for the start.
     */
    public void setOrder(int order)
    {
        progress.setOrder(orders.contains(Integer.valueOf(order)) ? order : LevelProgress.NO_ORDER);
    }

    /**
     * Get the order of the farthest checkpoint reached.
     * 
     * @return The order, {@link LevelProgress#NO_ORDER} for none: the start.
     */
    public int getOrder()
    {
        return progress.getOrder();
    }

    /**
     * Get where a hero restarts, his left.
     * 
     * @return The x of the farthest checkpoint, else of the start, m.
     */
    public double getRestartX()
    {
        return progress.getRestartX();
    }

    /**
     * Get where a hero restarts, his feet.
     * 
     * @return The y of the farthest checkpoint, else of the start, m, y upwards.
     */
    public double getRestartY()
    {
        return progress.getRestartY();
    }

    /**
     * Get the exit taken.
     * 
     * @return The exit, {@code null} while the stage goes on.
     */
    public LevelExit getExit()
    {
        return exit;
    }

    /**
     * Get the player who took the exit, the last one who met it.
     * 
     * @return The index of the player, -1 while the stage goes on.
     */
    public int getExitPlayer()
    {
        return exit == null ? -1 : metPlayer;
    }

    /**
     * Set the box by which a hero meets the checkpoints and the exits: his body, its sides widened so that a place
     * touched by a side is met by the strict overlap of the engine.
     * 
     * @param box The box to set.
     * @param body The body of the heroes.
     * @param hero The object of the hero.
     */
    public static void setBox(Box box, HeroBody body, long hero)
    {
        final double left = body.getLeft(hero) - SIDE;
        final double right = body.getRight(hero) + SIDE;
        final double bottom = body.getBottom(hero);
        final double top = body.getTop(hero);
        box.set((left + right) / 2.0, (bottom + top) / 2.0, right - left, top - bottom);
    }

    /**
     * Tell if a hero meets the places of the level: alive, not dying, not eaten or drowning, and not flying by the
     * mouse of the cheat mode, which meets no object either (owner).
     * 
     * @param hero The hero.
     * @return {@code true} if he meets them.
     */
    private static boolean isActive(Hero hero)
    {
        return !hero.isDying() && !hero.isEaten() && !hero.isReallyDead() && !hero.getSteed().isCheatFlight();
    }

    /**
     * Get the farthest checkpoint not used yet that a hero meets in this step, and use every checkpoint he meets: with
     * his box, or with his column alone when the column reaches them (game-loop.md, "Start position and checkpoints",
     * "Game over and continue": a used checkpoint never comes back, even after a continue).
     * 
     * @param x The x of the hero, m.
     * @return The order, {@link LevelProgress#NO_ORDER} for none.
     */
    private int take(double x)
    {
        int taken = LevelProgress.NO_ORDER;
        for (final LevelCheckpoint checkpoint : checkpoints)
        {
            final LevelArea area = checkpoint.area();
            final boolean met = column ? x >= area.x() : overlaps(area);
            if (met && used.add(Integer.valueOf(checkpoint.order())))
            {
                taken = Math.max(taken, checkpoint.order());
            }
        }
        return taken;
    }

    /**
     * Tell whether the box of a hero overlaps an area, strictly, as the engine does.
     * 
     * @param area The area, its corner the lowest x and y.
     * @return {@code true} if they overlap.
     */
    private boolean overlaps(LevelArea area)
    {
        return box.getMinX() < area.x() + area.width()
               && box.getMaxX() > area.x()
               && box.getMinY() < area.y() + area.height()
               && box.getMaxY() > area.y();
    }

    /**
     * Take the checkpoints and the exit a hero meets in this step.
     * 
     * @param player The index of the player.
     * @param id The object of his hero.
     */
    private void meet(int player, long id)
    {
        setBox(box, body, id);
        final int before = progress.getOrder();
        progress.update(box);
        final LevelExit met = progress.getExit();
        final int order = Math.max(before, take(simulation.getTransformables().get(id).getX()));
        progress.setOrder(order);
        if (order > before)
        {
            simulation.getEvents().checkpoint(player, order);
        }
        if (met != null && !atAmulet)
        {
            metExit = exits.indexOf(met);
            metPlayer = player;
            arrivals.reach(player, getPlace(metExit));
        }
    }

    /**
     * Get the height of an exit.
     * 
     * @param index The index of the exit in the level file.
     * @return Its bottom, meters, y upwards.
     */
    public double getLine(int index)
    {
        return exits.get(index).area().y();
    }

    /**
     * Get the place of an exit: the first exit that leads to the same stage.
     * 
     * @param index The index of the exit.
     * @return The index of the first one.
     */
    private int getPlace(int index)
    {
        int place = 0;
        while (!Objects.equals(exits.get(place).level(), exits.get(index).level()))
        {
            place++;
        }
        return place;
    }

    /**
     * End the stage by the exit that every player awaited reached.
     */
    private void leave()
    {
        final int place = arrivals.getReached();
        if (place != Arrivals.NONE && place != Arrivals.BOSS)
        {
            exit = exits.get(getPlace(metExit) == place ? metExit : place);
            simulation.getEvents().stageEnd(metPlayer, exits.indexOf(exit));
        }
    }

    @Override
    public void update(double stepSeconds)
    {
        if (exit != null)
        {
            return;
        }
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            final long id = simulation.getHero(player);
            final boolean played = id != World.NO_OBJECT && simulation.getWorld().isAlive(id);
            if (played && isActive(heroes.get(id)))
            {
                meet(player, id);
            }
            else if (!played || !heroes.get(id).isLiving())
            {
                arrivals.forget(player);
            }
        }
        leave();
    }
}
